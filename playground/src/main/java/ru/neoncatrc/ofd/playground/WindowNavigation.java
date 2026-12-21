package ru.neoncatrc.ofd.playground;

import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import ru.neoncatrc.ofd.widget.OfdButton;

/** A bottom destination strip composed from Android radio buttons. */
final class WindowNavigation {
    static void build(CatalogPage page) {
        MainActivity activity = page.activity;
        LinearLayout root = WindowPages.column(activity);
        root.setFitsSystemWindows(true);
        root.addView(WindowPages.toolbar(page, "Нижняя навигация"), -1, -2);
        ScrollView scroll = new ScrollView(activity);
        LinearLayout body = WindowPages.column(activity);
        body.setPadding(page.dp(20), page.dp(20), page.dp(20), page.dp(20));
        TextView hint = WindowPages.label(activity, "Пример на RadioGroup и значках Android", 14);
        int secondary = WindowPages.color(activity, ru.neoncatrc.ofd.R.attr.ofdColorOnSurfaceVariant);
        hint.setTextColor(secondary);
        body.addView(hint);
        TextView title = WindowPages.label(activity, "", 25);
        title.setPadding(0, page.dp(30), 0, page.dp(12));
        title.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(title);
        TextView details = WindowPages.label(activity, "", 17);
        body.addView(details);
        OfdButton read = new OfdButton(activity);
        read.setText("Прочитать всё");
        body.addView(read);
        scroll.addView(body, -1, -2);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        RadioGroup nav = new RadioGroup(activity);
        nav.setId(R.id.pg_window_navigation);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setBackgroundColor(WindowPages.color(activity, ru.neoncatrc.ofd.R.attr.ofdColorSurfaceContainerLowest));
        root.addView(nav, -1, -2);
        int primary = WindowPages.color(activity, ru.neoncatrc.ofd.R.attr.ofdColorPrimary);
        ColorStateList colors = new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{primary, secondary});
        String[] tabs = {"Главная", "Список", "Почта", "Профиль"};
        String[] descriptions = {"Лента студии · 3 новых альбома", "Наброски\nИллюстрации\nОбложки",
                "Пять непрочитанных сообщений", "Гостевой профиль"};
        int[] icons = {android.R.drawable.ic_menu_view, android.R.drawable.ic_menu_agenda,
                android.R.drawable.ic_dialog_email, android.R.drawable.ic_menu_myplaces};
        for (int i = 0; i < tabs.length; i++) {
            RadioButton button = new RadioButton(activity);
            button.setId(android.view.View.generateViewId());
            button.setButtonDrawable((Drawable) null);
            button.setPadding(0, page.dp(10), 0, page.dp(10));
            button.setMinimumWidth(0);
            button.setMinimumHeight(page.dp(64));
            button.setGravity(Gravity.CENTER);
            button.setText(tabs[i]);
            button.setTextColor(colors);
            button.setTextSize(12);
            Drawable icon = activity.getDrawable(icons[i]).mutate();
            icon.setBounds(0, 0, page.dp(24), page.dp(24));
            button.setCompoundDrawables(null, icon, null, null);
            button.setCompoundDrawableTintList(colors);
            button.setCompoundDrawablePadding(page.dp(4));
            nav.addView(button, new RadioGroup.LayoutParams(0, -2, 1));
        }
        RadioButton inbox = (RadioButton) nav.getChildAt(2);
        inbox.setText("Почта · 5");
        nav.setOnCheckedChangeListener((group, id) -> {
            int index = group.indexOfChild(group.findViewById(id));
            if (index < 0) return;
            title.setText(tabs[index]);
            details.setText(descriptions[index]);
            read.setVisibility(index == 2 && read.isEnabled() ? android.view.View.VISIBLE : android.view.View.GONE);
            scroll.scrollTo(0, 0);
        });
        read.setOnClickListener(v -> {
            descriptions[2] = "Все сообщения прочитаны";
            details.setText(descriptions[2]);
            inbox.setText("Почта");
            read.setEnabled(false);
            read.setVisibility(android.view.View.GONE);
        });
        nav.check(nav.getChildAt(0).getId());
        page.replace(root);
    }

    private WindowNavigation() {}
}
