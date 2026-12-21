package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ReplacementSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import ru.neoncatrc.ofd.widget.OfdTabLayout;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h744dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TabLabelGeometryTest {
    /** Use known advances so the assertion does not depend on host font metrics. */
    private static CharSequence label(int width) {
        SpannableString value = new SpannableString("A");
        value.setSpan(new ReplacementSpan() {
            @Override public int getSize(Paint paint, CharSequence text, int start, int end,
                                         Paint.FontMetricsInt fm) {
                return width;
            }
            @Override public void draw(Canvas canvas, CharSequence text, int start, int end,
                                       float x, int top, int baseline, int bottom, Paint paint) {}
        }, 0, value.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return value;
    }

    private static void measure(OfdTabLayout tabs, int viewport) {
        tabs.measure(View.MeasureSpec.makeMeasureSpec(viewport, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        tabs.layout(0, 0, viewport, tabs.getMeasuredHeight());
    }

    @Test public void oddPixelGoesToTheEndOfTheCellWithoutMovingTheSelectionTarget() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", "cmp_tabs")).setup()) {
            OfdTabLayout tabs = host.get().findViewById(R.id.pg_tabs);
            ViewGroup strip = (ViewGroup) tabs.getChildAt(0);
            // 108 dp minimum, 17 dp per edge. Only the first label needs extra space.
            tabs.setTabs(label(81), label(245), label(262));
            for (int direction : new int[]{View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL}) {
                tabs.setLayoutDirection(direction);
                for (int viewport : new int[]{990, 1170}) {
                    measure(tabs, viewport);
                    assertEquals(Math.max(1035, viewport), strip.getWidth());
                    TextView first = (TextView) strip.getChildAt(0);
                    assertEquals(direction, first.getLayoutDirection());
                    assertEquals(324, first.getWidth());
                    assertEquals(121, first.getPaddingStart());
                    assertEquals(122, first.getPaddingEnd());
                    assertEquals(81, first.getLayout().getWidth());
                    assertEquals(direction == View.LAYOUT_DIRECTION_RTL ? 122 : 121, first.getPaddingLeft());
                    assertEquals(347, strip.getChildAt(1).getWidth());
                    assertEquals(364, strip.getChildAt(2).getWidth());
                    for (int i = 1; i < 3; i++) {
                        assertEquals(51, strip.getChildAt(i).getPaddingStart());
                        assertEquals(51, strip.getChildAt(i).getPaddingEnd());
                    }
                    int left = first.getLeft();
                    tabs.setSelectedTab(1);
                    measure(tabs, viewport);
                    assertEquals(left, first.getLeft());
                    tabs.setSelectedTab(0);
                }
            }
        }
    }

    @Test public void shortLabelsUseTheSameRoundingAtEveryIndexAndLongOnesStillEllipsize() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", "cmp_tabs_large")).setup()) {
            OfdTabLayout tabs = host.get().findViewById(R.id.pg_tabs);
            ViewGroup strip = (ViewGroup) tabs.getChildAt(0);
            tabs.setTabs("Установленные приложения и системные компоненты", label(82), label(81));
            measure(tabs, 990);
            TextView longLabel = (TextView) strip.getChildAt(0);
            assertEquals(642, longLabel.getWidth());
            assertTrue(longLabel.getLayout().getEllipsisCount(0) > 0);
            assertEquals(121, strip.getChildAt(1).getPaddingStart());
            assertEquals(121, strip.getChildAt(1).getPaddingEnd());
            assertEquals(121, strip.getChildAt(2).getPaddingStart());
            assertEquals(122, strip.getChildAt(2).getPaddingEnd());
        }
    }
}
