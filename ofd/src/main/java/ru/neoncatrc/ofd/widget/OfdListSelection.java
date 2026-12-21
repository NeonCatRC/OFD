package ru.neoncatrc.ofd.widget;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Opt-in contextual selection owned by an {@link OfdRecyclerView}. Call on the UI thread. */
public final class OfdListSelection {
    public interface OnSelectionChangedListener {
        void onSelectionChanged(OfdListSelection selection);
    }

    private final OfdRecyclerView list;
    private final OfdSelectionState state = new OfdSelectionState();
    private boolean notifying;
    private OnSelectionChangedListener listener;
    private Bundle pendingState;
    final OfdSelectionDrag drag;
    private final RecyclerView.AdapterDataObserver observer = new RecyclerView.AdapterDataObserver() {
        @Override public void onChanged() { dataChanged(); }
        @Override public void onItemRangeChanged(int start, int count) { dataChanged(); }
        @Override public void onItemRangeChanged(int start, int count, Object payload) { dataChanged(); }
        @Override public void onItemRangeInserted(int start, int count) { dataChanged(); }
        @Override public void onItemRangeRemoved(int start, int count) { dataChanged(); }
        @Override public void onItemRangeMoved(int from, int to, int count) { dataChanged(); }
        @Override public void onStateRestorationPolicyChanged() {
            if (pendingState != null) dataChanged();
        }
    };

    OfdListSelection(OfdRecyclerView list) {
        this.list = list;
        drag = new OfdSelectionDrag(list, this);
    }

    public void setEnabled(boolean value) {
        if (!value) pendingState = null;
        if (state.enabled == value) return;
        state.enabled = value;
        if (!value) {
            drag.cancel();
            state.finish();
            for (int i = 0; i < list.getChildCount(); i++) bind(list.getChildAt(i));
            changed();
        }
    }

    public boolean isEnabled() { return state.enabled; }
    public boolean isActive() { return state.active; }
    public int getSelectedCount() { return state.selected.size(); }

    public void setOnSelectionChangedListener(@Nullable OnSelectionChangedListener value) {
        listener = value;
    }

    /** Enters selection without selecting a row. An empty selection remains active until finish(). */
    public void start() {
        if (state.start()) changed();
    }

    public void finish() {
        pendingState = null;
        drag.cancel();
        if (state.finish()) changed();
    }

    public void clear() {
        pendingState = null;
        if (state.selected.isEmpty()) return;
        state.selected.clear();
        changed();
    }

    public boolean isItemSelected(int position) {
        return eligible(position) && state.selected.contains(key(position));
    }

    public void setItemSelected(int position, boolean value) {
        if (!state.enabled || !eligible(position)) return;
        pendingState = null;
        if (state.setSelected(key(position), value)) changed();
    }

    public void selectAll() {
        if (!state.enabled) return;
        pendingState = null;
        state.active = true;
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (adapter != null) {
            for (int p = 0; p < adapter.getItemCount(); p++) {
                if (eligible(p)) state.selected.add(key(p));
            }
        }
        changed();
    }

    /** A snapshot in current adapter order; callers may modify the returned list. */
    public List<Integer> getSelectedPositions() {
        List<Integer> positions = new ArrayList<>();
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (adapter != null) {
            for (int p = 0; p < adapter.getItemCount(); p++) {
                if (isItemSelected(p)) positions.add(p);
            }
        }
        return positions;
    }

    boolean eligible(int position) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (adapter == null || position < 0 || position >= adapter.getItemCount()) return false;
        if (adapter instanceof OfdRecyclerView.RowAdapter
                && !((OfdRecyclerView.RowAdapter) adapter).isEnabled(position)) return false;
        return true;
    }

    void applyDrag(java.util.Map<Integer, Boolean> changes) {
        boolean updated = false;
        for (java.util.Map.Entry<Integer, Boolean> change : changes.entrySet()) {
            if (eligible(change.getKey())) updated |= state.setSelected(key(change.getKey()), change.getValue());
        }
        if (updated) changed();
    }
    private long key(int position) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        return adapter.hasStableIds() ? selectionId(adapter, position) : position;
    }

    static long selectionId(RecyclerView.Adapter<?> adapter, int position) {
        long itemId = adapter.getItemId(position);
        return adapter instanceof OfdRecyclerView.RowAdapter
                ? ((OfdRecyclerView.RowAdapter) adapter).getSelectionId(position, itemId) : itemId;
    }

    boolean click(int position) {
        if (!state.active) return false;
        setItemSelected(position, !isItemSelected(position));
        return true;
    }

    boolean longClick(int position) {
        if (!state.enabled || !eligible(position)) return false;
        setItemSelected(position, true);
        return true;
    }

    void adapterChanged(RecyclerView.Adapter<?> oldAdapter) {
        if (oldAdapter != null) oldAdapter.unregisterAdapterDataObserver(observer);
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (adapter != null) adapter.registerAdapterDataObserver(observer);
        drag.cancel();
        if (state.finish()) changed();
        if (pendingState != null) dataChanged();
    }

    private void dataChanged() {
        // A delayed tap is tied to the old binding, even with selection disabled.
        drag.cancel();
        list.cancelSelectionInput();
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        if (pendingState != null) {
            if (adapter == null) return;
            RecyclerView.Adapter.StateRestorationPolicy policy = adapter.getStateRestorationPolicy();
            if (policy == RecyclerView.Adapter.StateRestorationPolicy.PREVENT
                    || (policy == RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
                    && adapter.getItemCount() == 0)) return;
            applySavedState(adapter, pendingState);
            pendingState = null;
        }
        if (!state.enabled) return;
        if (adapter == null || !adapter.hasStableIds()) state.reconcile(false, java.util.Collections.emptySet());
        else {
            Set<Long> valid = new HashSet<>();
            for (int p = 0; p < adapter.getItemCount(); p++) {
                if (eligible(p)) valid.add(key(p));
            }
            state.reconcile(true, valid);
        }
        changed();
    }

    @Nullable OfdCheckBox indicator(View row) {
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        return adapter instanceof OfdRecyclerView.RowAdapter
                ? ((OfdRecyclerView.RowAdapter) adapter).getSelectionIndicator(row) : null;
    }

    void bind(View row) {
        int position = list.getChildAdapterPosition(row);
        if (position == RecyclerView.NO_POSITION) return;
        boolean selectable = eligible(position);
        row.setActivated(state.active && isItemSelected(position));
        OfdCheckBox box = indicator(row);
        if (box == null) return;
        box.setClickable(false);
        box.setFocusable(false);
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        box.setChecked(state.active && selectable, false);
        box.setActivated(state.active && isItemSelected(position));
        box.setVisibility(state.active && selectable ? View.VISIBLE : View.GONE);
    }

    void bindChildren() {
        if (!state.enabled) return;
        for (int i = 0; i < list.getChildCount(); i++) bind(list.getChildAt(i));
    }

    private void changed() {
        bindChildren();
        if (listener != null && !notifying) {
            notifying = true;
            try { listener.onSelectionChanged(this); }
            finally { notifying = false; }
        }
    }

    Bundle save() {
        if (pendingState != null) return new Bundle(pendingState);
        Bundle bundle = new Bundle();
        bundle.putBoolean("enabled", state.enabled);
        bundle.putBoolean("active", state.active);
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        bundle.putBoolean("stable", adapter != null && adapter.hasStableIds());
        long[] ids = new long[state.selected.size()];
        int i = 0;
        for (long id : state.selected) ids[i++] = id;
        bundle.putLongArray("ids", ids);
        return bundle;
    }

    void restore(Bundle bundle) {
        pendingState = bundle;
        dataChanged();
    }

    private void applySavedState(RecyclerView.Adapter<?> adapter, Bundle bundle) {
        state.enabled = bundle.getBoolean("enabled");
        state.active = state.enabled && bundle.getBoolean("active");
        state.selected.clear();
        long[] ids = bundle.getLongArray("ids");
        if (state.active && adapter.hasStableIds() && bundle.getBoolean("stable") && ids != null) {
            for (long id : ids) state.selected.add(id);
        }
    }
}
