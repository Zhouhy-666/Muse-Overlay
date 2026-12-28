package com.operit.powerfix;

/** Pure UI policy; no background polling or changes to business state. */
final class UiMotionPolicy {
    // Reference video at 1x: forward ~495/498ms; reverse ~411/453ms.
    static final long TAB_MS=430L, SUBPAGE_ENTER_MS=500L, SUBPAGE_EXIT_MS=430L, DISCLOSURE_MS=430L;
    static final int WAKE_PAGE=1, EXTENSION_PAGE=2;
    static int visiblePageMask(boolean extensionSelected) {return extensionSelected?EXTENSION_PAGE:WAKE_PAGE;}
    static long subpageDuration(boolean entering) {return entering?SUBPAGE_ENTER_MS:SUBPAGE_EXIT_MS;}
    static int revealTravelDp(int widthDp) {
        if(widthDp<=0)return 0;
        // A noticeable horizontal transition for actual child content, never past half the viewport.
        return Math.min(widthDp/2,Math.max(96,Math.min(180,Math.round(widthDp*.38f))));
    }
    static boolean shouldAnimate(boolean systemEnabled,float animatorScale,boolean laidOut) {
        return systemEnabled && animatorScale>0f && !Float.isNaN(animatorScale) && laidOut;
    }
    private UiMotionPolicy() {}
}
