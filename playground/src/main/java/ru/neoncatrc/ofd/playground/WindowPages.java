package ru.neoncatrc.ofd.playground;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Pair;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ListPopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.app.OfdLoadingDialog;
import ru.neoncatrc.ofd.app.OfdSlideNotice;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import ru.neoncatrc.ofd.widget.OfdLoadingView;
import ru.neoncatrc.ofd.widget.OfdPopupMenu;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdSwitch;
import ru.neoncatrc.ofd.widget.OfdToolbar;

/** Owns transient windows for one catalogue page. No system data or permissions are used. */
final class WindowPages {
    private static final String[] FOLDERS = {"Наброски", "Эскизы", "Иллюстрации", "В печать"};
    private static final String[] SHADES = {"Синий", "Изумрудный", "Коралловый", "Фиолетовый"};
    private static final int[] COLORS = {0xff2566d4, 0xff128268, 0xffd4564f, 0xff8054ba};
    private final CatalogPage page;
    private final MainActivity activity;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private Dialog dialog;
    private OfdPopupMenu menu;
    private ListPopupWindow listPopup;
    private OfdSlideNotice notice;
    private int folder;
    private boolean[] flags = {true, false, false, true};
    private String project = "Новый альбом";
    private boolean previewEnabled = true;
    private int qualityPercent = 80;
    private int shade;

    static void build(CatalogPage page) {
        WindowPages windows = new WindowPages(page);
        switch (page.id) {
            case "dialogs": windows.dialogs(); break;
            case "datedialogs": new WindowDates(page, windows).build(); break;
            case "popups": windows.popups(); break;
            case "list": new WindowList(page, windows).build(); break;
            case "rows": WindowRows.build(page); break;
            case "bars": new WindowBars(page, windows).build(); break;
            case "bottomnav": WindowNavigation.build(page); break;
            default: throw new IllegalArgumentException(page.id);
        }
    }

    private WindowPages(CatalogPage page) {
        this.page = page;
        activity = page.activity;
        page.onStop(this::close);
    }

    private void close() {
        timer.removeCallbacksAndMessages(null);
        if (dialog != null) dialog.dismiss();
        if (menu != null) menu.dismiss();
        if (listPopup != null) listPopup.dismiss();
        if (notice != null) notice.cancelWithoutAnim();
        dialog = null;
        menu = null;
        listPopup = null;
        notice = null;
    }

    void show(Dialog next) {
        close();
        dialog = next;
        dialog.show();
    }

    void show(OfdAlertDialog.Builder builder) {
        show(builder.create());
    }

    void result(String text) {
        if (notice != null) notice.cancelWithoutAnim();
        notice = OfdSlideNotice.makeSlideNotice(activity, text);
        notice.setSlideAnimEnable(true);
        notice.showNotice();
    }

    static int color(MainActivity activity, int attr) {
        return ComparePages.attrColor(activity, attr);
    }

    static TextView label(MainActivity context, String value, int size) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color(context, R.attr.ofdColorOnSurface));
        return text;
    }

    static LinearLayout column(MainActivity context) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        return root;
    }

    static OfdToolbar toolbar(CatalogPage page, String title) {
        OfdToolbar bar = new OfdToolbar(page.activity);
        bar.setId(ru.neoncatrc.ofd.playground.R.id.pg_catalog_toolbar);
        bar.setTitle(title);
        bar.setNavigationBack();
        bar.setNavigationOnClickListener(v -> page.activity.onBackPressed());
        bar.getMenu().add(0, 100, 100, "Открыть в Flyme").setOnMenuItemClickListener(item -> {
            ReferenceApp.open(page.activity, page.id);
            return true;
        });
        page.onStop(bar::hideOverflowMenu);
        return bar;
    }

    static GradientDrawable swatch(int color, int size) {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        dot.setSize(size, size);
        return dot;
    }

    private OfdAlertDialog.Builder alert() {
        return new OfdAlertDialog.Builder(activity);
    }

    private void dialogs() {
        page.section("Сообщения · OfdAlertDialog");
        page.action("Сообщение", "Подтверждение с двумя действиями", () ->
                show(alert().setTitle("Открыть альбом?").setMessage("Текущий эскиз останется в черновиках.")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Открыть", (d, i) -> result("Альбом открыт"))));
        page.action("Три кнопки", "Выбрать способ завершения работы", () ->
                show(alert().setTitle("Закрыть эскиз?").setMessage("У вас есть несохранённые линии.")
                        .setPositiveButton("Сохранить", (d, i) -> result("Эскиз сохранён"))
                        .setNegativeButton("Отмена", null)
                        .setNeutralButton("Без сохранения", (d, i) -> result("Изменения отменены"))));
        page.action("Выделенная кнопка", "Предупреждение перед удалением", () ->
                show(alert().setTitle("Убрать эскиз?").setMessage("Это пример. Ваши файлы не изменятся.")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Убрать", (d, i) -> result("Эскиз убран из примера"))
                        .setHighLightButton(DialogInterface.BUTTON_POSITIVE, OfdAlertDialog.COLOR_RED)));
        page.action("Без заголовка", "Короткий ответ", () ->
                show(alert().setMessage("В альбоме пока нет эскизов.").setPositiveButton("Понятно", null)));
        page.action("Обязательный ответ", "Касание снаружи и «Назад» не закроют окно", () ->
                show(alert().setCancelable(false).setTitle("Продолжить работу?")
                        .setPositiveButton("Да", (d, i) -> result("Продолжаем"))
                        .setNegativeButton("Нет", (d, i) -> result("Работа приостановлена"))));

        page.section("Списки и выбор");
        page.action("Список", "Выбрать папку сразу", () ->
                show(alert().setTitle("Папка альбома").setItems(FOLDERS, (d, i) -> selectFolder(i))));
        page.action("Список по центру", "Без заголовка", () ->
                show(alert().setItems(FOLDERS, (d, i) -> selectFolder(i), true)));
        page.action("Одиночный выбор", "Запоминает подтверждённую папку", () -> choose(false));
        page.action("Множественный выбор", "Отметьте папки для просмотра", this::multiple);
        page.action("Двухстрочный выбор", "У каждой папки есть пояснение", () -> choose(true));

        page.section("Содержимое");
        page.action("Свой вид", "Название, переключатель и ползунок OFD", () -> rename(true));
        page.action("Поле ввода", "Переименовать альбом", () -> rename(false));
        page.action("Снизу экрана", "Команды альбома", () ->
                show(new OfdAlertDialog.BottomBuilder(activity)
                        .setItems(new String[]{"Создать копию", "Закрепить", "В архив"},
                                (d, i) -> result(new String[]{"Копия создана", "Альбом закреплён", "В архиве"}[i]), true)));
        page.action("Загрузка", "OfdLoadingDialog на две секунды", () -> loading(false));
        page.action("Загрузка в диалоге", "OfdLoadingView внутри обычного диалога", () -> loading(true));
        page.action("Объяснение разрешений", "Пример без системного запроса", () ->
                show(alert().setTitle("Зачем нужен доступ к камере?")
                        .setMessage("Чтобы добавлять снимки в альбом. В этом примере камера не включается.")
                        .setPositiveButton("Понятно", null).setNegativeButton("Закрыть", null)));
        page.action("Диалог Android", "Оформление системы для сравнения", () ->
                show(new android.app.AlertDialog.Builder(activity).setTitle("Открыть альбом?")
                        .setMessage("Текущий эскиз останется в черновиках.")
                        .setPositiveButton("Открыть", (d, i) -> result("Альбом открыт"))
                        .setNegativeButton("Отмена", null).create()));
    }

    private void selectFolder(int index) {
        folder = index;
        result("Папка выбрана · " + FOLDERS[index]);
    }

    private void choose(boolean descriptions) {
        int[] pending = {folder};
        OfdAlertDialog.Builder builder = alert().setTitle("Папка альбома");
        DialogInterface.OnClickListener pick = (d, i) -> pending[0] = i;
        if (descriptions) {
            builder.setSingleMultipleLineChoiceItems(Arrays.asList(
                    Pair.create(FOLDERS[0], "Первые идеи"), Pair.create(FOLDERS[1], "На обсуждении"),
                    Pair.create(FOLDERS[2], "В работе"), Pair.create(FOLDERS[3], "Готовые листы")), folder, pick);
        } else builder.setSingleChoiceItems(FOLDERS, folder, pick);
        show(builder.setNegativeButton("Отмена", null)
                .setPositiveButton("Готово", (d, i) -> selectFolder(pending[0])));
    }

    private void multiple() {
        boolean[] pending = flags.clone();
        show(alert().setTitle("Показать папки")
                .setMultiChoiceItems(FOLDERS, pending, (d, i, checked) -> pending[i] = checked)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Применить", (d, i) -> {
                    flags = pending;
                    ArrayList<String> chosen = new ArrayList<>();
                    for (int j = 0; j < flags.length; j++) if (flags[j]) chosen.add(FOLDERS[j]);
                    result(chosen.isEmpty() ? "Папки скрыты" : String.join(", ", chosen));
                }));
    }

    private void rename(boolean options) {
        OfdDialogEditText input = new OfdDialogEditText(activity);
        input.setHint("Название альбома");
        input.setText(project);
        input.setSingleLine(true);
        input.setSelectAllOnFocus(true);
        OfdAlertDialog.Builder builder = alert().setNegativeButton("Отмена", null);
        if (!options) {
            show(builder.setTitle("Переименовать").setView(input)
                    .setPositiveButton("Готово", (d, i) -> saveTitle(input)));
            return;
        }
        LinearLayout form = column(activity);
        form.addView(input, -1, -2);
        OfdSwitch preview = new OfdSwitch(activity);
        preview.setText("Предпросмотр");
        preview.setChecked(previewEnabled, false);
        preview.setMinimumHeight(page.dp(48));
        form.addView(preview, -1, -2);
        TextView value = label(activity, "Качество " + qualityPercent + " %", 14);
        form.addView(value);
        OfdSlider quality = new OfdSlider(activity);
        quality.setContentDescription("Качество");
        quality.setRange(10, 100, 5);
        quality.setValue(qualityPercent);
        quality.setOnChangeListener((slider, v, user) -> value.setText("Качество " + (int) v + " %"));
        form.addView(quality, -1, -2);
        show(builder.setTitle("Параметры альбома").setView(form)
                .setPositiveButton("Готово", (d, i) -> {
                    previewEnabled = preview.isChecked();
                    qualityPercent = (int) quality.getValue();
                    saveTitle(input);
                }));
    }

    private void saveTitle(OfdDialogEditText input) {
        String title = input.getText().toString().trim();
        if (!title.isEmpty()) project = title;
        result(project + " · " + qualityPercent + " %" + (previewEnabled ? " · Предпросмотр" : ""));
    }

    private void loading(boolean inline) {
        Dialog next;
        if (inline) {
            OfdLoadingView indicator = new OfdLoadingView(activity);
            LinearLayout box = column(activity);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.addView(indicator, -2, -2);
            next = alert().setTitle("Подготовка альбома").setView(box)
                    .setNegativeButton("Отмена", null).create();
        } else {
            OfdLoadingDialog loading = new OfdLoadingDialog(activity);
            loading.setMessage("Подготовка альбома");
            next = loading;
        }
        show(next);
        timer.postDelayed(() -> {
            if (next.isShowing()) next.dismiss();
        }, 2000);
    }

    private void popups() {
        page.section("У элемента");
        page.action("Меню", "OfdPopupMenu с недоступной командой", () -> {
            close();
            menu = new OfdPopupMenu(activity, page.lastAnchor());
            menu.getMenu().add("Закрепить");
            menu.getMenu().add("Дублировать");
            menu.getMenu().add("Опубликовать").setEnabled(false);
            menu.setOnMenuItemClickListener(item -> {
                result("Выбрано · " + item.getTitle());
                return true;
            });
            menu.show();
        });
        page.action("Список у строки", "ListPopupWindow Android", () -> {
            close();
            listPopup = new ListPopupWindow(activity);
            listPopup.setAnchorView(page.lastAnchor());
            listPopup.setModal(true);
            listPopup.setWidth(Math.min(page.dp(244), page.lastAnchor().getWidth()));
            listPopup.setAdapter(new ArrayAdapter<>(activity, android.R.layout.simple_list_item_1, FOLDERS));
            listPopup.setOnItemClickListener((parent, v, position, id) -> {
                listPopup.dismiss();
                selectFolder(position);
            });
            listPopup.show();
        });
        page.action("Подсказка", "Всплывающее пояснение Android", () -> {
            View anchor = page.lastAnchor();
            anchor.setTooltipText("Для повторного показа удерживайте эту строку");
            anchor.performLongClick();
        });
        page.section("Сообщения");
        page.action("Toast Android", "Короткое системное сообщение", () ->
                Toast.makeText(activity, "Альбом открыт", Toast.LENGTH_SHORT).show());
        page.action("Завершение", "OFD через системный Toast", () ->
                OfdSlideNotice.makeNotice(activity, "Сохранено").show());
        page.action("Уведомление в окне", "OfdSlideNotice без разрешения на показ поверх приложений", () ->
                result("Эскиз добавлен"));
        page.link("Очередь сообщений", "Длительность, положение, действие и скрытие", "cmp_notice");

        page.section("Примеры на OfdAlertDialog");
        TextView preview = label(activity, "Цвет обложки", 16);
        preview.setGravity(Gravity.CENTER_VERTICAL);
        preview.setCompoundDrawablePadding(page.dp(12));
        page.sample("Выбранный цвет", preview);
        paint(preview);
        page.action("Палитра", "Выберите цвет для образца", () -> {
            LinearLayout choices = column(activity);
            OfdAlertDialog palette = alert().setTitle("Цвет обложки").setView(choices)
                    .setNegativeButton("Закрыть", null).create();
            for (int i = 0; i < SHADES.length; i++) {
                int index = i;
                TextView pick = label(activity, SHADES[i], 16);
                pick.setMinimumHeight(page.dp(52));
                pick.setGravity(Gravity.CENTER_VERTICAL);
                pick.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        swatch(COLORS[i], page.dp(24)), null, null, null);
                pick.setCompoundDrawablePadding(page.dp(14));
                pick.setOnClickListener(v -> {
                    shade = index;
                    paint(preview);
                    palette.dismiss();
                });
                choices.addView(pick, -1, -2);
            }
            show(palette);
        });
        page.action("Всплывающая карточка", "Пример карточки с выбранным цветом", () -> {
            TextView card = label(activity, project + " · " + preview.getText(), 18);
            card.setGravity(Gravity.CENTER);
            card.setCompoundDrawablePadding(page.dp(12));
            card.setCompoundDrawablesRelativeWithIntrinsicBounds(null,
                    swatch(COLORS[shade], page.dp(56)), null, null);
            show(alert().setView(card).setPositiveButton("Закрыть", null));
        });
        page.link("Проверка меню", "Края экрана, недоступные пункты и повторное открытие", "cmp_popup");
    }

    private void paint(TextView preview) {
        preview.setText(SHADES[shade]);
        preview.setCompoundDrawablesRelativeWithIntrinsicBounds(
                swatch(COLORS[shade], page.dp(28)), null, null, null);
    }
}
