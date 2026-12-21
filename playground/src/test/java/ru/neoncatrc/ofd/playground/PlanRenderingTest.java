package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdStatusBanner;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp-mdpi")
public class PlanRenderingTest {
    @Test public void actualPlanRendersAtHalfProgressWithPersistentWarningAndRtl() {
        for (int[] size : new int[][]{{400, 800}, {320, 600}}) {
            for (String theme : new String[]{"notnight", "night"}) {
                for (boolean rtl : new boolean[]{false, true}) {
                    RuntimeEnvironment.setQualifiers("ru-rRU-w" + size[0] + "dp-h" + size[1] + "dp-" + theme + "-mdpi");
                    Intent intent = new Intent(RuntimeEnvironment.getApplication(), MainActivity.class)
                            .putExtra("open", "cmp_flymece_plan");
                    try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class, intent).setup()) {
                        View decor = host.get().getWindow().getDecorView();
                        int direction = rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
                        host.get().findViewById(android.R.id.content).setLayoutDirection(direction);
                        click(decor, "Начать");
                        click(decor, "Следующий шаг");
                        for (String state : new String[]{"normal", "warning"}) {
                            if (state.equals("warning")) click(decor, "Root истёк");
                            shadowOf(Looper.getMainLooper()).idle();
                            decor.measure(View.MeasureSpec.makeMeasureSpec(size[0], View.MeasureSpec.EXACTLY),
                                    View.MeasureSpec.makeMeasureSpec(size[1], View.MeasureSpec.EXACTLY));
                            decor.layout(0, 0, size[0], size[1]);
                            OfdStatusBanner banner = host.get().findViewById(R.id.pg_plan_status);
                            OfdLinearProgressIndicator progress = host.get().findViewById(R.id.pg_plan_progress);
                            assertEquals(size[0] - 32, banner.getWidth());
                            assertEquals(size[0] - 32, progress.getWidth());
                            assertEquals(direction, progress.getLayoutDirection());
                            assertEquals(2, progress.getProgress());
                            assertEquals(4, progress.getMax());
                            Bitmap strip = Bitmap.createBitmap(progress.getWidth(), progress.getHeight(), Bitmap.Config.ARGB_8888);
                            progress.draw(new Canvas(strip));
                            int fill = progress.getProgressTintList().getDefaultColor();
                            int filled = 0;
                            for (int x = 0; x < strip.getWidth(); x++) {
                                if (strip.getPixel(x, strip.getHeight() / 2) == fill) filled++;
                            }
                            assertEquals(progress.getWidth() / 2, filled, 2);
                            int start = rtl ? strip.getWidth() * 3 / 4 : strip.getWidth() / 4;
                            int end = rtl ? strip.getWidth() / 4 : strip.getWidth() * 3 / 4;
                            assertEquals(fill, strip.getPixel(start, strip.getHeight() / 2));
                            assertNotEquals(fill, strip.getPixel(end, strip.getHeight() / 2));
                            strip.recycle();
                            assertEquals(View.VISIBLE, banner.getVisibility());
                            assertEquals(state.equals("warning") ? OfdStatusBanner.Severity.WARNING
                                    : OfdStatusBanner.Severity.INFO, banner.getSeverity());
                        }
                    }
                }
            }
        }
    }

    private static void click(View root, String label) {
        TextView view = text(root, label);
        assertNotNull(label, view);
        assertTrue(view.isEnabled());
        assertTrue(view.performClick());
    }

    private static TextView text(View view, String label) {
        if (view instanceof TextView && label.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = text(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }
}
