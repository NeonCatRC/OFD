package ru.neoncatrc.ofd.press;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.animation.PathInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

import ru.neoncatrc.ofd.R;

/**
 * Press highlight that replaces the ripple: a rounded rectangle of {@code tint} fades in under the
 * finger and out after it. Its own scale can move on a spring (1.1 → 1 makes it "grow in").
 *
 * <p>Fade: 100 ms in and 300 ms out when the highlight scales, 200 / 200 ms otherwise, on the curve
 * (0.4, 0, 0.58, 1). A tap shorter than the fade-in still shows it fully, then fades out.
 *
 * <p>XML: {@code <ru.neoncatrc.ofd.press.OfdPressDrawable app:ofdTint=... />}, attributes in the
 * {@code OfdPressDrawable} styleable.
 */
public class OfdPressDrawable extends Drawable {
    static final PathInterpolator FADE_CURVE = new PathInterpolator(0.4f, 0f, 0.58f, 1f);
    private static final PathInterpolator FLASH_CURVE = new PathInterpolator(0.33f, 0f, 0.67f, 1f);
    private static final float UNIT = 100f;

    protected final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final RectF mShape = new RectF();
    protected final Path mPath = new Path();

    private int mTint = Color.BLACK;
    private float mAlphaFrom = 0f;
    private float mAlphaTo = 0.03f;
    protected float mRadius;
    private float mScaleFrom = 1f;
    private float mScaleTo = 1f;
    private boolean mFullStyle = true;
    private boolean mSquare;
    private int mPadStart, mPadTop, mPadEnd, mPadBottom;
    private int mOffsetX, mOffsetY;
    private int mAlpha = 255;

    private float mAlphaProgress;
    private float mScaleProgress = 1f;
    private boolean mPressed;
    private boolean mFadingIn;
    private boolean mQuickRelease;
    private ValueAnimator mFade;
    private SpringAnimation mScaleSpring;
    private AnimatorSet mFlash;

    public OfdPressDrawable() {
    }

    // ------------------------------------------------------------------ setup

    @Override
    public void inflate(@NonNull Resources r, @NonNull XmlPullParser parser, @NonNull AttributeSet attrs,
                        @Nullable Resources.Theme theme) throws XmlPullParserException, IOException {
        super.inflate(r, parser, attrs, theme);
        TypedArray a = obtain(r, theme, attrs, R.styleable.OfdPressDrawable);
        mTint = a.getColor(R.styleable.OfdPressDrawable_ofdTint, mTint);
        mAlphaFrom = a.getFloat(R.styleable.OfdPressDrawable_ofdPressAlphaFrom, mAlphaFrom);
        mAlphaTo = a.getFloat(R.styleable.OfdPressDrawable_ofdPressAlphaTo, mAlphaTo);
        mRadius = a.getDimension(R.styleable.OfdPressDrawable_ofdRadius, mRadius);
        mScaleFrom = a.getFloat(R.styleable.OfdPressDrawable_ofdPressScaleFrom, mScaleFrom);
        mScaleTo = a.getFloat(R.styleable.OfdPressDrawable_ofdPressScaleTo, mScaleTo);
        mFullStyle = a.getBoolean(R.styleable.OfdPressDrawable_ofdFullStyle, mFullStyle);
        mSquare = a.getBoolean(R.styleable.OfdPressDrawable_ofdSquare, mSquare);
        mPadStart = a.getDimensionPixelSize(R.styleable.OfdPressDrawable_ofdPaddingStart, 0);
        mPadTop = a.getDimensionPixelSize(R.styleable.OfdPressDrawable_ofdPaddingTop, 0);
        mPadEnd = a.getDimensionPixelSize(R.styleable.OfdPressDrawable_ofdPaddingEnd, 0);
        mPadBottom = a.getDimensionPixelSize(R.styleable.OfdPressDrawable_ofdPaddingBottom, 0);
        mOffsetX = a.getDimensionPixelSize(R.styleable.OfdPressDrawable_ofdOffsetX, 0);
        mOffsetY = a.getDimensionPixelSize(R.styleable.OfdPressDrawable_ofdOffsetY, 0);
        a.recycle();
        mAlphaProgress = mAlphaFrom;
        mScaleProgress = mScaleFrom;
    }

    static TypedArray obtain(Resources r, @Nullable Resources.Theme theme, AttributeSet attrs, int[] styleable) {
        return theme != null ? theme.obtainStyledAttributes(attrs, styleable, 0, 0) : r.obtainAttributes(attrs, styleable);
    }

    public OfdPressDrawable setTint(int color, float alphaFrom, float alphaTo) {
        mTint = color;
        mAlphaFrom = alphaFrom;
        mAlphaTo = alphaTo;
        mAlphaProgress = alphaFrom;
        invalidateSelf();
        return this;
    }

    public OfdPressDrawable setRadius(float radius) {
        mRadius = radius;
        invalidateSelf();
        return this;
    }

    public OfdPressDrawable setPressScale(float from, float to) {
        mScaleFrom = from;
        mScaleTo = to;
        mScaleProgress = from;
        mScaleSpring = null;
        return this;
    }

    // ------------------------------------------------------------------ state

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    protected boolean onStateChange(@NonNull int[] state) {
        boolean enabled = false, pressed = false;
        for (int s : state) {
            if (s == android.R.attr.state_enabled) enabled = true;
            else if (s == android.R.attr.state_pressed) pressed = true;
        }
        boolean now = enabled && pressed;
        if (now == mPressed) return false;
        mPressed = now;
        if (now) toPress();
        else toNormal();
        return true;
    }

    /** Ends the fade and the scale at the current state, without animation. */
    @Override
    public void jumpToCurrentState() {
        if (mFade != null) mFade.cancel();
        mQuickRelease = false;
        mAlphaProgress = mPressed ? mAlphaTo : mAlphaFrom;
        if (mScaleSpring != null) {
            mScaleSpring.cancel();
            mScaleSpring = null; // its value holder keeps the old value: start the next one afresh
        }
        mScaleProgress = mPressed ? mScaleTo : mScaleFrom;
        invalidateSelf();
    }

    private boolean scales() {
        return Float.compare(mScaleTo, mScaleFrom) != 0;
    }

    private void toPress() {
        mQuickRelease = false;
        fadeTo(mAlphaTo, scales() ? 100 : 200);
        scaleTo(mScaleTo);
    }

    private void toNormal() {
        if (mFade != null && mFade.isRunning() && mFadingIn) {
            mQuickRelease = true; // finish the fade-in first, then fade out
        } else {
            fadeTo(mAlphaFrom, scales() ? 300 : 200);
        }
        scaleTo(mScaleFrom);
    }

    private void fadeTo(float target, long duration) {
        if (mFade != null) mFade.cancel();
        mFadingIn = target > mAlphaProgress;
        mFade = ValueAnimator.ofFloat(mAlphaProgress, target);
        mFade.setDuration(duration);
        mFade.setInterpolator(FADE_CURVE);
        mFade.addUpdateListener(a -> {
            mAlphaProgress = (float) a.getAnimatedValue();
            invalidateSelf();
        });
        mFade.addListener(new AnimatorListenerAdapter() {
            private boolean mCanceled;

            @Override
            public void onAnimationCancel(Animator animation) {
                mCanceled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!mCanceled && mQuickRelease) {
                    mQuickRelease = false;
                    fadeTo(mAlphaFrom, scales() ? 300 : 200);
                }
            }
        });
        mFade.start();
    }

    private void scaleTo(float target) {
        if (!scales()) return;
        if (mScaleSpring == null) {
            mScaleSpring = new SpringAnimation(new FloatValueHolder(mScaleProgress * UNIT))
                    .setSpring(new SpringForce(target * UNIT)
                            .setDampingRatio(OfdPress.DAMPING).setStiffness(OfdPress.STIFFNESS));
            mScaleSpring.addUpdateListener((a, value, v) -> {
                mScaleProgress = value / UNIT;
                invalidateSelf();
            });
        }
        mScaleSpring.getSpring().setFinalPosition(target * UNIT);
        mScaleSpring.start();
    }

    /** A highlight without a touch: 0 → 3 % in 350 ms, back to 0 in 500 ms starting at 700 ms. */
    public void flash() {
        if (mFlash != null) mFlash.cancel();
        ValueAnimator in = ValueAnimator.ofFloat(0f, 0.03f).setDuration(350);
        ValueAnimator out = ValueAnimator.ofFloat(0.03f, 0f).setDuration(500);
        out.setStartDelay(700);
        for (ValueAnimator a : new ValueAnimator[]{in, out}) {
            a.setInterpolator(FLASH_CURVE);
            a.addUpdateListener(v -> {
                mAlphaProgress = (float) v.getAnimatedValue();
                invalidateSelf();
            });
        }
        mFlash = new AnimatorSet();
        mFlash.playTogether(in, out);
        mFlash.start();
    }

    // ------------------------------------------------------------------ drawing

    /** The highlight's rectangle before scaling, inside the bounds. */
    protected void shapeBounds(Rect b, RectF out) {
        float cx, cy, w, h;
        if (mFullStyle) {
            boolean rtl = getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL;
            float left = b.left + (rtl ? mPadEnd : mPadStart) + mOffsetX;
            float right = b.right - (rtl ? mPadStart : mPadEnd) + mOffsetX;
            float top = b.top + mPadTop + mOffsetY;
            float bottom = b.bottom - mPadBottom + mOffsetY;
            out.set(left, top, right, bottom);
            return;
        }
        cx = b.exactCenterX() + mOffsetX;
        cy = b.exactCenterY() + mOffsetY;
        if (mSquare) {
            w = h = Math.min(b.width(), b.height());
        } else {
            w = h = mRadius * 2f;
        }
        out.set(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f);
    }

    /** Corner radii (8 values, as for Path.addRoundRect) of the highlight. */
    protected float[] radii() {
        float r = mRadius;
        return new float[]{r, r, r, r, r, r, r, r};
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        int alpha = Math.round(Color.alpha(mTint) * Math.max(0f, Math.min(1f, mAlphaProgress)) * mAlpha / 255f);
        if (alpha == 0) return;
        shapeBounds(getBounds(), mShape);
        float s = mScaleProgress;
        if (s != 1f) {
            float cx = mShape.centerX(), cy = mShape.centerY();
            float hw = mShape.width() * s / 2f, hh = mShape.height() * s / 2f;
            mShape.set(cx - hw, cy - hh, cx + hw, cy + hh);
        }
        mPaint.setColor(mTint);
        mPaint.setAlpha(alpha);
        mPath.reset();
        mPath.addRoundRect(mShape, radii(), Path.Direction.CW);
        canvas.drawPath(mPath, mPaint);
    }

    /** Drawn over the nearest ancestor, like a borderless ripple: the grown highlight is not clipped. */
    @Override
    public boolean isProjected() {
        return true;
    }

    @Override
    public int getAlpha() {
        return mAlpha;
    }

    @Nullable @Override
    public ColorFilter getColorFilter() {
        return mPaint.getColorFilter();
    }

    @Override
    public void setAlpha(int alpha) {
        mAlpha = alpha;
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
        mPaint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
