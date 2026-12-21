package ru.neoncatrc.ofd.playground;

import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;

import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdListSelection;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSelectionActionBar;
import ru.neoncatrc.ofd.widget.OfdSelectionBar;
import ru.neoncatrc.ofd.widget.OfdToolbar;

/** The list stays attached during selection so a drag can cross many rows. */
final class WindowList {
    private static final String[] NAMES = {"Алиса", "Вадим", "Денис", "Ирина", "Леонид", "Мария", "Никита", "Софья"};
    private static final String[] TEAMS = {"Архитектура", "Дизайн", "Звук", "Иллюстрация", "Макет", "Фотография"};
    private final CatalogPage page;
    private final WindowPages windows;
    private final ArrayList<Integer> ids = new ArrayList<>();
    private final People people = new People();
    private final OfdRecyclerView list;
    private final OfdListSelection selection;
    private final OfdToolbar bar;
    private final OfdSelectionBar counter;
    private final OfdSelectionActionBar actions;
    private final OfdButton reset;

    WindowList(CatalogPage page, WindowPages windows) {
        this.page = page;
        this.windows = windows;
        list = new OfdRecyclerView(page.activity);
        selection = list.getSelection();
        bar = WindowPages.toolbar(page, "Участники");
        counter = new OfdSelectionBar(page.activity);
        actions = new OfdSelectionActionBar(page.activity);
        reset = new OfdButton(page.activity);
    }

    void build() {
        LinearLayout root = WindowPages.column(page.activity);
        root.setFitsSystemWindows(true);
        bar.getMenu().add(0, 1, 0, "Выбрать").setOnMenuItemClickListener(item -> {
            selection.start();
            return true;
        }).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        bar.getMenu().add(0, 2, 1, "Вернуть участников").setOnMenuItemClickListener(item -> {
            restore();
            return true;
        });
        root.addView(bar, -1, -2);
        root.addView(counter, -1, -2);
        TextView help = WindowPages.label(page.activity,
                "Удерживайте строку для выбора. Проведите по кружкам, чтобы отметить несколько участников.", 14);
        help.setTextColor(WindowPages.color(page.activity, ru.neoncatrc.ofd.R.attr.ofdColorOnSurfaceVariant));
        help.setPadding(page.dp(20), page.dp(8), page.dp(20), page.dp(12));
        root.addView(help, -1, -2);
        reset.setText("Вернуть участников");
        reset.setOnClickListener(v -> restore());
        root.addView(reset, -1, -2);
        list.setId(R.id.pg_window_contacts);
        list.setLayoutManager(new LinearLayoutManager(page.activity));
        list.setAdapter(people);
        list.setOnItemClickListener((parent, row, position, id) ->
                windows.result(description(ids.get(position))));
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        selection.setEnabled(true);
        selection.setOnSelectionChangedListener(s -> update());
        counter.setOnCancelClickListener(v -> selection.finish());
        counter.setOnSelectAllClickListener(v -> {
            if (selection.getSelectedCount() == ids.size()) selection.clear();
            else selection.selectAll();
        });
        actions.addAction(1, "Поделиться", null, v -> share());
        actions.addAction(2, "Удалить", null, v -> remove());
        root.addView(actions, -1, -2);
        restore();
        page.replace(root);
        page.onBack(() -> {
            if (!selection.isActive()) return false;
            selection.finish();
            return true;
        });
    }

    private static String description(int id) {
        return NAMES[id % NAMES.length] + " · " + TEAMS[id / NAMES.length];
    }

    private void update() {
        int count = selection.getSelectedCount();
        bar.setVisibility(selection.isActive() ? View.GONE : View.VISIBLE);
        counter.setVisibility(selection.isActive() ? View.VISIBLE : View.GONE);
        actions.setVisibility(counter.getVisibility());
        counter.setSelection(count, ids.size());
        actions.setActionEnabled(1, count > 0);
        actions.setActionEnabled(2, count > 0);
        reset.setVisibility(ids.isEmpty() ? View.VISIBLE : View.GONE);
        bar.getMenu().findItem(1).setEnabled(!ids.isEmpty());
        bar.setSubtitle("Всего " + ids.size());
    }

    private void restore() {
        selection.finish();
        ids.clear();
        for (int id = 0; id < NAMES.length * TEAMS.length; id++) ids.add(id);
        people.notifyDataSetChanged();
        list.scrollToPosition(0);
        update();
    }

    private void share() {
        ArrayList<String> names = new ArrayList<>();
        for (int position : selection.getSelectedPositions()) names.add(description(ids.get(position)));
        if (names.isEmpty()) return;
        windows.show(new OfdAlertDialog.Builder(page.activity).setTitle("Предпросмотр списка")
                .setMessage(String.join("\n", names))
                .setNegativeButton("Назад", null)
                .setPositiveButton("Готово", (d, i) -> selection.finish()));
    }

    private void remove() {
        ArrayList<Integer> marked = new ArrayList<>();
        for (int position : selection.getSelectedPositions()) marked.add(ids.get(position));
        if (marked.isEmpty()) return;
        windows.show(new OfdAlertDialog.Builder(page.activity).setTitle("Удалить из примера?")
                .setMessage("Выбрано " + marked.size() + ". Вернуть участников можно через меню.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, i) -> {
                    selection.finish();
                    ids.removeAll(marked);
                    people.notifyDataSetChanged();
                    update();
                }).setHighLightButton(android.content.DialogInterface.BUTTON_POSITIVE, OfdAlertDialog.COLOR_RED));
    }

    private static class Person extends RecyclerView.ViewHolder {
        final TextView avatar;
        final TextView title;
        final TextView team;
        final OfdCheckBox check;
        Person(LinearLayout row, CatalogPage page) {
            super(row);
            row.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            row.setMinimumHeight(page.dp(72));
            row.setPadding(page.dp(18), page.dp(8), page.dp(18), page.dp(8));
            avatar = WindowPages.label(page.activity, "", 17);
            avatar.setGravity(Gravity.CENTER);
            avatar.setTextColor(WindowPages.color(page.activity, ru.neoncatrc.ofd.R.attr.ofdColorOnPrimaryContainer));
            avatar.setBackground(WindowPages.swatch(WindowPages.color(page.activity,
                    ru.neoncatrc.ofd.R.attr.ofdColorPrimaryContainer), page.dp(40)));
            avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(avatar, page.dp(40), page.dp(40));
            LinearLayout body = WindowPages.column(page.activity);
            body.setPadding(page.dp(14), 0, page.dp(8), 0);
            title = WindowPages.label(page.activity, "", 17);
            team = WindowPages.label(page.activity, "", 14);
            team.setTextColor(WindowPages.color(page.activity, ru.neoncatrc.ofd.R.attr.ofdColorOnSurfaceVariant));
            body.addView(title);
            body.addView(team);
            row.addView(body, new LinearLayout.LayoutParams(0, -2, 1));
            check = new OfdCheckBox(page.activity, null, 0,
                    ru.neoncatrc.ofd.R.style.Widget_Ofd_CheckBox_ListIndicator);
            check.setId(android.R.id.checkbox);
            check.setFocusable(false);
            check.setClickable(false);
            row.addView(check, page.dp(36), page.dp(36));
        }
    }

    private final class People extends RecyclerView.Adapter<Person> implements OfdRecyclerView.RowAdapter {
        People() { setHasStableIds(true); }
        @Override public int getItemCount() { return ids.size(); }
        @Override public long getItemId(int position) { return ids.get(position); }
        @Override public OfdCheckBox getSelectionIndicator(View row) { return row.findViewById(android.R.id.checkbox); }
        @Override public Person onCreateViewHolder(ViewGroup parent, int type) {
            return new Person(new LinearLayout(parent.getContext()), page);
        }
        @Override public void onBindViewHolder(Person person, int position) {
            int id = ids.get(position);
            String name = NAMES[id % NAMES.length];
            person.avatar.setText(name.substring(0, 1));
            person.title.setText(name);
            person.team.setText(TEAMS[id / NAMES.length]);
        }
    }
}
