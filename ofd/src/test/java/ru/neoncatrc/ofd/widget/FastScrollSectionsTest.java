package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertEquals;

import android.view.ViewGroup;
import android.widget.SectionIndexer;
import androidx.recyclerview.widget.RecyclerView;
import org.junit.Test;

public class FastScrollSectionsTest {
    @Test public void repeatedStartsEmptySectionsAndGapsKeepOriginalNumbering() {
        FastScrollSections sections = new FastScrollSections();
        sections.update(new Groups());
        assertEquals(3, sections.size());
        assertEquals("C", sections.get(1).label);
        assertEquals(4, sections.get(1).position);
        assertEquals(2, sections.get(1).section);
        assertEquals(RecyclerView.NO_POSITION, sections.slotForSection(1));
        assertEquals(RecyclerView.NO_POSITION, sections.slotForSection(3));
        assertEquals(0, sections.slotForPosition(3));
        assertEquals(1, sections.slotForPosition(4));
        assertEquals(2, sections.slotForPosition(9));
    }

    private static final class Groups extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements SectionIndexer {
        private final int[] starts = {0, 4, 4, RecyclerView.NO_POSITION, 8};
        public Object[] getSections() { return new String[]{"A", "B", "C", "D", "E"}; }
        public int getPositionForSection(int section) { return starts[section]; }
        public int getSectionForPosition(int position) { return position < 4 ? 0 : position < 8 ? 2 : 4; }
        public int getItemCount() { return 10; }
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            throw new AssertionError("Indexing must not inflate rows");
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {}
    }
}
