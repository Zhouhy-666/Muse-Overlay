package com.operit.powerfix;

public final class RowPressPolicyTest {
    public static void main(String[] args) {
        check(RowPressPolicy.visualState(true,false,false)==0);
        check(RowPressPolicy.visualState(true,true,false)==RowPressPolicy.PRESS);
        check(RowPressPolicy.visualState(true,false,true)==RowPressPolicy.FOCUS);
        check(RowPressPolicy.visualState(true,true,true)==(RowPressPolicy.PRESS|RowPressPolicy.FOCUS));
        check(RowPressPolicy.visualState(false,true,true)==0);
        check(RowPressPolicy.visualState(false,false,true)==0);
        check(RowPressPolicy.animate(true,true,true));
        check(!RowPressPolicy.animate(false,true,true));
        check(!RowPressPolicy.animate(true,false,true));
        check(!RowPressPolicy.animate(true,true,false));
        check(RowPressPolicy.duration(true)==60L);
        check(RowPressPolicy.duration(false)==140L);
        check(RowPressPolicy.fillAlpha(0f,255)==0);
        check(RowPressPolicy.fillAlpha(.5f,255)<RowPressPolicy.fillAlpha(1f,255));
        check(RowPressPolicy.fillAlpha(1f,255)==209);
        check(RowPressPolicy.fillAlpha(2f,255)==209);
        check(RowPressPolicy.fillAlpha(-1f,255)==0);
        check(RowPressPolicy.fillAlpha(1f,0)==0);
        System.out.println("Row press: one mild alpha layer, focused/disabled states, 60/140ms and reduced motion passed");
    }
    private static void check(boolean value) {if(!value)throw new AssertionError();}
}
