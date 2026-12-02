package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertEquals;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import org.junit.Test;

public class OfdSelectionIdentityTest {
    @Test public void standardAdapterUsesItsItemIdentity() {
        assertEquals(91L, OfdListSelection.selectionId(new Items(), 0));
    }

    @Test public void selectionIdentitySurvivesChangedRecyclerIdentity() {
        OfdSelectionState state = new OfdSelectionState();
        state.enabled = true;
        state.setSelected(OfdListSelection.selectionId(new WrappedItems(300L), 1), true);
        long restoredId = OfdListSelection.selectionId(new WrappedItems(600L), 1);
        state.reconcile(true, java.util.Collections.singleton(restoredId));
        assertEquals(java.util.Collections.singleton(7L), state.selected);
    }

    private static class Items extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override public int getItemCount() { return 2; }
        @Override public long getItemId(int position) { return position == 0 ? 91L : 7L; }
        @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            throw new AssertionError("Identity lookup must not inflate rows");
        }
        @Override public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {}
    }

    private static final class WrappedItems extends Items implements OfdRecyclerView.RowAdapter {
        private final long offset;
        WrappedItems(long offset) { this.offset = offset; }
        @Override public long getItemId(int position) { return offset + position; }
        @Override public long getSelectionId(int position, long itemId) { return super.getItemId(position); }
    }
}