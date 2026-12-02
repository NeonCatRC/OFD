package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdLargeTitleLayout;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;

final class TabsPages {
    private static final String[] SYSTEM = {"Календарь", "Камера", "Часы", "Контакты", "Файлы", "Галерея",
            "Почта", "Музыка", "Заметки", "Настройки", "Погода", "Калькулятор"};
    private static final String[] THIRD_PARTY = {"Блокнот", "Карты", "Подкасты", "Книги", "Переводчик", "Плеер",
            "Редактор", "Сканер", "Задачи", "Транспорт", "Шахматы", "Рисование"};
    private final Activity activity;
    private final String page;
    private final List<String> visible = new ArrayList<>();
    private int selected;
    private final AppsAdapter adapter = new AppsAdapter();

    TabsPages(Activity activity, String page, Bundle state) {
        this.activity = activity;
        this.page = page;
        selected = state == null ? 0 : state.getInt("tabs.selection", 0);
        if (selected < 0 || selected > 2) selected = 0;
    }

    View build() {
        OfdTabLayout tabs = new OfdTabLayout(activity);
        tabs.setId(ru.neoncatrc.ofd.playground.R.id.pg_tabs);
        tabs.setTabs("Все", "Сторонние", "Системные");
        tabs.setSelectedTab(selected);
        OfdToolbar toolbar = new OfdToolbar(activity);
        toolbar.setTitle("Приложения");
        toolbar.setTabs(tabs);
        OfdRecyclerView list = new OfdRecyclerView(activity);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setAdapter(adapter);
        tabs.setOnTabSelectedListener((view, position) -> {
            selected = position;
            filter();
            list.scrollToPosition(0);
        });
        filter();
        if (!page.equals("cmp_tabs")) {
            OfdLargeTitleLayout root = new OfdLargeTitleLayout(activity);
            root.setFitsSystemWindows(true);
            root.addView(toolbar);
            root.addView(list);
            if (page.equals("cmp_tabs_large_collapsed")) root.post(() -> root.setExpanded(false, false));
            return root;
        }
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.addView(toolbar);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        return root;
    }

    void save(Bundle state) { state.putInt("tabs.selection", selected); }

    private void filter() {
        visible.clear();
        if (selected != 1) java.util.Collections.addAll(visible, SYSTEM);
        if (selected != 2) java.util.Collections.addAll(visible, THIRD_PARTY);
        adapter.notifyDataSetChanged();
    }

    private final class AppsAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @Override public int getItemCount() { return visible.size(); }
        @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            TextView text = new TextView(activity);
            text.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
            text.setTextColor(ComparePages.attrColor(activity, R.attr.ofdColorOnSurface));
            text.setGravity(Gravity.CENTER_VERTICAL);
            int padding = ComparePages.dp(activity, 32);
            text.setPadding(padding, 0, padding, 0);
            text.setLayoutParams(new RecyclerView.LayoutParams(-1, ComparePages.dp(activity, 56)));
            return new RecyclerView.ViewHolder(text) {};
        }
        @Override public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            ((TextView) holder.itemView).setText(visible.get(position));
        }
    }
}
