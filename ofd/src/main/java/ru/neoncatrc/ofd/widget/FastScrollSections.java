package ru.neoncatrc.ofd.widget;

import android.widget.SectionIndexer;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

/** A snapshot in adapter coordinates. Section numbers stay in the indexer's original numbering. */
final class FastScrollSections {
    static final class Entry {
        final int section;
        final int position;
        final String label;

        Entry(int section, int position, String label) {
            this.section = section;
            this.position = position;
            this.label = label;
        }
    }

    private final ArrayList<Entry> entries = new ArrayList<>();

    void update(RecyclerView.Adapter<?> adapter) {
        entries.clear();
        int offset = 0;
        while (adapter instanceof OfdHeaderFooterAdapter) {
            OfdHeaderFooterAdapter wrapper = (OfdHeaderFooterAdapter) adapter;
            offset += wrapper.getHeaderCount();
            adapter = wrapper.getContentAdapter();
        }
        if (!(adapter instanceof SectionIndexer) || adapter.getItemCount() == 0) return;
        SectionIndexer index = (SectionIndexer) adapter;
        Object[] labels = index.getSections();
        int previous = RecyclerView.NO_POSITION;
        for (int i = 0; i < labels.length; i++) {
            if (labels[i] == null) continue;
            String label = labels[i].toString().trim();
            if (label.isEmpty()) continue;
            int first = index.getPositionForSection(i);
            // Empty sections may point to their neighbour. Verify the round trip before exposing one.
            if (first <= previous || first >= adapter.getItemCount() || index.getSectionForPosition(first) != i) continue;
            entries.add(new Entry(i, first + offset, label));
            previous = first;
        }
    }

    int size() { return entries.size(); }
    Entry get(int slot) { return entries.get(slot); }

    int slotForSection(int section) {
        for (int i = 0; i < size(); i++) if (get(i).section == section) return i;
        return RecyclerView.NO_POSITION;
    }

    int slotForPosition(int position) {
        int first = 0;
        int last = size() - 1;
        while (first < last) {
            int middle = (first + last + 1) >>> 1;
            if (get(middle).position <= position) first = middle;
            else last = middle - 1;
        }
        return last;
    }
}
