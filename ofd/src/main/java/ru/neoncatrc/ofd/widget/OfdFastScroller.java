package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Objects;
import ru.neoncatrc.ofd.R;

/**
 * An end-aligned sibling of an OfdRecyclerView in a FrameLayout. Use wrap_content width and
 * match_parent height. The list owns scroll position, including hierarchy restoration.
 * Supports a vertical LinearLayoutManager in adapter order. INDEX reads android.widget.SectionIndexer
 * from the adapter underneath any OfdHeaderFooterAdapter wrappers. HANDLE works without sections.
 */
public class OfdFastScroller extends View {
    public enum Mode { INDEX, HANDLE }

    private final FastScrollSections sections = new FastScrollSections();
    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextView preview;
    private final int accent, onAccent, text;
    private final int width, inset, slotHeight, thumbSize, activeThumbSize, minLength, previewSize;
    private Mode mode;
    private OfdRecyclerView list;
    private RecyclerView.Adapter<?> observed;
    private boolean dirty = true;
    private boolean available;
    private int slot = RecyclerView.NO_POSITION;
    private float fraction;
    private int pointer = MotionEvent.INVALID_POINTER_ID;
    private float grabOffset;
    private float lastY;
    private int target = RecyclerView.NO_POSITION;
    private int targetOffset;
    private final Runnable jump = this::applyJump;
    private final Runnable sync = this::syncFromList;
    private final OnLayoutChangeListener layout = (v, l, t, r, b, oldL, oldT, oldR, oldB) -> syncFromList();
    private final OnAttachStateChangeListener attachment = new OnAttachStateChangeListener() {
        @Override public void onViewAttachedToWindow(View view) { syncFromList(); }
        @Override public void onViewDetachedFromWindow(View view) { releaseAdapter(); }
    };
    private final RecyclerView.OnScrollListener scroll = new RecyclerView.OnScrollListener() {
        @Override public void onScrolled(@NonNull RecyclerView view, int dx, int dy) { syncFromList(); }
    };
    private final RecyclerView.AdapterDataObserver data = new RecyclerView.AdapterDataObserver() {
        @Override public void onChanged() { resetIndex(); }
        @Override public void onItemRangeChanged(int start, int count) { resetIndex(); }
        @Override public void onItemRangeInserted(int start, int count) { resetIndex(); }
        @Override public void onItemRangeRemoved(int start, int count) { resetIndex(); }
        @Override public void onItemRangeMoved(int from, int to, int count) { resetIndex(); }
    };

    public OfdFastScroller(@NonNull Context context) { this(context, null); }
    public OfdFastScroller(@NonNull Context context, @Nullable AttributeSet attrs) { this(context, attrs, 0); }
    public OfdFastScroller(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdFastScroller, defStyleAttr, 0);
        mode = a.getInt(R.styleable.OfdFastScroller_ofdFastScrollMode, 0) == 1 ? Mode.HANDLE : Mode.INDEX;
        accent = a.getColor(R.styleable.OfdFastScroller_ofdColorPrimary, context.getColor(R.color.ofd_sys_color_primary_blue));
        onAccent = a.getColor(R.styleable.OfdFastScroller_ofdColorOnPrimary, context.getColor(R.color.ofd_sys_color_on_primary_blue));
        text = a.getColor(R.styleable.OfdFastScroller_ofdColorOnSurfaceVariant, context.getColor(R.color.ofd_sys_color_on_surface_variant));
        a.recycle();
        width = dimen(R.dimen.ofd_fast_scroll_width);
        inset = dimen(R.dimen.ofd_fast_scroll_inset);
        thumbSize = dimen(R.dimen.ofd_fast_scroll_thumb);
        activeThumbSize = dimen(R.dimen.ofd_fast_scroll_thumb_active);
        minLength = dimen(R.dimen.ofd_fast_scroll_thumb_min_length);
        previewSize = dimen(R.dimen.ofd_fast_scroll_preview);
        paint.setTextSize(getResources().getDimension(R.dimen.ofd_fast_scroll_letter));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create(context.getString(R.string.ofd_sys_typescale_font_medium), Typeface.NORMAL));
        slotHeight = Math.max(dimen(R.dimen.ofd_fast_scroll_slot), (int) Math.ceil(paint.getFontSpacing()));
        preview = new TextView(context);
        preview.setGravity(Gravity.CENTER);
        preview.setTypeface(paint.getTypeface());
        preview.setTextColor(onAccent);
        preview.setMaxLines(1);
        preview.setEllipsize(TextUtils.TruncateAt.END);
        preview.setPadding(inset, 0, inset, 0);
        preview.setAutoSizeTextTypeUniformWithConfiguration(12, 32, 1, TypedValue.COMPLEX_UNIT_SP);
        preview.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable bubble = new GradientDrawable();
        bubble.setShape(GradientDrawable.OVAL);
        bubble.setColor(accent);
        preview.setBackground(bubble);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private int dimen(int id) { return getResources().getDimensionPixelSize(id); }

    /** Passing null releases the list and any in-flight gesture. */
    public void attachToRecyclerView(@Nullable OfdRecyclerView view) {
        if (list == view) return;
        unbind();
        list = view;
        if (isAttachedToWindow()) bind();
    }

    public void setMode(@NonNull Mode mode) {
        if (mode == this.mode) return;
        this.mode = Objects.requireNonNull(mode);
        resetIndex();
        syncFromList();
    }

    @NonNull public Mode getMode() { return mode; }

    /** Original SectionIndexer section number, or NO_POSITION when the index is unavailable. */
    public int getCurrentSection() {
        return mode == Mode.INDEX && slot >= 0 ? sections.get(slot).section : RecyclerView.NO_POSITION;
    }

    /** Returns false for empty or unknown sections. */
    public boolean scrollToSection(int section) {
        if (mode != Mode.INDEX || !ready()) return false;
        int next = sections.slotForSection(section);
        return next >= 0 && select(next);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        bind();
    }

    @Override protected void onDetachedFromWindow() {
        unbind();
        super.onDetachedFromWindow();
    }

    private void bind() {
        if (list == null) return;
        list.addOnAttachStateChangeListener(attachment);
        list.addOnLayoutChangeListener(layout);
        list.addOnScrollListener(scroll);
        syncFromList();
    }

    private void unbind() {
        if (list == null) return;
        list.removeOnAttachStateChangeListener(attachment);
        list.removeOnLayoutChangeListener(layout);
        list.removeOnScrollListener(scroll);
        releaseAdapter();
    }

    private void releaseAdapter() {
        if (observed != null) observed.unregisterAdapterDataObserver(data);
        observed = null;
        resetIndex();
        removeCallbacks(sync);
        available = false;
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void resetIndex() {
        finishDrag();
        removeCallbacks(jump);
        target = RecyclerView.NO_POSITION;
        dirty = true;
        slot = RecyclerView.NO_POSITION;
        fraction = 0;
        invalidate();
        removeCallbacks(sync);
        if (isAttachedToWindow()) postOnAnimation(sync);
    }

    private LinearLayoutManager manager() {
        if (list == null || !(list.getLayoutManager() instanceof LinearLayoutManager)) return null;
        LinearLayoutManager lm = (LinearLayoutManager) list.getLayoutManager();
        return lm.getOrientation() == RecyclerView.VERTICAL && !lm.getReverseLayout() ? lm : null;
    }

    private void syncFromList() {
        if (list == null || !isAttachedToWindow() || !list.isAttachedToWindow()) return;
        if (list.getAdapter() != observed) {
            if (observed != null) observed.unregisterAdapterDataObserver(data);
            observed = list.getAdapter();
            if (observed != null) observed.registerAdapterDataObserver(data);
            resetIndex();
        }
        if (dirty) {
            sections.update(mode == Mode.INDEX ? observed : null);
            dirty = false;
        }
        LinearLayoutManager lm = manager();
        boolean scrollable = observed != null && observed.getItemCount() > 0 && lm != null
                && (list.canScrollVertically(-1) || list.canScrollVertically(1))
                && (mode == Mode.HANDLE || sections.size() > 0);
        if (available != scrollable) {
            available = scrollable;
            setFocusable(available);
            setImportantForAccessibility(available ? IMPORTANT_FOR_ACCESSIBILITY_YES : IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        if (!available) {
            finishDrag();
            slot = RecyclerView.NO_POSITION;
        } else if (!dragging() && target == RecyclerView.NO_POSITION) {
            boolean end = !list.canScrollVertically(1);
            if (mode == Mode.INDEX) {
                slot = end ? sections.size() - 1 : sections.slotForPosition(lm.findFirstVisibleItemPosition());
            } else {
                int travel = list.computeVerticalScrollRange() - list.computeVerticalScrollExtent();
                fraction = end ? 1f : clamp(list.computeVerticalScrollOffset() / (float) Math.max(1, travel));
            }
        }
        invalidate();
    }

    private boolean ready() {
        return isEnabled() && available && !dirty && manager() != null && observed == list.getAdapter()
                && list.isShown() && isShown() && list.isEnabled() && !list.isLayoutSuppressed()
                && (mode == Mode.HANDLE || slot >= 0);
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled && preview != null) resetIndex();
    }

    @Override protected void onVisibilityChanged(@NonNull View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility != VISIBLE && preview != null && (dragging() || target >= 0)) resetIndex();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(resolveSize(width, widthSpec), resolveSize(MeasureSpec.getSize(heightSpec), heightSpec));
    }

    private float track() { return Math.max(0, getHeight() - inset * 2); }
    private float spacing() { return Math.min(slotHeight, track() / Math.max(1, sections.size())); }
    private float firstY() { return (getHeight() - spacing() * sections.size()) / 2f; }
    private float thumbLength() {
        float portion = list.computeVerticalScrollExtent() / (float) Math.max(1, list.computeVerticalScrollRange());
        return Math.min(track(), Math.max(minLength, portion * track()));
    }

    @Override protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (!ready() || track() <= 0) return;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        float center = rtl ? getWidth() * .4f : getWidth() * .6f;
        boolean active = dragging() || isFocused();
        if (mode == Mode.HANDLE) {
            float height = thumbLength();
            float top = inset + fraction * (track() - height);
            float radius = (active ? activeThumbSize : thumbSize) / 2f;
            float x = rtl ? inset + radius : getWidth() - inset - radius;
            paint.setColor(active ? accent : text);
            canvas.drawRoundRect(x - radius, top, x + radius, top + height, radius, radius, paint);
            return;
        }
        if (slot < 0) return;
        float step = spacing();
        float start = firstY() + step / 2;
        float selectedY = start + step * slot;
        float radius = Math.min(Math.max(step, paint.getFontSpacing()) / 2f, getWidth() * .38f);
        selectedY = Math.max(radius, Math.min(getHeight() - radius, selectedY));
        if (active) {
            paint.setColor(accent);
            paint.setAlpha(30);
            canvas.drawRoundRect(center - radius, firstY(), center + radius, getHeight() - firstY(),
                    radius, radius, paint);
        }
        // Keep all sections touchable on a short rail while thinning the visible labels.
        int stride = Math.max(1, (int) Math.ceil(paint.getFontSpacing() / step));
        for (int i = 0; i < sections.size(); i += stride) {
            float y = start + step * i;
            if (i != slot && Math.abs(y - selectedY) >= radius + paint.getFontSpacing() / 2) {
                drawLabel(canvas, i, center, y, text, getWidth() * .76f);
            }
        }
        paint.setColor(accent);
        canvas.drawCircle(center, selectedY, radius, paint);
        drawLabel(canvas, slot, center, selectedY, onAccent, radius * 2);
    }

    private void drawLabel(Canvas canvas, int index, float x, float y, int color, float maxWidth) {
        paint.setColor(color);
        String label = sections.get(index).label;
        if (paint.measureText(label) > maxWidth) {
            label = TextUtils.ellipsize(label, paint, maxWidth, TextUtils.TruncateAt.END).toString();
        }
        canvas.drawText(label, x, y - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private static float clamp(float value) { return Math.max(0f, Math.min(1f, value)); }
    private boolean dragging() { return pointer != MotionEvent.INVALID_POINTER_ID; }

    @SuppressLint("ClickableViewAccessibility") // Adjustable range with equivalent accessibility actions below.
    @Override public boolean onTouchEvent(@NonNull MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            syncFromList();
            float y = event.getY();
            if (!ready() || track() <= 0 || (mode == Mode.INDEX && (y < firstY() || y > getHeight() - firstY()))) {
                return false;
            }
            pointer = event.getPointerId(0);
            getParent().requestDisallowInterceptTouchEvent(true);
            setPressed(true);
            grabOffset = 0;
            lastY = Float.NaN;
            if (mode == Mode.HANDLE) {
                float height = thumbLength();
                float center = inset + height / 2 + fraction * (track() - height);
                if (Math.abs(y - center) <= height / 2) {
                    // Grabbing a stationary thumb should not jump on variable-height rows.
                    grabOffset = y - center;
                    lastY = y;
                    list.beginFastScroll();
                    invalidate();
                }
            }
        }
        if (!dragging()) return false;
        int index = event.findPointerIndex(pointer);
        if (!ready() || index < 0 || action == MotionEvent.ACTION_CANCEL
                || (action == MotionEvent.ACTION_POINTER_UP && index == event.getActionIndex())) {
            resetIndex();
            return true;
        }
        if ((action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE
                || action == MotionEvent.ACTION_UP) && lastY != event.getY(index)) {
            float y = event.getY(index);
            lastY = y;
            if (mode == Mode.INDEX) {
                int next = Math.max(0, Math.min(sections.size() - 1, (int) ((y - firstY()) / spacing())));
                boolean changed = next != slot;
                if (changed || action == MotionEvent.ACTION_DOWN) select(next);
                if (changed) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                if (action != MotionEvent.ACTION_UP) showPreview(y);
            } else {
                float height = thumbLength();
                float travel = track() - height;
                seek(clamp(travel > 0 ? (y - inset - height / 2 - grabOffset) / travel : y / getHeight()));
            }
        }
        if (action == MotionEvent.ACTION_UP) finishDrag();
        return true;
    }

    private void showPreview(float y) {
        if (!dragging() || slot < 0) return;
        int size = Math.min(previewSize, Math.min(list.getWidth() - getWidth(), list.getHeight()));
        if (size <= 0) return;
        String label = sections.get(slot).label;
        if (!TextUtils.equals(label, preview.getText())) preview.setText(label);
        if (preview.getParent() == null) list.getOverlay().add(preview);
        int spec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
        preview.measure(spec, spec);
        int x = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? getWidth() : list.getWidth() - getWidth() - size;
        int top = Math.max(0, Math.min(list.getHeight() - size, Math.round(y - size / 2f)));
        preview.layout(x, top, x + size, top + size);
    }

    private void finishDrag() {
        if (!dragging()) return;
        pointer = MotionEvent.INVALID_POINTER_ID;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        if (preview.getParent() != null) list.getOverlay().remove(preview);
        setPressed(false);
        invalidate();
    }

    private boolean select(int index) {
        slot = index;
        return enqueue(sections.get(slot).position, 0);
    }

    private boolean seek(float progress) {
        fraction = progress;
        int range = Math.max(1, list.computeVerticalScrollRange());
        int count = observed.getItemCount();
        float row = progress * count * Math.max(0, 1f - list.computeVerticalScrollExtent() / (float) range);
        if (!manager().isSmoothScrollbarEnabled()) row = Math.round(row);
        int position = progress == 1f ? count - 1 : Math.max(0, Math.min(count - 1, (int) row));
        int offset = progress == 1f ? 0 : -Math.round((row - position) * range / count);
        return enqueue(position, offset);
    }

    // Coalesce moves in one frame. A notification from the adapter cancels the queued jump.
    private boolean enqueue(int position, int offset) {
        list.beginFastScroll();
        if (!ready()) return false;
        if (target == RecyclerView.NO_POSITION) postOnAnimation(jump);
        target = position;
        targetOffset = offset;
        invalidate();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
        return true;
    }

    private void applyJump() {
        int position = target;
        target = RecyclerView.NO_POSITION;
        if (ready() && position >= 0 && position < observed.getItemCount()) {
            manager().scrollToPositionWithOffset(position, targetOffset);
        }
    }

    private int maximum() { return mode == Mode.INDEX ? sections.size() - 1 : 100; }
    private int current() { return mode == Mode.INDEX ? slot : Math.round(fraction * 100); }

    private boolean adjust(int progress) {
        int next = Math.max(0, Math.min(maximum(), progress));
        if (next == current()) return false;
        return mode == Mode.INDEX ? select(next) : seek(next / 100f);
    }

    @Override public boolean onKeyDown(int keyCode, @NonNull KeyEvent event) {
        if (ready()) {
            int step = mode == Mode.INDEX ? 1 : 5;
            switch (keyCode) {
                case KeyEvent.KEYCODE_DPAD_DOWN: return adjust(current() + step);
                case KeyEvent.KEYCODE_DPAD_UP: return adjust(current() - step);
                case KeyEvent.KEYCODE_MOVE_HOME: return adjust(0);
                case KeyEvent.KEYCODE_MOVE_END: return adjust(maximum());
                default: break;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override public CharSequence getAccessibilityClassName() { return SeekBar.class.getName(); }

    @Override public void onInitializeAccessibilityNodeInfo(@NonNull AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (!ready()) return;
        info.setContentDescription(mode == Mode.INDEX
                ? getResources().getString(R.string.ofd_fast_scroll_section, sections.get(slot).label)
                : getResources().getString(R.string.ofd_fast_scroll_position, current()));
        info.setScrollable(maximum() > 0);
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, 0, maximum(), current()));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
        if (current() > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        if (current() < maximum()) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
    }

    @Override public boolean performAccessibilityAction(int action, @Nullable Bundle args) {
        if (ready()) {
            int step = mode == Mode.INDEX ? 1 : 5;
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return adjust(current() + step);
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return adjust(current() - step);
            if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId() && args != null) {
                float value = args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, Float.NaN);
                return Float.isFinite(value) && adjust(Math.round(value));
            }
        }
        return super.performAccessibilityAction(action, args);
    }
}
