package ru.neoncatrc.ofd.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.ProgressBar;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;
import androidx.core.content.ContextCompat;

import ru.neoncatrc.ofd.R;

/**
 * The Flyme 12 loading ring (spec: loading.md): an arc runs over a light track, two turns in 1760 ms,
 * growing to 144° and shrinking back to a dot at the top. The look is the style:
 * {@code Widget.Ofd.LoadingView} (the theme's default), {@code .OnDark} over a dark picture.
 *
 * <p>The ring runs while it is on screen and starts from the top each time it shows. Unlike Flyme's,
 * {@link #stopAnimator()} holds until {@link #startAnimator()}, and the ring is centred inside the paddings.
 */
public class OfdLoadingView extends View {
    static final long CYCLE_MS = 1760;
    /** Head angle and sweep at the start, the middle and the end of a cycle, straight lines between. */
    private static final float[] START = {-90f, 330f, 630f};
    private static final float[] SWEEP = {0f, -144f, 0f};
    /** The track's alpha when it has the arc's own colour. */
    private static final int SAME_COLOR_TRACK_ALPHA = 26;
    /** Air around the ring on every side, px. */
    private static final int AIR = 2;

    private final Paint mArc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTrack = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEnd = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mOval = new RectF();
    private int mRadius;
    private int mRingWidth;
    @ColorInt private int mBarColor;
    @ColorInt private int mBarBackgroundColor;
    private float mStartAngle = START[0];
    private float mSweepAngle = SWEEP[0];
    private ValueAnimator mCycle;
    private boolean mShown;
    private boolean mStopped;

    public OfdLoadingView(@NonNull Context context) {
        this(context, null);
    }

    public OfdLoadingView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdLoadingViewStyle);
    }

    public OfdLoadingView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_LoadingView);
    }

    public OfdLoadingView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdLoadingView, defStyleAttr, defStyleRes);
        // whole pixels, rounded down: the size and the centre follow Flyme's to the pixel
        mRadius = a.getDimensionPixelOffset(R.styleable.OfdLoadingView_ofdLoadingRadius,
                getResources().getDimensionPixelOffset(R.dimen.ofd_loading_radius));
        mRingWidth = a.getDimensionPixelOffset(R.styleable.OfdLoadingView_ofdRingWidth,
                getResources().getDimensionPixelOffset(R.dimen.ofd_loading_ring_width));
        mBarColor = a.getColor(R.styleable.OfdLoadingView_ofdBarColor,
                ContextCompat.getColor(context, R.color.ofd_sys_color_primary_blue));
        mBarBackgroundColor = a.getColor(R.styleable.OfdLoadingView_ofdBarBackgroundColor,
                ContextCompat.getColor(context, R.color.ofd_sys_color_primary_container_blue));
        a.recycle();
        mArc.setStyle(Paint.Style.STROKE);
        mTrack.setStyle(Paint.Style.STROKE);
        mEnd.setStyle(Paint.Style.FILL);
        applyRingWidth();
    }

    // ------------------------------------------------------------------ public API

    public void setBarColor(@ColorInt int color) {
        mBarColor = color;
        invalidate();
    }

    @ColorInt
    public int getBarColor() {
        return mBarColor;
    }

    /** The track; of the arc's own colour it is drawn at a tenth. */
    public void setBarBackgroundColor(@ColorInt int color) {
        mBarBackgroundColor = color;
        invalidate();
    }

    @ColorInt
    public int getBarBackgroundColor() {
        return mBarBackgroundColor;
    }

    /** The inner radius of the ring. */
    public void setRadius(@Px int radius) {
        mRadius = radius;
        requestLayout();
        invalidate();
    }

    @Px
    public int getRadius() {
        return mRadius;
    }

    public void setRingWidth(@Px int width) {
        mRingWidth = width;
        applyRingWidth();
        requestLayout();
        invalidate();
    }

    @Px
    public int getRingWidth() {
        return mRingWidth;
    }

    /** Runs the ring from the top whenever it is on screen; it is so from the start. */
    public void startAnimator() {
        mStopped = false;
        updateCycle();
    }

    /** Stops on the current frame until {@link #startAnimator()}, also through hiding and showing. */
    public void stopAnimator() {
        mStopped = true;
        updateCycle();
    }

    public boolean isAnimating() {
        return mCycle != null && mCycle.isRunning();
    }

    /** The head of the arc, degrees clockwise from 3 o'clock; a running ring sets it every frame. */
    public void setStartAngle(float degrees) {
        mStartAngle = degrees;
        invalidate();
    }

    public float getStartAngle() {
        return mStartAngle;
    }

    /** From the head to the tail, negative: the tail trails anticlockwise. */
    public void setSweepAngle(float degrees) {
        mSweepAngle = degrees;
        invalidate();
    }

    public float getSweepAngle() {
        return mSweepAngle;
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
        if (!mShown || mStopped) {
            if (mCycle != null) mCycle.cancel();
            return;
        }
        if (mCycle == null) {
            mCycle = ValueAnimator.ofFloat(0f, 1f);
            mCycle.setDuration(CYCLE_MS);
            mCycle.setInterpolator(new LinearInterpolator());
            mCycle.setRepeatCount(ValueAnimator.INFINITE);
            mCycle.addUpdateListener(anim -> {
                float t = (float) anim.getAnimatedValue();
                mStartAngle = along(START, t);
                mSweepAngle = along(SWEEP, t);
                invalidate();
            });
        }
        // with animations off the cycle jumps to its end: a dot at the top
        if (!mCycle.isRunning()) mCycle.start();
    }

    /** The value at a share t of the cycle: on the straight line through the start, the middle and the end. */
    static float along(float[] values, float t) {
        int i = t < 0.5f ? 0 : 1;
        float f = (t - 0.5f * i) / 0.5f;
        return values[i] + f * (values[i + 1] - values[i]);
    }

    // ------------------------------------------------------------------ drawing

    private void applyRingWidth() {
        mArc.setStrokeWidth(mRingWidth);
        mTrack.setStrokeWidth(mRingWidth);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = 2 * (mRadius + mRingWidth + AIR);
        setMeasuredDimension(resolveSizeAndState(size + getPaddingLeft() + getPaddingRight(), widthMeasureSpec, 0),
                resolveSizeAndState(size + getPaddingTop() + getPaddingBottom(), heightMeasureSpec, 0));
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        // the centre in whole pixels, as Flyme's
        int cx = getPaddingLeft() + (getWidth() - getPaddingLeft() - getPaddingRight()) / 2;
        int cy = getPaddingTop() + (getHeight() - getPaddingTop() - getPaddingBottom()) / 2;
        float r = mRadius + mRingWidth / 2f;
        mOval.set(cx - r, cy - r, cx + r, cy + r);
        mTrack.setColor(mBarBackgroundColor);
        if (mBarBackgroundColor == mBarColor) mTrack.setAlpha(SAME_COLOR_TRACK_ALPHA);
        canvas.drawArc(mOval, -90f, 360f, false, mTrack);
        mArc.setColor(mBarColor);
        // an arc shorter than a pixel hides under its round ends. Drawn, it leaves a faint line across
        // the far side of the track (the GPU clips the arc by two half-planes through the centre),
        // once a cycle as the arc closes up
        if (Math.abs(Math.toRadians(mSweepAngle)) * r >= 1) {
            canvas.drawArc(mOval, mStartAngle, mSweepAngle, false, mArc);
        }
        // round ends: a disc as wide as the ring at the head and at the tail, one dot at sweep 0
        mEnd.setColor(mBarColor);
        drawEnd(canvas, cx, cy, r, mStartAngle);
        drawEnd(canvas, cx, cy, r, mStartAngle + mSweepAngle);
    }

    private void drawEnd(Canvas canvas, float cx, float cy, float r, float degrees) {
        double a = Math.toRadians(degrees);
        canvas.drawCircle(cx + (float) (r * Math.cos(a)), cy + (float) (r * Math.sin(a)), mRingWidth / 2f, mEnd);
    }

    @Override
    public CharSequence getAccessibilityClassName() {
        // a class TalkBack knows; Flyme's reports its own
        return ProgressBar.class.getName();
    }
}
