package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdPopupMenu;

final class PopupPages {
    private final Activity activity;
    private int sort;
    private String result;
    private TextView status;
    private Button sortButton;
    private OfdPopupMenu popup;

    PopupPages(Activity activity, Bundle state) {
        this.activity = activity;
        sort = state == null ? 0 : state.getInt("popup.sort", 0);
        result = state == null ? "Выберите действие" : state.getString("popup.result", "Выберите действие");
    }

    View build() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(dp(12), dp(8), dp(12), dp(8));
        anchors(root, "Верх · начало", "Верх · конец");

        ScrollView scroll = new ScrollView(activity);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(20), dp(8), dp(20));
        content.addView(text("Меню действий", R.style.TextAppearance_Ofd_HeadLine_Small));
        status = text(result, R.style.TextAppearance_Ofd_Body_Large);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        content.addView(status);
        sortButton = button("Порядок: " + sortLabel());
        sortButton.setOnClickListener(v -> showChoice(v));
        content.addView(sortButton, new LinearLayout.LayoutParams(-1, -2));
        Button longList = button("Список · 24 проекта");
        longList.setOnClickListener(v -> showProjects(v));
        LinearLayout.LayoutParams projectsParams = new LinearLayout.LayoutParams(-1, -2);
        projectsParams.topMargin = dp(8);
        content.addView(longList, projectsParams);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        anchors(root, "Низ · начало", "Низ · конец");
        return root;
    }

    void save(Bundle state) {
        state.putInt("popup.sort", sort);
        state.putString("popup.result", result);
    }

    void dismiss() {
        if (popup != null) {
            popup.dismiss();
            popup = null;
        }
    }

    private OfdPopupMenu open(View anchor, int gravity) {
        dismiss();
        popup = new OfdPopupMenu(activity, anchor);
        popup.setGravity(gravity);
        return popup;
    }

    private void showActions(View anchor, int gravity) {
        OfdPopupMenu menu = open(anchor, gravity);
        menu.getMenu().add(Menu.NONE, 1, 0, "Открыть проект");
        menu.getMenu().add(Menu.NONE, 2, 1, "Добавить в избранное");
        menu.getMenu().add(Menu.NONE, 3, 2, "Удалить").setEnabled(false);
        menu.getMenu().add(Menu.NONE, 4, 3, "Скрытый пункт").setVisible(false);
        menu.setOnMenuItemClickListener(item -> {
            showResult(item.getItemId() == 1 ? "Проект открыт" : "Проект добавлен в избранное");
            return true;
        });
        menu.show();
    }

    private void showChoice(View anchor) {
        OfdPopupMenu menu = open(anchor, Gravity.START);
        menu.setSingleChoice(true);
        for (int i = 0; i < 3; i++) {
            menu.getMenu().add(1, i, i, sortLabel(i)).setCheckable(true).setChecked(i == sort);
        }
        menu.setOnMenuItemClickListener(item -> {
            sort = item.getItemId();
            for (int i = 0; i < menu.getMenu().size(); i++) {
                menu.getMenu().getItem(i).setChecked(menu.getMenu().getItem(i) == item);
            }
            sortButton.setText("Порядок: " + sortLabel());
            showResult("Выбран порядок: " + sortLabel());
            return true;
        });
        menu.show();
    }

    private void showProjects(View anchor) {
        OfdPopupMenu menu = open(anchor, Gravity.START);
        for (int i = 1; i <= 24; i++) menu.getMenu().add(Menu.NONE, i, i, "Проект " + i);
        menu.setOnMenuItemClickListener(item -> {
            showResult("Открыт проект " + item.getItemId());
            return true;
        });
        menu.show();
    }

    private void showResult(String message) {
        result = message;
        status.setText(message);
    }

    private String sortLabel() { return sortLabel(sort); }

    private static String sortLabel(int index) {
        switch (index) {
            case 1: return "По дате";
            case 2: return "По размеру";
            default: return "По имени";
        }
    }

    private void anchors(LinearLayout root, String left, String right) {
        LinearLayout row = new LinearLayout(activity);
        Button start = button(left);
        start.setOnClickListener(v -> showActions(v, Gravity.START));
        row.addView(start, new LinearLayout.LayoutParams(0, -2, 1));
        Button end = button(right);
        end.setOnClickListener(v -> showActions(v, Gravity.END));
        LinearLayout.LayoutParams endParams = new LinearLayout.LayoutParams(0, -2, 1);
        endParams.setMarginStart(dp(8));
        row.addView(end, endParams);
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private Button button(String label) {
        Button button = new Button(activity);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        return button;
    }

    private TextView text(String label, int appearance) {
        TextView text = new TextView(activity);
        text.setTextAppearance(appearance);
        text.setText(label);
        text.setPadding(0, dp(8), 0, dp(8));
        return text;
    }

    private int dp(int value) { return ComparePages.dp(activity, value); }
}