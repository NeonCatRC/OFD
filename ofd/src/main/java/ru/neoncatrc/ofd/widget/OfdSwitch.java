package ru.neoncatrc.ofd.widget;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.CompoundButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.system.FlymeHaptics;

/**
 * The Flyme 12 switch: a pill track and a round thumb that rides on a spring (spec: switch.md).
 *
 * <p>The state is the thumb position, 0 (off) to 1 (on). A spring of stiffness 570 moves it, damping
 * 0.81 towards on and 0.69 towards off, so the thumb overshoots the end a little; the position is
 * not clamped for drawing, only for the colours. The track colour mixes the off and on colours by the
 * position in gamma 2.2. A drag moves the thumb with the finger; on release it snaps to the end
 * without animation, as in Flyme.
 */
public class OfdSwitch extends CompoundButton {
    private static final float STIFFNESS = 570f;
    private static final float DAMPING_ON = 0.81f;
    private static final float DAMPING_OFF = 0.69f;
    private static final int[] ENABLED = {android.R.attr.state_enabled};
    private static final int[] DISABLED = {};
    private static final int TOUCH_IDLE = 0;
    private static final int TOUCH_DOWN = 1;
    private static final int TOUCH_DRAGGING = 2;

    private static final FloatPropertyCompat<OfdSwitch> POSITION = new FloatPropertyCompat<OfdSwitch>("thumbPosition") {
        @Override
        public float getValue(OfdSwitch s) {
            return s.mPosition;
        }

        @Override
        public void setValue(OfdSwitch s, float value) {
            s.setPosition(value);
        }
    };

    private final GradientDrawable mTrack = new GradientDrawable();
    private final GradientDrawable mThumb = new GradientDrawable();
    private final VelocityTracker mVelocity = VelocityTracker.obtain();
    private ColorStateList mTrackOff;
    private ColorStateList mTrackOn;
    private ColorStateList mThumbOff;
    private ColorStateList mThumbOn;
    private CharSequence mTextOn;
    private CharSequence mTextOff;
    private int mMinWidth;
    private int mTrackHeight;
    private int mThumbSize;
    private int mThumbMargin;
    private int mSwitchWidth;
    private int mSwitchHeight;
    private int mSwitchLeft;
    private int mSwitchTop;
    private int mSwitchRight;
    private int mSwitchBottom;
    private float mPosition;
    private int mThumbColor;
    private SpringAnimation mSpring;
    private int mTouchMode;
    private float mTouchX;
    private float mTouchY;
    private int mTouchSlop;
    private int mMinFlingVelocity;
    /** CompoundButton calls setChecked from its constructor, before the fields here are set. */
    private boolean mReady;

    public OfdSwitch(@NonNull Context context) {
        this(context, null);
    }

    public OfdSwitch(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdSwitchStyle);
    }

    public OfdSwitch(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_Switch);
    }

    public OfdSwitch(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        Resources r = getResources();
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSwitch, defStyleAttr, defStyleRes);
        mTrackOff = colors(context, a, R.styleable.OfdSwitch_ofdTrackOffColor, R.color.ofd_switch_track_off);
        mTrackOn = colors(context, a, R.styleable.OfdSwitch_ofdTrackOnColor, R.color.ofd_switch_track_on);
        mThumbOff = colors(context, a, R.styleable.OfdSwitch_ofdThumbOffColor, R.color.ofd_switch_thumb);
        mThumbOn = colors(context, a, R.styleable.OfdSwitch_ofdThumbOnColor, R.color.ofd_switch_thumb);
        mMinWidth = a.getDimensionPixelSize(R.styleable.OfdSwitch_ofdSwitchMinWidth, r.getDimensionPixelSize(R.dimen.ofd_switch_min_width));
        mTextOn = a.getText(R.styleable.OfdSwitch_android_textOn);
        mTextOff = a.getText(R.styleable.OfdSwitch_android_textOff);
        a.recycle();
        // rounding as in Flyme: thumb sizes truncated, the track as a <shape> rounds
        mTrackHeight = r.getDimensionPixelSize(R.dimen.ofd_switch_track_height);
        mTrack.setCornerRadius(r.getDimensionPixelSize(R.dimen.ofd_switch_track_radius));
        mThumbSize = r.getDimensionPixelOffset(R.dimen.ofd_switch_thumb_size);
        mThumbMargin = r.getDimensionPixelOffset(R.dimen.ofd_switch_thumb_margin);
        mThumb.setCornerRadius(r.getDimensionPixelOffset(R.dimen.ofd_switch_thumb_radius));
        ViewConfiguration vc = ViewConfiguration.get(context);
        mTouchSlop = vc.getScaledTouchSlop();
        mMinFlingVelocity = vc.getScaledMinimumFlingVelocity();
        mReady = true;
        setPosition(isChecked() ? 1f : 0f);
    }

    private static ColorStateList colors(Context c, TypedArray a, int index, int fallback) {
        ColorStateList list = a.getColorStateList(index);
        return list != null ? list : AppCompatResources.getColorStateList(c, fallback);
    }

    // ------------------------------------------------------------------ state

    @Override
    public void setChecked(boolean checked) {
        setChecked(checked, true);
    }

    /** @param animate ride the spring; it rides only when the view is attached and laid out */
    public void setChecked(boolean checked, boolean animate) {
        if (!mReady) {
            super.setChecked(checked);
            return;
        }
        animate &= ValueAnimator.areAnimatorsEnabled();
        if (isChecked() == checked) {
            if (!animate) cancelSpring();
            if (mSpring == null || !mSpring.isRunning()) setPosition(checked ? 1f : 0f);
            return;
        }
        super.setChecked(checked);
        // A listener can reject this change by setting the old value again.
        if (isChecked() != checked) return;
        if (animate && isAttachedToWindow() && getWidth() > 0 && getHeight() > 0) {
            animateTo(checked);
        } else {
            cancelSpring();
            setPosition(checked ? 1f : 0f);
        }
    }

    /** setChecked with the haptic tick when the state changes, as a touch does. */
    public void setCheckedWithHapticFeedback(boolean checked, boolean animate) {
        if (isChecked() != checked) FlymeHaptics.toggle(this, checked);
        setChecked(checked, animate);
    }

    @Override
    public void toggle() {
        setCheckedWithHapticFeedback(!isChecked(), true);
    }

    private void animateTo(boolean on) {
        cancelSpring();
        if (mSpring == null) {
            mSpring = new SpringAnimation(this, POSITION);
            mSpring.setMinimumVisibleChange(1f / 256);
        }
        mSpring.setSpring(new SpringForce(on ? 1f : 0f).setStiffness(STIFFNESS).setDampingRatio(on ? DAMPING_ON : DAMPING_OFF));
        mSpring.start();
    }

    private void cancelSpring() {
        if (mSpring != null && mSpring.isRunning()) mSpring.cancel();
    }

    private void setPosition(float position) {
        mPosition = position;
        float t = Math.max(0f, Math.min(1f, position));
        setThumbColor(mix(color(mThumbOff), color(mThumbOn), t));
        mTrack.setColor(mix(color(mTrackOff), color(mTrackOn), t));
        invalidate();
    }

    /**
     * The colour goes in twice, as fill and as an SRC_IN filter, as Flyme sets it: an opaque colour
     * stays as it is, a translucent one gets its alpha squared (the disabled thumb at night: 0.25 →
     * 0.0625, nearly invisible).
     */
    private void setThumbColor(int c) {
        if (c == mThumbColor && mThumb.getColorFilter() != null) return;
        mThumbColor = c;
        mThumb.setColor(c);
        mThumb.setColorFilter(new PorterDuffColorFilter(c, PorterDuff.Mode.SRC_IN));
    }

    private int color(ColorStateList list) {
        return list.getColorForState(isEnabled() ? ENABLED : DISABLED, list.getDefaultColor());
    }

    /** Mix of two ARGB colours in gamma 2.2; alpha mixes linearly. */
    static int mix(int from, int to, float t) {
        float a = (from >>> 24) / 255f;
        a += ((to >>> 24) / 255f - a) * t;
        return Math.round(a * 255f) << 24 | channel(from >> 16 & 0xff, to >> 16 & 0xff, t) << 16
                | channel(from >> 8 & 0xff, to >> 8 & 0xff, t) << 8 | channel(from & 0xff, to & 0xff, t);
    }

    private static int channel(int from, int to, float t) {
        float f = (float) Math.pow(from / 255f, 2.2);
        float linear = f + ((float) Math.pow(to / 255f, 2.2) - f) * t;
        return Math.round((float) Math.pow(linear, 1 / 2.2) * 255f);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (mReady) setPosition(mPosition);
    }

    @Override
    public void jumpDrawablesToCurrentState() {
        super.jumpDrawablesToCurrentState();
        if (mReady && mSpring != null && mSpring.isRunning()) {
            cancelSpring();
            setPosition(isChecked() ? 1f : 0f);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelSpring();
        mTouchMode = TOUCH_IDLE;
        mVelocity.clear();
        setPosition(isChecked() ? 1f : 0f);
        super.onDetachedFromWindow();
    }

    // ------------------------------------------------------------------ size and drawing

    private boolean isRtl() {
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    }

    private int thumbRange() {
        return mSwitchWidth - mThumbSize - 2 * mThumbMargin;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        mSwitchWidth = Math.max(mMinWidth, 2 * mThumbSize + 2 * mThumbMargin);
        mSwitchHeight = mTrackHeight;
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (getMeasuredHeight() < mSwitchHeight) setMeasuredDimension(getMeasuredWidthAndState(), mSwitchHeight);
    }

    @Override
    public int getCompoundPaddingLeft() {
        if (!isRtl()) return super.getCompoundPaddingLeft();
        return super.getCompoundPaddingLeft() + mSwitchWidth;
    }

    @Override
    public int getCompoundPaddingRight() {
        if (isRtl()) return super.getCompoundPaddingRight();
        return super.getCompoundPaddingRight() + mSwitchWidth;
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (isRtl()) {
            mSwitchLeft = getPaddingLeft();
            mSwitchRight = mSwitchLeft + mSwitchWidth;
        } else {
            mSwitchRight = getWidth() - getPaddingRight();
            mSwitchLeft = mSwitchRight - mSwitchWidth;
        }
        switch (getGravity() & Gravity.VERTICAL_GRAVITY_MASK) {
            case Gravity.CENTER_VERTICAL:
                mSwitchTop = (getPaddingTop() + getHeight() - getPaddingBottom()) / 2 - mSwitchHeight / 2;
                break;
            case Gravity.BOTTOM:
                mSwitchTop = getHeight() - getPaddingBottom() - mSwitchHeight;
                break;
            default:
                mSwitchTop = getPaddingTop();
        }
        mSwitchBottom = mSwitchTop + mSwitchHeight;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        mTrack.setBounds(mSwitchLeft, mSwitchTop, mSwitchRight, mSwitchBottom);
        mTrack.draw(canvas);
        int offset = (int) (mPosition * thumbRange() + 0.5f);
        int left = isRtl() ? mSwitchRight - offset - mThumbMargin - mThumbSize : mSwitchLeft + mThumbMargin + offset;
        int top = mSwitchTop + (mSwitchHeight - mThumbSize) / 2;
        mThumb.setBounds(left, top, left + mThumbSize, top + mThumbSize);
        mThumb.draw(canvas);
    }

    // ------------------------------------------------------------------ touch

    private boolean hitSwitch(float x, float y) {
        return x > mSwitchLeft && x < mSwitchRight && y > mSwitchTop && y < mSwitchBottom;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        mVelocity.addMovement(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (isEnabled() && hitSwitch(ev.getX(), ev.getY())) {
                    mTouchMode = TOUCH_DOWN;
                    mTouchX = ev.getX();
                    mTouchY = ev.getY();
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (mTouchMode == TOUCH_DOWN) {
                    float x = ev.getX(), y = ev.getY();
                    if (Math.abs(x - mTouchX) > mTouchSlop || Math.abs(y - mTouchY) > mTouchSlop) {
                        cancelSpring();
                        mTouchMode = TOUCH_DRAGGING;
                        getParent().requestDisallowInterceptTouchEvent(true);
                        mTouchX = x;
                        mTouchY = y;
                        return true;
                    }
                } else if (mTouchMode == TOUCH_DRAGGING) {
                    float x = ev.getX();
                    int range = thumbRange();
                    float d = range != 0 ? (x - mTouchX) / range : (x > mTouchX ? 1f : -1f);
                    if (isRtl()) d = -d;
                    float p = Math.max(0f, Math.min(1f, mPosition + d));
                    if (p != mPosition) {
                        mTouchX = x;
                        setPosition(p);
                    }
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (mTouchMode == TOUCH_DRAGGING) {
                    stopDrag(ev);
                    super.onTouchEvent(ev);
                    return true;
                }
                mTouchMode = TOUCH_IDLE;
                mVelocity.clear();
                break;
            default:
                break;
        }
        return super.onTouchEvent(ev);
    }

    /** The drag ends: a fling picks the side by its direction, else the nearer end; no animation. */
    private void stopDrag(MotionEvent ev) {
        mTouchMode = TOUCH_IDLE;
        boolean on;
        if (ev.getActionMasked() == MotionEvent.ACTION_UP && isEnabled()) {
            mVelocity.computeCurrentVelocity(1000);
            float vx = mVelocity.getXVelocity();
            on = Math.abs(vx) <= mMinFlingVelocity ? mPosition > 0.5f : (isRtl() ? vx < 0 : vx > 0);
        } else {
            on = isChecked();
        }
        mVelocity.clear();
        setCheckedWithHapticFeedback(on, false);
        // the drag is not a click: cancel the press the base class is tracking
        MotionEvent cancel = MotionEvent.obtain(ev);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.onTouchEvent(cancel);
        cancel.recycle();
    }

    // ------------------------------------------------------------------ accessibility

    @Override
    public CharSequence getAccessibilityClassName() {
        return "android.widget.Switch";
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        CharSequence state = isChecked() ? mTextOn : mTextOff;
        if (TextUtils.isEmpty(state)) return;
        CharSequence text = info.getText();
        info.setText(TextUtils.isEmpty(text) ? state : text + " " + state);
    }
}
