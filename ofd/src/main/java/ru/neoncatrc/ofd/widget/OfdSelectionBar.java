package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.widget.TextViewCompat;
import ru.neoncatrc.ofd.R;

/** Independent contextual title row. The caller owns selection and visibility. */
public class OfdSelectionBar extends LinearLayout {
    private final TextView cancel;
    private final TextView count;
    private final TextView selectAll;

    public OfdSelectionBar(Context context) { this(context, null); }

    public OfdSelectionBar(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        int inset = getResources().getDimensionPixelSize(R.dimen.ofd_selection_control_inset);
        int padding = getResources().getDimensionPixelSize(R.dimen.ofd_selection_control_padding);
        int gap = getResources().getDimensionPixelSize(R.dimen.ofd_selection_control_gap);
        int titlePadding = getResources().getDimensionPixelSize(R.dimen.ofd_selection_title_padding);
        setPaddingRelative(inset, 0, inset, 0);
        setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.ofd_toolbar_height));
        applySurface(this);
        cancel = label(context, R.style.TextAppearance_Ofd_Toolbar_Menu);
        cancel.setText(R.string.ofd_selection_cancel);
        cancel.setMinHeight(getResources().getDimensionPixelSize(R.dimen.ofd_selection_control_min_height));
        cancel.setPaddingRelative(padding, padding, padding, padding);
        LayoutParams cancelParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        cancelParams.setMarginEnd(gap);
        addView(cancel, cancelParams);
        count = label(context, R.style.TextAppearance_Ofd_Toolbar_Title);
        count.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        count.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        count.setPaddingRelative(titlePadding, 0, titlePadding, 0);
        addView(count, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        selectAll = label(context, R.style.TextAppearance_Ofd_Toolbar_Menu);
        selectAll.setMinHeight(cancel.getMinHeight());
        selectAll.setPaddingRelative(padding, padding, padding, padding);
        LayoutParams allParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        allParams.setMarginStart(gap);
        addView(selectAll, allParams);
        setSelection(0, 0);
    }

    public void setSelection(int selectedCount, int selectableCount) {
        if (selectedCount < 0 || selectableCount < selectedCount) {
            throw new IllegalArgumentException("Expected 0 <= selected <= selectable");
        }
        count.setText(getResources().getString(R.string.ofd_selection_count, selectedCount));
        selectAll.setText(selectableCount > 0 && selectedCount == selectableCount
                ? R.string.ofd_selection_none : R.string.ofd_selection_all);
        selectAll.setEnabled(selectableCount > 0);
    }

    public void setOnCancelClickListener(@Nullable OnClickListener listener) {
        cancel.setOnClickListener(listener);
    }

    public void setOnSelectAllClickListener(@Nullable OnClickListener listener) {
        selectAll.setOnClickListener(listener);
    }

    static TextView label(Context context, int appearance) {
        TextView view = new TextView(context);
        TextViewCompat.setTextAppearance(view, appearance);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine();
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    static void applySurface(android.view.View view) {
        TypedArray colors = view.getContext().obtainStyledAttributes(new int[]{R.attr.ofdColorSurface});
        view.setBackgroundColor(colors.getColor(0, view.getContext().getColor(R.color.ofd_sys_color_surface)));
        colors.recycle();
    }
}
