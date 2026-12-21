package ru.neoncatrc.ofd.playground;

import android.app.PendingIntent;
import android.app.StatusBarManager;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.RequiresApi;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.Arrays;
import java.util.Calendar;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdSwitch;

/** User-initiated Android demonstrations. Opening a page never publishes anything. */
final class SystemPages {
    final CatalogPage page;
    final MainActivity host;

    static void build(CatalogPage page) {
        SystemPages ui = new SystemPages(page);
        switch (page.id) {
            case "notifs": new SystemNotifications(ui).styles(); break;
            case "live": new SystemLive(ui).build(); break;
            case "launcher": ui.launcher(); break;
            case "window": ui.window(); break;
            default: throw new IllegalArgumentException(page.id);
        }
    }

    private SystemPages(CatalogPage page) {
        this.page = page;
        host = page.activity;
    }

    static Intent route(Context context, String destination) {
        return new Intent(context, MainActivity.class).setAction(Intent.ACTION_VIEW)
                .putExtra("open", destination).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    static PendingIntent pending(Context context, String destination) {
        return PendingIntent.getActivity(context, destination.hashCode(), route(context, destination),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    void feedback(String message) {
        if (!host.isDestroyed() && !host.isFinishing()) Toast.makeText(host, message, Toast.LENGTH_SHORT).show();
    }

    void action(String label, String hint, Runnable run) {
        page.action(label, hint, () -> {
            try {
                run.run();
            } catch (ActivityNotFoundException | SecurityException | UnsupportedOperationException
                    | IllegalStateException unavailable) {
                feedback("Устройство не разрешило действие «" + label + "»");
            }
        });
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(host);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    TextView text(String value, boolean strong) {
        TextView text = new TextView(host);
        text.setTextAppearance(strong ? ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_Label_Large
                : ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_Body_Medium_Secondary);
        text.setText(value);
        text.setPaddingRelative(0, page.dp(4), 0, page.dp(4));
        return text;
    }

    OfdButton choice(String title, String[] options, int index, IntConsumer changed) {
        OfdButton button = new OfdButton(host, null, 0, ru.neoncatrc.ofd.R.style.Widget_Ofd_Button_Large_Tonal);
        button.setMinHeight(page.dp(48));
        button.setAllCaps(false);
        button.setText(options[index]);
        button.setOnClickListener(v -> {
            int current = Arrays.asList(options).indexOf(button.getText().toString());
            new OfdAlertDialog.Builder(host).setTitle(title)
                    .setSingleChoiceItems(options, current, (dialog, selected) -> {
                        dialog.dismiss();
                        button.setText(options[selected]);
                        changed.accept(selected);
                    }).setNegativeButton(android.R.string.cancel, null).show();
        });
        return button;
    }

    OfdSwitch toggle(String label, boolean checked, Consumer<Boolean> change) {
        return page.toggle(label, null, checked, (button, on) -> change.accept(on));
    }

    private void launcher() {
        page.section("Виджет «Ход дня»");
        LinearLayout sample = column();
        Runnable refresh = () -> {
            sample.removeAllViews();
            sample.addView(SystemWidget.card(host, Calendar.getInstance()).apply(host, sample), -1, -2);
        };
        refresh.run();
        page.sample("Так выглядит снимок на момент обновления", sample);
        action("Добавить виджет", "Лаунчер попросит подтвердить размещение", () -> {
            AppWidgetManager manager = AppWidgetManager.getInstance(host);
            boolean requested = manager != null && manager.isRequestPinAppWidgetSupported()
                    && manager.requestPinAppWidget(new ComponentName(host, SystemWidget.class), null, null);
            if (!requested) feedback("Откройте список виджетов рабочего стола и выберите OFD");
        });
        action("Обновить виджеты", "Пересчитать долю прошедших минут дня", () -> {
            refresh.run();
            int count = SystemWidget.refresh(host);
            feedback(count == 0 ? "Обновлён образец на странице" : "Обновлено виджетов — " + count);
        });
        page.note("Виджет Android обновляется при добавлении и вручную. Размытие и выравнивание Flyme зависят от лаунчера.");

        page.section("Число на значке");
        SystemNotifications notifications = new SystemNotifications(this);
        LinearLayout badge = column();
        TextView value = text(host.getString(R.string.pg_system_mail_count, 5), true);
        OfdSlider count = new OfdSlider(host);
        count.setRange(1, 30, 1);
        count.setValue(5);
        count.setContentDescription("Число писем");
        count.setOnChangeListener((slider, n, user) ->
                value.setText(host.getString(R.string.pg_system_mail_count, (int) n)));
        badge.addView(value);
        badge.addView(count, -1, -2);
        page.sample("Лаунчер может заменить число точкой", badge);
        action("Показать число", "Отправить уведомление Android со счётчиком", () ->
                notifications.badge((int) count.getValue()));
        action("Убрать счётчик", "Снять это уведомление", notifications::removeBadge);
        page.note("Прямое управление значком через закрытый интерфейс Flyme не используется.");

        page.section("Ярлыки");
        action("Добавить быстрые действия", "Удерживайте значок OFD, чтобы увидеть три команды", () -> {
            boolean added = host.getSystemService(ShortcutManager.class).addDynamicShortcuts(Arrays.asList(
                    shortcut("cmp_dialog", "Диалоги"), shortcut("notifs", "Уведомления"), shortcut("cmp_list", "Список")));
            feedback(added ? "Команды переданы лаунчеру" : "Попробуйте позже, Android ограничил обновления");
        });
        action("Снять быстрые действия", "Закреплённые ярлыки останутся", () -> {
            host.getSystemService(ShortcutManager.class).removeDynamicShortcuts(
                    Arrays.asList("cmp_dialog", "notifs", "cmp_list"));
            feedback("Быстрые действия сняты");
        });
        action("Закрепить «Цвета»", "Открывать палитру с рабочего стола", () -> {
            ShortcutManager manager = host.getSystemService(ShortcutManager.class);
            if (!manager.isRequestPinShortcutSupported() || !manager.requestPinShortcut(
                    shortcut("cmp_colors", "Цвета OFD"), null)) feedback("Лаунчер не принимает запрос на закрепление");
        });
        page.section("Быстрые настройки");
        if (Build.VERSION.SDK_INT >= 33) {
            action("Добавить плитку OFD", "Плитка откроет эту страницу", this::requestTile);
        } else {
            page.note("В редакторе быстрых настроек перетащите «OFD Playground» в шторку. Плитка откроет эту страницу.");
        }
    }

    private ShortcutInfo shortcut(String route, String label) {
        return new ShortcutInfo.Builder(host, route).setShortLabel(label)
                .setIcon(Icon.createWithResource(host, R.drawable.pg_system_launcher))
                .setIntent(route(host, route)).build();
    }

    @RequiresApi(33)
    private void requestTile() {
        StatusBarManager manager = host.getSystemService(StatusBarManager.class);
        if (manager == null) {
            feedback("Быстрые настройки недоступны");
            return;
        }
        manager.requestAddTileService(new ComponentName(host, SystemTile.class), host.getString(R.string.pg_system_tile_name),
                Icon.createWithResource(host, R.drawable.pg_system_icon), host.getMainExecutor(), result -> {
                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) feedback("Плитка добавлена");
                    else if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) feedback("Плитка уже есть");
                    else feedback("Плитка не добавлена");
                });
    }

    private void window() {
        Window window = host.getWindow();
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(window, window.getDecorView());
        int originalColor = window.getNavigationBarColor();
        int behavior = bars.getSystemBarsBehavior();
        boolean statusDark = bars.isAppearanceLightStatusBars();
        boolean navDark = bars.isAppearanceLightNavigationBars();
        int both = WindowInsetsCompat.Type.systemBars();
        page.section("Панели Android");
        OfdSwitch top = toggle("Тёмные значки строки состояния", statusDark, bars::setAppearanceLightStatusBars);
        OfdSwitch bottom = toggle("Тёмные значки навигации", navDark, bars::setAppearanceLightNavigationBars);
        OfdSwitch hidden = toggle("Полный экран", false, on -> {
            bars.setSystemBarsBehavior(on ? WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE : behavior);
            if (on) bars.hide(both);
            else bars.show(both);
        });
        action("Акцентная панель навигации", "Цвет основной кнопки OFD", () ->
                window.setNavigationBarColor(ComparePages.attrColor(host, ru.neoncatrc.ofd.R.attr.ofdColorPrimary)));
        Runnable restore = () -> {
            hidden.setChecked(false, false);
            top.setChecked(statusDark, false);
            bottom.setChecked(navDark, false);
            window.setNavigationBarColor(originalColor);
        };
        action("Вернуть оформление окна", "Исходные цвета, видимость и значки", restore);
        page.onStop(restore);
        page.note("Проведите от края, чтобы временно открыть панели. При уходе со страницы оформление восстановится. "
                + "Жестовая навигация и прошивка могут менять цвета. Применяется стандартный API Android.");

        page.section("Устройство");
        Configuration config = host.getResources().getConfiguration();
        String details = Build.MANUFACTURER + " " + Build.MODEL + "\nAndroid " + Build.VERSION.RELEASE
                + " · API " + Build.VERSION.SDK_INT + "\n" + config.screenWidthDp + " × " + config.screenHeightDp
                + " dp · " + config.densityDpi + " dpi\nШрифт " + Math.round(config.fontScale * 100) + " % · "
                + ((config.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES ?
                        "ночная тема" : "дневная тема");
        TextView report = text(details, true);
        report.setTextIsSelectable(true);
        page.sample("Текущая конфигурация", report);
        action("Скопировать сведения", "Только показанные строки", () -> page.copy(details));
    }
}
