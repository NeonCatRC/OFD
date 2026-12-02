package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Collections;
import org.junit.Test;

public class OfdSelectionStateTest {
    @Test public void disabledSelectionCannotStartOrSelect() {
        OfdSelectionState state = new OfdSelectionState();
        assertFalse(state.start());
        assertFalse(state.setSelected(19L, true));
        assertFalse(state.active);
        assertTrue(state.selected.isEmpty());
    }

    @Test public void firstSelectedItemStartsContextualMode() {
        OfdSelectionState state = enabled();
        assertTrue(state.setSelected(19L, true));
        assertTrue(state.active);
        assertEquals(Collections.singleton(19L), state.selected);
    }

    @Test public void clearingLastItemKeepsModeUntilExplicitFinish() {
        OfdSelectionState state = enabled();
        state.setSelected(19L, true);
        state.setSelected(19L, false);
        assertTrue(state.active);
        assertTrue(state.selected.isEmpty());
    }

    @Test public void finishRemovesSelectionAndMode() {
        OfdSelectionState state = enabled();
        state.setSelected(19L, true);
        assertTrue(state.finish());
        assertFalse(state.active);
        assertTrue(state.selected.isEmpty());
    }

    @Test public void stableUpdatesKeepIdentityAndRemoveMissingItems() {
        OfdSelectionState state = enabled();
        state.setSelected(19L, true);
        state.setSelected(41L, true);
        state.reconcile(true, new HashSet<>(Arrays.asList(75L, 41L, 3L)));
        assertEquals(Collections.singleton(41L), state.selected);
        assertTrue(state.active);
    }

    @Test public void positionalUpdatesNeverTransferSelectionToAnotherItem() {
        OfdSelectionState state = enabled();
        state.setSelected(1L, true);
        state.reconcile(false, Collections.singleton(1L));
        assertTrue(state.selected.isEmpty());
        assertTrue(state.active);
    }

    @Test public void revisitingSelectedItemDoesNotProduceAnotherChange() {
        OfdSelectionState state = enabled();
        state.setSelected(19L, true);
        assertFalse(state.setSelected(19L, true));
        assertEquals(Collections.singleton(19L), state.selected);
    }

    private static OfdSelectionState enabled() {
        OfdSelectionState state = new OfdSelectionState();
        state.enabled = true;
        return state;
    }
}