package com.operit.powerfix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

/** Visually transition only. The caller's target selection/state is committed immediately.
 * No delayed business calls, repeated gestures, layout loops or new system permissions. */
final class UiMotion {
    static boolean allowed(View view) {
        boolean system=Build.VERSION.SDK_INT<26 || ValueAnimator.areAnimatorsEnabled();
        float scale=1f;
        try {
            scale=Math.min(Settings.Global.getFloat(view.getContext().getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f),
                    Settings.Global.getFloat(view.getContext().getContentResolver(),Settings.Global.TRANSITION_ANIMATION_SCALE,1f));
        } catch(SecurityException ignored) { /* Platform animator setting still applies. */ }
        return UiMotionPolicy.shouldAnimate(system,scale,view.isLaidOut() && view.isAttachedToWindow());
    }
    static final class Host extends FrameLayout {
        private boolean blocked;
        Host(Context context) { super(context); }
        void blocked(boolean value) { blocked=value; }
        boolean blocked() { return blocked; }
        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            return blocked || super.onInterceptTouchEvent(event);
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            return blocked || super.onTouchEvent(event);
        }
    }

    static void reset(View view) {
        if(view==null)return;
        view.animate().cancel();
        view.setAlpha(1f);
        view.setTranslationX(0f);
        view.setTranslationY(0f);
    }
    static PathInterpolator easing(){return new PathInterpolator(UiMotionPolicy.EASE_X1,UiMotionPolicy.EASE_Y1,UiMotionPolicy.EASE_X2,UiMotionPolicy.EASE_Y2);}
    static PathInterpolator coverEasing(boolean entering){
        return entering?new PathInterpolator(UiMotionPolicy.PUSH_X1,UiMotionPolicy.PUSH_Y1,UiMotionPolicy.PUSH_X2,UiMotionPolicy.PUSH_Y2)
            :new PathInterpolator(UiMotionPolicy.POP_X1,UiMotionPolicy.POP_Y1,UiMotionPolicy.POP_X2,UiMotionPolicy.POP_Y2);
    }
    static void clearScrim(View scrim){
        if(scrim==null)return;
        scrim.animate().cancel();scrim.setAlpha(0f);scrim.setVisibility(View.INVISIBLE);
    }
    static void cover(View upper,View scrim,float width,boolean entering,long duration,Runnable end){
        upper.setAlpha(1f);
        upper.setTranslationX(UiMotionPolicy.coverStart(width,entering));
        scrim.setAlpha(UiMotionPolicy.scrimStart(entering));
        scrim.setVisibility(View.VISIBLE);
        scrim.animate().alpha(UiMotionPolicy.scrimEnd(entering)).setDuration(duration)
            .setInterpolator(coverEasing(entering)).start();
        upper.animate().translationX(UiMotionPolicy.coverEnd(width,entering)).setDuration(duration)
            .setInterpolator(coverEasing(entering)).withEndAction(end).start();
    }
    private UiMotion() {}
}
