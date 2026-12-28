package com.operit.powerfix;

import android.Manifest;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.UserManager;
import android.provider.Settings;
import android.util.Log;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

final class PowerFixSettings {
    static final String TAG = "PowerFix";
    static final String RESUME_SOURCE = "trigger=resume action=null";
    static final String OBSERVE_SOURCE = "trigger=observe action=null";
    private static final String APPLY_SOURCE = "trigger=apply action=null";
    static final String GOOGLE_PACKAGE = "com.google.android.googlequicksearchbox";
    private static final String GOOGLE_ASSISTANT =
            GOOGLE_PACKAGE + "/com.google.android.voiceinteraction.GsaVoiceInteractionService";
    private static final ComponentName GOOGLE_COMPONENT =
            ComponentName.unflattenFromString(GOOGLE_ASSISTANT);
    static final String VOICE_SERVICE = "voice_interaction_service";
    static final String POWER_BUTTON = "power_button_long_press";
    static final String XIAOAI_KEY = "long_press_power_key";
    private static final String XIAOAI_ACTION = "launch_voice_assistant";
    private static final String PENDING_REBIND = "pending_voice_service";
    static final ScheduledThreadPoolExecutor WORKER = new ScheduledThreadPoolExecutor(1,
            task -> new Thread(task, "PowerFix-Settings"));

    static {
        WORKER.setKeepAliveTime(1, TimeUnit.SECONDS);
        WORKER.allowCoreThreadTimeOut(true);
    }

    static boolean hasPermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    static boolean canChooseDefault(Context context) {
        UserManager userManager = context.getSystemService(UserManager.class);
        return userManager != null && userManager.isSystemUser();
    }

    static boolean googleIsAvailable(Context context) {
        return isEnabledVoiceService(context, GOOGLE_COMPONENT);
    }

    private static boolean isEnabledVoiceService(Context context, ComponentName component) {
        if (component == null) {
            return false;
        }
        try {
            ServiceInfo service = context.getPackageManager().getServiceInfo(
                    component, 0);
            return service.enabled && service.applicationInfo.enabled
                    && Manifest.permission.BIND_VOICE_INTERACTION.equals(service.permission);
        } catch (PackageManager.NameNotFoundException error) {
            return false;
        }
    }

    static boolean isXiaomi() {
        return XiaomiDevice.isXiaomi();
    }

    static boolean isHyperOs() {
        return XiaomiDevice.isHyperOs();
    }

    private static boolean isGoogleComponent(String value) {
        return value != null && GOOGLE_COMPONENT.equals(ComponentName.unflattenFromString(value));
    }

    static boolean googleIsSelected(Context context) {
        return isGoogleComponent(Settings.Secure.getString(context.getContentResolver(), "assistant"));
    }

    static ComponentName selected(Context context) {
        String raw = Settings.Secure.getString(context.getContentResolver(), "assistant");
        return isComponent(raw) ? ComponentName.unflattenFromString(raw) : null;
    }

    static String assistantPackage(Context context) {
        ComponentName target = selected(context);
        return target != null && AssistantRoute.validPackage(target.getPackageName()) ? target.getPackageName() : "";
    }

    static String assistantLabel(Context context) {
        String pkg = assistantPackage(context);
        if (pkg.isEmpty()) return "未选择";
        if (GOOGLE_PACKAGE.equals(pkg)) return "Google";
        try {
            PackageManager pm = context.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException missing) {
            return pkg;
        }
    }

    static boolean serviceMatchesAssistant(Context context) {
        ComponentName target = selected(context);
        if (target == null) return false;
        String service = Settings.Secure.getString(context.getContentResolver(), VOICE_SERVICE);
        boolean voice = isEnabledVoiceService(context, target);
        boolean activity = false;
        if (!voice && isEmpty(service)) {
            try {
                android.content.pm.ActivityInfo info = context.getPackageManager().getActivityInfo(target, 0);
                activity = info.exported && info.enabled && info.applicationInfo.enabled;
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
        return AssistantRoute.ready(voice, activity, isComponent(service)
                && target.equals(ComponentName.unflattenFromString(service)), isEmpty(service));
    }

    static synchronized void apply(Context context) {
        if (!hasPermission(context)) {
            throw new IllegalStateException("PowerFix 还没有系统设置写入权限。");
        }
        try {
            recoverPendingRebind(context, APPLY_SOURCE);
            syncService(context, APPLY_SOURCE);
        } finally {
            ensurePowerButton(context, APPLY_SOURCE);
        }
    }

    static void checkObservedSettings(Context context, String source) {
        ContentResolver resolver = context.getContentResolver();
        try {
            syncService(context, source);
        } catch (RuntimeException error) {
            Log.e(TAG, "[reset] " + source + " step=fix result=FAILED", error);
        }
        try {
            if (hasXiaoAiConflict(context) || !"5".equals(Settings.Global.getString(resolver, POWER_BUTTON))) {
                ensurePowerButton(context, source);
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "[reset] " + source + " step=power_button result=FAILED", error);
        }
    }

    private static void syncService(Context context, String source) {
        ContentResolver resolver = context.getContentResolver();
        String selected = Settings.Secure.getString(resolver, "assistant");
        if (!isComponent(selected)) return;
        ComponentName target = ComponentName.unflattenFromString(selected);
        String original = Settings.Secure.getString(resolver, VOICE_SERVICE);
        if (isComponent(original) && target.equals(ComponentName.unflattenFromString(original))) return;
        // A temporarily empty selection, a disabled package or an activity must not overwrite VIS.
        for (int attempt = 0; attempt < 2; attempt++) {
            boolean enabled = isEnabledVoiceService(context, target);
            if (!AssistantRoute.shouldRepair(selected, Settings.Secure.getString(resolver, "assistant"), enabled)) return;
            if (writeBackVerified(resolver, original, selected, source)) return;
        }
        throw new IllegalStateException("系统没有保留语音助手服务设置。");
    }

    static final class Shortcut {
        enum State { CLEAR, CONFLICT, UNKNOWN }
        static State inspect(boolean xiaomi, boolean redirect, java.util.function.Supplier<String> read) {
            if (!xiaomi || !redirect) return State.CLEAR;
            try {
                String shortcut = read.get();
                if (shortcut == null || shortcut.trim().isEmpty()) return State.UNKNOWN;
                return XIAOAI_ACTION.equals(shortcut) ? State.CONFLICT : State.CLEAR;
            } catch (SecurityException restricted) {
                return State.UNKNOWN;
            }
        }
    }

    static Shortcut.State shortcutState(Context context) {
        if (!isXiaomi()) return Shortcut.State.CLEAR;
        return Shortcut.inspect(true, AssistantRoute.canRedirect(assistantPackage(context)),
                () -> Settings.System.getString(context.getContentResolver(), XIAOAI_KEY));
    }

    static boolean hasXiaoAiConflict(Context context) {
        // Only a positively identified XiaoAi action may be cleared by the app.
        return shortcutState(context) == Shortcut.State.CONFLICT;
    }

    private static synchronized void clearXiaoAiConflict(Context context, String source) {
        if (!hasPermission(context) || !hasXiaoAiConflict(context) || !serviceMatchesAssistant(context)) return;
        ContentResolver resolver = context.getContentResolver();
        try {
            // Do not overwrite a different shortcut chosen during the package lookup.
            if (!hasXiaoAiConflict(context)) return;
            boolean saved = Settings.System.putString(resolver, XIAOAI_KEY, "none");
            String actual = Settings.System.getString(resolver, XIAOAI_KEY);
            log(source, "xiaoai_key", XIAOAI_ACTION, actual,
                    saved && "none".equals(actual) ? "FIXED" : "NOT_SAVED");
        } catch (RuntimeException restricted) {
            // The standard long-press setting is independent of this OEM extension.
            Log.w(TAG, "[reset] " + source + " step=xiaoai_key result=FAILED type="
                    + restricted.getClass().getSimpleName());
        }
    }

    private static void ensurePowerButton(Context context, String source) {
        // HyperOS can update the Android power action when the OEM shortcut changes.
        clearXiaoAiConflict(context, source);
        ContentResolver resolver = context.getContentResolver();
        String original = Settings.Global.getString(resolver, POWER_BUTTON);
        if ("5".equals(original)) {
            log(source, "power_button", original, "5", "OK");
            return;
        }
        if (!Settings.Global.putString(resolver, POWER_BUTTON, "5")
                || !"5".equals(Settings.Global.getString(resolver, POWER_BUTTON))) {
            throw new IllegalStateException("系统没有保留长按电源键设置。");
        }
        log(source, "power_button", original, "5", "FIXED");
    }

    static boolean isBootAction(String action) {
        return Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                || "android.intent.action.QUICKBOOT_POWERON".equals(action);
    }

    static boolean isMaintenanceAction(String action) {
        return isBootAction(action) || Intent.ACTION_USER_UNLOCKED.equals(action) || Intent.ACTION_USER_PRESENT.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action) || Maintenance.ACTION_CHECK.equals(action);
    }

    static String broadcastSource(String action) {
        String trigger;
        if (Intent.ACTION_USER_PRESENT.equals(action) || Intent.ACTION_USER_UNLOCKED.equals(action)) {
            trigger = "unlock";
        } else if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            trigger = "install";
        } else if (Maintenance.ACTION_CHECK.equals(action)) {
            trigger = "alarm";
        } else {
            trigger = isBootAction(action) ? "boot" : "broadcast";
        }
        return "trigger=" + trigger + " action=" + action;
    }

    static synchronized void onSystemEvent(Context context, String source) {
        log(source, "begin", null, null, "OK");
        if (!hasPermission(context)) {
            log(source, "permission", null, null, "SKIP_NO_PERMISSION");
            return;
        }
        try {
            recoverPendingRebind(context, source);
            syncService(context, source);
        } finally {
            ensurePowerButton(context, source);
        }
    }

    // Complete a recovery left by an older APK that was upgraded during its rebind.
    static synchronized void recoverPendingRebind(Context context, String source) {
        SharedPreferences backup = recoveryState(context);
        String original = backup.getString(PENDING_REBIND, null);
        if (!isComponent(original) || !hasPermission(context)) {
            return;
        }
        log(source, "recover_backup", original, original, "OK");
        // An old backup must never override a new role or an explicit "None".
        if (isEmpty(Settings.Secure.getString(context.getContentResolver(), VOICE_SERVICE))) syncService(context, source);
        if (!backup.edit().remove(PENDING_REBIND).commit()) {
            Log.e(TAG, "[reset] " + source + " step=remove_backup result=FAILED");
        }
        PendingIntent recovery = recoveryIntent(context, PendingIntent.FLAG_NO_CREATE);
        if (recovery != null) {
            recovery.cancel();
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean isComponent(String value) {
        return !isEmpty(value) && ComponentName.unflattenFromString(value) != null;
    }

    private static boolean writeBackVerified(ContentResolver resolver, String original, String target, String source) {
        try {
            boolean saved = Settings.Secure.putString(resolver, VOICE_SERVICE, target);
            log(source, "write_back", original, target, saved ? "OK" : "RETRY");
            String actual = Settings.Secure.getString(resolver, VOICE_SERVICE);
            boolean verified = target.equals(actual);
            log(source, "verify", original, actual, verified ? "OK" : "RETRY");
            return verified;
        } catch (RuntimeException error) {
            Log.e(TAG, "[reset] " + source + " step=write_back result=RETRY", error);
            return false;
        }
    }

    private static void log(String source, String step, String oldValue, String newValue, String result) {
        Log.i(TAG, "[reset] " + source + " step=" + step + " old=" + oldValue
                + " new=" + newValue + " result=" + result);
    }

    private static SharedPreferences recoveryState(Context context) {
        return context.createDeviceProtectedStorageContext()
                .getSharedPreferences("voice_service_recovery", Context.MODE_PRIVATE);
    }

    private static PendingIntent recoveryIntent(Context context, int flags) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, RebindRecoveryReceiver.class),
                flags | PendingIntent.FLAG_IMMUTABLE);
    }

    private PowerFixSettings() { }
}
