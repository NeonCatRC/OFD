package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import ru.neoncatrc.ofd.app.OfdSlideNotice;

final class NoticePages {
    private final Activity activity;
    private final String page;
    private final ArrayList<OfdSlideNotice> notices = new ArrayList<>();
    private TextView status;

    NoticePages(Activity activity, String page) {
        this.activity = activity;
        this.page = page;
    }

    View build() {
        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView title = text("Уведомления", 22);
        column.addView(title);
        column.addView(text("Сообщения о пакетах — демонстрация интерфейса.", 14));
        status = text("Готово к показу", 16);
        status.setContentDescription("Результат уведомления");
        column.addView(status);
        LinearLayout repeat = row(column);
        button(repeat, "Повторить", this::repeat);
        button(repeat, "Ошибка", this::failure);
        LinearLayout timing = row(column);
        button(timing, "Короткое · 2 с", () -> timed(OfdSlideNotice.LENGTH_SHORT));
        button(timing, "Длинное · 3,5 с", () -> timed(OfdSlideNotice.LENGTH_LONG));
        LinearLayout placement = row(column);
        button(placement, "Сверху", () -> persistent(true, false));
        button(placement, "Снизу", () -> persistent(false, false));
        LinearLayout interaction = row(column);
        button(interaction, "Нажатие", this::tap);
        button(interaction, "Действие", () -> persistent(false, true));
        button(column, "Очередь · 3 сообщения", this::queue);
        button(column, "Скрыть", () -> {
            clear();
            status.setText("Уведомление скрыто");
        });
        ScrollView scroll = new ScrollView(activity);
        scroll.setFitsSystemWindows(true);
        scroll.addView(column);
        if (!page.equals("cmp_notice")) scroll.post(this::repeat);
        return scroll;
    }

    private void repeat() {
        if (page.equals("cmp_notice")) timed(OfdSlideNotice.LENGTH_SHORT);
        else persistent(page.equals("cmp_notice_top"), page.equals("cmp_notice_action"));
    }

    private OfdSlideNotice create(String message, int duration, boolean top) {
        OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(activity, message,
                OfdSlideNotice.NOTICE_TYPE_SUCCESS, duration);
        notice.setSlideAnimEnable(true);
        notice.setSlideType(top ? OfdSlideNotice.SLIDE_TYPE_FROM_TOP : OfdSlideNotice.SLIDE_TYPE_FROM_BOTTOM);
        notice.setGravity(top ? Gravity.TOP : Gravity.BOTTOM);
        notices.add(notice);
        return notice;
    }

    private void timed(int duration) {
        clear();
        status.setText("Удалено 12 пакетов");
        create("Удалено 12 пакетов", duration, false).showNotice();
    }

    private void persistent(boolean top, boolean action) {
        clear();
        status.setText("Удалено 12 пакетов");
        OfdSlideNotice notice = create("Удалено 12 пакетов", OfdSlideNotice.LENGTH_SHORT, top);
        if (action) {
            LinearLayout content = new LinearLayout(activity);
            content.setGravity(Gravity.CENTER_VERTICAL);
            content.setBackgroundColor(activity.getResources().getColor(ru.neoncatrc.ofd.R.color.ofd_notice_success, activity.getTheme()));
            content.setPadding(dp(16), 0, dp(8), 0);
            content.setMinimumHeight(dp(64));
            TextView message = text("Удалено 12 пакетов", 16);
            message.setTextColor(Color.WHITE);
            content.addView(message, new LinearLayout.LayoutParams(0, -2, 1));
            TextView undo = text("Отменить", 16);
            undo.setTextColor(Color.WHITE);
            undo.setGravity(Gravity.CENTER);
            undo.setPadding(dp(16), dp(16), dp(16), dp(16));
            undo.setOnClickListener(v -> {
                notice.cancelNotice();
                status.setText("Восстановлено 12 пакетов");
            });
            content.addView(undo);
            notice.setCustomView(content);
        }
        notice.showNotice(true);
    }

    private void failure() {
        clear();
        status.setText("Не удалось загрузить пакеты");
        OfdSlideNotice notice = create("Не удалось загрузить пакеты", OfdSlideNotice.LENGTH_SHORT, false);
        notice.setNoticeType(OfdSlideNotice.NOTICE_TYPE_FAILURE);
        notice.showNotice(true);
    }

    private void tap() {
        clear();
        status.setText("Нажмите на уведомление");
        OfdSlideNotice notice = create("Список обновлён", OfdSlideNotice.LENGTH_LONG, false);
        notice.setOnClickNoticeListener(n -> {
            n.cancelNotice();
            status.setText("Уведомление открыто");
        });
        notice.showNotice(true);
    }

    private void queue() {
        clear();
        status.setText("Очередь: 3 сообщения");
        for (String message : new String[]{"Загрузка начата", "Загружено 12 пакетов", "Пакеты готовы к установке"}) {
            create(message, OfdSlideNotice.LENGTH_SHORT, false).showNotice();
        }
    }

    void clear() {
        for (int i = notices.size() - 1; i >= 0; i--) notices.get(i).cancelWithoutAnim();
        notices.clear();
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(activity);
        parent.addView(row);
        return row;
    }

    private void button(LinearLayout parent, String label, Runnable action) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setOnClickListener(v -> action.run());
        parent.addView(button, new LinearLayout.LayoutParams(-2, dp(48)));
    }

    private TextView text(String value, int sp) {
        TextView text = new TextView(activity);
        text.setText(value);
        text.setTextSize(sp);
        android.content.res.TypedArray colors = activity.obtainStyledAttributes(new int[]{ru.neoncatrc.ofd.R.attr.ofdColorOnSurface});
        text.setTextColor(colors.getColor(0, Color.BLACK));
        colors.recycle();
        text.setPadding(0, dp(8), 0, dp(8));
        return text;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}