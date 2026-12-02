package ru.neoncatrc.ofd.widget;

import org.junit.Test;
import static org.junit.Assert.*;

public class OfdTabSelectionTest {
    @Test public void shrinkingLabelsRetainsNearestAvailableSelection() {
        OfdTabSelection tabs = new OfdTabSelection();
        tabs.replace(5);
        tabs.select(4);

        tabs.replace(3);

        assertEquals(2, tabs.selected);
    }

    @Test public void emptyLabelsClearSelection() {
        OfdTabSelection tabs = new OfdTabSelection();
        tabs.replace(3);
        tabs.select(2);

        tabs.replace(0);

        assertEquals(-1, tabs.selected);
    }

    @Test public void refillingAnEmptyStripSelectsFirstTab() {
        OfdTabSelection tabs = new OfdTabSelection();

        tabs.replace(3);

        assertEquals(0, tabs.selected);
    }

    @Test public void repeatedSelectionDoesNotDispatchAnotherChange() {
        OfdTabSelection tabs = new OfdTabSelection();
        tabs.replace(3);
        tabs.select(1);

        boolean changed = tabs.select(1);

        assertFalse(changed);
    }

    @Test public void keyboardMovementStopsAtBothEnds() {
        OfdTabSelection tabs = new OfdTabSelection();
        tabs.replace(3);
        int[] current = {0, 0, 1, 1, 2, 2};
        boolean[] forward = {false, true, false, true, false, true};
        int[] expected = {0, 1, 0, 2, 1, 2};
        for (int i = 0; i < current.length; i++) {
            assertEquals(expected[i], tabs.adjacent(current[i], forward[i]));
        }
    }

    @Test public void invalidIndicesCannotChangeSelection() {
        OfdTabSelection tabs = new OfdTabSelection();
        tabs.replace(3);
        tabs.select(1);
        for (int index : new int[]{-1, 3, Integer.MAX_VALUE}) {
            assertThrows(IndexOutOfBoundsException.class, () -> tabs.select(index));
            assertEquals(1, tabs.selected);
        }
    }
}
