package ru.neoncatrc.ofd.shape;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The corner points against the table measured for Flyme 12 (radius 1). */
public class SmoothCornersTest {
    private static final float EPS = 1e-4f;

    @Test
    public void cornerAtDefaultSmoothness() {
        assertArrayEquals(new float[]{
                0f, 1.2f,
                0f, 0.7321f,
                0.1166f, 0.4692f,
                0.2929f, 0.2929f,
                0.4692f, 0.1166f,
                0.7321f, 0f,
                1.2f, 0f,
        }, SmoothCorners.corner(1f, 0.2f), EPS);
    }

    @Test
    public void smoothnessMovesOnlyTheEnds() {
        float[] none = SmoothCorners.corner(1f, 0f);
        float[] half = SmoothCorners.corner(1f, 0.5f);
        assertEquals(1f, none[1], EPS);
        assertEquals(1.5f, half[1], EPS);
        assertEquals(1.5f, half[12], EPS);
        for (int i = 2; i < 12; i++) assertEquals(none[i], half[i], EPS);
    }

    @Test
    public void scalesWithRadius() {
        float[] one = SmoothCorners.corner(1f, 0.2f);
        float[] ten = SmoothCorners.corner(10f, 0.2f);
        for (int i = 0; i < one.length; i++) assertEquals(one[i] * 10f, ten[i], EPS * 10f);
    }

    @Test
    public void radiusLimit() {
        assertEquals(100f / 2f / 1.2f, SmoothCorners.radiusLimit(100f, 300f, 0.2f), EPS);
        assertEquals(20f, SmoothCorners.radiusLimit(40f, 40f, 0f), EPS);
    }
}
