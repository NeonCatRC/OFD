package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.recyclerview.widget.RecyclerView;

import org.junit.Test;

public class OfdRecyclerViewAxisTest {
    private static RecyclerView.LayoutManager manager(boolean vertical, boolean horizontal) {
        return new RecyclerView.LayoutManager() {
            @Override
            public RecyclerView.LayoutParams generateDefaultLayoutParams() {
                return null;
            }

            @Override
            public boolean canScrollVertically() {
                return vertical;
            }

            @Override
            public boolean canScrollHorizontally() {
                return horizontal;
            }
        };
    }

    @Test
    public void onlyAHorizontalManagerGivesAHorizontalRubber() {
        assertFalse(OfdRecyclerView.isVertical(manager(false, true)));
        assertTrue(OfdRecyclerView.isVertical(manager(true, false)));
        assertTrue(OfdRecyclerView.isVertical(manager(true, true)));
    }

    @Test
    public void noManagerOrNoScrollCountsAsVertical() {
        assertTrue(OfdRecyclerView.isVertical(null));
        assertTrue(OfdRecyclerView.isVertical(manager(false, false)));
    }
}
