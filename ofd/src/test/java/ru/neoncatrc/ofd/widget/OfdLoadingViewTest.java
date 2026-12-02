package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OfdLoadingViewTest {
    private static final float[] START = {-90f, 330f, 630f};
    private static final float[] SWEEP = {0f, -144f, 0f};

    @Test
    public void cycleStartsAndEndsAsADotAtTheTop() {
        assertEquals(-90f, OfdLoadingView.along(START, 0f), 0f);
        assertEquals(0f, OfdLoadingView.along(SWEEP, 0f), 0f);
        assertEquals(630f, OfdLoadingView.along(START, 1f), 0f);
        assertEquals(0f, OfdLoadingView.along(SWEEP, 1f), 0f);
    }

    @Test
    public void middleIsTheLongestArc() {
        assertEquals(330f, OfdLoadingView.along(START, 0.5f), 0f);
        assertEquals(-144f, OfdLoadingView.along(SWEEP, 0.5f), 0f);
    }

    @Test
    public void framesOfTheComparePage() {
        // cmp_loading shows the ring at 0.2 and 0.7 of the cycle
        assertEquals(78f, OfdLoadingView.along(START, 0.2f), 1e-4f);
        assertEquals(-57.6f, OfdLoadingView.along(SWEEP, 0.2f), 1e-4f);
        assertEquals(450f, OfdLoadingView.along(START, 0.7f), 1e-4f);
        assertEquals(-86.4f, OfdLoadingView.along(SWEEP, 0.7f), 1e-4f);
    }
}
