package com.operit.powerfix;

import android.content.res.Resources;
import android.os.Build;

/** Names come from the framework's contextual-search configuration, not an assistant app. */
final class CircleRoute {
    static final String GOOGLE = "com.google.android.googlequicksearchbox";
    static final String GOOGLE_VIS = GOOGLE + "/com.google.android.voiceinteraction.GsaVoiceInteractionService";
    final String entry, enabled, legacy;
    final boolean independent, otherProvider;

    CircleRoute(int api, String pkg, String entry, String enabled, String legacy) {
        this.entry=entry;
        this.enabled=enabled;
        this.legacy=legacy;
        otherProvider=!pkg.isEmpty() && !GOOGLE.equals(pkg);
        independent=api>=35 && GOOGLE.equals(pkg) && !entry.isEmpty() && !enabled.isEmpty()
                && !legacy.isEmpty() && !legacy.equals(entry) && !legacy.equals(enabled)
                && !entry.equals(enabled);
    }

    private static String config(String suffix) {
        Resources r=Resources.getSystem();
        int id=r.getIdentifier("config_defaultContextualSearch"+suffix,"string","android");
        return id==0 ? "" : r.getString(id);
    }

    static CircleRoute system() {
        try {
            return new CircleRoute(Build.VERSION.SDK_INT,config("PackageName"),config("Key"),
                    config("Enabled"),config("LegacyEnabled"));
        } catch (RuntimeException unavailable) {
            return new CircleRoute(0,"","","","");
        }
    }

    boolean permits(String assistant, String service) {
        return independent || (!otherProvider && GOOGLE_VIS.equals(assistant) && GOOGLE_VIS.equals(service));
    }
}
