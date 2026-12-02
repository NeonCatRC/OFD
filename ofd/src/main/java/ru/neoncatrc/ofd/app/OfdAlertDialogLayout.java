package ru.neoncatrc.ofd.app;

import android.content.Context;
import android.content.res.Configuration;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;

import ru.neoncatrc.ofd.R;

/**
 * The alert dialog's card (spec: dialog.md, «Содержимое»): a column no taller than its maximum. Every
 * part but the content — the message or a list, or else the app's own view — is measured first, and
 * the content gets what is left and scrolls in it. With both a message and an own view, or neither,
 * the column measures as a plain one, as Flyme's does.
 */
public class OfdAlertDialogLayout extends LinearLayout {
    private int mMaxHeight = Integer.MAX_VALUE;

    public OfdAlertDialogLayout(@NonNull Context context) {
        super(context);
    }

    public OfdAlertDialogLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public void setMaxHeight(@Px int px) {
        mMaxHeight = px;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (!measureContentLast(widthMeasureSpec, heightMeasureSpec)) super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    private boolean measureContentLast(int widthSpec, int heightSpec) {
        View content = null;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int id = child.getId();
            if (child.getVisibility() != GONE && (id == R.id.ofd_alert_content || id == R.id.ofd_alert_custom_panel)) {
                if (content != null) return false;
                content = child;
            }
        }
        if (content == null) return false;
        int max = Math.min(mMaxHeight, MeasureSpec.getSize(heightSpec));
        int used = getPaddingTop() + getPaddingBottom();
        int left = max - used;
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int state = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE || child == content) continue;
            int height = child.getLayoutParams().height;
            if (height == ViewGroup.LayoutParams.MATCH_PARENT) {
                child.measure(widthSpec, MeasureSpec.makeMeasureSpec(left, MeasureSpec.EXACTLY));
            } else if (height == ViewGroup.LayoutParams.WRAP_CONTENT) {
                // in landscape the title and the buttons get no more than their own limits
                int limit = left;
                if (landscape && child.getId() == R.id.ofd_alert_top) {
                    limit = getResources().getDimensionPixelOffset(R.dimen.ofd_dialog_top_max_height_land);
                } else if (landscape && child.getId() == R.id.ofd_alert_buttons) {
                    limit = getResources().getDimensionPixelOffset(R.dimen.ofd_dialog_buttons_max_height_land);
                }
                child.measure(widthSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            } else {
                child.measure(widthSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            }
            used += child.getMeasuredHeight();
            state = combineMeasuredStates(state, child.getMeasuredState());
            left = max - used;
            if (left <= 0) return false;
        }
        content.measure(widthSpec, MeasureSpec.makeMeasureSpec(left, MeasureSpec.AT_MOST));
        if (content.getMeasuredHeight() > left) return false;
        used += content.getMeasuredHeight();
        state = combineMeasuredStates(state, content.getMeasuredState());
        int width = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != GONE) width = Math.max(width, child.getMeasuredWidth());
        }
        setMeasuredDimension(resolveSizeAndState(width + getPaddingLeft() + getPaddingRight(), widthSpec, state),
                resolveSizeAndState(used, heightSpec, 0));
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.EXACTLY) uniformWidth(heightSpec);
        return true;
    }

    /** Children as wide as the parent get its measured width, as LinearLayout does. */
    private void uniformWidth(int heightSpec) {
        int widthSpec = MeasureSpec.makeMeasureSpec(getMeasuredWidth(), MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            LayoutParams lp = (LayoutParams) child.getLayoutParams();
            if (lp.width != LayoutParams.MATCH_PARENT) continue;
            int height = lp.height;
            lp.height = child.getMeasuredHeight();
            measureChildWithMargins(child, widthSpec, 0, heightSpec, 0);
            lp.height = height;
        }
    }
}
