package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.Layout;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;
import ru.neoncatrc.ofd.R;

/** A horizontally scrolling text tab strip. Assign a view ID to restore selection automatically. */
public class OfdTabLayout extends HorizontalScrollView {
    private final OfdTabStrip strip;
    private final OfdTabSelection selection = new OfdTabSelection();
    private OnTabSelectedListener listener;
    private int restored = -1;
    private final Runnable centerSelection = this::centerSelectedTab;

    public interface OnTabSelectedListener {
        void onTabSelected(@NonNull OfdTabLayout tabs, int position);
    }

    public OfdTabLayout(@NonNull Context context) { this(context, null); }

    public OfdTabLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setHorizontalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setHorizontalFadingEdgeEnabled(true);
        setFadingEdgeLength(dp(25));
        setFillViewport(true);
        strip = new OfdTabStrip(context);
        addView(strip, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
    }

    /** Label changes retain the index; only pending hierarchy restoration invokes the listener. */
    public void setTabs(@NonNull CharSequence... labels) {
        for (CharSequence label : labels) {
            if (TextUtils.isEmpty(label)) throw new IllegalArgumentException("Tab labels must be nonempty");
        }
        strip.removeAllViews();
        selection.replace(labels.length);
        boolean restoreSelection = restored >= 0 && labels.length > 0;
        if (restoreSelection) {
            selection.select(Math.min(restored, labels.length - 1));
            restored = -1;
        }
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView tab = new AppCompatTextView(getContext()) {
                @Override public CharSequence getAccessibilityClassName() {
                    return "android.app.ActionBar$Tab";
                }
                @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(info);
                    info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(
                            0, 1, index, 1, false, isSelected()));
                }
            };
            tab.setTextAppearance(R.style.TextAppearance_Ofd_Tab);
            tab.setText(labels[i]);
            tab.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            tab.setMaxLines(1);
            tab.setEllipsize(TextUtils.TruncateAt.END);
            int padding = dp(labels.length == 2 ? 42 : 17);
            tab.setMaxWidth(dp(180) + padding * 2);
            int min = labels.length == 3 ? 108 : labels.length == 4 ? 81 : labels.length == 5 ? 63 : 46;
            tab.setMinWidth(dp(min));
            // Centre the measured label box inside the full touch target. Text layout's
            // centre alignment rounds glyph advances independently of the box width.
            int labelWidth = (int) Math.ceil(Layout.getDesiredWidth(tab.getText(), tab.getPaint()));
            int spare = Math.max(0, tab.getMinWidth() - 2 * padding - labelWidth);
            int start = spare / 2;
            tab.setPaddingRelative(padding + start, 0, padding + spare - start, 0);
            tab.setFocusable(true);
            tab.setEnabled(isEnabled());
            tab.setOnClickListener(v -> setSelectedTab(index));
            tab.setOnKeyListener((v, key, event) -> moveWithKey(index, event));
            strip.addView(tab, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        }
        updateSelection();
        if (restoreSelection && listener != null) listener.onTabSelected(this, selection.selected);
    }

    /** Changes notify once; hierarchy restoration also notifies so content can be rebound. */
    public void setSelectedTab(int position) {
        if (!selection.select(position)) return;
        updateSelection();
        strip.getChildAt(position).sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED);
        if (listener != null) listener.onTabSelected(this, position);
    }

    public int getSelectedTab() { return selection.selected; }
    public int getTabCount() { return selection.count; }
    public void setOnTabSelectedListener(@Nullable OnTabSelectedListener listener) { this.listener = listener; }

    private boolean moveWithKey(int origin, KeyEvent event) {
        int key = event.getKeyCode();
        if (event.getAction() != KeyEvent.ACTION_DOWN || !isEnabled()) return false;
        if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
        boolean forward = (key == KeyEvent.KEYCODE_DPAD_RIGHT) != (getLayoutDirection() == LAYOUT_DIRECTION_RTL);
        int next = selection.adjacent(origin, forward);
        if (next == origin) return false;
        setSelectedTab(next);
        // The listener can replace or clear the strip before returning.
        View selected = strip.getChildAt(selection.selected);
        if (selected != null) selected.requestFocus();
        return true;
    }

    private void updateSelection() {
        for (int i = 0; i < strip.getChildCount(); i++) strip.getChildAt(i).setSelected(i == selection.selected);
        strip.setSelectedPosition(selection.selected);
        removeCallbacks(centerSelection);
        post(centerSelection);
    }

    private void centerSelectedTab() {
        View tab = strip.getChildAt(selection.selected);
        if (tab != null) smoothScrollTo(tab.getLeft() - (getWidth() - tab.getWidth()) / 2, 0);
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (strip != null) for (int i = 0; i < strip.getChildCount(); i++) strip.getChildAt(i).setEnabled(enabled);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int height = getResources().getDimensionPixelSize(R.dimen.ofd_tab_height);
        if (strip.getChildCount() != 0) {
            TextView label = (TextView) strip.getChildAt(0);
            int indicator = getResources().getDimensionPixelSize(R.dimen.ofd_tab_indicator_height);
            // Retain room for the underline below the centred label even at large font scales.
            android.graphics.Paint.FontMetricsInt font = label.getPaint().getFontMetricsInt();
            int textHeight = label.getIncludeFontPadding() ? font.bottom - font.top : font.descent - font.ascent;
            height = Math.max(height, textHeight + 2 * indicator);
        }
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(resolveSize(height, heightSpec), MeasureSpec.EXACTLY));
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        removeCallbacks(centerSelection);
        post(centerSelection);
    }

    @Override public void onRtlPropertiesChanged(int direction) {
        super.onRtlPropertiesChanged(direction);
        if (strip != null) {
            removeCallbacks(centerSelection);
            post(centerSelection);
        }
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setCollectionInfo(AccessibilityNodeInfo.CollectionInfo.obtain(1, selection.count, false,
                AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE));
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(centerSelection);
        super.onDetachedFromWindow();
    }

    @Override protected Parcelable onSaveInstanceState() {
        SavedState state = new SavedState(super.onSaveInstanceState());
        state.selected = restored >= 0 ? restored : selection.selected;
        return state;
    }

    @Override protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) { super.onRestoreInstanceState(state); return; }
        SavedState saved = (SavedState) state;
        super.onRestoreInstanceState(saved.getSuperState());
        restored = saved.selected;
        if (selection.count > 0 && restored >= 0) {
            selection.select(Math.min(restored, selection.count - 1));
            restored = -1;
            updateSelection();
            if (listener != null) listener.onTabSelected(this, selection.selected);
        }
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    public static class SavedState extends BaseSavedState {
        int selected;
        SavedState(Parcelable parent) { super(parent); }
        SavedState(Parcel source) { super(source); selected = source.readInt(); }
        @Override public void writeToParcel(Parcel out, int flags) { super.writeToParcel(out, flags); out.writeInt(selected); }
        public static final Creator<SavedState> CREATOR = new Creator<SavedState>() {
            @Override public SavedState createFromParcel(Parcel source) { return new SavedState(source); }
            @Override public SavedState[] newArray(int size) { return new SavedState[size]; }
        };
    }
}
