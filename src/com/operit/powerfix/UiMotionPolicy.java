package com.operit.powerfix;

/** Pure UI policy; no background polling or changes to business state. */
final class UiMotionPolicy {
    // Updated reference at 1x: visible forward 300-330ms; reverse 250-290ms.
    static final long SUBPAGE_ENTER_MS=330L, SUBPAGE_EXIT_MS=280L, DISCLOSURE_MS=430L;
    static final int WAKE_PAGE=1, PAIRING_PAGE=2, EXTENSION_PAGE=4;
    static final float EASE_X1=.2f,EASE_Y1=0f,EASE_X2=.1f,EASE_Y2=1f; // preserve disclosure easing
    static final float PUSH_X1=.25f,PUSH_Y1=0f,PUSH_X2=.10f,PUSH_Y2=1f;
    static final float POP_X1=.25f,POP_Y1=.10f,POP_X2=.25f,POP_Y2=1f;
    static final float SCRIM_MAX=.18f;
    static float scrimStart(boolean entering){return entering?0f:SCRIM_MAX;}
    static float scrimEnd(boolean entering){return entering?SCRIM_MAX:0f;}
    static int visiblePageMask(boolean extensionSelected,boolean pairingSelected) {
        return extensionSelected?EXTENSION_PAGE:pairingSelected?PAIRING_PAGE:WAKE_PAGE;
    }
    static long subpageDuration(boolean entering){return entering?SUBPAGE_ENTER_MS:SUBPAGE_EXIT_MS;}
    static float coverStart(float width,boolean entering){return entering?Math.max(0,width):0f;}
    static float coverEnd(float width,boolean entering){return entering?0f:Math.max(0,width);}
    static int coverMask(int under,int upper){
        if(under>=upper||Integer.bitCount(under)!=1||Integer.bitCount(upper)!=1)throw new IllegalArgumentException();
        return under|upper;
    }
    static boolean shouldAnimate(boolean systemEnabled,float animatorScale,boolean laidOut) {
        return systemEnabled && animatorScale>0f && !Float.isNaN(animatorScale) && laidOut;
    }
    private UiMotionPolicy() {}
}
