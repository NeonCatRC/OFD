package ru.neoncatrc.ofd.playground;

import android.app.Dialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowSystemClock;
import ru.neoncatrc.ofd.widget.OfdLargeTitleLayout;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** Renders the real catalogue, including the window of each automatically shown dialog. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = {26, 34, 36})
public class PlaygroundRoutesTest {
    @Test @Config(qualifiers = "ru-rRU-w400dp-h800dp-notnight-mdpi")
    public void catalogueDay() throws IOException {
        renderCatalogue(400, 800, false);
    }

    @Test @Config(qualifiers = "ru-rRU-ldrtl-w320dp-h600dp-night-mdpi")
    public void narrowCatalogueNightRtl() throws IOException {
        renderCatalogue(320, 600, true);
    }

    private static void renderCatalogue(int width, int height, boolean night) throws IOException {
        // A running spinner always schedules another frame. Drive vsync explicitly.
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        Set<String> seen = new HashSet<>();
        for (String page : MainActivity.PAGES) {
            assertTrue(page, seen.add(page));
            Intent intent = new Intent().putExtra("open", page);
            try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class, intent).setup()) {
                MainActivity activity = host.get();
                assertEquals(page, night ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO,
                        activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
                View root = activity.getWindow().getDecorView();
                ViewGroup content = activity.findViewById(android.R.id.content);
                assertTrue(page, content.getChildCount() > 0);
                int direction = night ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
                content.setLayoutDirection(direction);
                // Delayed actions (collapse, popup) need a measured range and an attached anchor.
                advanceFrames(3);
                assertTrue(content.isAttachedToWindow());
                layout(root, width, height);
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));
                advanceFrames(2);
                assertImplemented(content, page);
                draw(page, root, width, height, night);
                assertEquals(page, direction, content.getChildAt(0).getLayoutDirection());
                if (page.equals("cmp_bigbar_half") || page.equals("cmp_bigbar_collapsed")) {
                    OfdLargeTitleLayout bar = (OfdLargeTitleLayout) content.getChildAt(0);
                    assertTrue(bar.getCollapseRange() > 0);
                    assertEquals(bar.getCollapseRange() / (page.endsWith("half") ? 2 : 1), bar.getCollapseOffset());
                }
                if (page.equals("cmp_bar_menu")) {
                    PopupWindow popup = shadowOf(activity.getApplication()).getLatestPopupWindow();
                    assertNotNull(popup);
                    assertTrue(popup.isShowing());
                    // The popup decor owns the card background outside the ListView.
                    View panel = popup.getContentView().getRootView();
                    panel.measure(windowSpec(popup.getWidth(), width), windowSpec(popup.getHeight(), height));
                    draw(page + "-window", panel, panel.getMeasuredWidth(), panel.getMeasuredHeight(), night);
                    popup.dismiss();
                }
                Dialog dialog = ShadowDialog.getLatestDialog();
                if (dialog != null && dialog.isShowing() && dialog.getOwnerActivity() != null
                        && dialog.getOwnerActivity() != activity) {
                    fail(page + " inherited a window from a previous activity");
                }
                if (dialog != null && dialog.isShowing()) {
                    View window = dialog.getWindow().getDecorView();
                    window.findViewById(android.R.id.content).setLayoutDirection(direction);
                    ViewGroup.LayoutParams params = dialog.getWindow().getAttributes();
                    window.measure(windowSpec(params.width, width), windowSpec(params.height, height));
                    assertTrue(page, window.getMeasuredWidth() > 0 && window.getMeasuredHeight() > 0);
                    draw(page + "-window", window, window.getMeasuredWidth(), window.getMeasuredHeight(), night);
                    dialog.dismiss();
                }
            } catch (RuntimeException | AssertionError failure) {
                throw new AssertionError(page, failure);
            }
        }
    }

    private static void advanceFrames(int frames) {
        for (int i = 0; i < frames; i++) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(16));
            shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private static int windowSpec(int requested, int available) {
        return ViewGroup.getChildMeasureSpec(View.MeasureSpec.makeMeasureSpec(available, View.MeasureSpec.EXACTLY),
                0, requested);
    }

    private static void assertImplemented(View view, String page) {
        if (view instanceof TextView text) {
            assertFalse(page, ("Нет страницы " + page).contentEquals(text.getText()));
        }
        if (view instanceof ViewGroup parent) {
            for (int i = 0; i < parent.getChildCount(); i++) assertImplemented(parent.getChildAt(i), page);
        }
    }

    private static void layout(View root, int width, int height) {
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
    }

    private static void draw(String page, View root, int width, int height, boolean night) throws IOException {
        layout(root, width, height);
        Bitmap frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try {
            root.draw(new Canvas(frame));
            File output = new File("build/reports/catalogue/api" + android.os.Build.VERSION.SDK_INT,
                    night ? "night-rtl" : "day");
            assertTrue(output.isDirectory() || output.mkdirs());
            try (FileOutputStream stream = new FileOutputStream(new File(output, page + ".png"))) {
                assertTrue(frame.compress(Bitmap.CompressFormat.PNG, 100, stream));
            }
        } finally {
            frame.recycle();
        }
    }
}
