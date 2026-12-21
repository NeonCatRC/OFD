package ru.neoncatrc.ofd.playground;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.PopupWindow;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.TimePicker;

import androidx.preference.ListPreference;
import androidx.preference.TwoStatePreference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;

import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.app.OfdLoadingDialog;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import ru.neoncatrc.ofd.widget.OfdListSelection;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdToolbar;
import ru.neoncatrc.ofd.widget.OfdToolbarModes;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w320dp-h600dp-night-mdpi")
public class WindowPagesTest {
    private static ActivityController<MainActivity> open(String id) {
        PlaygroundApp.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean("guard", false).commit();
        ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", id)).setup();
        shadowOf(Looper.getMainLooper()).idle();
        View root = host.get().getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 320, 600);
        return host;
    }

    private static <T extends View> T find(View root, Class<T> type, String label) {
        if (root.getVisibility() != View.VISIBLE) return null;
        if (type.isInstance(root) && (label == null || root instanceof TextView
                && label.contentEquals(((TextView) root).getText()))) return type.cast(root);
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                T match = find(group.getChildAt(i), type, label);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static void tap(View root, String text) {
        View target = find(root, TextView.class, text);
        assertNotNull(text, target);
        while (!target.isClickable() && target.getParent() instanceof View) target = (View) target.getParent();
        assertTrue(text, target.performClick());
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static <T extends Dialog> T dialog(Class<T> type) {
        Dialog last = ShadowDialog.getLatestDialog();
        assertTrue(type.getName(), type.isInstance(last));
        assertTrue(last.isShowing());
        return type.cast(last);
    }

    @Test public void editCommitsOnlyOnConfirmationAndLoadingStopsWithThePage() {
        try (ActivityController<MainActivity> host = open("dialogs")) {
            View root = host.get().getWindow().getDecorView();
            tap(root, "Свой вид");
            OfdAlertDialog first = dialog(OfdAlertDialog.class);
            View form = first.getWindow().getDecorView();
            assertNotNull(find(form, OfdSlider.class, null));
            find(form, OfdDialogEditText.class, null).setText("Полёт");
            first.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            tap(root, "Поле ввода");
            OfdAlertDialog second = dialog(OfdAlertDialog.class);
            OfdDialogEditText edit = find(second.getWindow().getDecorView(), OfdDialogEditText.class, "Полёт");
            assertNotNull(edit);
            edit.setText("Отменённое имя");
            second.getButton(DialogInterface.BUTTON_NEGATIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            tap(root, "Поле ввода");
            OfdAlertDialog third = dialog(OfdAlertDialog.class);
            assertNotNull(find(third.getWindow().getDecorView(), OfdDialogEditText.class, "Полёт"));
            third.dismiss();
            tap(root, "Загрузка");
            OfdLoadingDialog loading = dialog(OfdLoadingDialog.class);
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2100));
            assertFalse(loading.isShowing());
            tap(root, "Загрузка");
            OfdLoadingDialog again = dialog(OfdLoadingDialog.class);
            host.pause().stop();
            assertFalse(again.isShowing());
        }
    }

    @Test public void embeddedPickersAndSystemDateTimeFlowAreReachable() {
        try (ActivityController<MainActivity> host = open("datedialogs")) {
            View root = host.get().getWindow().getDecorView();
            tap(root, "Дата");
            OfdAlertDialog day = dialog(OfdAlertDialog.class);
            assertNotNull(find(day.getWindow().getDecorView(), DatePicker.class, null));
            day.dismiss();
            tap(root, "Время");
            OfdAlertDialog clock = dialog(OfdAlertDialog.class);
            assertTrue(find(clock.getWindow().getDecorView(), TimePicker.class, null).is24HourView());
            clock.dismiss();
            tap(root, "День и время");
            DatePickerDialog date = dialog(DatePickerDialog.class);
            date.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            dialog(TimePickerDialog.class).cancel();
        }
    }

    @Test public void paletteChangesThePreviewAndLeavingDismissesTheMenu() {
        try (ActivityController<MainActivity> host = open("popups")) {
            View root = host.get().getWindow().getDecorView();
            tap(root, "Палитра");
            OfdAlertDialog palette = dialog(OfdAlertDialog.class);
            tap(palette.getWindow().getDecorView(), "Изумрудный");
            assertFalse(palette.isShowing());
            assertNotNull(find(root, TextView.class, "Изумрудный"));
            tap(root, "Меню");
            PopupWindow popup = shadowOf(RuntimeEnvironment.getApplication()).getLatestPopupWindow();
            assertNotNull(popup);
            assertTrue(popup.isShowing());
            host.pause().stop();
            assertFalse(popup.isShowing());
        }
    }

    @Test public void selectionEditsOnlyLocalRowsAndBackEndsIt() {
        try (ActivityController<MainActivity> host = open("list")) {
            MainActivity activity = host.get();
            OfdRecyclerView contacts = activity.findViewById(R.id.pg_window_contacts);
            int total = contacts.getAdapter().getItemCount();
            OfdListSelection selection = contacts.getSelection();
            selection.start();
            selection.setItemSelected(1, true);
            selection.setItemSelected(5, true);
            View root = activity.getWindow().getDecorView();
            tap(root, "Удалить");
            dialog(OfdAlertDialog.class).getButton(DialogInterface.BUTTON_POSITIVE).performClick();
            shadowOf(Looper.getMainLooper()).idle();
            assertFalse(selection.isActive());
            assertEquals(total - 2, contacts.getAdapter().getItemCount());
            assertEquals(2L, contacts.getAdapter().getItemId(1));
            OfdToolbar bar = find(root, OfdToolbar.class, null);
            assertTrue(bar.getMenu().performIdentifierAction(2, 0));
            assertEquals(total, contacts.getAdapter().getItemCount());
            selection.selectAll();
            activity.onBackPressed();
            assertFalse(selection.isActive());
            assertFalse(activity.isFinishing());
        }
    }

    @Test public void preferenceExamplesHaveIndependentValuesAndActualGroups() {
        try (ActivityController<MainActivity> host = open("rows")) {
            WindowRows rows = (WindowRows) host.get().getSupportFragmentManager().findFragmentById(R.id.pg_window_rows);
            assertNotNull(rows);
            assertEquals(3, rows.getPreferenceScreen().getPreferenceCount());
            TwoStatePreference auto = rows.findPreference("window_rows_auto");
            assertTrue(auto.isChecked());
            auto.performClick();
            assertFalse(auto.isChecked());
            ListPreference size = rows.findPreference("window_rows_size");
            assertEquals("Средний", size.getSummary());
            size.setValueIndex(2);
            assertEquals("Большой", size.getSummary());
            ListPreference color = rows.findPreference("window_rows_color");
            assertNotNull(color.getIcon());
            assertFalse(color.isPersistent());
            color.performClick();
            shadowOf(Looper.getMainLooper()).idle();
            dialog(OfdAlertDialog.class).getListView().performItemClick(null, 2, 2);
            shadowOf(Looper.getMainLooper()).idle();
            assertEquals("Зелёный", color.getSummary());
            host.recreate();
            shadowOf(Looper.getMainLooper()).idle();
            WindowRows restored = (WindowRows) host.get().getSupportFragmentManager()
                    .findFragmentById(R.id.pg_window_rows);
            assertEquals("Зелёный", restored.findPreference("window_rows_color").getSummary());
            assertNotNull(restored.findPreference("window_rows_color").getIcon());
        }
    }

    @Test public void toolbarSearchSelectionTabsAndEditingShareOneCollection() {
        try (ActivityController<MainActivity> host = open("bars")) {
            MainActivity activity = host.get();
            View root = activity.getWindow().getDecorView();
            OfdToolbar bar = find(root, OfdToolbar.class, null);
            OfdToolbarModes modes = find(root, OfdToolbarModes.class, null);
            tap(root, "Вкладки");
            assertEquals(3, bar.getTabs().getTabCount());
            tap(root, "Поиск в заголовке");
            assertEquals(OfdToolbarModes.Mode.SEARCH, modes.getMode());
            modes.getSearchView().setQuery("Архитектура");
            assertNotNull(find(root, TextView.class, "Архитектура · 1"));
            assertNull(find(root, TextView.class, "Портреты · 1"));
            modes.finish();
            tap(root, "Мультивыбор");
            assertEquals(OfdToolbarModes.Mode.SELECTION, modes.getMode());
            tap(root, "В избранное");
            assertEquals(OfdToolbarModes.Mode.NORMAL, modes.getMode());
            bar.getTabs().setSelectedTab(1);
            assertNotNull(find(root, TextView.class, "Архитектура · 1"));
            tap(root, "Отмена и Готово");
            find(root, OfdDialogEditText.class, null).setText("Лето");
            tap(root, "Готово");
            assertEquals("Лето", bar.getTitle().toString());
            assertFalse(activity.isFinishing());
        }
    }

    @Test public void bottomDestinationsRetainTheReadState() {
        try (ActivityController<MainActivity> host = open("bottomnav")) {
            MainActivity activity = host.get();
            View root = activity.getWindow().getDecorView();
            RadioGroup nav = activity.findViewById(R.id.pg_window_navigation);
            assertEquals(4, nav.getChildCount());
            nav.getChildAt(2).performClick();
            tap(root, "Прочитать всё");
            nav.getChildAt(1).performClick();
            nav.getChildAt(2).performClick();
            assertNotNull(find(root, TextView.class, "Все сообщения прочитаны"));
        }
    }
}
