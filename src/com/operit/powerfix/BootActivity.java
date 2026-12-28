package com.operit.powerfix;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class BootActivity extends Activity {
    private final SettingsObserver observer = new SettingsObserver(this, this::refresh);
    private Dialog guideDialog;
    private PowerFixUi ui;
    private PairingSetup setup;
    private PairingPanel pairing;
    private VoicePanel voicePanel;
    private XiaoAiRelay relay;
    private ScrollView scroll;
    private ScrollView extensions, pairingScroll;
    private TextView pairingTitle,pairingDescription;
    private UiMotion.Host transitionHost;
    private View pairingScrim,extensionScrim;
    private boolean selectedExtra,pageInitialized;
    private int motionEpoch;
    private ExtensionPanel extensionPanel;
    private Button wakeTab, extensionTab;
    private LinearLayout intro, controls, computer, advanced, voice, voiceCard;
    private TextView title, description, assistant, power, result, restriction, serviceHint, pulseResult, access, actionHint;
    private Button apply, backToStatus, managePairing;
    private Button shortcutHelp,assistantLock,assistantPopup,checkPermissions;
    private TextView permissionInfo;
    private LinearLayout wakeChecks, bottomSettings;
    private WirelessAdbSetup permissionReader;
    private Button linkCheck,linkRecover;private TextView linkStatus;
    private boolean checkedOnce;
    private String permissionOwner = "";
    private boolean applying;
    private boolean showingPairing;
    private boolean resumed;
    private static final String ADVANCED = "advanced";
    private static final String VOICE = "voice";
    private static final String RELAY = "relay_choice";
    private boolean managingPairing;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(ThemeSettings.override(base));
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        VoicePanel.retireLocalWake(this);
        ui = new PowerFixUi(this);
        setup = PairingSetup.get(this);
        managingPairing = state != null && state.getBoolean("managing_pairing");
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(ui.page);
        scroll.setFillViewport(true);
        LinearLayout page = ui.column(null, 0);
        page.setFocusableInTouchMode(true);
        if (Build.VERSION.SDK_INT >= 26) {
            page.setDefaultFocusHighlightEnabled(false);
        }
        int side = ui.dp(Math.max(ui.compact ? 12 : 12,
                (getResources().getConfiguration().screenWidthDp - 520) / 2));
        page.setPadding(side, ui.dp(ui.compact ? 2 : 24), side, ui.dp(26));
        scroll.addView(page);
        LinearLayout root = ui.column(null, 0);
        transitionHost=new UiMotion.Host(this);
        transitionHost.setBackgroundColor(ui.page);
        transitionHost.setClipChildren(true);
        transitionHost.setClipToPadding(true);
        root.addView(transitionHost,new LinearLayout.LayoutParams(-1,0,1));
        transitionHost.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        pairingScrim=addCoverScrim();
        pairingScroll=new ScrollView(this);
        pairingScroll.setBackgroundColor(ui.page);
        pairingScroll.setFillViewport(true);
        transitionHost.addView(pairingScroll,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout pairingPage=ui.column(null,0);
        pairingPage.setPadding(side,ui.dp(ui.compact?2:24),side,ui.dp(26));
        pairingScroll.addView(pairingPage);
        buildBrandBar(pairingPage);
        if(!ui.compact){
            LinearLayout header=ui.panel(pairingPage,16);
            pairingTitle=ui.title(header,"无线调试",20,0);
            pairingDescription=ui.body(header,"",7);
        }
        extensionScrim=addCoverScrim();
        extensions = new ScrollView(this);
        extensions.setBackgroundColor(ui.page);
        transitionHost.addView(extensions,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout extra = ui.column(null, 0);
        extra.setPadding(side, ui.dp(18), side, ui.dp(26));
        extensions.addView(extra);
        extensionPanel = new ExtensionPanel(this, ui, extra);
        ui.divider(root, 0);
        LinearLayout nav = ui.row(root, 0);
        nav.setPadding(side, 0, side, 0);
        wakeTab = tab(nav, "助手唤醒", false);
        extensionTab = tab(nav, "扩展功能", true);
        setContentView(root);
        selectPage(state != null && state.getBoolean("extensions"));
        buildHeader(page);
        pairing = new PairingPanel(this, ui, setup, pairingPage);
        pairing.restore(state);
        if (managingPairing && state != null && !setup.running()) setup.setRelay(state.getBoolean(RELAY) || state.getBoolean("wake_lock_choice") || state.getBoolean("circle_choice"));
        backToStatus = ui.link(pairingPage, "保留当前助理，返回首页", () -> {
            managingPairing = false;
            PairingService.dismiss(this);
            setup.setRelay(false);
            pairing.clearInputs();
            refresh();
        });
        backToStatus.setGravity(Gravity.CENTER);
        computer = ui.panel(page, 18);
        SetupGuide.computer(ui, computer);
        controls = ui.column(page, 0);
        buildStatus(state);
        buildPreferences(state);
        // Looking up Google's native capabilities must not require ADB pairing.
        voiceCard = ui.panel(controls, 16);
        voice = ui.disclosure(voiceCard,"Hey Google 与 Voice Match",PowerFixUi.SettingIcon.VOICE,true,
                state != null && state.getBoolean(VOICE), () -> voicePanel.refresh());
        voicePanel = new VoicePanel(this, ui, voice);
        updateVoiceCard();
        refresh();
    }

    private Button tab(LinearLayout nav, String name, boolean extra) {
        Button item = ui.link(nav, name, () -> selectPage(extra));
        item.setGravity(Gravity.CENTER);
        ui.stretch(item);
        return item;
    }

    private View addCoverScrim(){
        View scrim=new View(this);
        scrim.setBackgroundColor(android.graphics.Color.BLACK);
        scrim.setAlpha(0f);scrim.setVisibility(View.INVISIBLE);
        scrim.setClickable(false);scrim.setFocusable(false);
        scrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        transitionHost.addView(scrim,new FrameLayout.LayoutParams(-1,-1));
        return scrim;
    }
    private View wakePage(){return showingPairing?pairingScroll:scroll;}
    private View currentPage(){
        int page=UiMotionPolicy.visiblePageMask(selectedExtra,showingPairing);
        return page==UiMotionPolicy.EXTENSION_PAGE?extensions:page==UiMotionPolicy.PAIRING_PAGE?pairingScroll:scroll;
    }
    private int pageId(View page){return page==extensions?UiMotionPolicy.EXTENSION_PAGE:page==pairingScroll?UiMotionPolicy.PAIRING_PAGE:UiMotionPolicy.WAKE_PAGE;}
    private void selectPage(boolean extra) {
        if(pageInitialized && extra==selectedExtra) {
            if(extra && !transitionHost.blocked()) extensionPanel.refresh();
            return;
        }
        boolean animate=pageInitialized && resumed && UiMotion.allowed(transitionHost);
        finishMotion();
        selectedExtra=extra;pageInitialized=true;
        for (Button button : new Button[]{wakeTab, extensionTab}) {
            boolean active=(button==extensionTab)==extra;
            ui.navigation(button,active,button==extensionTab?R.drawable.ic_setting_sliders:R.drawable.ic_setting_power);
        }
        if(extra)extensionPanel.refresh();
        if(!animate){settleVisiblePage();return;}
        // Extensions has a fixed higher Z than the wake/pairing pages. It is always
        // the moving, opaque layer; the underlying selected wake page never moves.
        cover(wakePage(),extensions,extra,UiMotionPolicy.subpageDuration(extra));
    }

    private void blockMotion() {
        transitionHost.blocked(true);
        for(View p:new View[]{scroll,pairingScroll,extensions})
            p.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    }

    private void settleVisiblePage() {
        UiMotion.clearScrim(pairingScrim);UiMotion.clearScrim(extensionScrim);
        View current=currentPage();
        for(View p:new View[]{scroll,pairingScroll,extensions}){
            boolean active=p==current;
            p.setVisibility(active?View.VISIBLE:View.INVISIBLE);
            p.setImportantForAccessibility(active?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        transitionHost.blocked(false);
        wakeTab.setEnabled(true);
        extensionTab.setEnabled(true);
    }

    private void cancelMotion(){
        motionEpoch++;
        UiMotion.reset(scroll);UiMotion.reset(pairingScroll);UiMotion.reset(extensions);
        UiMotion.clearScrim(pairingScrim);UiMotion.clearScrim(extensionScrim);
    }
    private void finishMotion() {
        cancelMotion();
        settleVisiblePage();
    }

    private void cover(View under,View upper,boolean entering,long duration){
        int travel=transitionHost.getWidth();
        if(travel<=0){settleVisiblePage();return;}
        // Both pages are fully opaque. Only the exposed strip of the lower page
        // can be seen; the upper page has a full viewport solid background.
        // The child order is fixed: home < pairing < extensions.
        int mask=UiMotionPolicy.coverMask(pageId(under),pageId(upper));
        // Set the initial transform while the incoming page is still invisible.
        // Both children have already been laid out in the host. No bare frame.
        for(View p:new View[]{scroll,pairingScroll,extensions})UiMotion.reset(p);
        upper.setTranslationX(UiMotionPolicy.coverStart(travel,entering));
        for(View p:new View[]{scroll,pairingScroll,extensions})
            p.setVisibility((mask&pageId(p))!=0?View.VISIBLE:View.INVISIBLE);
        blockMotion();
        int epoch=++motionEpoch;
        UiMotion.clearScrim(pairingScrim);UiMotion.clearScrim(extensionScrim);
        View scrim=upper==extensions?extensionScrim:pairingScrim;
        UiMotion.cover(upper,scrim,travel,entering,duration,()->{if(epoch==motionEpoch)finishMotion();});
    }

    private void revealPairingChange(boolean entering) {
        cancelMotion();
        if(!resumed || selectedExtra || !UiMotion.allowed(transitionHost)){settleVisiblePage();return;}
        cover(scroll,pairingScroll,entering,UiMotionPolicy.subpageDuration(entering));
    }

    @Override public void onBackPressed() {
        if (selectedExtra) selectPage(false);
        else if(showingPairing && !setup.running())backToStatus.performClick();
        else super.onBackPressed();
    }

    private void buildBrandBar(LinearLayout page) {
        LinearLayout bar = ui.row(page, 0);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic);
        bar.addView(logo, new LinearLayout.LayoutParams(ui.dp(32), ui.dp(32)));
        TextView brand = ui.text(bar, "PowerFix", ui.compact ? 24 : 30, ui.ink, 0);
        brand.setPadding(ui.dp(10), 0, 0, 0);
        ui.stretch(brand);
        Button guide = ui.link(bar, "使用指南", () -> {
            if (guideDialog == null || !guideDialog.isShowing()) {
                guideDialog = SetupGuide.show(this, ui);
            }
        });
        guide.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));
    }
    private void buildHeader(LinearLayout page) {
        buildBrandBar(page);
        intro = ui.panel(page, ui.compact ? 3 : 16);
        title = ui.title(intro, "", ui.compact ? 20 : 20, 0);
        description = ui.body(intro, "", 7);
    }

    private void buildStatus(Bundle state) {
        ui.groupTitle(controls,"唤醒方式");
        LinearLayout panel=ui.panel(controls,8);
        power = setting(panel,"长按电源键",PowerFixUi.SettingIcon.POWER,true);
        assistant = ui.settingLink(panel,"选择系统默认数字助理",PowerFixUi.SettingIcon.ASSISTANT,this::openAssistantSettings);
        ui.body(panel,"电源键、小爱转接和息屏补救跟随系统选择。更换助理后无需重新配对。",5);
        if(PowerFixSettings.isXiaomi()) {
            shortcutHelp=ui.systemRow(panel,"关闭「长按电源键唤醒小爱」",PowerFixUi.SettingIcon.POWER_OFF,true,this::openPowerShortcut);
            ui.body(panel,"使用其他助理时，请关闭小爱的电源键唤醒。要用小爱转接，请保留「语音唤醒」。",0);
        }
        if (XiaoAiRelay.supported()) {
            LinearLayout relayPanel = ui.panel(controls, 13);
            ui.iconSection(relayPanel,"语音与手势",PowerFixUi.SettingIcon.WAVE,true);
            relay = new XiaoAiRelay(this, ui, relayPanel, this::refresh);
            if (state != null) {
                relay.select(state.getBoolean(RELAY, relay.selected()));
                relay.selectCircle(state.getBoolean("circle_choice",relay.circleSelected()));
                relay.selectHold(state.getInt("circle_hold",relay.selectedHold()));
            }
            else if (setup.relayMode()) relay.select(XiaoAiRelay.voiceEnabled(this));
        }
        if (PowerFixSettings.isXiaomi()) {
            LinearLayout lock = ui.disclosure(ui.panel(controls,12),"息屏唤醒",PowerFixUi.SettingIcon.MOON,true,false);
            ui.body(lock,"长按电源键有声音却没有浮窗？请为当前助理允许「锁屏显示」，并在助理应用中开启锁屏使用。部分助理需要先解锁。",0);
            ui.systemRow(lock,"打开当前助理锁屏显示权限",PowerFixUi.SettingIcon.LOCK,false,this::openLockPermission);
            if (relay!=null && PowerFixSettings.isHyperOs()) {
                relay.addLockOption(lock);
                if(state!=null) relay.selectLock(state.getBoolean("wake_lock_choice",relay.lockSelected()));
            }
            ui.body(lock,"锁屏上可能显示回答。涉及个人信息的请求仍可能要求解锁。",6);
        }
        actionHint = ui.feedback(controls);
        result = ui.feedback(controls);
        apply = ui.primary(controls, "应用设置", this::applySettings);
        ui.startActionIcon(apply,PowerFixUi.SettingIcon.SETTINGS);
        bottomSettings=ui.panel(controls,12);
        if(PowerFixSettings.isXiaomi()) buildWakeChecks();
        LinearLayout link=ui.disclosure(bottomSettings,"Google 助理连接检查",PowerFixUi.SettingIcon.SHIELD_CHECK,true,false);
        Switch linkAuto=ui.toggle(link,"解锁时检查助理连接",PowerFixUi.SettingIcon.AUTOSTART,false,GoogleLinkCheck.opted(this));
        linkAuto.setOnCheckedChangeListener((v,on)->GoogleLinkCheck.enable(this,on));
        ui.body(link,"需自动修复及 PowerFix 无障碍已开启，并已完成本机配对、当前无线调试开启。仅解锁触发只读检测，最多每2分钟一次；不会自动重启 Google 或打开无线调试。",6);
        linkCheck=ui.settingRow(link,"检查 Google 助理实际连接",PowerFixUi.SettingIcon.LINK,false,()->checkGoogleLink(false));
        linkRecover=ui.settingRow(link,"恢复已失联的 Google 助理",PowerFixUi.SettingIcon.MAINTENANCE,false,this::confirmGoogleRecovery);
        ui.settingRow(link,"打开 Google 尝试恢复",PowerFixUi.SettingIcon.OPEN,false,this::openGoogleApp);
        ui.body(link,"无无线调试时无法确认系统服务连接。可先打开 Google；仍无反应可在系统应用信息中手动结束 Google 后重新打开。",5);
        linkStatus=ui.feedback(link);updateGoogleLink();
    }

    private void updateGoogleLink(){
        if(linkCheck==null||linkStatus==null)return;
        GoogleLinkPolicy.State state=GoogleLinkCheck.latest();
        boolean google=GoogleLinkCheck.selected(this);
        linkCheck.setEnabled(google&&!GoogleLinkCheck.busy());
        linkRecover.setEnabled(google&&state==GoogleLinkPolicy.State.DEAD&&!GoogleLinkCheck.busy());
        if(GoogleLinkCheck.busy()){ui.show(linkStatus,"正在检查…",ui.secondary);return;}
        if(!google){ui.show(linkStatus,"当前不是默认 Google 语音助理，未检查。",ui.secondary);return;}
        switch(state){
            case HEALTHY:ui.show(linkStatus,"Google 语音服务已连接。请实际长按电源键确认。",ui.success);break;
            case DEAD:ui.show(linkStatus,"检测到系统语音服务连接已失效，可手动恢复。",ui.danger);break;
            case WAITING:ui.show(linkStatus,"服务暂未连接，尚不能确认失联；不要强制重启，请稍后手动检查。",ui.secondary);break;
            case RESTART_REQUESTED:ui.show(linkStatus,"已请求重新打开 Google；返回后请再次检查并实际长按。",ui.secondary);break;
            default:ui.show(linkStatus,"未确认真实连接状态；检查需已配对且无线调试开启。",ui.secondary);
        }
    }

    private void checkGoogleLink(boolean recover){
        if(!GoogleLinkCheck.start(this,recover,false,()->{
            if(!isDestroyed()&&!isFinishing())updateGoogleLink();
        })){ui.show(linkStatus,"无法检查：请核对无线调试、配对、Google 默认助理及当前运行任务。",ui.secondary);return;}
        updateGoogleLink();
    }
    private void confirmGoogleRecovery(){
        if(GoogleLinkCheck.latest()!=GoogleLinkPolicy.State.DEAD){updateGoogleLink();return;}
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("恢复 Google 助理连接")
            .setMessage("仅在再次核实 Google 语音服务仍失联时停止 Google 并重新打开。可能中断 Google 或 Gemini 正在进行的活动；其他应用、默认助理和权限不变。若正在使用 Google，请先取消。")
            .setNegativeButton("取消",null).setPositiveButton("恢复一次",(d,w)->checkGoogleLink(true)).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    private void openGoogleApp(){
        if(!GoogleLinkCheck.selected(this))return;
        Intent launch=getPackageManager().getLaunchIntentForPackage(PowerFixSettings.GOOGLE_PACKAGE);
        if(launch!=null)try{startActivity(launch);return;}catch(ActivityNotFoundException|SecurityException ignored){}
        openSystemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package",PowerFixSettings.GOOGLE_PACKAGE,null)),"请在系统应用管理中打开 Google。");
    }

    private void buildWakeChecks() {
        LinearLayout body=ui.disclosure(bottomSettings,"唤醒权限检查",PowerFixUi.SettingIcon.SHIELD_CHECK,true,false);
        wakeChecks=body;
        if(XiaoAiRelay.supported() && PowerFixSettings.canChooseDefault(this)) {
            checkPermissions=ui.systemRow(body,"检查锁屏与后台弹出权限",PowerFixUi.SettingIcon.WINDOW,false,this::inspectWakePermissions);
            permissionInfo=ui.feedback(body);
            ui.body(body,"用已配对的本机无线调试只读检查下方权限。也可直接点各项去设置。",4);
        }
        assistantLock=ui.systemRow(body,"",PowerFixUi.SettingIcon.LOCK,false,this::openLockPermission);
        ui.body(body,"锁屏时只有声音、看不到助理，先检查此项。",0);
        assistantPopup=ui.systemRow(body,"",PowerFixUi.SettingIcon.WINDOW,false,this::openLockPermission);
        ui.body(body,"允许当前助理从后台显示界面。",0);

        showPermissionResults(null);
        ui.settingsDivider(body,false,9);
        ui.systemRow(body,"后台自启动 · 当前助理和 PowerFix",PowerFixUi.SettingIcon.AUTOSTART,false,this::openBackgroundAutostartSettings);
        ui.body(body,"要开机恢复唤醒脚本，请允许 PowerFix。",0);
        ui.systemRow(body,"当前助理省电策略",PowerFixUi.SettingIcon.BATTERY,false,this::openAssistantAppInfo);
        ui.body(body,"切换应用后经常唤不出助手，可在应用信息中将省电策略设为「无限制」。",0);
    }

    private void showPermissionResults(String output) {
        permissionOwner=PowerFixSettings.assistantPackage(this);
        String label=permissionOwner.isEmpty() ? "当前助理" : PowerFixSettings.assistantLabel(this);
        Boolean lock=WakePermissionRules.value(output,10020), popup=WakePermissionRules.value(output,10021);
        ui.permissionButton(assistantLock,label+" · 锁屏显示",lock);
        ui.permissionButton(assistantPopup,label+" · 后台弹出界面",popup);
        int pending=(Boolean.FALSE.equals(lock)?1:0)+(Boolean.FALSE.equals(popup)?1:0);
        String summary=lock==null || popup==null?"待检查":(pending==0?"锁屏及弹出已核对":pending+" 项待处理");
        ui.disclosureSummary(wakeChecks,"唤醒权限检查",summary);
    }

    private void inspectWakePermissions() {
        if(permissionReader!=null || checkPermissions==null) return;
        showPermissionResults(null);
        if(!AdbIdentity.saved(this) || PairingPanel.wirelessOff(this) || setup.running()) {
            ui.show(permissionInfo,"本机配对或无线调试暂不可用。可直接点下方各项去系统核对。",ui.secondary);
            return;
        }
        WirelessAdbSetup reader=new WirelessAdbSetup(false,true);
        permissionReader=reader;
        String owner=permissionOwner;
        checkPermissions.setEnabled(false);
        ui.show(permissionInfo,"正在读取权限状态…",ui.secondary);
        Context app=getApplicationContext();
        new Thread(() -> {
            String value=null;
            try { value=reader.wakePermissions(app); }
            catch(Exception unavailable) { /* Manual links stay available. */ }
            final String output=value;
            runOnUiThread(() -> {
                if(isDestroyed() || isFinishing() || permissionReader!=reader) return;
                permissionReader=null;
                checkPermissions.setEnabled(true);
                if (!owner.equals(PowerFixSettings.assistantPackage(this))) {
                    checkedOnce=false;
                    showPermissionResults(null);
                    ui.show(permissionInfo,"默认助理已变化，请重新核对权限。",ui.secondary);
                    return;
                }
                checkedOnce=output!=null;
                showPermissionResults(output);
                ui.show(permissionInfo,output==null ? "未能读取，请点各项去系统核对。"
                        : "已检查。标为「去核对」的项目需在系统中查看。",ui.secondary);
            });
        },"PowerFixPermissionCheck").start();
    }

    private TextView setting(LinearLayout parent,String label,PowerFixUi.SettingIcon icon,boolean large) {
        boolean stacked=getResources().getConfiguration().fontScale>1.3f;
        LinearLayout row = stacked?ui.column(parent,0):ui.row(parent,0);
        row.setMinimumHeight(ui.dp(56));
        TextView labelView=ui.text(row,label,17,ui.ink,0);
        ui.startIcon(labelView,icon,large);
        if(!stacked) ui.stretch(labelView);
        TextView value = ui.text(row, "", 14, ui.status, 0);
        value.setGravity(Gravity.END);
        if(!stacked) ui.stretch(value);
        else value.setGravity(Gravity.START);
        return value;
    }

    private void buildPreferences(Bundle state) {
        LinearLayout repair = ui.disclosure(bottomSettings,"后台维护",PowerFixUi.SettingIcon.MAINTENANCE_GROUP,true,true);
        Switch automatic = ui.toggle(repair,"自动修复",PowerFixUi.SettingIcon.MAINTENANCE,false, Maintenance.isEnabled(this));
        automatic.setOnCheckedChangeListener((view, enabled) -> {
            Maintenance.setEnabled(this, enabled);
            observer.update();
            if (enabled) {
                checkSettingsOnResume();
            }
            refresh();
        });
        ui.body(repair, "开机时检查设置，之后约每 15 分钟复查。", 0);
        restriction = ui.feedback(repair);
        if (PowerFixSettings.isXiaomi()) {
            ui.systemRow(repair,"允许后台自启动",PowerFixUi.SettingIcon.AUTOSTART,false, this::openBackgroundAutostartSettings);
        }
        advanced = ui.disclosure(bottomSettings,"进阶选项",PowerFixUi.SettingIcon.SLIDERS,true, state != null && state.getBoolean(ADVANCED));
        ui.section(advanced,"外观");
        Button appearance=ui.settingRow(advanced,"界面外观 · "+ThemeSettings.label(this),PowerFixUi.SettingIcon.SETTINGS,false,this::chooseAppearance);
        ui.endIcon(appearance,R.drawable.ic_chevron);
        ui.settingsDivider(advanced,false,8);
        ui.section(advanced, "权限与配对");
        access = setting(advanced,"写入系统设置",PowerFixUi.SettingIcon.WRITE,false);
        serviceHint = ui.body(advanced, "", 4);
        ui.body(advanced, "亮屏解锁时按变化修复，响应可达毫秒级，减少轮询开销。息屏暂停。", 6);
        ui.systemRow(advanced,"打开无障碍设置",PowerFixUi.SettingIcon.ACCESSIBILITY,false, this::openAccessibilitySettings);
        if (Build.VERSION.SDK_INT >= 30) {
            managePairing = ui.settingRow(advanced,"无线调试配对",PowerFixUi.SettingIcon.PAIR,false, () -> {
                managingPairing = true;
                setup.resetScreen();
                setup.setRelay(relay != null && relay.requested());
                refresh();
                pairingScroll.scrollTo(0, 0);
            });
        }
        ui.divider(advanced, 8);
        Switch haptic = ui.toggle(advanced,"唤醒轻振",PowerFixUi.SettingIcon.VIBRATE,false, WakeFeedback.enabled(this));
        boolean supported = WakeFeedback.supported(this);
        haptic.setEnabled(supported);
        ui.body(advanced, supported
                ? "需开启上方无障碍服务。电源键或小爱转接唤起 Gemini 时，轻振一次。"
                : "设备没有可用的振动器。", 0);
        if (supported) {
            RadioGroup styles = new RadioGroup(this);
            styles.setOrientation(getResources().getConfiguration().fontScale > 1.15f
                    || getResources().getConfiguration().screenWidthDp < 350
                    ? RadioGroup.VERTICAL : RadioGroup.HORIZONTAL);
            advanced.addView(styles, ui.params(8));
            String[] names = {"轻点", "沉稳", "长振"};
            for (int i = 0; i < names.length; i++) {
                RadioButton item = new RadioButton(this);
                item.setId(View.generateViewId());
                item.setText(names[i]);
                item.setTextColor(ui.ink);
                item.setTextSize(14);
                item.setMinHeight(ui.dp(48));
                styles.addView(item, styles.getOrientation() == RadioGroup.HORIZONTAL
                        ? new RadioGroup.LayoutParams(0, -2, 1) : new RadioGroup.LayoutParams(-1, -2));
            }
            styles.check(styles.getChildAt(WakeFeedback.style(this)).getId());
            styles.setOnCheckedChangeListener((group, id) -> {
                int index = group.indexOfChild(group.findViewById(id));
                if (index >= 0) {
                    Maintenance.preferences(this).edit().putInt(WakeFeedback.STYLE, index).apply();
                }
            });
            ui.settingRow(advanced,"试一下振动",PowerFixUi.SettingIcon.PULSE,false, () -> {
                boolean sent = WakeFeedback.pulse(this);
                ui.show(pulseResult, sent ? "已请求一次轻振。" : "请检查系统的触感反馈开关。", sent ? ui.success : ui.danger);
            });
        }
        pulseResult = ui.feedback(advanced);
        haptic.setOnCheckedChangeListener((v, enabled) -> {
            Maintenance.preferences(this).edit().putBoolean(WakeFeedback.ENABLED, enabled).apply();
            ui.show(pulseResult, enabled && !serviceEnabled() ? "还需在上方开启无障碍服务。" : "", ui.primary);
        });
        if (relay != null && XiaoAiRelay.hasXiaoAi(this)) {
            ui.divider(advanced, 10);
            ui.section(advanced, "小爱转接");
            relay.details(advanced);
        }
    }

    private boolean serviceEnabled() {
        ComponentName service = new ComponentName(this, AssistantAccessibilityService.class);
        AccessibilityManager manager = getSystemService(AccessibilityManager.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getId() != null && service.equals(ComponentName.unflattenFromString(info.getId()))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == PairingPanel.NOTIFICATIONS) pairing.permissionResult();
        if (requestCode == ExtensionPanel.CONTACTS) extensionPanel.permissionResult();
    }

    private void chooseAppearance() {
        String[] labels={"浅色（默认）","深色","跟随系统"};
        new AlertDialog.Builder(this).setTitle("界面外观")
                .setSingleChoiceItems(labels,ThemePolicy.index(ThemeSettings.choice(this)),(dialog,index) -> {
                    String next=ThemePolicy.fromIndex(index);
                    dialog.dismiss();
                    if(ThemeSettings.choose(this,next)) recreate();
                })
                .setNegativeButton("取消",null).show();
    }

    private void updateVoiceCard() {
        NativeVoice info = NativeVoice.read(this);
        voiceCard.setVisibility(info.canShowPanel() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean(ADVANCED, advanced.getVisibility() == View.VISIBLE);
        state.putBoolean("extensions", selectedExtra);
        state.putBoolean(VOICE, voice.getVisibility() == View.VISIBLE);
        if (relay != null) {
            state.putBoolean(RELAY, relay.selected());
            state.putBoolean("wake_lock_choice",relay.lockSelected());
            state.putBoolean("circle_choice",relay.circleSelected());
            state.putInt("circle_hold",relay.selectedHold());
        }
        state.putBoolean("managing_pairing", managingPairing);
        pairing.save(state);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (relay != null) relay.start();
        setup.setListener(this::onPairingChanged);
        onPairingChanged();
    }

    private void onPairingChanged() {
        if (setup.running()) {
            pairingScroll.scrollTo(0, 0);
        } else {
            if ((showingPairing || setup.relayMode()) && !setup.status().isEmpty() && !setup.failed()
                    && PowerFixSettings.hasPermission(this)) {
                managingPairing = false;
                setup.setRelay(false);
                if (relay != null) {
                    if (RelayRestore.enabled(this)) relay.select(XiaoAiRelay.voiceEnabled(this));
                    relay.check();
                }
            }
            if (!setup.status().isEmpty()) {
                ui.show(result, setup.status(), setup.failed() ? ui.danger : ui.success);
            }
            if (resumed) {
                observer.update();
            }
        }
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if(checkedOnce && checkPermissions!=null && wakeChecks.getVisibility()==View.VISIBLE && !selectedExtra) inspectWakePermissions();
        else if(checkedOnce) {
            checkedOnce=false;
            showPermissionResults(null);
            ui.show(permissionInfo,"",ui.secondary);
        }
        if (selectedExtra) extensionPanel.refresh();
        updateVoiceCard();
        refresh();
        observer.update();
        if (!setup.running()) {
            checkSettingsOnResume();
        }
    }

    private void checkSettingsOnResume() {
        String source = PowerFixSettings.RESUME_SOURCE;
        Context context = getApplicationContext();
        PowerFixSettings.WORKER.execute(() -> {
            try {
                Maintenance.updateAlarm(context);
                if (Maintenance.isEnabled(context)) {
                    PowerFixSettings.onSystemEvent(context, source);
                }
                if (!setup.running()) RelayRestore.schedule(context);
            } catch (RuntimeException error) {
                Log.e(PowerFixSettings.TAG, "[reset] " + source + " step=restore result=FAILED", error);
            } finally {
                Log.i(PowerFixSettings.TAG, "[reset] " + source + " step=end");
                runOnUiThread(this::refresh);
            }
        });
    }

    @Override
    protected void onPause() {
        resumed = false;
        GoogleLinkCheck.cancelManualCheck();
        finishMotion();
        if(permissionReader!=null) {
            permissionReader.cancel();
            permissionReader=null;
            checkPermissions.setEnabled(true);
            ui.show(permissionInfo,"",ui.secondary);
        }
        observer.stop();
        super.onPause();
    }

    @Override
    protected void onStop() {
        if (relay != null) relay.detach();
        setup.setListener(null);
        // Leaving for Settings must not cancel the request or remove the task.
        pairing.clearCode();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (extensionPanel != null) extensionPanel.close();
        if (guideDialog != null) {
            guideDialog.dismiss();
        }
        super.onDestroy();
    }

    private void refresh() {
        if (isDestroyed() || voiceCard == null) {
            return;
        }
        updateGoogleLink();
        if (voiceCard.getVisibility() == View.VISIBLE && voice.getVisibility() == View.VISIBLE) {
            voicePanel.refresh();
        }
        boolean granted = PowerFixSettings.hasPermission(this);
        boolean wireless = Build.VERSION.SDK_INT >= 30;
        if (assistantLock!=null && !permissionOwner.equals(PowerFixSettings.assistantPackage(this))) {
            checkedOnce=false;
            showPermissionResults(null);
            if (permissionInfo!=null) ui.show(permissionInfo,"",ui.secondary);
        }
        boolean previousPairing=showingPairing;
        showingPairing = setup.running() || (wireless && (managingPairing || setup.relayMode()));
        computer.setVisibility(!wireless && !granted ? View.VISIBLE : View.GONE);
        if(showingPairing){
            pairing.render(true);
            backToStatus.setVisibility(!setup.running()?View.VISIBLE:View.GONE);
            backToStatus.setText("返回首页");
            if(pairingTitle!=null){
                pairingTitle.setText(setup.running()?"正在应用设置":"无线调试");
                pairingDescription.setText(setup.relayMode()?"一次连接，应用已选唤醒方式。":"配对成功后，自动应用电源键设置。");
            }
            if(previousPairing!=showingPairing){pairingScroll.scrollTo(0,0);revealPairingChange(true);}
            return;
        }
        if(previousPairing!=showingPairing)revealPairingChange(false);
        boolean linked = PowerFixSettings.serviceMatchesAssistant(this);
        String assistantName=PowerFixSettings.assistantLabel(this);
        boolean key = "5".equals(Settings.Global.getString(getContentResolver(), PowerFixSettings.POWER_BUTTON));
        if (managePairing != null) managePairing.setText(AdbIdentity.saved(this)
                ? "管理无线配对 · 已保存" : "管理无线配对 · 未保存");
        PowerFixSettings.Shortcut.State shortcut = PowerFixSettings.shortcutState(this);
        boolean conflict = shortcut == PowerFixSettings.Shortcut.State.CONFLICT;
        boolean unknownShortcut = shortcut == PowerFixSettings.Shortcut.State.UNKNOWN;
        boolean googleShortcut=false;
        if(shortcutHelp!=null) {
            Boolean off=null;
            try {
                String keyAction=Settings.System.getString(getContentResolver(),PowerFixSettings.XIAOAI_KEY);
                off=WakePermissionRules.xiaoOff(keyAction);
                if ("launch_google_search".equals(keyAction) && !PowerFixSettings.googleIsSelected(this)) {
                    googleShortcut=true;
                    off=null;
                }
            }
            catch(SecurityException restricted) { /* Show a manual check instead. */ }
            boolean ok=Boolean.TRUE.equals(off);
            shortcutHelp.setText(googleShortcut ? "检查长按快捷键 · 当前指向 Google" : ok ? "长按电源键唤醒小爱  ✓ 已关闭" : off==null
                    ? "检查「长按电源键唤醒小爱」" : "去关闭「长按电源键唤醒小爱」");
            ui.secondaryStyle(shortcutHelp,ok);
            ui.endIcon(shortcutHelp,R.drawable.ic_external);
        }
        boolean ready = granted && linked && key && !conflict && !unknownShortcut && !googleShortcut;
        title.setTextColor(ui.ink);
        title.setText(!granted ? "设置数字助理" : ready ? "电源键已就绪" : "检查助理设置");
        description.setText(!granted ? (wireless ? "首次使用需连接 Wi-Fi，授权后自动应用。" : "请先用电脑授予写入权限。")
                : ready ? "长按电源键即可唤起助理。" : unknownShortcut && linked && key ? "请手动确认长按电源键能打开助理。" : "点「应用设置」修复电源键和助理服务。");
        ui.show(access, granted ? "已授权" : "待授权", ui.status);
        ui.show(assistant, assistantName, linked ? ui.status : ui.secondary);
        ui.show(power, googleShortcut ? "指向 Google" : conflict ? "与小爱冲突" : unknownShortcut ? "待核对快捷键" : key && linked ? "已启用" : "待设置",
                conflict ? ui.danger : ui.status);
        boolean want = relay != null && relay.requested();
        boolean needAdb = needsWireless(granted, want, relay != null && relay.running());
        ui.show(actionHint, googleShortcut ? "请在系统设置关闭指定 Google 的快捷动作，让电源键跟随默认助理。" : conflict ? "点「应用设置」会尝试关闭冲突快捷键。"
                : PowerFixSettings.assistantPackage(this).isEmpty() ? "请先选择系统默认数字助理。圈搜可单独设置。"
                : want && needAdb ? "启动后可关闭无线调试。重启后，无线调试可用时自动恢复。"
                : unknownShortcut ? "未能读取长按快捷方式，请在系统设置中核对。"
                : !want && relay != null && relay.running() ? "应用后停止转接，保留电源键唤醒。" : "", ui.secondary);
        apply.setEnabled(!applying && (wireless || granted));
        boolean restricted = Maintenance.isEnabled(this) && Build.VERSION.SDK_INT >= 28
                && getSystemService(ActivityManager.class).isBackgroundRestricted();
        ui.show(restriction, restricted ? "系统限制了后台运行，自动修复可能延迟。" : "", ui.danger);
        boolean enabled = serviceEnabled();
        ui.show(serviceHint, enabled ? "无障碍服务「PowerFix 助手修复」已开启。"
                : "按需开启无障碍服务「PowerFix 助手修复」。", enabled ? ui.success : ui.primary);
        if (enabled) {
            pulseResult.setVisibility(View.GONE);
        }
    }

    private void openPowerShortcut() {
        openSystemPage(new Intent("com.miui.voiceassist.settings.WakeupSettingsActivity")
                        .setPackage("com.miui.voiceassist"),
                "请进入超级小爱 → 设置 → 唤醒与对话，关闭长按电源键唤醒小爱。");
    }

    private void openAssistantSettings() {
        openSystemPage(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
                "请在系统设置里搜索「默认数字助理」。");
    }

    private void openLockPermission() {
        String pkg=PowerFixSettings.assistantPackage(this);
        if (pkg.isEmpty()) openAssistantSettings();
        else openAppPermissions(pkg);
    }

    private void openAppPermissions(String pkg) {
        try {
            startActivity(new Intent("miui.intent.action.APP_PERM_EDITOR")
                    .setPackage("com.miui.securitycenter")
                    .putExtra("extra_pkgname",pkg));
        } catch(ActivityNotFoundException | SecurityException unavailable) {
            openSystemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package",pkg,null)), "请在系统应用管理中查看权限。");
        }
    }

    private void openAssistantAppInfo() {
        String pkg=PowerFixSettings.assistantPackage(this);
        if (pkg.isEmpty()) { openAssistantSettings(); return; }
        openSystemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", pkg, null)),
                "请在系统应用管理中打开当前助理的应用信息。");
    }

    private void openAccessibilitySettings() {
        openSystemPage(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                "请在系统设置中搜索「无障碍」。");
    }

    private void openBackgroundAutostartSettings() {
        try {
            startActivity(new Intent("miui.intent.action.OP_AUTO_START").setPackage("com.miui.securitycenter"));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            openSystemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)), "请在系统设置中搜索「后台自启动」。");
        }
    }

    private void openSystemPage(Intent intent, String fallback) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException error) {
            ui.show(result, fallback, ui.danger);
            scroll.smoothScrollTo(0, 0);
        }
    }

    static boolean needsWireless(boolean granted, boolean relay, boolean active) {
        return !granted || (relay && !active);
    }

    private void applySettings() {
        if (applying || setup.running()) return;
        boolean want = relay != null && relay.requested();
        boolean granted = PowerFixSettings.hasPermission(this);
        setup.resetScreen();
        ui.show(result, "", ui.secondary);
        if (!want && PowerFixSettings.assistantPackage(this).isEmpty() && (relay==null || !relay.running())) {
            ui.show(result, "请先点「选择系统默认数字助理」，再应用设置。", ui.secondary);
            return;
        }
        if (want && !PowerFixSettings.canChooseDefault(this)) {
            ui.show(result, "请在主用户下应用唤醒脚本。", ui.danger);
            return;
        }
        if (relay != null) relay.prepare();
        boolean useSavedForShortcut = Build.VERSION.SDK_INT >= 30 && PowerFixSettings.hasXiaoAiConflict(this)
                && AdbIdentity.saved(this) && !PairingPanel.wirelessOff(this);
        if (Build.VERSION.SDK_INT >= 30 && (useSavedForShortcut
                || needsWireless(granted, want, relay != null && relay.running()))) {
            managingPairing = true;
            setup.setRelay(want);
            refresh();
            pairingScroll.scrollTo(0, 0);
            pairing.begin();
            return;
        }
        applying = true;
        apply.setEnabled(false);
        if (relay != null) relay.setEnabled(false);
        apply.setText("正在应用…");
        Context context = getApplicationContext();
        PowerFixSettings.WORKER.execute(() -> {
            try {
                PowerFixSettings.apply(context);
                boolean remaining = PowerFixSettings.hasXiaoAiConflict(context);
                runOnUiThread(() -> applied(remaining ? "系统未关闭小爱快捷方式，请在系统设置中关闭长按电源键唤醒小爱。"
                        : "设置已应用，请长按电源键试试。", remaining ? ui.danger : ui.success));
            } catch (RuntimeException error) {
                Log.e(PowerFixSettings.TAG, "[reset] trigger=apply action=null step=handle result=FAILED", error);
                String message = error instanceof IllegalStateException ? error.getMessage()
                        : "应用失败，请检查写入权限和系统限制。";
                runOnUiThread(() -> applied(message, ui.danger));
            }
        });
    }

    private void applied(String message, int color) {
        applying = false;
        if (!isDestroyed()) {
            apply.setEnabled(true);
            if (relay != null) {
                relay.setEnabled(true);
                if (color == ui.success && relay.requested() && relay.running()) RelayRestore.remember(this);
            }
            apply.setText("应用设置");
            ui.show(result, message, color);
            refresh();
        }
    }
}
