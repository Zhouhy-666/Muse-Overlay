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
    static PathInterpolator easing() { return new PathInterpolator(.2f,0f,.1f,1f); }
    static void enter(View view,float distance,long duration,Runnable end) {
        // Opaque geometry-only motion. The caller has already hidden the inactive content.
        // No alpha crossfade, outgoing animator, screenshot or transition overlay.
        view.setAlpha(1f);
        view.setTranslationX(distance);
        view.animate().translationX(0f).setDuration(duration)
                .setInterpolator(easing()).withEndAction(end).start();
    }
    private UiMotion() {}
}
