package ru.neoncatrc.ofd.widget;

import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.ArrayList;

public final class OfdHeaderFooterAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
        implements OfdRecyclerView.RowAdapter {
    private final RecyclerView.Adapter<?> content;
    private final ConcatAdapter combined;
    private int headerCount;
    private final List<StaticRow> headers = new ArrayList<>();
    private final List<StaticRow> footers = new ArrayList<>();

    public OfdHeaderFooterAdapter(RecyclerView.Adapter<?> content) {
        this.content = content;
        ConcatAdapter.Config config = new ConcatAdapter.Config.Builder()
                .setStableIdMode(content.hasStableIds() ? ConcatAdapter.Config.StableIdMode.ISOLATED_STABLE_IDS
                        : ConcatAdapter.Config.StableIdMode.NO_STABLE_IDS).build();
        combined = new ConcatAdapter(config, content);
        setHasStableIds(content.hasStableIds());
        setStateRestorationPolicy(combined.getStateRestorationPolicy());
        combined.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override public void onStateRestorationPolicyChanged() {
                setStateRestorationPolicy(combined.getStateRestorationPolicy());
            }
            @Override public void onChanged() { notifyDataSetChanged(); }
            @Override public void onItemRangeChanged(int start, int count, @Nullable Object payload) {
                notifyItemRangeChanged(start, count, payload);
            }
            @Override public void onItemRangeInserted(int start, int count) { notifyItemRangeInserted(start, count); }
            @Override public void onItemRangeRemoved(int start, int count) { notifyItemRangeRemoved(start, count); }
            @Override public void onItemRangeMoved(int from, int to, int count) {
                if (count == 1) notifyItemMoved(from, to); else notifyDataSetChanged();
            }
        });
    }

    public void addHeader(View view) {
        requireNewFixedView(view);
        StaticRow row = new StaticRow(view);
        int index = headerCount++;
        headers.add(row);
        combined.addAdapter(index, row);
    }

    public void addFooter(View view) {
        requireNewFixedView(view);
        StaticRow row = new StaticRow(view);
        footers.add(row);
        combined.addAdapter(row);
    }
    private void requireNewFixedView(View view) {
        if (isFixedView(view)) throw new IllegalArgumentException("View already added");
    }
    private boolean isFixedView(View view) {
        for (StaticRow row : headers) if (row.view == view) return true;
        for (StaticRow row : footers) if (row.view == view) return true;
        return false;
    }
    public boolean removeHeader(View view) { return removeFixed(view, headers, true); }
    public boolean removeFooter(View view) { return removeFixed(view, footers, false); }
    private boolean removeFixed(View view, List<StaticRow> rows, boolean header) {
        for (int i = 0; i < rows.size(); i++) {
            StaticRow row = rows.get(i);
            if (row.view == view) {
                if (header) headerCount--;
                combined.removeAdapter(row);
                rows.remove(i);
                return true;
            }
        }
        return false;
    }
    public int getHeaderCount() { return headerCount; }
    RecyclerView.Adapter<?> getContentAdapter() { return content; }

    /** Returns NO_POSITION for every header and footer. */
    public int toContentPosition(int position) {
        int index = position - headerCount;
        return index >= 0 && index < content.getItemCount() ? index : RecyclerView.NO_POSITION;
    }

    @Override public boolean isEnabled(int position) {
        int index = toContentPosition(position);
        return index != RecyclerView.NO_POSITION
                && (!(content instanceof OfdRecyclerView.RowAdapter)
                || ((OfdRecyclerView.RowAdapter) content).isEnabled(index));
    }

    @Override public OfdCheckBox getSelectionIndicator(View row) {
        return !isFixedView(row) && content instanceof OfdRecyclerView.RowAdapter
                ? ((OfdRecyclerView.RowAdapter) content).getSelectionIndicator(row) : null;
    }

    @Override public long getSelectionId(int position, long itemId) {
        int index = toContentPosition(position);
        if (index == RecyclerView.NO_POSITION) return RecyclerView.NO_ID;
        return OfdListSelection.selectionId(content, index);
    }

    @Override public int getItemCount() { return combined.getItemCount(); }
    @Override public long getItemId(int position) { return combined.getItemId(position); }
    @Override public int findRelativeAdapterPositionIn(@NonNull RecyclerView.Adapter<? extends RecyclerView.ViewHolder> adapter,
            @NonNull RecyclerView.ViewHolder holder, int localPosition) {
        return adapter == this ? localPosition : combined.findRelativeAdapterPositionIn(adapter, holder, localPosition);
    }
    @Override public int getItemViewType(int position) { return combined.getItemViewType(position); }
    @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return combined.onCreateViewHolder(parent, type);
    }
    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        combined.onBindViewHolder(holder, position);
    }
    @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position,
            @NonNull List<Object> payloads) { combined.onBindViewHolder(holder, position, payloads); }
    @Override public void onAttachedToRecyclerView(@NonNull RecyclerView view) { combined.onAttachedToRecyclerView(view); }
    @Override public void onDetachedFromRecyclerView(@NonNull RecyclerView view) { combined.onDetachedFromRecyclerView(view); }
    @Override public void onViewAttachedToWindow(@NonNull RecyclerView.ViewHolder holder) { combined.onViewAttachedToWindow(holder); }
    @Override public void onViewDetachedFromWindow(@NonNull RecyclerView.ViewHolder holder) { combined.onViewDetachedFromWindow(holder); }
    @Override public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) { combined.onViewRecycled(holder); }
    @Override public boolean onFailedToRecycleView(@NonNull RecyclerView.ViewHolder holder) {
        return combined.onFailedToRecycleView(holder);
    }

    private static final class StaticRow extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final View view;
        StaticRow(View view) {
            if (view.getParent() != null) throw new IllegalArgumentException("Header/footer already has a parent");
            this.view = view;
            setHasStableIds(true);
        }
        @Override public long getItemId(int position) { return 0; }
        @Override public int getItemCount() { return 1; }
        @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new RecyclerView.ViewHolder(view) {};
        }
        @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {}
    }
}
