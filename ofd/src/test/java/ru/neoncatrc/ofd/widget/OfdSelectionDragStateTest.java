package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class OfdSelectionDragStateTest {
    @Test public void retracingRestoresCrossedRowsAndKeepsAnchor() {
        Set<Integer> checked = new HashSet<>(Arrays.asList(2));
        OfdSelectionDragState drag = new OfdSelectionDragState(3, p -> p != 5, checked::contains);
        for (int position : new int[]{4, 6, 7, 6, 4}) apply(checked, drag, position);
        assertEquals(new HashSet<>(Arrays.asList(2, 3)), checked);
    }

    @Test public void retracingRestoresMixedOriginalSelection() {
        Set<Integer> checked = new HashSet<>(Arrays.asList(4));
        OfdSelectionDragState drag = new OfdSelectionDragState(3, p -> true, checked::contains);
        for (int position : new int[]{4, 6, 4}) apply(checked, drag, position);
        assertEquals(new HashSet<>(Arrays.asList(3, 4)), checked);
    }

    @Test public void expandingAgainReappliesTargetWithoutSelectingDisabledRows() {
        Set<Integer> checked = new HashSet<>();
        OfdSelectionDragState drag = new OfdSelectionDragState(3, p -> p != 5, checked::contains);
        for (int position : new int[]{7, 4, 6}) apply(checked, drag, position);
        assertEquals(new HashSet<>(Arrays.asList(3, 4, 6)), checked);
    }

    @Test public void deselectionDragRestoresPreviouslyCheckedRowsOnReturn() {
        Set<Integer> checked = new HashSet<>(Arrays.asList(3, 4, 6));
        OfdSelectionDragState drag = new OfdSelectionDragState(3, p -> true, checked::contains);
        for (int position : new int[]{6, 4}) apply(checked, drag, position);
        assertEquals(new HashSet<>(Arrays.asList(4, 6)), checked);
    }

    private static void apply(Set<Integer> checked, OfdSelectionDragState drag, int position) {
        drag.moveTo(position).forEach((row, value) -> {
            if (value) checked.add(row); else checked.remove(row);
        });
    }
}