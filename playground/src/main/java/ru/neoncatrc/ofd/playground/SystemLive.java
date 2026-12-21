package ru.neoncatrc.ofd.playground;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Chronometer;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdSwitch;

/** Portable preview. No undocumented extras are sent to SystemUI. */
final class SystemLive {
    private static final String[] TEMPLATES = {"Одна строка", "С описанием", "Полоса прогресса",
            "Крупное значение", "Два показателя"};
    private static final String[] EVENTS = {"Прогресс", "Навигация", "Доставка", "Музыка", "Звонок",
            "Игра", "Ассистент", "Бот", "Связь", "Безопасность", "Без события"};
    private static final String[] CAPSULES = {"С процентом", "С названием", "С расстоянием"};
    private static final String STATE = "ofd.playground.live";
    private final SystemPages ui;
    private final CatalogPage page;
    private final SystemNotifications notifications;
    private int template = 2;
    private int event = 2;
    private int capsuleStyle;
    private int percent = 45;
    private long deadline;
    private OfdButton templateControl;
    private OfdButton eventControl;
    private OfdButton capsuleControl;
    private OfdSwitch showCapsule;
    private OfdSwitch timer;
    private OfdSlider slider;
    private TextView heading;
    private TextView detail;
    private TextView position;
    private TextView capsule;
    private Chronometer clock;
    private OfdLinearProgressIndicator progress;

    SystemLive(SystemPages ui) {
        this.ui = ui;
        page = ui.page;
        notifications = new SystemNotifications(ui);
    }

    void build() {
        Bundle saved = ui.host.getSavedStateRegistry().consumeRestoredStateForKey(STATE);
        if (saved != null) {
            template = saved.getInt("template");
            event = saved.getInt("event");
            capsuleStyle = saved.getInt("capsuleStyle");
            percent = saved.getInt("percent");
            deadline = saved.getLong("deadline");
        }
        LinearLayout panel = ui.column();
        capsule = ui.text("", true);
        capsule.setId(R.id.pg_system_capsule);
        clock = new Chronometer(ui.host);
        clock.setCountDown(true);
        clock.setOnChronometerTickListener(view -> {
            if (view.getBase() <= SystemClock.elapsedRealtime()) {
                view.stop();
                view.setText(R.string.pg_system_time_up);
                if (template == 1 || template == 2) detail.setText(description());
            }
        });
        for (TextView chip : new TextView[]{capsule, clock}) {
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(0xff191b23);
            pill.setCornerRadius(page.dp(24));
            chip.setTextColor(Color.WHITE);
            chip.setBackground(pill);
            chip.setGravity(Gravity.CENTER);
            chip.setPaddingRelative(page.dp(16), page.dp(6), page.dp(16), page.dp(6));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
            params.gravity = Gravity.CENTER_HORIZONTAL;
            params.bottomMargin = page.dp(12);
            panel.addView(chip, params);
        }
        heading = ui.text("", true);
        heading.setId(R.id.pg_system_preview);
        detail = ui.text("", false);
        progress = new OfdLinearProgressIndicator(ui.host);
        progress.setMax(100);
        panel.addView(heading);
        panel.addView(detail);
        panel.addView(progress, -1, -2);
        position = ui.text("", false);
        panel.addView(position);
        slider = new OfdSlider(ui.host);
        slider.setId(R.id.pg_system_progress);
        slider.setContentDescription("Прогресс события");
        slider.setRange(0, 100, 5);
        slider.setValue(percent);
        slider.setOnChangeListener((view, value, user) -> {
            percent = (int) value;
            render();
        });
        panel.addView(slider, -1, -2);
        page.sample("Капсула и карточка · образец в приложении", panel);
        page.note("Поля notification.live.* зависят от SystemUI Flyme. Здесь их вид смоделирован. "
                + "В шторку отправляется стандартное уведомление Android.");

        page.section("Сценарии");
        page.action("Доставка", "Маршрут и оставшееся расстояние", () -> preset(false));
        page.action("Таймер на пять минут", "Запустить обратный отсчёт в образце", () -> preset(true));
        templateControl = ui.choice("Шаблон карточки", TEMPLATES, template, i -> {
            template = i;
            render();
        });
        page.sample("Шаблон карточки", templateControl);
        eventControl = ui.choice("Событие", EVENTS, event, i -> {
            event = i;
            render();
        });
        page.sample("Событие", eventControl);
        capsuleControl = ui.choice("Вид капсулы", CAPSULES, capsuleStyle, i -> {
            capsuleStyle = i;
            render();
        });
        page.sample("Вид капсулы без таймера", capsuleControl);
        showCapsule = ui.toggle("Показывать капсулу", saved == null || saved.getBoolean("show"), on -> render());
        timer = ui.toggle("Обратный отсчёт", deadline != 0, on -> {
            deadline = on ? SystemClock.elapsedRealtime() + 300_000 : 0;
            render();
        });
        page.section("Панель уведомлений Android");
        ui.action("Показать или обновить", "Применить текущие значения к одной карточке", this::send);
        page.action("Убрать уведомление", "Образец останется на странице", notifications::removeLive);
        notifications.settings();
        ui.host.getSavedStateRegistry().registerSavedStateProvider(STATE, this::save);
        ui.host.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override public void onStart(LifecycleOwner owner) { render(); }
            @Override public void onStop(LifecycleOwner owner) { clock.stop(); }
        });
        render();
    }

    private Bundle save() {
        Bundle state = new Bundle();
        state.putInt("template", template);
        state.putInt("event", event);
        state.putInt("capsuleStyle", capsuleStyle);
        state.putInt("percent", percent);
        state.putLong("deadline", deadline);
        state.putBoolean("show", showCapsule.isChecked());
        return state;
    }

    private void preset(boolean timed) {
        template = timed ? 1 : 2;
        event = timed ? 0 : 2;
        capsuleStyle = timed ? 0 : 2;
        templateControl.setText(TEMPLATES[template]);
        eventControl.setText(EVENTS[event]);
        capsuleControl.setText(CAPSULES[capsuleStyle]);
        showCapsule.setChecked(true, false);
        timer.setChecked(timed, false);
        deadline = timed ? SystemClock.elapsedRealtime() + 300_000 : 0;
        slider.setValue(timed ? 0 : 45);
        render();
        page.scroll.smoothScrollTo(0, 0);
    }

    private String title() {
        if (timer.isChecked() && event == 0) return "Таймер";
        return event == EVENTS.length - 1 ? "OFD Playground" : EVENTS[event];
    }

    private String description() {
        if (timer.isChecked()) return deadline > SystemClock.elapsedRealtime() ? "Идёт обратный отсчёт" : "Время вышло";
        return switch (event) {
            case 1 -> "До следующего поворота " + (100 - percent) * 20 + " м";
            case 2 -> "До пункта выдачи " + (100 - percent) * 20 + " м";
            case 3 -> "Альбом «Путешествие» · " + percent + " %";
            case 4 -> "Конференция · " + percent + " % отведённого времени";
            case 5 -> "Загружено " + percent + " % карты";
            case 6 -> "Расшифровано " + percent + " % записи";
            case 7 -> "Обработано " + percent + " из 100 запросов";
            case 8 -> "Уровень сигнала · " + percent + " %";
            case 9 -> "Проверено " + percent + " % файлов";
            default -> "Выполнено " + percent + " %";
        };
    }

    private void render() {
        String amount = percent + " %";
        String distance = (100 - percent) * 20 + " м";
        capsule.setText(switch (capsuleStyle) {
            case 1 -> title();
            case 2 -> distance;
            default -> amount;
        });
        boolean visible = showCapsule.isChecked();
        boolean timed = timer.isChecked();
        capsuleControl.setEnabled(visible && !timed);
        capsule.setVisibility(visible && !timed ? View.VISIBLE : View.GONE);
        clock.setVisibility(visible && timed ? View.VISIBLE : View.GONE);
        if (visible && timed) {
            clock.setBase(deadline);
            clock.start();
        } else clock.stop();
        heading.setText(switch (template) {
            case 0 -> title() + " · " + amount;
            case 3 -> amount;
            case 4 -> amount + "   ·   " + distance;
            default -> title();
        });
        heading.setTextAppearance(template == 3 ? ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_HeadLine_Large
                : ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_Label_Large);
        detail.setVisibility(template == 0 ? View.GONE : View.VISIBLE);
        detail.setText(template == 3 || template == 4 ? title() : description());
        progress.setProgress(percent);
        progress.setVisibility(template == 2 ? View.VISIBLE : View.GONE);
        position.setText(ui.host.getString(R.string.pg_system_progress_label, amount));
    }

    private void send() {
        long remaining = deadline - SystemClock.elapsedRealtime();
        if (timer.isChecked() && remaining <= 0) {
            ui.feedback("Время вышло. Запустите таймер заново");
            return;
        }
        notifications.live(title(), description(), template == 2 ? percent : -1,
                timer.isChecked() ? remaining : 0);
    }
}
