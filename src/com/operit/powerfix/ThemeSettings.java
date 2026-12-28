package com.operit.powerfix;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/** Dedicated non-sensitive appearance preference; never edits any repair, pairing or permission settings. */
final class ThemeSettings {
    static final String FILE="powerfix_appearance", KEY="theme_mode";
    private static SharedPreferences prefs(Context context) {
        // The application is direct-boot aware. Only this non-sensitive appearance choice is stored here.
        return context.createDeviceProtectedStorageContext().getSharedPreferences(FILE,Context.MODE_PRIVATE);
    }
    private static String stored(Context context) {
        try {
            return prefs(context).getString(KEY,null);
        } catch(ClassCastException unexpected) {
            return null;
        }
    }
    static String choice(Context context) {
        return ThemePolicy.resolve(stored(context));
    }
    static boolean choose(Context context,String mode) {
        if(!ThemePolicy.isExplicit(mode)) throw new IllegalArgumentException("Unknown appearance mode");
        String previous=stored(context);
        if(mode.equals(previous)) return false;
        // Explicitly choosing the current default still saves that choice, without a redundant recreation.
        boolean visualChange=!mode.equals(ThemePolicy.resolve(previous));
        return prefs(context).edit().putString(KEY,mode).commit() && visualChange;
    }
    static Context override(Context base) {
        String mode=choice(base);
        if(!ThemePolicy.overridesSystem(mode)) return base;
        // Leave locale, fonts, size, orientation and density untouched. Only night bits differ.
        Configuration delta=new Configuration();
        delta.uiMode=ThemePolicy.DARK.equals(mode)?Configuration.UI_MODE_NIGHT_YES:Configuration.UI_MODE_NIGHT_NO;
        return base.createConfigurationContext(delta);
    }
    static String label(Context context) {
        switch(ThemePolicy.index(choice(context))) {
            case 1:return "深色";
            case 2:return "跟随系统";
            default:return "浅色";
        }
    }
    private ThemeSettings() {}
}
