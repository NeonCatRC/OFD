package ru.neoncatrc.ofd.press;

import android.annotation.SuppressLint;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import ru.neoncatrc.ofd.R;

/**
 * Press of buttons and icons: the view shrinks on a spring while the finger is down.
 *
 * <p>The spring runs on a value 100 → 95 (scale × 100) through a {@link FloatValueHolder}, not on
 * SCALE_X: the end of the motion then matches the Flyme one to the frame. Such a spring stops and
 * jumps to the target when it is closer than 0.75 units, at about 87 % of the way and 0.2 s.
 *
 * <p>Effects on top of the scale, driven by the same spring, with p = (1 − scale) / 0.05 (0 at
 * rest, 1 fully pressed): {@link #MASK} lays the state_pressed colour over the view (its alpha × p),
 * {@link #ALPHA} fades the view to 1 − 0.4 p.
 */
public final class OfdPress {
    public static final int SCALE = 1;
    public static final int MASK = 2;
    public static final int ALPHA = 4;

    static final float DAMPING = 0.9f;
    static final float STIFFNESS = 250f;
    private static final float UNIT = 100f;
    private static final float SCALE_TO = 0.95f;

    private final View mView;
    private final int mEffects;
    private final int mMaskRgb;
    private final float mMaskAlpha;
    private final FloatValueHolder mValue = new FloatValueHolder(UNIT);
    private final SpringAnimation mSpring;
    private float mScaleTo = SCALE_TO;
    private boolean mOwnLayer;

    private OfdPress(View view, int effects) {
        mView = view;
        mEffects = effects;
        int pressed = ContextCompat.getColor(view.getContext(), R.color.ofd_sys_color_state_pressed);
        mMaskRgb = pressed | 0xff000000;
        mMaskAlpha = Color.alpha(pressed) / 255f;
        mSpring = new SpringAnimation(mValue)
                .setSpring(new SpringForce(UNIT).setDampingRatio(DAMPING).setStiffness(STIFFNESS));
        mSpring.addUpdateListener((anim, value, velocity) -> apply(value / UNIT));
        mSpring.addEndListener((anim, canceled, value, velocity) -> {
            if (mOwnLayer) {
                mView.setLayerType(View.LAYER_TYPE_NONE, null);
                mOwnLayer = false;
            }
        });
    }

    /** Follow the view's touches through an OnTouchListener (it never consumes them). */
    @SuppressLint("ClickableViewAccessibility")
    public static OfdPress attach(View view, int effects) {
        OfdPress p = new OfdPress(view, effects);
        view.setOnTouchListener((v, e) -> {
            p.onTouch(e);
            return false;
        });
        return p;
    }

    /** For widgets that feed their own touches in {@link #onTouch}. */
    public static OfdPress forView(View view, int effects) {
        return new OfdPress(view, effects);
    }

    public void setScaleTo(float scale) {
        mScaleTo = scale;
    }

    public void onTouch(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (mView.isEnabled()) animateTo(mScaleTo);
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            animateTo(1f);
        }
    }

    /** Back to rest, as when the finger lifts: for a view that stops following its touches mid-press. */
    public void release() {
        animateTo(1f);
    }

    private void animateTo(float scale) {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            // The setting can change with a press in flight or already settled.
            if (mSpring.isRunning() || mValue.getValue() != UNIT) {
                if (mSpring.isRunning()) mSpring.cancel();
                mValue.setValue(UNIT);
                mSpring.setStartVelocity(0f);
                apply(1f);
            }
            return;
        }
        if (mView.getLayerType() != View.LAYER_TYPE_HARDWARE) {
            mView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            mOwnLayer = true;
        }
        mSpring.getSpring().setFinalPosition(scale * UNIT);
        mSpring.start();
    }

    private void apply(float scale) {
        if ((mEffects & SCALE) != 0) {
            mView.setScaleX(scale);
            mView.setScaleY(scale);
        }
        float p = Math.max(0f, (1f - scale) / (1f - SCALE_TO));
        if ((mEffects & MASK) != 0) {
            int alpha = Math.round(Math.min(1f, mMaskAlpha * p) * 255f);
            PorterDuffColorFilter filter = alpha == 0 ? null
                    : new PorterDuffColorFilter((mMaskRgb & 0x00ffffff) | (alpha << 24), PorterDuff.Mode.SRC_ATOP);
            if (mView instanceof ImageView) {
                ((ImageView) mView).setColorFilter(filter);
            } else {
                Drawable bg = mView.getBackground();
                if (bg != null) bg.setColorFilter(filter);
            }
        }
        if ((mEffects & ALPHA) != 0) mView.setAlpha(Math.max(0f, 1f - 0.4f * p));
    }
}
