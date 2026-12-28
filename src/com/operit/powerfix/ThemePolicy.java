package com.operit.powerfix;

/** Appearance defaults apply only when there is no valid explicit user choice. */
final class ThemePolicy {
    static final String LIGHT="light", DARK="dark", SYSTEM="system";
    static String resolve(String stored) {
        if(DARK.equals(stored)) return DARK;
        if(SYSTEM.equals(stored)) return SYSTEM;
        return LIGHT;
    }
    static boolean isExplicit(String value) {
        return LIGHT.equals(value) || DARK.equals(value) || SYSTEM.equals(value);
    }
    static boolean overridesSystem(String stored) {
        return !SYSTEM.equals(resolve(stored));
    }
    static int index(String value) {
        String mode=resolve(value);
        return DARK.equals(mode)?1:SYSTEM.equals(mode)?2:0;
    }
    static String fromIndex(int index) {
        if(index==0)return LIGHT;
        if(index==1)return DARK;
        if(index==2)return SYSTEM;
        throw new IllegalArgumentException("Unknown appearance mode");
    }
    private ThemePolicy() {}
}
