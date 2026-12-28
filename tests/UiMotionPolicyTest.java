package com.operit.powerfix;

public final class UiMotionPolicyTest {
    public static void main(String[] args) {
        check(UiMotionPolicy.shouldAnimate(true,1f,true));
        check(!UiMotionPolicy.shouldAnimate(false,1f,true));
        check(!UiMotionPolicy.shouldAnimate(true,0f,true));
        check(!UiMotionPolicy.shouldAnimate(true,-1f,true));
        check(!UiMotionPolicy.shouldAnimate(true,Float.NaN,true));
        check(!UiMotionPolicy.shouldAnimate(true,1f,false));
        check(UiMotionPolicy.SUBPAGE_ENTER_MS==330L);
        check(UiMotionPolicy.SUBPAGE_EXIT_MS==280L);
        check(UiMotionPolicy.subpageDuration(true)==330L);
        check(UiMotionPolicy.subpageDuration(false)==280L);
        check(UiMotionPolicy.PUSH_X1==.25f && UiMotionPolicy.PUSH_Y1==0f);
        check(UiMotionPolicy.PUSH_X2==.10f && UiMotionPolicy.PUSH_Y2==1f);
        check(UiMotionPolicy.scrimStart(true)==0f && UiMotionPolicy.scrimEnd(false)==0f);
        check(UiMotionPolicy.scrimEnd(true)==UiMotionPolicy.scrimStart(false) && UiMotionPolicy.SCRIM_MAX==.18f);
        check(UiMotionPolicy.DISCLOSURE_MS==430L);
        for(int width:new int[]{140,390,600,1080,0}){
            check(UiMotionPolicy.coverStart(width,true)==width);
            check(UiMotionPolicy.coverEnd(width,true)==0);
            check(UiMotionPolicy.coverStart(width,false)==0);
            check(UiMotionPolicy.coverEnd(width,false)==width);
        }
        int wake=UiMotionPolicy.WAKE_PAGE,pair=UiMotionPolicy.PAIRING_PAGE,ext=UiMotionPolicy.EXTENSION_PAGE;
        check(UiMotionPolicy.coverMask(wake,pair)==(wake|pair));
        check(UiMotionPolicy.coverMask(wake,ext)==(wake|ext));
        check(UiMotionPolicy.coverMask(pair,ext)==(pair|ext));
        for(int i=0;i<200;i++){
            boolean extras=i%2==0,pairing=i%3==0;
            int visible=UiMotionPolicy.visiblePageMask(extras,pairing);
            check(Integer.bitCount(visible)==1);
            check(visible==(extras?ext:pairing?pair:wake));
        }
        try{UiMotionPolicy.coverMask(pair,wake);throw new AssertionError();}catch(IllegalArgumentException expected){}
        double first=pushAt(16.7),second=pushAt(33.4),third=pushAt(50.1);
        check(first>=.01&&first<=.03);
        check(second>=.06&&second<=.10);
        check(third>=.17&&third<=.25);
        double prev=0;
        for(double ms=0;ms<=UiMotionPolicy.SUBPAGE_ENTER_MS;ms+=.5){
            double progress=pushAt(ms);
            check(progress>=prev-1e-9&&progress-prev<.01);
            prev=progress;
        }
        check(pushAt(0)==0 && pushAt(UiMotionPolicy.SUBPAGE_ENTER_MS)==1);
        System.out.printf(java.util.Locale.ROOT,"First 60Hz frames: %.2f%%, %.2f%%, %.2f%%; continuous monotonic sample at 0.5ms%n",first*100,second*100,third*100);
        System.out.println("UI motion: reduced motion, 330/280ms reference timing, independent dim layer, full width opaque covering layers, stationary under-page and rapid route selection passed");
    }
    private static double bezier(double t,double a,double b){
        double u=1-t;
        return 3*u*u*t*a+3*u*t*t*b+t*t*t;
    }
    private static double pushAt(double milliseconds){
        double x=milliseconds/UiMotionPolicy.SUBPAGE_ENTER_MS;
        if(x<=0||x>=1)return Math.max(0,Math.min(1,x));
        double low=0,high=1;
        for(int i=0;i<40;i++){
            double t=(low+high)/2;
            if(bezier(t,UiMotionPolicy.PUSH_X1,UiMotionPolicy.PUSH_X2)<x)low=t;else high=t;
        }
        return bezier((low+high)/2,UiMotionPolicy.PUSH_Y1,UiMotionPolicy.PUSH_Y2);
    }
    private static void check(boolean value) { if(!value) throw new AssertionError(); }
}
