package ru.neoncatrc.ofd.playground;

import android.app.DatePickerDialog;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckedTextView;
import android.widget.NumberPicker;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

import ru.neoncatrc.ofd.shape.OfdSmoothCornerLayout;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import ru.neoncatrc.ofd.widget.OfdEmptyView;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdLoadingView;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdSwitch;
import ru.neoncatrc.ofd.widget.OfdToolbar;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w320dp-h640dp-night")
public class ElementPagesTest {
    @Test @Config(qualifiers = "ru-rRU-w360dp-h744dp-notnight-xxhdpi")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void bothOutlineButtonsKeepTheirTransparentCentersAndVisibleLabels() {
        try (ActivityController<MainActivity> host = open("buttons")) {
            MainActivity a = host.get();
            int seen = 0;
            float large = text(a, "Основная").getTextSize();
            TextView filled = text(a, "ЦВЕТ");
            TextView tonal = text(a, "ТОН");
            assertEquals(large, filled.getTextSize(), .01f);
            assertEquals(large, tonal.getTextSize(), .01f);
            assertEquals(text(a, "Вторичная").getCurrentTextColor(), tonal.getCurrentTextColor());
            assertEquals(ComparePages.dp(a, 4), tonal.getLeft() - filled.getRight());
            assertEquals(ComparePages.dp(a, 12), radius(filled), .01f);
            assertEquals(ComparePages.dp(a, 20), radius(tonal), .01f);
            for (OfdButton button : all(a, OfdButton.class)) {
                if (!"КОНТУР".contentEquals(button.getText())) continue;
                assertEquals(ComparePages.dp(a, 12), radius(button), .01f);
                if (++seen == 2) {
                    assertEquals(large, button.getTextSize(), .01f);
                    assertEquals(ComparePages.dp(a, 4), button.getLeft() - tonal.getRight());
                }
                int w = button.getWidth(), h = button.getHeight();
                Bitmap result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                button.draw(new Canvas(result));
                assertEquals("Inside the outline", 0, Color.alpha(result.getPixel(ComparePages.dp(a, 7), h / 2)));
                assertTrue("Stroke", Color.alpha(result.getPixel(w / 2, 1)) > 0);
                int textPixels = 0;
                for (int y = h / 4; y < 3 * h / 4; y++) {
                    for (int x = w / 4; x < 3 * w / 4; x++) {
                        if (Color.alpha(result.getPixel(x, y)) > 128) textPixels++;
                    }
                }
                assertTrue("Visible text", textPixels > 20);
            }
            assertEquals(2, seen);
            OfdButton standard = new OfdButton(a, null, 0,
                    ru.neoncatrc.ofd.R.style.Widget_Ofd_Button_Outlined);
            assertEquals("The catalogue only restyles its own samples", ComparePages.dp(a, 20),
                    radius(standard), .01f);
        }
    }

    private static float radius(View view) {
        return ((GradientDrawable) view.getBackground().getCurrent()).getCornerRadius();
    }

    @Test public void buttonsUpdateIndependentlyAndStopCancelsDownloads() {
        try (ActivityController<MainActivity> host = open("buttons")) {
            MainActivity a = host.get();
            TextView primary = text(a, "Основная");
            TextView secondary = text(a, "Вторичная");
            assertSame(primary.getParent(), secondary.getParent());
            assertEquals(ComparePages.dp(a, 12), secondary.getLeft() - primary.getRight());
            assertEquals(ComparePages.dp(a, 44), primary.getHeight());
            assertEquals(ComparePages.dp(a, 48), text(a, "MEIZU").getHeight());
            assertFalse(text(a, "Недоступна").isEnabled());
            assertFalse(((OfdButton) text(a, "Без анимации")).isPressAnimationEnabled());
            TextView subscribe = text(a, "Подписаться");
            subscribe.performClick();
            assertEquals("Вы подписаны", subscribe.getText().toString());
            TextView selected = text(a, "Выбрано 3 из 10");
            for (int i = 0; i < 8; i++) selected.performClick();
            assertEquals("Выбрано 0 из 10", selected.getText().toString());
            TextView start = text(a, "Скачать");
            start.performClick();
            OfdLoadingView ring = all(a, OfdLoadingView.class).get(0);
            assertEquals(View.VISIBLE, ring.getVisibility());
            host.pause().stop();
            assertEquals(View.GONE, ring.getVisibility());
            assertEquals("Скачать", start.getText().toString());
        }
    }

    @Test public void rowChoiceChangesActivationWithoutHidingItsIndicator() {
        try (ActivityController<MainActivity> host = open("toggles")) {
            MainActivity a = host.get();
            OfdSwitch sound = described(a, OfdSwitch.class, "Звук");
            assertFalse(sound.isEnabled());
            OfdSwitch notifications = described(a, OfdSwitch.class, "Уведомления");
            assertTrue(notifications.isChecked());
            notifications.performClick();
            assertFalse(notifications.isChecked());
            CheckedTextView row = described(a, CheckedTextView.class, "Документы");
            OfdCheckBox check = (OfdCheckBox) ((ViewGroup) row.getParent()).getChildAt(0);
            assertTrue(check.isChecked());
            assertTrue(check.isActivated());
            row.performClick();
            assertFalse(row.isChecked());
            assertTrue(check.isChecked());
            assertFalse(check.isActivated());
        }
    }

    @Test public void slidersReportSnappedValuesAndProgressControlsStayInSync() {
        try (ActivityController<MainActivity> host = open("sliders")) {
            MainActivity a = host.get();
            described(a, OfdSlider.class, "Интервал").setValue(28);
            text(a, "Интервал · 30 мин");
            OfdSlider volume = described(a, OfdSlider.class, "Громкость");
            assertEquals(OfdSlider.VERTICAL, volume.getOrientation());
            volume.setValue(88);
            text(a, "88%");
        }
        try (ActivityController<MainActivity> host = open("progress")) {
            MainActivity a = host.get();
            OfdSlider value = described(a, OfdSlider.class, "Готовность");
            OfdLoadingView ring = all(a, OfdLoadingView.class).get(0);
            OfdLinearProgressIndicator progress = all(a, OfdLinearProgressIndicator.class).get(0);
            assertEquals(45, progress.getProgress());
            ring.performClick();
            assertEquals(80, progress.getProgress());
            value.setValue(100);
            ring.performClick();
            assertEquals(0, progress.getProgress());
            assertEquals(0f, ring.getSweepAngle(), .001f);
        }
    }

    @Test public void searchTagsAndPinUseSeparateInputs() {
        try (ActivityController<MainActivity> host = open("text")) {
            MainActivity a = host.get();
            text(a, "Книги").performClick();
            OfdSearchView search = all(a, OfdSearchView.class).get(0);
            assertEquals("Книги", search.getQuery().toString());
            search.setQuery("zzz");
            text(a, "Совпадений нет");
            OfdDialogEditText pin = all(a, OfdDialogEditText.class).get(1);
            pin.setText("123456");
            assertEquals(4, pin.length());
            text(a, "Код введён");
            text(a, "Читать дальше").performClick();
            text(a, "Свернуть");
            host.pause().stop();
            assertEquals(0, pin.length());
        }
    }

    @Test public void pagesAndEmptyStateRespondToTaps() {
        try (ActivityController<MainActivity> host = open("badges")) {
            MainActivity a = host.get();
            described(a, View.class, "Страница 4 из 5").performClick();
            text(a, "Страница 4 из 5");
            OfdEmptyView empty = all(a, OfdEmptyView.class).get(0);
            empty.getButton().performClick();
            assertEquals(View.GONE, empty.getVisibility());
            text(a, "Удалить заметку").performClick();
            assertEquals(View.VISIBLE, empty.getVisibility());
        }
    }

    @Test public void calendarAndWheelsAgreeOnLeapYearAndMonthLength() {
        try (ActivityController<MainActivity> host = open("pickers")) {
            MainActivity a = host.get();
            NumberPicker day = described(a, NumberPicker.class, "День");
            for (int year : new int[]{2024, 2025}) {
                int lastDay = year == 2024 ? 29 : 28;
                text(a, "Открыть календарь").performClick();
                DatePickerDialog calendar = (DatePickerDialog) ShadowDialog.getLatestDialog();
                calendar.updateDate(year, 1, lastDay);
                calendar.onClick(calendar, DialogInterface.BUTTON_POSITIVE);
                assertEquals(lastDay, day.getMaxValue());
                assertEquals(lastDay, day.getValue());
                assertEquals(2, described(a, NumberPicker.class, "Месяц").getValue());
                assertEquals(year, described(a, NumberPicker.class, "Год").getValue());
                calendar.dismiss();
            }
        }
    }

    @Test @Config(sdk = 26)
    public void olderAndroidCanAdjustCornersAndExpandContent() {
        try (ActivityController<MainActivity> host = open("containers")) {
            MainActivity a = host.get();
            described(a, OfdSlider.class, "Радиус углов").setValue(30);
            assertEquals(ComparePages.dp(a, 30), all(a, OfdSmoothCornerLayout.class).get(0).radius(), .01f);
            text(a, "Показать подробности").performClick();
            text(a, "Скрыть подробности");
            text(a, "Размытие содержимого через RenderEffect доступно с Android 12.");
        }
    }

    @Test public void resourcesCanBeFilteredPreviewedAndCopied() {
        try (ActivityController<MainActivity> host = open("icons")) {
            MainActivity a = host.get();
            described(a, OfdSlider.class, "Размер значка").setValue(40);
            text(a, "Размер 40 dp");
            described(a, View.class, "ofd_toolbar_back").performClick();
            assertEquals("ofd_toolbar_back", clipboard(a));
        }
        try (ActivityController<MainActivity> host = open("colors")) {
            MainActivity a = host.get();
            OfdSearchView query = all(a, OfdSearchView.class).get(0);
            assertTrue(all(a, OfdToolbar.class).get(0).getMenu().performIdentifierAction(2, 0));
            assertTrue(query.isShown());
            query.setQuery("ofd_sys_color_surface_bright");
            text(a, "Образцов · 1");
            String hex = String.format(java.util.Locale.ROOT, "#%08X",
                    a.getColor(ru.neoncatrc.ofd.R.color.ofd_sys_color_surface_bright));
            String name = "ofd_sys_color_surface_bright " + hex;
            described(a, View.class, name).performClick();
            assertEquals(name, clipboard(a));
            query.setQuery("???");
            text(a, "Совпадений нет");
            query.setQuery("");
            text(a, "Образцов · 84");
        }
        try (ActivityController<MainActivity> host = open("type")) {
            MainActivity a = host.get();
            all(a, OfdDialogEditText.class).get(0).setText("Проверка");
            text(a, "Акцентный").performClick();
            int specimens = 0;
            for (TextView view : all(a, TextView.class)) {
                if ("Проверка".contentEquals(view.getText()) && !(view instanceof OfdDialogEditText)) {
                    specimens++;
                    view.performClick();
                    assertTrue(clipboard(a).endsWith(".Accent"));
                }
            }
            assertEquals(11, specimens);
        }
    }

    private static String clipboard(MainActivity a) {
        return a.getSystemService(ClipboardManager.class).getPrimaryClip().getItemAt(0).getText().toString();
    }

    private static ActivityController<MainActivity> open(String id) {
        ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", id)).setup().visible();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return host;
    }

    private static TextView text(MainActivity a, String query) {
        for (TextView view : all(a, TextView.class)) {
            if (query.contentEquals(view.getText()) && view.isShown()) return view;
        }
        throw new AssertionError(query);
    }

    private static <T extends View> T described(MainActivity a, Class<T> type, String description) {
        for (T view : all(a, type)) {
            if (description.equals(view.getContentDescription())) return view;
        }
        throw new AssertionError(description);
    }

    private static <T extends View> List<T> all(MainActivity a, Class<T> type) {
        ArrayList<T> matches = new ArrayList<>();
        collect(a.findViewById(android.R.id.content), type, matches);
        return matches;
    }

    private static <T extends View> void collect(View view, Class<T> type, List<T> matches) {
        if (type.isInstance(view)) matches.add(type.cast(view));
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), type, matches);
        }
    }
}
