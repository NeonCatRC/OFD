package ru.neoncatrc.ofd.playground;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.os.SystemClock;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Chronometer;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;
import android.widget.TimePicker;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Locale;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import ru.neoncatrc.ofd.widget.OfdSearchView;

final class ElementInputs extends ElementPages {
    private Dialog pickerDialog;

    ElementInputs(CatalogPage page) { super(page); }

    void text() {
        page.section("Поля ввода");
        OfdDialogEditText input = new OfdDialogEditText(activity);
        input.setHint("Подсказка в поле");
        input.setSingleLine();
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        TextView remaining = status("");
        remaining.setVisibility(View.GONE);
        watch(input, value -> {
            remaining.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE);
            remaining.setText(value.length() + " из 32");
        });
        page.sample("EditText · Widget.Ofd.DialogEditText", column(input, remaining));

        EditText plain = new EditText(activity);
        plain.setHint("android.widget.EditText");
        page.sample("EditText без стиля · Android SDK в текущей теме", plain);

        OfdSearchView search = new OfdSearchView(activity);
        search.setHint("Поиск");
        String[] tags = {"OFD", "Meizu 21 Pro", "Android 16", "UI", "Playground", "Книги", "Фото"};
        TextView results = label("");
        results.setVisibility(View.GONE);
        watch(search.getEditText(), query -> {
            StringBuilder found = new StringBuilder();
            results.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
            for (String name : tags) {
                if (name.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT))) {
                    if (found.length() > 0) found.append(" · ");
                    found.append(name);
                }
            }
            results.setText(found.length() == 0 ? "Совпадений нет" : found.toString());
        });
        page.sample("OfdSearchView · поиск и очистка", column(search, results));
        EditText firstName = new EditText(activity);
        firstName.setHint("Как вас зовут");
        firstName.setSingleLine();
        firstName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        firstName.setId(View.generateViewId());
        TextView nameLabel = label("Имя");
        nameLabel.setLabelFor(firstName.getId());
        page.sample("EditText с подписью · Android SDK", inline(12, nameLabel, firstName));
        OfdDialogEditText pin = new OfdDialogEditText(activity);
        pin.setHint("Четыре цифры");
        pin.setSingleLine();
        pin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        pin.setSaveEnabled(false);
        pin.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        pin.setGravity(Gravity.CENTER);
        pin.setMinHeight(dp(56));
        TextView length = status("");
        length.setVisibility(View.GONE);
        watch(pin, code -> {
            length.setVisibility(code.isEmpty() ? View.GONE : View.VISIBLE);
            length.setText(code.length() == 4 ? "Код введён" : "Цифр " + code.length() + " из 4");
        });
        page.onStop(() -> pin.setText(""));
        page.sample("PIN · ввод Android в поле OFD", column(pin, length));

        page.section("Текст и метки");
        TextView paragraph = label("В небольшом окне истории занимают несколько строк. "
                + "На широком экране помещается больше слов, а крупный шрифт сокращает строку. "
                + "Раскройте этот пример целиком и сверните его снова, чтобы сравнить оба состояния.");
        paragraph.setMaxLines(2);
        paragraph.setEllipsize(TextUtils.TruncateAt.END);
        OfdButton fold = button("Читать дальше");
        fold.setOnClickListener(v -> {
            boolean expand = paragraph.getMaxLines() == 2;
            paragraph.setMaxLines(expand ? Integer.MAX_VALUE : 2);
            fold.setText(expand ? "Свернуть" : "Читать дальше");
        });
        paragraph.setOnClickListener(v -> fold.performClick());
        page.sample("TextView · свёрнут до двух строк, нажмите", column(paragraph, fold));

        TextView marquee = label("На этой строке текст движется от края до края. Нажмите, чтобы остановить или продолжить движение.");
        marquee.setSingleLine();
        marquee.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        marquee.setMarqueeRepeatLimit(-1);
        marquee.setSelected(true);
        marquee.setMinHeight(dp(48));
        marquee.setGravity(Gravity.CENTER_VERTICAL);
        marquee.setOnClickListener(v -> v.setSelected(!v.isSelected()));
        marquee.setMaxWidth(dp(240));
        page.sample("Бегущая строка · нажмите для паузы", wrap(marquee));
        TextView adaptive = label("Текст подстраивается под ширину");
        adaptive.setMaxLines(1);
        adaptive.setAutoSizeTextTypeUniformWithConfiguration(10, 26, 1, TypedValue.COMPLEX_UNIT_SP);
        page.sample("TextView · адаптивный и обычный размер", column(adaptive, label("Обычный текст")));

        LinearLayout chips = row();
        for (String name : tags) {
            OfdButton chip = button(name, R.style.Widget_Ofd_Button_Tonal);
            chip.setOnClickListener(v -> search.setQuery(name.equals(search.getQuery().toString()) ? "" : name));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMarginEnd(dp(6));
            chips.addView(chip, lp);
        }
        TextView chosen = status("Нажмите на метку, чтобы задать запрос");
        watch(search.getEditText(), query -> {
            chosen.setText(query.isEmpty() ? "Все метки" : "Запрос «" + query + "»");
            for (int i = 0; i < chips.getChildCount(); i++) {
                OfdButton chip = (OfdButton) chips.getChildAt(i);
                chip.setSelected(query.contentEquals(chip.getText()));
            }
        });
        page.sample("Метки и поиск", column(scrollLine(chips), chosen));
        stopwatch();
        page.note("Перенос, бегущая строка и секундомер используют Android SDK.");
        page.link("Поиск", "Отдельная страница поиска", "cmp_search");
        page.link("Поле в диалоге", "Ввод и подтверждение текста", "cmp_dialog_input");
    }

    private void stopwatch() {
        Chronometer clock = new Chronometer(activity);
        clock.setTextAppearance(R.style.TextAppearance_Ofd_HeadLine_Large);
        clock.setGravity(Gravity.CENTER);
        OfdButton pause = button("Пауза");
        OfdButton reset = button("Сброс");
        long[] elapsed = {0};
        Runnable stop = () -> {
            if (pause.isSelected()) return;
            elapsed[0] = SystemClock.elapsedRealtime() - clock.getBase();
            clock.stop();
            pause.setSelected(true);
            pause.setText("Запуск");
        };
        pause.setOnClickListener(v -> {
            if (pause.isSelected()) {
                clock.setBase(SystemClock.elapsedRealtime() - elapsed[0]);
                clock.start();
                pause.setSelected(false);
                pause.setText("Пауза");
            } else stop.run();
        });
        reset.setOnClickListener(v -> {
            elapsed[0] = 0;
            clock.setBase(SystemClock.elapsedRealtime());
        });
        clock.start();
        page.onStop(stop);
        page.sample("Секундомер", column(clock, cells(pause, reset)));
    }

    void pickers() {
        page.section("Барабаны Android SDK");
        Calendar selection = Calendar.getInstance();
        DateFormat longDate = DateFormat.getDateInstance(DateFormat.FULL, Locale.forLanguageTag("ru"));
        NumberPicker day = wheel("День", 1, 31, selection.get(Calendar.DAY_OF_MONTH));
        NumberPicker month = wheel("Месяц", 1, 12, selection.get(Calendar.MONTH) + 1);
        NumberPicker year = wheel("Год", 1900, 2100, selection.get(Calendar.YEAR));
        NumberPicker hour = wheel("Часы", 0, 23, selection.get(Calendar.HOUR_OF_DAY));
        NumberPicker minute = wheel("Минуты", 0, 59, selection.get(Calendar.MINUTE));
        TextView date = status("");
        TextView time = status("");
        Runnable refresh = () -> {
            // Set the first day before changing the month to avoid rolling into March from January 31.
            selection.set(year.getValue(), month.getValue() - 1, 1, hour.getValue(), minute.getValue());
            day.setMaxValue(selection.getActualMaximum(Calendar.DAY_OF_MONTH));
            selection.set(Calendar.DAY_OF_MONTH, day.getValue());
            date.setText(longDate.format(selection.getTime()));
            time.setText(String.format(Locale.ROOT, "%02d:%02d", hour.getValue(), minute.getValue()));
        };
        for (NumberPicker wheel : new NumberPicker[]{day, month, year, hour, minute}) {
            wheel.setOnValueChangedListener((v, oldValue, newValue) -> refresh.run());
        }
        refresh.run();
        OfdButton calendar = button("Открыть календарь");
        calendar.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(activity, (picker, y, m, d) -> {
                year.setValue(y);
                month.setValue(m + 1);
                day.setMaxValue(31);
                day.setValue(d);
                refresh.run();
            }, year.getValue(), month.getValue() - 1, day.getValue());
            Calendar bounds = Calendar.getInstance();
            bounds.clear();
            bounds.set(year.getMinValue(), Calendar.JANUARY, 1);
            dialog.getDatePicker().setMinDate(bounds.getTimeInMillis());
            bounds.set(year.getMaxValue(), Calendar.DECEMBER, 31);
            dialog.getDatePicker().setMaxDate(bounds.getTimeInMillis());
            show(dialog);
        });
        page.sample("NumberPicker · день, месяц, год", cells(day, month, year));

        OfdButton clock = button("Открыть часы");
        clock.setOnClickListener(v -> show(new TimePickerDialog(activity, (picker, h, m) -> {
            hour.setValue(h);
            minute.setValue(m);
            refresh.run();
        }, hour.getValue(), minute.getValue(), true)));
        page.sample("NumberPicker · часы и минуты", cells(hour, minute));
        page.onStop(() -> {
            if (pickerDialog != null) pickerDialog.dismiss();
        });

        String[] names = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
        NumberPicker weekday = wheel("День недели", 0, names.length - 1, 2);
        weekday.setDisplayedValues(names);
        TextView chosen = status("Выбрана среда");
        weekday.setOnValueChangedListener((v, oldValue, value) -> chosen.setText("День недели · " + names[value]));
        weekday.setMinimumHeight(dp(200));
        page.sample("NumberPicker · дни недели", column(weekday, chosen));

        NumberPicker minutes = wheel("Минуты таймера", 0, 99, 5);
        NumberPicker seconds = wheel("Секунды таймера", 0, 59, 30);
        TextView total = status("");
        NumberPicker.OnValueChangeListener duration = (v, before, now) ->
                total.setText("Всего секунд · " + (minutes.getValue() * 60 + seconds.getValue()));
        minutes.setOnValueChangedListener(duration);
        seconds.setOnValueChangedListener(duration);
        duration.onValueChange(minutes, 0, minutes.getValue());
        page.sample("Группа чисел · минуты и секунды", column(cells(minutes, seconds), total));

        page.section("Классические пикеры");
        DatePicker classic = (DatePicker) activity.getLayoutInflater().inflate(
                ru.neoncatrc.ofd.playground.R.layout.pg_element_date, page.body, false);
        page.sample("DatePicker · Android SDK", scrollLine(inline(0, classic)));
        TimePicker classicTime = (TimePicker) activity.getLayoutInflater().inflate(
                ru.neoncatrc.ofd.playground.R.layout.pg_element_time, page.body, false);
        classicTime.setIs24HourView(true);
        page.sample("TimePicker · Android SDK", scrollLine(inline(0, classicTime)));
        OfdButton mode = button("Перейти на 12 часов");
        mode.setOnClickListener(v -> {
            classicTime.setIs24HourView(!classicTime.is24HourView());
            mode.setText(classicTime.is24HourView() ? "Перейти на 12 часов" : "Перейти на 24 часа");
        });
        page.sample("Формат времени · TimePicker", mode);
        page.sample("Дата и время · выбор в системных окнах", column(date, time, calendar, clock));
        LinearLayout repeat = column();
        for (String name : names) {
            ru.neoncatrc.ofd.widget.OfdCheckBox box = new ru.neoncatrc.ofd.widget.OfdCheckBox(activity);
            box.setText(name);
            box.setMinHeight(dp(44));
            box.setChecked(repeat.getChildCount() < 5, false);
            repeat.addView(box, -1, -2);
        }
        page.sample("Повтор по дням недели · OfdCheckBox", repeat);
        page.note("Барабаны и диалоги используют Android SDK. В OFD отдельных компонентов для выбора даты и времени пока нет.");
    }

    private NumberPicker wheel(String title, int min, int max, int value) {
        NumberPicker picker = new NumberPicker(activity);
        picker.setContentDescription(title);
        picker.setMinValue(min);
        picker.setMaxValue(max);
        picker.setValue(value);
        picker.setWrapSelectorWheel(true);
        picker.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        if (max < 100) picker.setFormatter(n -> String.format(Locale.ROOT, "%02d", n));
        return picker;
    }

    private void show(Dialog dialog) {
        if (pickerDialog != null) pickerDialog.dismiss();
        pickerDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (pickerDialog == d) pickerDialog = null;
        });
        dialog.show();
    }
}
