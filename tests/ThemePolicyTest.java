package com.operit.powerfix;

public final class ThemePolicyTest {
    public static void main(String[] args) {
        check(ThemePolicy.LIGHT.equals(ThemePolicy.resolve(null)));
        check(ThemePolicy.LIGHT.equals(ThemePolicy.resolve("")));
        check(ThemePolicy.LIGHT.equals(ThemePolicy.resolve("invalid")));
        check(ThemePolicy.LIGHT.equals(ThemePolicy.resolve(ThemePolicy.LIGHT)));
        check(ThemePolicy.DARK.equals(ThemePolicy.resolve(ThemePolicy.DARK)));
        check(ThemePolicy.SYSTEM.equals(ThemePolicy.resolve(ThemePolicy.SYSTEM)));
        check(ThemePolicy.overridesSystem(null));
        check(ThemePolicy.overridesSystem(ThemePolicy.DARK));
        check(!ThemePolicy.overridesSystem(ThemePolicy.SYSTEM));
        for(int i=0;i<3;i++) {
            String selected=ThemePolicy.fromIndex(i);
            check(ThemePolicy.isExplicit(selected));
            check(ThemePolicy.index(selected)==i);
            check(selected.equals(ThemePolicy.resolve(selected)));
        }
        check(!ThemePolicy.isExplicit(null));
        check(!ThemePolicy.isExplicit("invalid"));
        try {ThemePolicy.fromIndex(3);throw new AssertionError();}catch(IllegalArgumentException expected){}
        System.out.println("Appearance: absent/invalid defaults light, explicit modes retained, system override scoped");
    }
    private static void check(boolean value) {if(!value)throw new AssertionError();}
}
