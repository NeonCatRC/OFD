package ru.neoncatrc.ofd.widget;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.PathInterpolator;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;

/**
 * The Flyme 12 check box (spec: checkbox.md). The look is the style's drawable: a ring that turns into a
 * disc with a tick, the tick drawn by the drawable's own transition. This class moves the whole view.
 *
 * <p>Checking: the view fades out (150 ms) still showing the old state, then the drawable turns checked
 * and the view grows from 0.6 back to 1 with the alpha (230 ms). Unchecking switches at once. A progress
 * 0…1 (380 ms checking, 1…0 in 476 ms unchecking) goes to {@link OnCheckProgressListener}.
 *
 * <p>{@link #isChecked()} and the checked-change listener follow a request at once; only the drawable
 * lags. Activated is the list's "chosen" for a row indicator, applied as the Flyme library does (see
 * {@link #setActivated}).
 */
@SuppressLint("AppCompatCustomView")
public class OfdCheckBox extends CheckBox {
    static final int FADE_OUT_MS = 150;
    static final int GROW_MS = 230;
    static final int PROGRESS_CHECK_MS = 380;
    static final int PROGRESS_UNCHECK_MS = 476;
    static final int POP_MS = 40;
    static final float GROW_FROM = 0.6f;

    public interface OnCheckProgressListener {
        /** 0…1 while checking, 1…0 while unchecking */
        void onCheckProgress(@NonNull OfdCheckBox box, float progress);
    }

    private static final int[] CHECKED_STATE = {android.R.attr.state_checked};

    private final TimeInterpolator mFadeCurve = new PathInterpolator(0.051f, 0.012f, 0.1f, 1f);
    private final TimeInterpolator mProgressCurve = new PathInterpolator(0.2f, 0.0601f, 0.1f, 1f);
    private final TimeInterpolator mPopCurve = new PathInterpolator(0f, 0f, 0.1f, 1f);
    /** CompoundButton calls setChecked from its constructor, before the fields here are set. */
    private boolean mReady;
    private boolean mAnimationEnabled = true;
    private boolean mListIndicator;
    private int mUncheckedVisibility;
    /** what the drawable shows; isChecked() is the request */
    private boolean mShownChecked;
    /** the state the running motion lands on */
    private boolean mMotionChecked;
    private boolean mRequestedActivated;
    private OnCheckProgressListener mProgressListener;

    // the motion: fade out and progress together, the grow after the fade
    private AnimatorSet mMotion;
    private ObjectAnimator mFadeOut;
    private ObjectAnimator mGrow;
    private ValueAnimator mProgress;
    private ObjectAnimator mPop;

    public OfdCheckBox(@NonNull Context context) {
        this(context, null);
    }

    public OfdCheckBox(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdCheckBoxStyle);
    }

    public OfdCheckBox(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_CheckBox);
    }

    public OfdCheckBox(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdCheckBox, defStyleAttr, defStyleRes);
        mListIndicator = a.getBoolean(R.styleable.OfdCheckBox_ofdListIndicator, false);
        a.recycle();
        mUncheckedVisibility = getVisibility();
        mShownChecked = isChecked();
        mMotionChecked = mShownChecked;
        mRequestedActivated = isActivated();
        mReady = true;
    }

    // ------------------------------------------------------------------ public API

    /** Off: every change shows at once (the drawable's tick transition still runs). On by default. */
    public void setAnimationEnabled(boolean enabled) {
        mAnimationEnabled = enabled;
    }

    public boolean isAnimationEnabled() {
        return mAnimationEnabled;
    }

    /**
     * The visibility while unchecked, at first the one the view was created with. Unless it is
     * {@link #VISIBLE}, a check makes the view visible and an uncheck brings it back, with the motion only.
     */
    public void setUncheckedVisibility(int visibility) {
        if (visibility == VISIBLE || visibility == INVISIBLE || visibility == GONE) mUncheckedVisibility = visibility;
    }

    public void setOnCheckProgressListener(@Nullable OnCheckProgressListener l) {
        mProgressListener = l;
    }

    // ------------------------------------------------------------------ checked

    @Override
    public void setChecked(boolean checked) {
        setChecked(checked, mAnimationEnabled);
    }

    /** @param animate move the view; it moves only when attached and laid out */
    public void setChecked(boolean checked, boolean animate) {
        if (!mReady) {
            super.setChecked(checked);
            return;
        }
        if (checked == isChecked()) {
            if (!animate && isMoving()) endMotion();
            return;
        }
        super.setChecked(checked);
        // the listener may have changed it again; that call has done the rest
        if (isChecked() != checked) return;
        if (!animate || !isAttachedToWindow() || !isLaidOut()) {
            mMotionChecked = checked;
            endMotion();
            show(checked);
        } else if (!checked) {
            if (isMoving()) {
                mMotionChecked = false;
                show(false);
                endMotion();
            } else {
                startMotion(false, 0, 0, PROGRESS_UNCHECK_MS);
            }
        } else {
            // an uncheck still settling ends first
            if (isMoving()) endMotion();
            startMotion(true, FADE_OUT_MS, GROW_MS, PROGRESS_CHECK_MS);
        }
    }

    /** The drawable shows {@link #mShownChecked}, which lags behind the request while the view fades out. */
    @Override
    protected int[] onCreateDrawableState(int extraSpace) {
        int[] state = super.onCreateDrawableState(extraSpace + 1);
        if (!mReady || mShownChecked == isChecked()) return state;
        if (mShownChecked) return mergeDrawableStates(state, CHECKED_STATE);
        int j = 0;
        for (int s : state) if (s != android.R.attr.state_checked) state[j++] = s;
        while (j < state.length) state[j++] = 0;
        return state;
    }

    private void show(boolean checked) {
        if (mShownChecked == checked) return;
        mShownChecked = checked;
        refreshDrawableState();
    }

    // ------------------------------------------------------------------ activated

    /**
     * A row indicator gets activated from its row. Checked and staying checked: applied at once, with a
     * 40 ms pop from scale 0 when nothing moves. Not checked: switching on waits for the next check (its
     * fade-out end), switching off is at once. An uncheck under way applies it at its fade-out end.
     */
    @Override
    public void setActivated(boolean activated) {
        if (!mReady) {
            super.setActivated(activated);
            return;
        }
        mRequestedActivated = activated;
        if (!mAnimationEnabled) {
            super.setActivated(activated);
            return;
        }
        if (activated == isActivated()) return;
        boolean target = isChecked();
        if (!activated && !target && mShownChecked) return;
        if (mShownChecked && target) {
            super.setActivated(activated);
            if (!isMoving() && isAttachedToWindow() && isLaidOut()) pop();
            return;
        }
        if (activated) return;
        endMotion();
        super.setActivated(false);
    }

    private void pop() {
        if (mPop == null) {
            mPop = ObjectAnimator.ofPropertyValuesHolder(this,
                    PropertyValuesHolder.ofFloat(View.SCALE_X, 0f, 1f), PropertyValuesHolder.ofFloat(View.SCALE_Y, 0f, 1f));
            mPop.setDuration(POP_MS);
            mPop.setInterpolator(mPopCurve);
        }
        mPop.start();
    }

    // ------------------------------------------------------------------ motion

    private boolean isMoving() {
        return mMotion != null && (mMotion.isRunning() || mGrow.isRunning());
    }

    private void endMotion() {
        if (mMotion == null) return;
        mMotion.end();
        mGrow.end();
    }

    private void startMotion(boolean checked, int fadeMs, int growMs, int progressMs) {
        if (mMotion == null) createMotion();
        mMotionChecked = checked;
        mFadeOut.setDuration(fadeMs);
        mGrow.setDuration(growMs);
        mProgress.setDuration(progressMs);
        mMotion.start();
    }

    private void createMotion() {
        mFadeOut = ObjectAnimator.ofFloat(this, View.ALPHA, 1f, 0f);
        mFadeOut.setInterpolator(mFadeCurve);
        mFadeOut.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                show(mMotionChecked);
                OfdCheckBox.super.setActivated(mRequestedActivated);
                if (mUncheckedVisibility != VISIBLE) setVisibility(mMotionChecked ? VISIBLE : mUncheckedVisibility);
                mGrow.start();
            }
        });
        mGrow = ObjectAnimator.ofPropertyValuesHolder(this,
                PropertyValuesHolder.ofFloat(View.SCALE_X, GROW_FROM, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, GROW_FROM, 1f),
                PropertyValuesHolder.ofFloat(View.ALPHA, GROW_FROM, 1f));
        mGrow.setInterpolator(mFadeCurve);
        mProgress = ValueAnimator.ofFloat(0f, 1f);
        mProgress.setInterpolator(mProgressCurve);
        mProgress.addUpdateListener(a -> {
            if (mProgressListener == null) return;
            float p = (float) a.getAnimatedValue();
            mProgressListener.onCheckProgress(this, mMotionChecked ? p : 1f - p);
        });
        mProgress.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // the grow starts a frame after the fade ends, so its last frame is always cut
                if (mGrow.isRunning()) mGrow.end();
            }
        });
        mMotion = new AnimatorSet();
        mMotion.playTogether(mFadeOut, mProgress);
    }

    /** Taken off the window, the box lands where the motion was going. */
    @Override
    protected void onDetachedFromWindow() {
        endMotion();
        if (mPop != null) mPop.end();
        super.onDetachedFromWindow();
    }

    // ------------------------------------------------------------------ accessibility

    /** A row indicator reads chosen from activated, a plain box from checked. */
    @Override
    public void onInitializeAccessibilityEvent(AccessibilityEvent event) {
        super.onInitializeAccessibilityEvent(event);
        if (mListIndicator) event.setChecked(mRequestedActivated);
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (mListIndicator) info.setChecked(mRequestedActivated);
    }
}
