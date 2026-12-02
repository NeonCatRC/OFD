package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdPress;

/**
 * The Flyme 12 button (spec: button.md). The look is the style: {@code Widget.Ofd.Button} (the theme's
 * default, which a plain Button gets too), {@code .Tonal}, {@code .Outlined}, {@code .Large},
 * {@code .Large.Tonal}. This class adds the press: the button shrinks to 0.95 on a spring and the
 * state_pressed mask grows over its background ({@link OfdPress}).
 *
 * <p>The button feeds its own touches to the press, so the app's OnTouchListener stays free. Unlike
 * Flyme's, the press can be switched off, and a button disabled mid-press still comes back to rest.
 */
@SuppressLint("AppCompatCustomView")
public class OfdButton extends Button {
    private final OfdPress mPress;
    private boolean mPressAnimation;

    public OfdButton(@NonNull Context context) {
        this(context, null);
    }

    public OfdButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdButtonStyle);
    }

    public OfdButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_Button);
    }

    public OfdButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdButton, defStyleAttr, defStyleRes);
        mPressAnimation = a.getBoolean(R.styleable.OfdButton_ofdPressAnimation, true);
        a.recycle();
        mPress = OfdPress.forView(this, OfdPress.SCALE | OfdPress.MASK);
    }

    /** The shrink and the mask on touch; on by default. Switched off mid-press, the button comes back to rest. */
    public void setPressAnimationEnabled(boolean enabled) {
        if (mPressAnimation == enabled) return;
        mPressAnimation = enabled;
        if (!enabled) mPress.release();
    }

    public boolean isPressAnimationEnabled() {
        return mPressAnimation;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (mPressAnimation) mPress.onTouch(event);
        return super.onTouchEvent(event);
    }
}
