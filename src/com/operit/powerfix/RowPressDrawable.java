package com.operit.powerfix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.provider.Settings;
import android.view.animation.DecelerateInterpolator;

/** One rounded fill, no layered Ripple/state effect. Repeated presses continue from current alpha. */
final class RowPressDrawable extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect=new RectF();
    private final Context context;
    private final int pressedColor,focusColor;
    private final float radius,focusWidth;
    private int state,outerAlpha=255;
    private float amount;
    private ValueAnimator animator;
    private ColorFilter filter;

    RowPressDrawable(Context context,int pressedColor,int focusColor,float radius,float focusWidth) {
        this.context=context.getApplicationContext();
        this.pressedColor=pressedColor;
        this.focusColor=focusColor;
        this.radius=radius;
        this.focusWidth=focusWidth;
    }

    @Override public boolean isStateful() {return true;}

    private boolean motionEnabled() {
        if(Build.VERSION.SDK_INT>=26) return ValueAnimator.areAnimatorsEnabled();
        try {
            return Settings.Global.getFloat(context.getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f;
        } catch(SecurityException ignored) { return true; }
    }

    @Override protected boolean onStateChange(int[] states) {
        boolean enabled=false,pressed=false,focused=false;
        for(int value:states) {
            if(value==android.R.attr.state_enabled)enabled=true;
            else if(value==android.R.attr.state_pressed)pressed=true;
            else if(value==android.R.attr.state_focused)focused=true;
        }
        int next=RowPressPolicy.visualState(enabled,pressed,focused);
        boolean wasPressed=(state&RowPressPolicy.PRESS)!=0;
        boolean nowPressed=(next&RowPressPolicy.PRESS)!=0;
        boolean changed=state!=next;
        state=next;
        if(!enabled) {
            cancelAnimator();
            amount=0f;
        } else if(wasPressed!=nowPressed) {
            cancelAnimator();
            float target=nowPressed?1f:0f;
            if(RowPressPolicy.animate(motionEnabled(),getCallback()!=null && isVisible(),enabled) && amount!=target) {
                // ValueAnimator automatically honors the system duration scale; no extra timers or handler posts.
                animator=ValueAnimator.ofFloat(amount,target);
                animator.setDuration(RowPressPolicy.duration(nowPressed));
                animator.setInterpolator(new DecelerateInterpolator());
                animator.addUpdateListener(animation -> {
                    amount=(Float)animation.getAnimatedValue();
                    invalidateSelf();
                });
                animator.start();
            } else amount=target;
        }
        if(changed || !enabled)invalidateSelf();
        return changed;
    }

    private void cancelAnimator() {
        if(animator!=null) {
            animator.cancel();
            animator.removeAllUpdateListeners();
            animator=null;
        }
    }

    @Override public void jumpToCurrentState() {
        super.jumpToCurrentState();
        cancelAnimator();
        amount=(state&RowPressPolicy.PRESS)!=0?1f:0f;
        invalidateSelf();
    }

    @Override public boolean setVisible(boolean visible,boolean restart) {
        if(!visible) {
            cancelAnimator();
            amount=0f;
            invalidateSelf();
        }
        return super.setVisible(visible,restart);
    }

    @Override public void draw(Canvas canvas) {
        rect.set(getBounds());
        paint.setColorFilter(filter);
        int alpha=RowPressPolicy.fillAlpha(amount,outerAlpha);
        if(alpha>0) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(pressedColor);
            paint.setAlpha(alpha);
            canvas.drawRoundRect(rect,radius,radius,paint);
        }
        if((state&RowPressPolicy.FOCUS)!=0) {
            // Independent keyboard/accessibility focus indicator remains visible; not a second pressed fill.
            float half=focusWidth/2f;
            rect.inset(half,half);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(focusWidth);
            paint.setColor(focusColor);
            paint.setAlpha(outerAlpha);
            float corner=Math.max(0f,radius-half);
            canvas.drawRoundRect(rect,corner,corner,paint);
        }
    }

    @Override public void setAlpha(int alpha) {
        outerAlpha=Math.max(0,Math.min(255,alpha));
        invalidateSelf();
    }
    @Override public void setColorFilter(ColorFilter value) {
        filter=value;
        invalidateSelf();
    }
    @Override public int getOpacity() {return PixelFormat.TRANSLUCENT;}
}
