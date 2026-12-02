package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdStatusBanner;

final class FlymeCePlanPage {
    private enum Phase { READY, RUNNING, ERROR, COMPLETE }
    private enum Warning { NONE, ROOT_EXPIRED, UNKNOWN_SYSTEM }
    private static final int TOTAL = 4;
    private final Activity activity;
    private int step;
    private Phase phase;
    private Warning warning;
    private boolean statusCleared;
    private OfdStatusBanner banner;
    private OfdLinearProgressIndicator progress;
    private TextView stepText;
    private Button start;
    private Button next;
    private Button fail;
    private Button clear;

    FlymeCePlanPage(Activity activity, Bundle state) {
        this.activity = activity;
        step = state == null ? 0 : state.getInt("plan.step", 0);
        phase = state == null ? Phase.READY : Phase.valueOf(state.getString("plan.phase", "READY"));
        warning = state == null ? Warning.NONE : Warning.valueOf(state.getString("plan.warning", "NONE"));
        statusCleared = state != null && state.getBoolean("plan.statusCleared");
    }

    View build() {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(20));
        content.addView(text("План FlymeCE", R.style.TextAppearance_Ofd_HeadLine_Small));
        content.addView(text("Локальная демонстрация без изменения системы", R.style.TextAppearance_Ofd_Body_Medium_Secondary));
        stepText = text("", R.style.TextAppearance_Ofd_Body_Large);
        stepText.setId(ru.neoncatrc.ofd.playground.R.id.pg_plan_step);
        content.addView(stepText);
        progress = new OfdLinearProgressIndicator(activity);
        progress.setId(ru.neoncatrc.ofd.playground.R.id.pg_plan_progress);
        progress.setMax(TOTAL);
        content.addView(progress, new LinearLayout.LayoutParams(-1, -2));
        banner = new OfdStatusBanner(activity);
        banner.setId(ru.neoncatrc.ofd.playground.R.id.pg_plan_status);
        LinearLayout.LayoutParams bannerParams = new LinearLayout.LayoutParams(-1, -2);
        bannerParams.topMargin = dp(16);
        bannerParams.bottomMargin = dp(16);
        content.addView(banner, bannerParams);
        LinearLayout execution = row(content);
        start = button(execution, "Начать", () -> {
            step = 1;
            phase = Phase.RUNNING;
            statusCleared = false;
            render();
        });
        next = button(execution, "Следующий шаг", () -> {
            if (phase != Phase.RUNNING || warning != Warning.NONE) return;
            step++;
            if (step == TOTAL) phase = Phase.COMPLETE;
            render();
        });
        LinearLayout failure = row(content);
        fail = button(failure, "Ошибка шага", () -> {
            phase = Phase.ERROR;
            render();
        });
        button(failure, "Сбросить", () -> {
            step = 0;
            phase = Phase.READY;
            warning = Warning.NONE;
            statusCleared = false;
            render();
        });
        LinearLayout warnings = row(content);
        button(warnings, "Root истёк", () -> showWarning(Warning.ROOT_EXPIRED));
        button(warnings, "Неизвестная ОС", () -> showWarning(Warning.UNKNOWN_SYSTEM));
        clear = button(row(content), "Очистить статус", () -> {
            statusCleared = true;
            render();
        });
        render();
        ScrollView scroll = new ScrollView(activity);
        scroll.setFitsSystemWindows(true);
        scroll.addView(content);
        return scroll;
    }

    void save(Bundle state) {
        state.putInt("plan.step", step);
        state.putString("plan.phase", phase.name());
        state.putString("plan.warning", warning.name());
        state.putBoolean("plan.statusCleared", statusCleared);
    }

    private void showWarning(Warning value) {
        warning = value;
        statusCleared = false;
        render();
    }

    private void render() {
        stepText.setText("Шаг " + step + " из " + TOTAL);
        progress.setProgress(step, false);
        progress.setContentDescription("Ход плана");
        boolean ready = phase == Phase.READY || phase == Phase.COMPLETE;
        start.setEnabled(ready && warning == Warning.NONE);
        next.setEnabled(phase == Phase.RUNNING && warning == Warning.NONE);
        fail.setEnabled(phase == Phase.RUNNING && warning == Warning.NONE);
        clear.setEnabled(ready && warning == Warning.NONE && !statusCleared);
        banner.clearAction();
        if (warning != Warning.NONE) {
            banner.setStatus(OfdStatusBanner.Severity.WARNING,
                    warning == Warning.ROOT_EXPIRED ? "Доступ root истёк" : "Система не определена",
                    "План приостановлен. Проверьте доступ и совместимость перед продолжением.");
            banner.setAction("Восстановить", v -> {
                warning = Warning.NONE;
                render();
            });
        } else if (statusCleared) {
            banner.clear();
        } else {
            switch (phase) {
                case READY:
                    banner.setStatus(OfdStatusBanner.Severity.INFO, "План готов", "Можно начать четыре демонстрационных шага.");
                    break;
                case RUNNING:
                    banner.setStatus(OfdStatusBanner.Severity.INFO, "Выполняется шаг " + step,
                            "Переход к следующему шагу выполняется кнопкой.");
                    break;
                case ERROR:
                    banner.setStatus(OfdStatusBanner.Severity.ERROR, "Ошибка шага " + step,
                            "План остановлен. Повторите текущий шаг, чтобы продолжить.");
                    banner.setAction("Повторить шаг", v -> {
                        phase = Phase.RUNNING;
                        render();
                    });
                    break;
                case COMPLETE:
                    banner.setStatus(OfdStatusBanner.Severity.SUCCESS, "План завершён", "Все четыре шага выполнены.");
                    break;
            }
        }
    }

    private LinearLayout row(LinearLayout content) {
        LinearLayout row = new LinearLayout(activity);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        content.addView(row, params);
        return row;
    }

    private Button button(LinearLayout row, String label, Runnable action) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        if (row.getChildCount() != 0) params.setMarginStart(dp(8));
        row.addView(button, params);
        return button;
    }

    private TextView text(String value, int appearance) {
        TextView text = new TextView(activity);
        text.setTextAppearance(appearance);
        text.setText(value);
        text.setPadding(0, dp(8), 0, dp(8));
        return text;
    }

    private int dp(int value) { return ComparePages.dp(activity, value); }
}