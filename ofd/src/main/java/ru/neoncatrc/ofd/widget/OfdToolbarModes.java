package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import ru.neoncatrc.ofd.R;

/** Hosts mutually exclusive normal, search and selection headers around the same content view.
 * The caller owns filtering, selected item identities and action effects. Save/restore this host
 * alongside that data. Switching modes retains the query; finishing always returns to normal.
 */
public final class OfdToolbarModes extends LinearLayout {
    public enum Mode { NORMAL, SEARCH, SELECTION }
    public interface OnModeChangedListener { void onModeChanged(Mode mode); }
    private final OfdToolbar toolbar;
    private final View content;
    private final ViewGroup normal;
    @Nullable private final OfdLargeTitleLayout large;
    private final LinearLayout searchRow;
    private final OfdSearchView search;
    private final OfdSelectionBar selection;
    private final OfdSelectionActionBar actions;
    private Mode mode = Mode.NORMAL;
    @Nullable private OnModeChangedListener listener;

    public OfdToolbarModes(Context context, OfdToolbar toolbar, View content, boolean largeTitle) {
        super(context);
        if (toolbar.getParent() != null || content.getParent() != null) {
            throw new IllegalArgumentException("Toolbar and content must be unattached");
        }
        this.toolbar = toolbar;
        this.content = content;
        setOrientation(VERTICAL);
        setFocusableInTouchMode(true);
        large = largeTitle ? new OfdLargeTitleLayout(context) : null;
        if (large != null) normal = large;
        else {
            LinearLayout column = new LinearLayout(context);
            column.setOrientation(VERTICAL);
            normal = column;
        }
        normal.addView(toolbar, new ViewGroup.LayoutParams(-1, -2));
        attachNormalContent();
        addView(normal, new LayoutParams(-1, 0, 1));
        searchRow = new LinearLayout(context);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setMinimumHeight(getResources().getDimensionPixelSize(R.dimen.ofd_toolbar_height));
        int inset = getResources().getDimensionPixelSize(R.dimen.ofd_toolbar_inset);
        searchRow.setPaddingRelative(inset, 0, inset, 0);
        search = new OfdSearchView(context);
        searchRow.addView(search, new LayoutParams(0, -2, 1));
        TextView cancel = OfdSelectionBar.label(context, R.style.TextAppearance_Ofd_Toolbar_Menu);
        cancel.setText(R.string.ofd_selection_cancel);
        cancel.setMinHeight(getResources().getDimensionPixelSize(R.dimen.ofd_toolbar_height));
        cancel.setPaddingRelative(inset, 0, 0, 0);
        cancel.setOnClickListener(v -> finish());
        searchRow.addView(cancel);
        addView(searchRow, new LayoutParams(-1, -2));
        selection = new OfdSelectionBar(context);
        selection.setOnCancelClickListener(v -> finish());
        addView(selection, new LayoutParams(-1, -2));
        actions = new OfdSelectionActionBar(context);
        addView(actions, new LayoutParams(-1, -2));
        updateVisibility();
    }

    private void attachNormalContent() {
        normal.addView(content, large != null ? new ViewGroup.LayoutParams(-1, -1)
                : new LayoutParams(-1, 0, 1));
    }

    public OfdSearchView getSearchView() { return search; }
    public OfdSelectionBar getSelectionBar() { return selection; }
    public OfdSelectionActionBar getSelectionActionBar() { return actions; }
    @Nullable public OfdLargeTitleLayout getLargeTitleLayout() { return large; }
    public Mode getMode() { return mode; }
    public void setOnModeChangedListener(@Nullable OnModeChangedListener listener) { this.listener = listener; }
    public void startSearch() { setMode(Mode.SEARCH); search.getEditText().showIme(true); }
    public void startSelection() { setMode(Mode.SELECTION); }
    public void finish() { setMode(Mode.NORMAL); }

    private void setMode(Mode next) {
        if (next == mode) return;
        toolbar.hideOverflowMenu();
        search.getEditText().showIme(false);
        search.clearFocus();
        requestFocus();
        if (mode == Mode.NORMAL) {
            if (large != null) large.setCollapseOffset(large.getCollapseOffset());
            normal.removeView(content);
            addView(content, getChildCount() - 1, new LayoutParams(-1, 0, 1));
        } else if (next == Mode.NORMAL) {
            removeView(content);
            attachNormalContent();
        }
        mode = next;
        updateVisibility();
        if (listener != null) listener.onModeChanged(mode);
    }

    private void updateVisibility() {
        normal.setVisibility(mode == Mode.NORMAL ? VISIBLE : GONE);
        searchRow.setVisibility(mode == Mode.SEARCH ? VISIBLE : GONE);
        selection.setVisibility(mode == Mode.SELECTION ? VISIBLE : GONE);
        actions.setVisibility(mode == Mode.SELECTION ? VISIBLE : GONE);
    }

    /** First Back hides a visible IME; the following Back leaves the contextual mode. */
    public boolean onBackPressed() {
        if (mode == Mode.NORMAL) return false;
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(this);
        if (mode == Mode.SEARCH && insets != null && insets.isVisible(WindowInsetsCompat.Type.ime())) {
            search.getEditText().showIme(false);
        } else finish();
        return true;
    }

    public Bundle saveState() {
        Bundle state = new Bundle();
        state.putString("mode", mode.name());
        state.putString("query", search.getQuery().toString());
        if (large != null) state.putInt("offset", large.getCollapseOffset());
        return state;
    }

    /** Restore after attaching listeners and restoring the caller's rows/selection. Does not open IME. */
    public void restoreState(Bundle state) {
        search.setQuery(state.getString("query", ""));
        if (large != null) large.setCollapseOffset(state.getInt("offset"));
        setMode(Mode.valueOf(state.getString("mode", Mode.NORMAL.name())));
    }
}
