package ru.neoncatrc.ofd.playground;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.icu.util.ChineseCalendar;
import android.view.View;
import android.widget.DatePicker;
import android.widget.HorizontalScrollView;
import android.widget.TextView;
import android.widget.TimePicker;

import java.text.DateFormat;
import java.util.Calendar;

import ru.neoncatrc.ofd.app.OfdAlertDialog;

/** Android pickers and OFD dialog compositions sharing a draft appointment. */
final class WindowDates {
    private final MainActivity activity;
    private final CatalogPage page;
    private final WindowPages windows;
    private final Calendar date = Calendar.getInstance();
    private final TextView summary;

    WindowDates(CatalogPage page, WindowPages windows) {
        this.page = page;
        activity = page.activity;
        this.windows = windows;
        summary = WindowPages.label(activity, "", 18);
    }

    void build() {
        page.sample("Встреча", summary);
        refresh();
        page.note("Здесь работают селекторы Android. Выбранные значения меняются только в этом примере.");
        page.section("Барабаны в диалогах OFD");
        page.action("Дата", "День, месяц и год", () -> datePicker(false));
        page.action("Время", "24-часовой формат", this::timePicker);
        page.section("Диалоги Android");
        page.action("Выбрать дату", "Системный DatePickerDialog", () -> androidDate(false));
        page.action("Выбрать время", "Системный TimePickerDialog в 12-часовом формате",
                () -> androidTime((Calendar) date.clone(), false));
        page.section("Другие варианты");
        page.action("Месяц сеткой", "Календарь Android в OfdAlertDialog", () -> datePicker(true));
        page.action("Лунная дата", "Перевод выбранного дня по китайскому календарю Android", () -> {
            ChineseCalendar lunar = new ChineseCalendar();
            lunar.setTimeInMillis(date.getTimeInMillis());
            String month = lunar.get(android.icu.util.Calendar.IS_LEAP_MONTH) == 1
                    ? "Дополнительный месяц " : "Месяц ";
            windows.show(new OfdAlertDialog.Builder(activity).setTitle(day())
                    .setMessage(month + (lunar.get(android.icu.util.Calendar.MONTH) + 1)
                            + ", день " + lunar.get(android.icu.util.Calendar.DAY_OF_MONTH))
                    .setPositiveButton("Закрыть", null)
                    .setNeutralButton("Изменить дату", (d, i) -> androidDate(false)));
        });
        page.action("День и время", "Два шага. Отмена на любом шаге сохраняет исходное значение",
                () -> androidDate(true));
    }

    private String day() {
        return DateFormat.getDateInstance(DateFormat.LONG).format(date.getTime());
    }

    private void refresh() {
        summary.setText(day() + " · " + DateFormat.getTimeInstance(DateFormat.SHORT).format(date.getTime()));
    }

    private void androidDate(boolean includeTime) {
        Calendar pending = (Calendar) date.clone();
        windows.show(new DatePickerDialog(activity, (picker, y, m, d) -> {
            pending.set(y, m, d);
            if (includeTime) androidTime(pending, true);
            else {
                date.setTimeInMillis(pending.getTimeInMillis());
                refresh();
            }
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)));
    }

    private void androidTime(Calendar pending, boolean fullDay) {
        windows.show(new TimePickerDialog(activity, (picker, hour, minute) -> {
            pending.set(Calendar.HOUR_OF_DAY, hour);
            pending.set(Calendar.MINUTE, minute);
            date.setTimeInMillis(pending.getTimeInMillis());
            refresh();
        }, pending.get(Calendar.HOUR_OF_DAY), pending.get(Calendar.MINUTE), fullDay));
    }

    private void datePicker(boolean calendar) {
        DatePicker picker = (DatePicker) activity.getLayoutInflater().inflate(
                calendar ? R.layout.pg_window_calendar : R.layout.pg_window_date, null);
        picker.init(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), null);
        embedded("Дата встречи", picker, () ->
                date.set(picker.getYear(), picker.getMonth(), picker.getDayOfMonth()));
    }

    private void timePicker() {
        TimePicker picker = (TimePicker) activity.getLayoutInflater().inflate(R.layout.pg_window_time, null);
        picker.setIs24HourView(true);
        picker.setHour(date.get(Calendar.HOUR_OF_DAY));
        picker.setMinute(date.get(Calendar.MINUTE));
        embedded("Время встречи", picker, () -> {
            date.set(Calendar.HOUR_OF_DAY, picker.getHour());
            date.set(Calendar.MINUTE, picker.getMinute());
        });
    }

    private void embedded(String title, View picker, Runnable commit) {
        HorizontalScrollView viewport = new HorizontalScrollView(activity);
        viewport.setFillViewport(true);
        viewport.addView(picker, -2, -2);
        windows.show(new OfdAlertDialog.Builder(activity).setTitle(title).setView(viewport)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Готово", (d, i) -> {
                    picker.clearFocus();
                    commit.run();
                    refresh();
                }));
    }
}
