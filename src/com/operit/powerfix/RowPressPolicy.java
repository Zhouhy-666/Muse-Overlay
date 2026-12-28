package com.operit.powerfix;

/** Visual-only row state. Selection/click handling stays in the original widgets. */
final class RowPressPolicy {
    static final int PRESS=1, FOCUS=2;
    static final long IN_MS=60L, OUT_MS=140L;
    static final float MAX_OPACITY=.82f;
    static int visualState(boolean enabled,boolean pressed,boolean focused) {
        if(!enabled)return 0;
        return (pressed?PRESS:0)|(focused?FOCUS:0);
    }
    static long duration(boolean entering) {return entering?IN_MS:OUT_MS;}
    static boolean animate(boolean systemAllowed,boolean attached,boolean enabled) {
        return systemAllowed && attached && enabled;
    }
    static int fillAlpha(float amount,int externalAlpha) {
        return Math.round(Math.max(0f,Math.min(1f,amount))*MAX_OPACITY*Math.max(0,Math.min(255,externalAlpha)));
    }
    private RowPressPolicy() {}
}
