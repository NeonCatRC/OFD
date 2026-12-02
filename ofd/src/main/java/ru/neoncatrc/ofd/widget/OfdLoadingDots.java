package ru.neoncatrc.ofd.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.PathInterpolator;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import ru.neoncatrc.ofd.R;

/**
 * Three dots that drop and bounce back, one after another: the loading dialog's animation (spec:
 * loading.md). A dot falls in 450 ms and rises in 520 ms; the second runs 83 ms behind the first, the
 * third 166 ms. The style is {@code Widget.Ofd.LoadingDots}, the dots are the theme's accent.
 *
 * <p>The dots run while they are on screen and rest at the top otherwise. Unlike Flyme's,
 * {@link #stopAnimator()} holds until {@link #startAnimator()}, and the paddings are honoured.
 */
public class OfdLoadingDots extends View {
    static final long FALL_MS = 450;
    static final long RISE_MS = 520;
    static final long CYCLE_MS = FALL_MS + RISE_MS;
    /** How far each dot runs behind the first one. */
    static final long[] LAG_MS = {0, 83, 166};

    private final TimeInterpolator mFallCurve = new PathInterpolator(0.66f, 0f, 0.67f, 1f);
    private final TimeInterpolator mRiseCurve = new PathInterpolator(0.33f, 0f, 0.27f, 1f);
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    /** How far each dot is below its rest, px. */
    private final float[] mDrop = new float[LAG_MS.length];
    private final ValueAnimator mCycle;
    private final Runnable mRestart = this::startCycle;
    private int mRadius;
    private int mGap;
    private int mDistance;
    private boolean mShown;
    private boolean mStopped;
    private boolean mRunning;

    public OfdLoadingDots(@NonNull Context context) {
        this(context, null);
    }

    public OfdLoadingDots(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdLoadingDotsStyle);
    }

    public OfdLoadingDots(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_LoadingDots);
    }

    public OfdLoadingDots(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdLoadingDots, defStyleAttr, defStyleRes);
        mPaint.setColor(a.getColor(R.styleable.OfdLoadingDots_ofdDotColor,
                ContextCompat.getColor(context, R.color.ofd_sys_color_primary_blue)));
        mRadius = a.getDimensionPixelOffset(R.styleable.OfdLoadingDots_ofdDotRadius,
                getResources().getDimensionPixelOffset(R.dimen.ofd_loading_dot_radius));
        mGap = a.getDimensionPixelOffset(R.styleable.OfdLoadingDots_ofdDotGap,
                getResources().getDimensionPixelOffset(R.dimen.ofd_loading_dot_gap));
        mDistance = a.getDimensionPixelOffset(R.styleable.OfdLoadingDots_ofdDotDistance,
                getResources().getDimensionPixelOffset(R.dimen.ofd_loading_dot_distance));
        a.recycle();
        mPaint.setStyle(Paint.Style.FILL);

        mCycle = ValueAnimator.ofFloat(0f, CYCLE_MS);
        mCycle.setDuration(CYCLE_MS);
        mCycle.setInterpolator(new LinearInterpolator());
        mCycle.addUpdateListener(anim -> {
            float t = (float) anim.getAnimatedValue();
            for (int i = 0; i < mDrop.length; i++) mDrop[i] = drop(t, LAG_MS[i], mDistance);
            invalidate();
        });
        mCycle.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (!mRunning) return;
                // the next cycle starts a frame later, as Flyme's: one frame holds every cycle
                if (ValueAnimator.areAnimatorsEnabled()) post(mRestart);
                else stopCycle();
            }
        });
    }

    // ------------------------------------------------------------------ public API

    public void setDotColor(@ColorInt int color) {
        mPaint.setColor(color);
        invalidate();
    }

    @ColorInt
    public int getDotColor() {
        return mPaint.getColor();
    }

    /** Runs the dots whenever they are on screen; they are so from the start. */
    public void startAnimator() {
        mStopped = false;
        updateCycle();
    }

    /** Puts the dots to rest until {@link #startAnimator()}, also through hiding and showing. */
    public void stopAnimator() {
        mStopped = true;
        updateCycle();
    }

    public boolean isAnimating() {
        return mRunning;
    }

    // ------------------------------------------------------------------ running

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        mShown = isVisible;
        updateCycle();
    }

    @Override
    protected void onDetachedFromWindow() {
        mShown = false;
        updateCycle();
        super.onDetachedFromWindow();
    }

    private void updateCycle() {
        if (mShown && !mStopped && ValueAnimator.areAnimatorsEnabled()) {
            if (!mRunning) startCycle();
        } else if (mRunning) {
            stopCycle();
        }
    }

    private void startCycle() {
        mRunning = true;
        mCycle.start();
    }

    private void stopCycle() {
        mRunning = false;
        removeCallbacks(mRestart);
        mCycle.cancel();
        for (int i = 0; i < mDrop.length; i++) mDrop[i] = 0f;
        invalidate();
    }

    /** A dot's drop at time t of the cycle, for a dot that runs lag ms behind; before its start it ends the last cycle. */
    float drop(float t, long lag, float distance) {
        float time = t - lag;
        if (time < 0f) time += CYCLE_MS;
        if (time < FALL_MS) return lerp(0f, distance, mFallCurve.getInterpolation(time / FALL_MS));
        return lerp(distance, 0f, mRiseCurve.getInterpolation((time - FALL_MS) / RISE_MS));
    }

    private static float lerp(float from, float to, float f) {
        return from + (to - from) * f;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = 2 * mRadius * mDrop.length + mGap * (mDrop.length - 1);
        int height = 2 * mRadius + mDistance;
        setMeasuredDimension(resolveSizeAndState(width + getPaddingLeft() + getPaddingRight(), widthMeasureSpec, 0),
                resolveSizeAndState(height + getPaddingTop() + getPaddingBottom(), heightMeasureSpec, 0));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        int y = getPaddingTop() + mRadius;
        for (int i = 0; i < mDrop.length; i++) {
            int x = getPaddingLeft() + mRadius + i * (2 * mRadius + mGap);
            canvas.drawCircle(x, y + mDrop[i], mRadius, mPaint);
        }
    }
}
