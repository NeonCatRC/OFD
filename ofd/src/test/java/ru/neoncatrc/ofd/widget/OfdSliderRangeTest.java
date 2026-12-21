package ru.neoncatrc.ofd.widget;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class OfdSliderRangeTest {
    @Test public void signedRangeRoundsTiesUpAndClampsEnds() {
        OfdSlider.Range range = new OfdSlider.Range(-1, 1, 0.25f);
        assertEquals(-1f, range.snap(-2), 0);
        assertEquals(-0.75f, range.snap(-0.875f), 0);
        assertEquals(0.25f, range.snap(0.125f), 0);
        assertEquals(1f, range.snap(2), 0);
    }

    @Test public void decimalStepsAndContinuousValues() {
        OfdSlider.Range range = new OfdSlider.Range(0, 1, 0.1f);
        assertEquals(0.3f, range.snap(0.29f), 0);
        assertEquals(0.4f, range.snap(0.35f), 0);
        assertEquals(0.3f, range.snap(Math.nextDown(0.35f)), 0);
        assertEquals(0.8f, range.snap(0.75f), 0);
        assertEquals(0.29f, new OfdSlider.Range(0, 1, 0).snap(0.29f), 0);
    }

    @Test public void rejectsImpossibleRangesAndInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(12, 12, 0));
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(5, 2, 0));
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(0, 5, 2));
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(0, 5, -1));
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(Float.NaN, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(0, Float.POSITIVE_INFINITY, 0));
        assertThrows(IllegalArgumentException.class, () -> new OfdSlider.Range(0, 1, 0).snap(Float.NaN));
    }
}
