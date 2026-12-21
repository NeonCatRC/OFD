package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

import ru.neoncatrc.ofd.R;

/** A continuous or stepped slider. Values grow toward the end of the line, or upward. */
public class OfdSlider extends View {
    public static final int HORIZONTAL = 0;
    public static final int VERTICAL = 1;

    /** A zero step is continuous. Otherwise the steps must divide the interval evenly. */
    public static final class Range {
        public final float from;
        public final float to;
        public final float stepSize;
        private final int steps;

        public Range(float from, float to, float stepSize) {
            double span = (double) to - from;
            if (!(span > 0) || span > Float.MAX_VALUE || !Float.isFinite(stepSize) || stepSize < 0) {
                throw new IllegalArgumentException("Expected a finite increasing range and nonnegative step");
            }
            this.from = from;
            this.to = to;
            this.stepSize = stepSize;
            steps = stepSize == 0 ? 0 : (int) Math.rint(span / stepSize);
            if (stepSize != 0 && (steps < 1 || stepSize < Math.max(Math.ulp(from), Math.ulp(to))
                    || Math.abs(steps * (double) stepSize - span) > Math.ulp((float) span))) {
                throw new IllegalArgumentException("Step must divide the range into distinct values");
            }
        }

        /** Clamps to the interval and rounds a half-step toward the larger value. */
        public float snap(float value) {
            if (!Float.isFinite(value)) throw new IllegalArgumentException("Expected a finite value");
            if (value <= from || value >= to) return value <= from ? from : to;
            if (steps == 0) return value;
            int lower = (int) (fraction(value) * steps);
            float left = at(lower / (double) steps);
            // Compare in the caller's precision so decimal midpoints such as .35f round up.
            float middle = at((lower + .5) / steps);
            return value == left || value < middle ? left : at((lower + 1.0) / steps);
        }

        private double fraction(float value) {
            return ((double) value - from) / ((double) to - from);
        }

        private float at(double fraction) {
            if (fraction <= 0) return from;
            if (fraction >= 1) return to;
            return (float) (from + fraction * ((double) to - from));
        }

        private float increment(float value, int direction) {
            if (steps == 0) {
                float next = at(fraction(value) + direction / 100.0);
                if (next != value) return next;
                return Math.nextAfter(value, direction > 0 ? to : from);
            }
            long index = Math.round(fraction(value) * steps);
            return at((index + direction) / (double) steps);
        }
    }

    public interface OnChangeListener {
        default void onStartTrackingTouch(@NonNull OfdSlider slider) {}
        /** Touch changes preview a value. Keys and accessibility actions commit immediately. */
        void onValueChanged(@NonNull OfdSlider slider, float value, boolean fromUser);
        /** Cancellation restores the initial value before this callback. */
        default void onStopTrackingTouch(@NonNull OfdSlider slider, boolean canceled) {}
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float trackHeight;
    private final float thumbRadius;
    private final float thumbStroke;
    private final Drawable trackDrawable;
    private final float spotRadius;
    private final int activeColor;
    private final int trackColor;
    private final int thumbColor;
    private final int touchSlop;
    private Range range;
    private float value;
    private int orientation;
    private OnChangeListener listener;
    private int pointer = MotionEvent.INVALID_POINTER_ID;
    private float initialValue;
    private float down;
    private boolean dragged;

    public OfdSlider(@NonNull Context context) { this(context, null); }

    public OfdSlider(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdSliderStyle);
    }

    public OfdSlider(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_Slider);
    }

    public OfdSlider(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        Resources r = getResources();
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        spotRadius = r.getDimension(R.dimen.ofd_slider_spot_radius);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSlider, defStyleAttr, defStyleRes);
        try {
            range = new Range(a.getFloat(R.styleable.OfdSlider_ofdValueFrom, 0),
                    a.getFloat(R.styleable.OfdSlider_ofdValueTo, 100),
                    a.getFloat(R.styleable.OfdSlider_ofdStepSize, 0));
            value = range.snap(a.getFloat(R.styleable.OfdSlider_ofdValue, range.from));
            orientation = a.getInt(R.styleable.OfdSlider_android_orientation, HORIZONTAL);
            setEnabled(a.getBoolean(R.styleable.OfdSlider_android_enabled, true));
            activeColor = a.getColor(R.styleable.OfdSlider_ofdSliderActiveColor,
                    context.getColor(R.color.ofd_sys_color_primary_blue));
            trackColor = a.getColor(R.styleable.OfdSlider_ofdSliderTrackColor,
                    context.getColor(R.color.ofd_sys_color_outline));
            thumbColor = a.getColor(R.styleable.OfdSlider_ofdSliderThumbColor, activeColor);
            trackHeight = a.getDimension(R.styleable.OfdSlider_ofdSliderTrackHeight,
                    r.getDimension(R.dimen.ofd_slider_track_height));
            thumbRadius = a.getDimension(R.styleable.OfdSlider_ofdSliderThumbRadius,
                    r.getDimension(R.dimen.ofd_slider_thumb_radius));
            thumbStroke = a.getDimension(R.styleable.OfdSlider_ofdSliderThumbStrokeWidth, 0);
            Drawable track = a.getDrawable(R.styleable.OfdSlider_ofdSliderTrackDrawable);
            trackDrawable = track == null ? null : track.mutate();
            if (trackDrawable != null) {
                trackDrawable.setCallback(this);
                trackDrawable.setState(getDrawableState());
            }
        } finally {
            a.recycle();
        }
    }

    @NonNull public Range getRange() { return range; }
    public float getValue() { return value; }
    public int getOrientation() { return orientation; }
    public boolean isTrackingTouch() { return pointer != MotionEvent.INVALID_POINTER_ID; }

    public void setRange(float from, float to, float stepSize) {
        setRange(new Range(from, to, stepSize));
    }

    public void setRange(@NonNull Range range) {
        Objects.requireNonNull(range);
        finishTouch(true);
        this.range = range;
        change(range.snap(value), false);
        invalidate();
    }

    public void setValue(float value) {
        float snapped = range.snap(value);
        if (this.value == snapped) return;
        finishTouch(true);
        change(snapped, false);
    }

    public void setOrientation(int orientation) {
        if (this.orientation == orientation) return;
        if (orientation != HORIZONTAL && orientation != VERTICAL) {
            throw new IllegalArgumentException("Expected HORIZONTAL or VERTICAL");
        }
        finishTouch(true);
        this.orientation = orientation;
        requestLayout();
        invalidate();
    }

    public void setOnChangeListener(@Nullable OnChangeListener listener) {
        this.listener = listener;
    }

    private boolean change(float next, boolean fromUser) {
        if (next == value) return false;
        value = next;
        invalidate();
        if (listener != null) listener.onValueChanged(this, next, fromUser);
        if (next != value) return false;
        if (fromUser && range.steps > 0 && isHapticFeedbackEnabled()) {
            performHapticFeedback(Build.VERSION.SDK_INT >= 34
                    ? HapticFeedbackConstants.SEGMENT_TICK : HapticFeedbackConstants.CLOCK_TICK);
        }
        if (fromUser && !isTrackingTouch()) {
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
        }
        return true;
    }

    // Both drawing and gestures use the same inset and direction.
    private boolean vertical() { return orientation == VERTICAL; }
    private boolean reversed() { return vertical() || getLayoutDirection() == LAYOUT_DIRECTION_RTL; }
    // Both the pressed thumb and the round track cap must fit inside the padded bounds.
    private float inset() { return Math.max((thumbRadius + thumbStroke) * 1.5f, trackHeight / 2f); }
    private float start() { return (vertical() ? getPaddingTop() : getPaddingLeft()) + inset(); }
    private float end() {
        return (vertical() ? getHeight() - getPaddingBottom() : getWidth() - getPaddingRight()) - inset();
    }

    private float offset(float length) {
        float pos = (float) (range.fraction(value) * length);
        // Keep the filled cap and its contrasting thumb on the same pixel grid as a SeekBar.
        return trackDrawable == null && trackHeight > 2 * thumbRadius ? Math.min(length, Math.round(pos)) : pos;
    }

    /** Thumb centre in local pixels from the left (horizontal) or top (vertical), after layout. */
    public float getThumbPosition() {
        float length = end() - start();
        if (length <= 0) return (start() + end()) / 2;
        return reversed() ? end() - offset(length) : start() + offset(length);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int length = getResources().getDimensionPixelSize(R.dimen.ofd_slider_length);
        int size = Math.max(getResources().getDimensionPixelSize(R.dimen.ofd_slider_touch_size),
                (int) Math.ceil(Math.max(3 * (thumbRadius + thumbStroke), trackHeight)));
        int width = (vertical() ? size : length) + getPaddingLeft() + getPaddingRight();
        int height = (vertical() ? length : size) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSizeAndState(Math.max(width, getSuggestedMinimumWidth()), widthSpec, 0),
                resolveSizeAndState(Math.max(height, getSuggestedMinimumHeight()), heightSpec, 0));
    }

    @Override protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float length = end() - start();
        if (length <= 0) return;
        float x = (getWidth() + getPaddingLeft() - getPaddingRight()) / 2f;
        float y = (getHeight() + getPaddingTop() - getPaddingBottom()) / 2f;
        int save = canvas.save();
        canvas.translate(vertical() ? x : start(), vertical() ? end() : y);
        if (vertical()) canvas.rotate(-90);
        else if (reversed()) {
            canvas.translate(length, 0);
            canvas.scale(-1, 1);
        }
        float pos = offset(length);
        if (trackDrawable != null) {
            // Draw in the same logical axis as the thumb, including RTL and vertical mode.
            int height = Math.round(trackHeight);
            int layer = canvas.save();
            canvas.translate(-trackHeight / 2, -height / 2f);
            trackDrawable.setBounds(0, 0, Math.round(length + trackHeight), height);
            trackDrawable.draw(canvas);
            canvas.restoreToCount(layer);
        } else {
            paint.setStrokeWidth(trackHeight);
            paint.setStrokeCap(Paint.Cap.ROUND);
            color(trackColor);
            canvas.drawLine(0, 0, length, 0, paint);
            color(activeColor);
            // Some renderers skip zero-length lines. Keep the cap visible at minimum.
            if (pos == 0 && trackHeight > 2 * thumbRadius) canvas.drawCircle(0, 0, trackHeight / 2, paint);
            else canvas.drawLine(0, 0, pos, 0, paint);
        }
        // Avoid overlapping spots and an unbounded draw loop for dense ranges.
        if (range.steps > 1 && length / range.steps >= 4 * spotRadius) {
            for (int i = 0; i <= range.steps; i++) {
                float tick = length * i / range.steps;
                color(tick < pos ? trackColor : activeColor);
                canvas.drawCircle(tick, 0, spotRadius, paint);
            }
        }
        boolean engaged = isEnabled() && (isPressed() || isFocused());
        if (engaged) {
            color(thumbStroke > 0 ? activeColor : thumbColor);
            paint.setAlpha(54);
            canvas.drawCircle(pos, 0, (thumbRadius + thumbStroke) * 1.5f, paint);
        }
        float scale = isPressed() ? 1.15f : 1f;
        if (thumbStroke > 0) {
            color(activeColor);
            canvas.drawCircle(pos, 0, (thumbRadius + thumbStroke) * scale, paint);
        }
        color(thumbColor);
        canvas.drawCircle(pos, 0, thumbRadius * scale, paint);
        canvas.restoreToCount(save);
    }

    private void color(int color) {
        paint.setColor(color);
        if (!isEnabled()) paint.setAlpha(Math.round(paint.getAlpha() * .38f));
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (trackDrawable != null) trackDrawable.setState(getDrawableState());
        invalidate();
    }

    @Override protected boolean verifyDrawable(@NonNull Drawable who) {
        return who == trackDrawable || super.verifyDrawable(who);
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled) finishTouch(true);
    }

    @Override protected void onDetachedFromWindow() {
        finishTouch(true);
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility != VISIBLE && range != null) finishTouch(true);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        finishTouch(true);
    }

    @Override public boolean onTouchEvent(@NonNull MotionEvent event) {
        if (!isEnabled() || end() <= start()) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            finishTouch(true);
            pointer = event.getPointerId(0);
            initialValue = value;
            down = position(event, 0);
            dragged = false;
            setPressed(true);
            if (vertical() && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            if (listener != null) listener.onStartTrackingTouch(this);
        }
        if (!isTrackingTouch()) return false;
        int index = event.findPointerIndex(pointer);
        if (index < 0 || action == MotionEvent.ACTION_CANCEL
                || (action == MotionEvent.ACTION_POINTER_UP && event.getActionIndex() == index)) {
            finishTouch(true);
            return true;
        }
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
            float pos = position(event, index);
            if (!dragged && Math.abs(pos - down) > touchSlop) {
                dragged = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            double fraction = (pos - start()) / (end() - start());
            change(range.snap(range.at(reversed() ? 1 - fraction : fraction)), true);
            if (action == MotionEvent.ACTION_UP && isTrackingTouch()) {
                finishTouch(false);
                if (!dragged) performClick();
            }
        }
        return true;
    }

    private float position(MotionEvent event, int index) {
        return vertical() ? event.getY(index) : event.getX(index);
    }

    private void finishTouch(boolean canceled) {
        if (!isTrackingTouch()) return;
        pointer = MotionEvent.INVALID_POINTER_ID;
        setPressed(false);
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        if (canceled) change(initialValue, false);
        if (listener != null) listener.onStopTrackingTouch(this, canceled);
        if (!canceled && value != initialValue) sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
    }

    @Override public boolean performClick() {
        return super.performClick();
    }

    @Override public boolean onKeyDown(int keyCode, @NonNull KeyEvent event) {
        if (!isEnabled() || isTrackingTouch()) return false;
        int direction;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (vertical()) return false;
                direction = (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) != reversed() ? 1 : -1;
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (!vertical()) return false;
                direction = keyCode == KeyEvent.KEYCODE_DPAD_UP ? 1 : -1;
                break;
            case KeyEvent.KEYCODE_MOVE_HOME: return change(range.from, true);
            case KeyEvent.KEYCODE_MOVE_END: return change(range.to, true);
            case KeyEvent.KEYCODE_MINUS: direction = -1; break;
            case KeyEvent.KEYCODE_EQUALS:
            case KeyEvent.KEYCODE_PLUS: direction = 1; break;
            default: return super.onKeyDown(keyCode, event);
        }
        return change(range.increment(value, direction), true);
    }

    @Override public CharSequence getAccessibilityClassName() { return SeekBar.class.getName(); }

    @Override public void onInitializeAccessibilityNodeInfo(@NonNull AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, range.from, range.to, value));
        if (!isEnabled()) return;
        info.setScrollable(true);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
        if (value < range.to) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (value > range.from) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override public boolean performAccessibilityAction(int action, @Nullable Bundle args) {
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()) {
            if (!isEnabled() || isTrackingTouch() || args == null) return false;
            float requested = args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, Float.NaN);
            return Float.isFinite(requested) && change(range.snap(requested), true);
        }
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            int direction = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 1 : -1;
            return isEnabled() && !isTrackingTouch() && change(range.increment(value, direction), true);
        }
        return super.performAccessibilityAction(action, args);
    }

    @Override protected Parcelable onSaveInstanceState() {
        SavedState state = new SavedState(super.onSaveInstanceState());
        state.range = range;
        state.value = isTrackingTouch() ? initialValue : value;
        state.orientation = orientation;
        return state;
    }

    @Override protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }
        SavedState saved = (SavedState) state;
        super.onRestoreInstanceState(saved.getSuperState());
        setOrientation(saved.orientation);
        range = saved.range;
        change(saved.value, false);
        invalidate();
    }

    public static final class SavedState extends BaseSavedState {
        Range range;
        float value;
        int orientation;

        SavedState(Parcelable parent) { super(parent); }

        SavedState(Parcel in) {
            super(in);
            range = new Range(in.readFloat(), in.readFloat(), in.readFloat());
            value = in.readFloat();
            orientation = in.readInt();
        }

        @Override public void writeToParcel(@NonNull Parcel out, int flags) {
            super.writeToParcel(out, flags);
            out.writeFloat(range.from);
            out.writeFloat(range.to);
            out.writeFloat(range.stepSize);
            out.writeFloat(value);
            out.writeInt(orientation);
        }

        public static final Parcelable.Creator<SavedState> CREATOR = new Parcelable.Creator<SavedState>() {
            @Override public SavedState createFromParcel(Parcel in) { return new SavedState(in); }
            @Override public SavedState[] newArray(int size) { return new SavedState[size]; }
        };
    }
}
