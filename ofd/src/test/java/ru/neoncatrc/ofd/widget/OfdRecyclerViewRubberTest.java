package ru.neoncatrc.ofd.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OfdRecyclerViewRubberTest {
    private static final float R = 700f;

    @Test
    public void aPathAsLongAsTheListGivesHalfOfIt() {
        assertEquals(R / 2, OfdRecyclerView.offsetDp(R, R), 1e-3f);
    }

    @Test
    public void theOffsetNeverReachesTheListSize() {
        assertTrue(OfdRecyclerView.offsetDp(1e6f, R) < R);
        assertEquals(0f, OfdRecyclerView.offsetDp(0f, R), 0f);
    }

    @Test
    public void pathAndOffsetAreInverse() {
        for (float p : new float[]{1f, 50f, 300f, 2000f}) {
            assertEquals(p, OfdRecyclerView.pathDp(OfdRecyclerView.offsetDp(p, R), R), p * 1e-4f);
        }
    }
}
