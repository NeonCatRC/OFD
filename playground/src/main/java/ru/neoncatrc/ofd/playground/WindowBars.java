package ru.neoncatrc.ofd.playground;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import ru.neoncatrc.ofd.widget.OfdSelectionActionBar;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;
import ru.neoncatrc.ofd.widget.OfdToolbarModes;

/** One collection shared by tabs, search, editing and contextual selection. */
final class WindowBars {
    private final CatalogPage page;
    private final MainActivity activity;
    private final WindowPages windows;
    private final OfdToolbar bar;
    private final OfdToolbarModes modes;
    private final OfdTabLayout tabs;
    private final OfdSelectionActionBar split;
    private final OfdButton up;
    private final LinearLayout editor;
    private final OfdDialogEditText title;
    private final LinearLayout items;
    private final ArrayList<String> entries = new ArrayList<>();
    private final ArrayList<String> visible = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private final Set<String> favorites = new HashSet<>();
    private int serial;
    private boolean commands = true;
    private boolean bottom;
    private boolean showUp;
    private boolean editing;

    WindowBars(CatalogPage page, WindowPages windows) {
        this.page = page;
        activity = page.activity;
        this.windows = windows;
        bar = WindowPages.toolbar(page, "Подборка");
        // Keep catalogue rows in their original NestedScrollView, under the demo header.
        ((ViewGroup) page.scroll.getParent()).removeView(page.scroll);
        modes = new OfdToolbarModes(activity, bar, page.scroll, true);
        tabs = new OfdTabLayout(activity);
        split = new OfdSelectionActionBar(activity);
        up = new OfdButton(activity);
        editor = WindowPages.column(activity);
        title = new OfdDialogEditText(activity);
        items = WindowPages.column(activity);
    }

    void build() {
        LinearLayout root = WindowPages.column(activity);
        root.setFitsSystemWindows(true);
        bar.setLargeTitle(PlaygroundApp.large(activity));
        bar.getMenu().add(0, 1, 0, "Добавить").setOnMenuItemClickListener(item -> {
            add();
            return true;
        }).setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        bar.getMenu().add(0, 2, 1, "Поделиться").setOnMenuItemClickListener(item -> {
            preview();
            return true;
        });
        tabs.setTabs("Все", "Избранное", "Недавние");
        tabs.setOnTabSelectedListener((view, index) -> render());
        split.addAction(1, "Добавить", null, v -> add());
        split.addAction(2, "Поделиться", null, v -> preview());
        up.setText("Наверх");
        up.setOnClickListener(v -> {
            page.scroll.smoothScrollTo(0, 0);
            modes.getLargeTitleLayout().setExpanded(true, true);
        });
        buildEditor();
        root.addView(editor, -1, -2);
        root.addView(modes, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(up, -1, -2);
        root.addView(split, -1, -2);
        page.replace(root);
        page.onBack(() -> {
            if (!editing) return modes.onBackPressed();
            edit(false);
            return true;
        });

        String[] topics = {"Портреты", "Архитектура", "Пейзажи", "Абстракция"};
        for (int i = 0; i < 24; i++) {
            String name = topics[i % topics.length] + " · " + (i / topics.length + 1);
            entries.add(name);
            if (i % 5 == 0) favorites.add(name);
        }
        options();
        page.body.addView(items, -1, -2);
        modes.getSearchView().setHint("Найти в подборке");
        modes.getSearchView().getEditText().addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { render(); }
        });
        modes.getSelectionBar().setOnSelectAllClickListener(v -> {
            if (selected.size() == visible.size()) selected.clear();
            else selected.addAll(visible);
            render();
        });
        modes.getSelectionActionBar().addAction(1, "В избранное", null, v -> {
            favorites.addAll(selected);
            modes.finish();
        });
        modes.getSelectionActionBar().addAction(2, "Убрать", null, v -> {
            favorites.removeAll(selected);
            modes.finish();
        });
        modes.setOnModeChangedListener(mode -> {
            if (mode == OfdToolbarModes.Mode.NORMAL) selected.clear();
            page.scroll.scrollTo(0, 0);
            render();
        });
        render();
    }

    private void options() {
        page.section("Заголовок");
        page.toggle("Большой заголовок", "Сжимается при прокрутке", bar.isLargeTitle(), (button, on) -> {
            modes.getLargeTitleLayout().setCollapseOffset(0);
            bar.setLargeTitle(on);
        });
        page.toggle("Команды в меню", "Добавление и предпросмотр отправки", true, (button, on) -> {
            commands = on;
            commands();
        });
        page.toggle("Подзаголовок", "Дополнительная строка под названием", false,
                (button, on) -> bar.setSubtitle(on ? "Альбомы студии" : null));
        page.toggle("Вкладки", "Все, избранное и недавние", false, (button, on) -> {
            bar.setTabs(on ? tabs : null);
            render();
        });
        page.toggle("Скрыть панель", "Нажмите ещё раз, чтобы вернуть её", false, (button, on) -> {
            modes.getLargeTitleLayout().setCollapseOffset(0);
            bar.setVisibility(on ? View.GONE : View.VISIBLE);
        });
        page.toggle("Меню внизу", "Переносит включённые команды к нижнему краю", false, (button, on) -> {
            bottom = on;
            commands();
        });
        page.section("Режимы");
        page.action("Поиск в заголовке", "Фильтр по названию альбома", modes::startSearch);
        page.action("Отмена и Готово", "Пример изменения заголовка", () -> edit(true));
        page.action("Режим действий", "Изменить избранное для одного альбома", () -> select(1));
        page.action("Мультивыбор", "Открыть с тремя отмеченными альбомами", () -> select(3));
        page.toggle("Кнопка «Наверх»", "Возвращает к заголовку", false, (button, on) -> {
            showUp = on;
            commands();
        });
        page.note("Нажмите на альбом, чтобы добавить его в избранное или убрать из него.");
    }

    private void buildEditor() {
        editor.setPadding(page.dp(14), page.dp(8), page.dp(14), page.dp(12));
        title.setSingleLine(true);
        title.setHint("Название подборки");
        title.setSelectAllOnFocus(true);
        OfdSelectionActionBar controls = new OfdSelectionActionBar(activity);
        controls.addAction(1, "Отмена", null, v -> edit(false));
        controls.addAction(2, "Готово", null, v -> {
            String text = title.getText().toString().trim();
            if (text.isEmpty()) {
                title.setError("Введите название");
                return;
            }
            bar.setTitle(text);
            edit(false);
        });
        editor.addView(controls, -1, -2);
        editor.addView(title, -1, -2);
        editor.setVisibility(View.GONE);
    }

    private void edit(boolean start) {
        editing = start;
        if (start) {
            title.setText(bar.getTitle());
            title.setError(null);
        } else {
            title.clearFocus();
            activity.getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(title.getWindowToken(), 0);
        }
        editor.setVisibility(start ? View.VISIBLE : View.GONE);
        modes.setVisibility(start ? View.GONE : View.VISIBLE);
        commands();
        if (start) title.requestFocus();
    }

    private void commands() {
        boolean normal = !editing && modes.getMode() == OfdToolbarModes.Mode.NORMAL;
        split.setVisibility(normal && commands && bottom ? View.VISIBLE : View.GONE);
        up.setVisibility(normal && showUp ? View.VISIBLE : View.GONE);
        bar.getMenu().findItem(1).setVisible(commands && !bottom);
        bar.getMenu().findItem(2).setVisible(commands && !bottom);
    }

    private void select(int count) {
        if (visible.isEmpty()) {
            windows.result("В этой вкладке нет альбомов");
            return;
        }
        selected.clear();
        selected.addAll(visible.subList(0, Math.min(visible.size(), count)));
        modes.startSelection();
    }

    private void updateCount() {
        modes.getSelectionBar().setSelection(selected.size(), visible.size());
        modes.getSelectionActionBar().setActionEnabled(1, !selected.isEmpty());
        modes.getSelectionActionBar().setActionEnabled(2, !selected.isEmpty());
    }

    private void add() {
        String name = "Новый альбом " + ++serial;
        entries.add(0, name);
        if (bar.getTabs() != null && tabs.getSelectedTab() == 1) favorites.add(name);
        render();
        windows.result("Добавлен " + name);
    }

    private void preview() {
        windows.show(new ru.neoncatrc.ofd.app.OfdAlertDialog.Builder(activity)
                .setTitle("Предпросмотр отправки")
                .setMessage(visible.isEmpty() ? "Нет альбомов" : String.join("\n", visible))
                .setPositiveButton("Закрыть", null));
    }

    private void render() {
        commands();
        OfdToolbarModes.Mode mode = modes.getMode();
        boolean pick = mode == OfdToolbarModes.Mode.SELECTION;
        boolean search = mode == OfdToolbarModes.Mode.SEARCH;
        String query = search ? modes.getSearchView().getQuery().toString().toLowerCase(Locale.ROOT) : "";
        for (int i = 0; i < page.body.getChildCount() - 1; i++) {
            page.body.getChildAt(i).setVisibility(pick || search ? View.GONE : View.VISIBLE);
        }
        int tab = bar.getTabs() == null ? 0 : tabs.getSelectedTab();
        visible.clear();
        items.removeAllViews();
        for (int i = 0; i < entries.size(); i++) {
            String name = entries.get(i);
            boolean starred = favorites.contains(name);
            if ((tab == 1 && !starred) || (tab == 2 && i >= 6)
                    || !name.toLowerCase(Locale.ROOT).contains(query)) continue;
            visible.add(name);
            OfdCheckBox row = new OfdCheckBox(activity);
            row.setText(name);
            row.setMinimumHeight(page.dp(56));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setTextColor(WindowPages.color(activity, R.attr.ofdColorOnSurface));
            row.setChecked(pick ? selected.contains(name) : starred, false);
            row.setOnCheckedChangeListener((button, checked) -> {
                Set<String> target = pick ? selected : favorites;
                if (checked) target.add(name);
                else target.remove(name);
                if (pick) updateCount();
                else if (tab == 1) render();
            });
            items.addView(row, -1, -2);
        }
        if (visible.isEmpty()) {
            items.addView(WindowPages.label(activity, search ? "Ничего не найдено" : "Нет альбомов", 16));
        }
        if (pick) updateCount();
    }
}
