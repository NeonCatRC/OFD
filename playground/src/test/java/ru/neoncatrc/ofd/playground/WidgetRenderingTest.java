package ru.neoncatrc.ofd.playground;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowValueAnimator;

import java.time.Duration;
import java.util.Arrays;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdCardRowDrawable;
import ru.neoncatrc.ofd.shape.OfdSmoothCornerLayout;
import ru.neoncatrc.ofd.widget.OfdEmptyView;
import ru.neoncatrc.ofd.widget.OfdSwitch;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class WidgetRenderingTest {
    private static class DurationScale extends ShadowValueAnimator {
        static void set(float value) { setDurationScale(value); }
    }

    @Test public void switchPaintsItsFinalValueWithoutWaitingForAFrameWhenMotionIsOff() {
        float original = android.animation.ValueAnimator.getDurationScale();
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSwitch toggle = new OfdSwitch(host.get());
            host.get().setContentView(toggle);
            layout(toggle, 100, 50);
            toggle.setChecked(true, false);
            Bitmap on = draw(toggle);
            toggle.setChecked(false, false);
            assertFalse(on.sameAs(draw(toggle)));
            DurationScale.set(0);
            toggle.setChecked(true);
            assertTrue(on.sameAs(draw(toggle)));
            DurationScale.set(1);
            toggle.setChecked(false, false);
            toggle.setChecked(true);
            toggle.jumpDrawablesToCurrentState();
            assertTrue(on.sameAs(draw(toggle)));
        } finally {
            DurationScale.set(original);
        }
    }

    @Test public void rejectedChangeRestoresBothTheThumbAndTheAccessibleValue() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSwitch toggle = new OfdSwitch(host.get());
            host.get().setContentView(toggle, new FrameLayout.LayoutParams(100, 50));
            for (boolean original : new boolean[]{true, false}) {
                toggle.setOnCheckedChangeListener(null);
                toggle.setChecked(original, false);
                layout(toggle, 100, 50);
                Bitmap expected = draw(toggle);
                toggle.setOnCheckedChangeListener((button, checked) -> button.setChecked(original));
                for (boolean animate : new boolean[]{false, true}) {
                    toggle.setChecked(!original, animate);
                    Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
                    assertEquals(original, toggle.isChecked());
                    assertEquals(original, toggle.createAccessibilityNodeInfo().isChecked());
                    assertTrue(expected.sameAs(draw(toggle)));
                }
            }
        }
    }

    @Test public void cardAlphaAndFilterApplyToTheRowAndSurviveRepeatedDraws() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdCardRowDrawable card = new OfdCardRowDrawable(host.get().getResources(), OfdCardRowDrawable.ALONE);
            card.setBounds(0, 0, 160, 80);
            Bitmap pixels = Bitmap.createBitmap(160, 80, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(pixels);
            card.setColorFilter(new PorterDuffColorFilter(Color.GREEN, PorterDuff.Mode.SRC_IN));
            for (int alpha : new int[]{0, 128, 128, 255}) {
                pixels.eraseColor(Color.TRANSPARENT);
                card.setAlpha(alpha);
                card.draw(canvas);
                int center = pixels.getPixel(80, 40);
                assertEquals(alpha, Color.alpha(center));
                if (alpha > 0) assertEquals(255, Color.green(center));
                assertEquals(0, Color.red(center));
                assertEquals(0, Color.alpha(pixels.getPixel(3, 40)));
            }
        }
    }

    @Config(sdk = 31)
    @Test public void smoothCornersMaskTheChildOnAndroid12EvenWithoutAStroke() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSmoothCornerLayout corners = new OfdSmoothCornerLayout(host.get());
            View child = new View(host.get());
            child.setBackgroundColor(Color.RED);
            corners.addView(child);
            corners.setCornerRadius(24);
            layout(corners, 100, 100);
            for (int stroke : new int[]{0, 2, 0}) {
                corners.setStroke(stroke, Color.BLUE);
                Bitmap pixels = draw(corners);
                assertEquals(Color.RED, pixels.getPixel(50, 50));
                assertEquals(Color.TRANSPARENT, pixels.getPixel(0, 0));
                assertEquals(Color.TRANSPARENT, pixels.getPixel(99, 99));
            }
        }
    }

    @Test public void classicTipsFitWhenSpaceIsTightAndKeepTheirPreferredOffsetWhenTall() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdEmptyView empty = new OfdEmptyView(host.get(), null, 0, R.style.Widget_Ofd_EmptyView_Classic);
            empty.setTitle("Try again");
            empty.setTips(Arrays.asList("First", "Second", "Third"));
            empty.setTips(empty.getTips());
            assertEquals(Arrays.asList("First", "Second", "Third"), empty.getTips());
            empty.setContentMarginBottom(8);
            layout(empty, 400, 200);
            View content = empty.getChildAt(0);
            assertTrue(content.getHeight() > 104);
            assertEquals(192, content.getBottom());
            layout(empty, 400, 600);
            assertEquals(288, content.getTop());
        }
    }

    private static Bitmap draw(View view) {
        Bitmap pixels = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(pixels));
        return pixels;
    }

    private static void layout(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, height);
    }
}
