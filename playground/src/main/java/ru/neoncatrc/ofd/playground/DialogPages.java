package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.content.DialogInterface;
import android.util.Pair;
import android.widget.EditText;
import android.widget.Toast;

import java.util.ArrayList;

import ru.neoncatrc.ofd.app.OfdAlertDialog;

/**
 * The dialogs of the cmp_dialog* pages (ComparePages shows one over an empty page): built 1:1 with
 * DialogPages of Flyme Playground — the same texts, buttons and items — but by OFD. Keep both sides in step.
 */
final class DialogPages {
    static final String[] IDS = {"cmp_dialog", "cmp_dialog_message", "cmp_dialog_three", "cmp_dialog_vertical",
            "cmp_dialog_red", "cmp_dialog_long", "cmp_dialog_list", "cmp_dialog_center", "cmp_dialog_single",
            "cmp_dialog_multi", "cmp_dialog_lines", "cmp_dialog_input", "cmp_dialog_bottom"};

    static final String TITLE = "Удалить журнал?";
    static final String MESSAGE = "Записи о применённых патчах будут удалены. Сами патчи останутся.";
    static final String[] ITEMS = {"Все приложения", "Сторонние", "Системные", "Отключённые"};
    static final String LONG = "Shizuku запускается один раз после каждой перезагрузки.\n\n"
            + "1. Включите «Отладку по Wi-Fi» в настройках разработчика.\n"
            + "2. Откройте Shizuku и нажмите «Сопряжение».\n"
            + "3. Введите код сопряжения из уведомления.\n"
            + "4. Нажмите «Запустить» и вернитесь в приложение.\n\n"
            + "Если служба остановилась, повторите шаги 3 и 4. Права, выданные приложению, при этом сохраняются: "
            + "выдавать их заново не нужно.\n\n"
            + "Без Shizuku доступны только патчи первого уровня: настройки, которые приложение меняет само.";

    private DialogPages() {}

    static OfdAlertDialog build(Context c, String id) {
        switch (id) {
            case "cmp_dialog_message":
                return new OfdAlertDialog.Builder(c)
                        .setMessage("Патчи применены")
                        .setPositiveButton("Понятно", null)
                        .create();
            case "cmp_dialog_three":
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Сохранить изменения?")
                        .setMessage("В профиле есть несохранённые изменения.")
                        .setPositiveButton("Сохранить", null)
                        .setNeutralButton("Не сохранять", null)
                        .setNegativeButton("Отмена", null)
                        .create();
            case "cmp_dialog_vertical":
                return new OfdAlertDialog.Builder(c)
                        .setTitle(TITLE)
                        .setMessage(MESSAGE)
                        .setPositiveButton("Удалить вместе с резервными копиями", null)
                        .setNegativeButton("Отмена", null)
                        .create();
            case "cmp_dialog_red":
                return new OfdAlertDialog.Builder(c)
                        .setTitle(TITLE)
                        .setMessage(MESSAGE)
                        .setPositiveButton("Удалить", null)
                        .setNegativeButton("Отмена", null)
                        .setHighLightButton(DialogInterface.BUTTON_POSITIVE, OfdAlertDialog.COLOR_RED)
                        .create();
            case "cmp_dialog_long":
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Как запустить Shizuku")
                        .setMessage(LONG + "\n\n" + LONG)
                        .setPositiveButton("Понятно", null)
                        .create();
            case "cmp_dialog_list":
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Показывать")
                        .setItems(ITEMS, null)
                        .create();
            case "cmp_dialog_center":
                return new OfdAlertDialog.Builder(c)
                        .setItems(ITEMS, null, true)
                        .create();
            case "cmp_dialog_single":
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Показывать")
                        .setSingleChoiceItems(ITEMS, 1, null)
                        .setNegativeButton("Отмена", null)
                        .create();
            case "cmp_dialog_multi":
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Показывать")
                        .setMultiChoiceItems(ITEMS, new boolean[]{true, false, true, false}, null)
                        .setPositiveButton("Готово", null)
                        .setNegativeButton("Отмена", null)
                        .create();
            case "cmp_dialog_lines": {
                ArrayList<Pair<String, String>> items = new ArrayList<>();
                items.add(new Pair<>("Обычное приложение", "Только настройки, которые приложение меняет само"));
                items.add(new Pair<>("Shizuku", "Скрытые настройки и отключение пакетов"));
                items.add(new Pair<>("Root", "Всё, включая системные файлы"));
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Уровень прав")
                        .setSingleMultipleLineChoiceItems(items, 1, null)
                        .create();
            }
            case "cmp_dialog_input": {
                EditText e = new ru.neoncatrc.ofd.widget.OfdDialogEditText(c);
                e.setText("Журнал");
                e.setSingleLine(true);
                e.setId(android.R.id.edit);
                e.setHint("Новое имя");
                e.setSelectAllOnFocus(true);
                return new OfdAlertDialog.Builder(c)
                        .setTitle("Переименовать")
                        .setView(e)
                        .setPositiveButton("Готово", (dialog, which) -> Toast.makeText(c,
                                "Сохранено: " + e.getText(), Toast.LENGTH_LONG).show())
                        .setNegativeButton("Отмена", (dialog, which) -> Toast.makeText(c,
                                "Отменено: Журнал", Toast.LENGTH_LONG).show())
                        .create();
            }
            case "cmp_dialog_bottom":
                return new OfdAlertDialog.BottomBuilder(c)
                        .setItems(new String[]{"Отправить", "Копировать", "Удалить"}, null, true)
                        .create();
            default:
                return new OfdAlertDialog.Builder(c)
                        .setTitle(TITLE)
                        .setMessage(MESSAGE)
                        .setPositiveButton("Удалить", null)
                        .setNegativeButton("Отмена", null)
                        .create();
        }
    }
}
