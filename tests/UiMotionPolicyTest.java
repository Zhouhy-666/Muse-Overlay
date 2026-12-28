package com.operit.powerfix;

public final class UiMotionPolicyTest {
    public static void main(String[] args) {
        check(UiMotionPolicy.shouldAnimate(true,1f,true));
        check(!UiMotionPolicy.shouldAnimate(false,1f,true));
        check(!UiMotionPolicy.shouldAnimate(true,0f,true));
        check(!UiMotionPolicy.shouldAnimate(true,-1f,true));
        check(!UiMotionPolicy.shouldAnimate(true,Float.NaN,true));
        check(!UiMotionPolicy.shouldAnimate(true,1f,false));
        check(UiMotionPolicy.SUBPAGE_ENTER_MS==500L);
        check(UiMotionPolicy.SUBPAGE_EXIT_MS==430L);
        check(UiMotionPolicy.subpageDuration(true)==500L);
        check(UiMotionPolicy.subpageDuration(false)==430L);
        check(UiMotionPolicy.TAB_MS==430L);
        check(UiMotionPolicy.DISCLOSURE_MS==430L);
        check(UiMotionPolicy.revealTravelDp(390)==148);
        check(UiMotionPolicy.revealTravelDp(600)==180);
        check(UiMotionPolicy.revealTravelDp(140)==70);
        check(UiMotionPolicy.revealTravelDp(0)==0);
        check(UiMotionPolicy.revealTravelDp(-1)==0);
        check(UiMotionPolicy.visiblePageMask(false)==UiMotionPolicy.WAKE_PAGE);
        check(UiMotionPolicy.visiblePageMask(true)==UiMotionPolicy.EXTENSION_PAGE);
        check(Integer.bitCount(UiMotionPolicy.visiblePageMask(false))==1);
        check(Integer.bitCount(UiMotionPolicy.visiblePageMask(true))==1);
        check((UiMotionPolicy.visiblePageMask(false)&UiMotionPolicy.visiblePageMask(true))==0);
        for(int i=0;i<200;i++) {
            boolean latest=(i%2)==0;
            int visible=UiMotionPolicy.visiblePageMask(latest);
            check(Integer.bitCount(visible)==1);
            check((visible==UiMotionPolicy.EXTENSION_PAGE)==latest);
        }
        System.out.println("UI motion: reduced motion, 500/430ms reference timing, bounded subpage distance, one opaque target and rapid route selection passed");
    }
    private static void check(boolean value) { if(!value) throw new AssertionError(); }
}
