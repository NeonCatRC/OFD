package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SectionIndexer;
import android.widget.TextView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdFastScroller;
import ru.neoncatrc.ofd.widget.OfdHeaderFooterAdapter;
import ru.neoncatrc.ofd.widget.OfdPinnedHeaderDecoration;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdSelectionBar;
import ru.neoncatrc.ofd.widget.OfdToolbar;

final class FastScrollPages {
    static View build(Activity activity, String page) {
        boolean index = page.equals("cmp_fast_scroll");
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        OfdToolbar toolbar = new OfdToolbar(activity);
        toolbar.setTitle(index ? "Контакты" : "Архив за 2026 год");
        toolbar.setNavigationBack();
        toolbar.setNavigationOnClickListener(v -> activity.onBackPressed());
        root.addView(toolbar, new LinearLayout.LayoutParams(-1, -2));

        OfdRecyclerView list = new OfdRecyclerView(activity);
        list.setId(android.R.id.list);
        list.setLayoutManager(new LinearLayoutManager(activity));
        list.setVerticalScrollBarEnabled(false);
        root.setTag(list);
        OfdFastScroller rail = new OfdFastScroller(activity);
        if (index) {
            Contacts contacts = new Contacts(activity);
            OfdHeaderFooterAdapter adapter = new OfdHeaderFooterAdapter(contacts);
            TextView counter = contacts.label(true);
            adapter.addHeader(counter);
            list.setAdapter(adapter);
            OfdPinnedHeaderDecoration pinned = new OfdPinnedHeaderDecoration(contacts);
            list.addItemDecoration(pinned);
            OfdSearchView search = new OfdSearchView(activity);
            search.setId(ru.neoncatrc.ofd.playground.R.id.pg_search);
            search.setHint("Имя или фамилия");
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.leftMargin = params.rightMargin = ComparePages.dp(activity, 16);
            root.addView(search, params);
            OfdSelectionBar bar = new OfdSelectionBar(activity);
            bar.setVisibility(View.GONE);
            root.addView(bar, 0, new LinearLayout.LayoutParams(-1, -2));
            list.getSelection().setEnabled(true);
            list.getSelection().setOnSelectionChangedListener(selection -> {
                toolbar.setVisibility(selection.isActive() ? View.GONE : View.VISIBLE);
                bar.setVisibility(selection.isActive() ? View.VISIBLE : View.GONE);
                bar.setSelection(selection.getSelectedCount(), contacts.count);
            });
            bar.setOnCancelClickListener(v -> list.getSelection().finish());
            bar.setOnSelectAllClickListener(v -> {
                if (list.getSelection().getSelectedCount() == contacts.count) list.getSelection().clear();
                else list.getSelection().selectAll();
            });
            Runnable update = () -> {
                pinned.invalidateHeaders();
                contacts.filter(search.getQuery().toString());
                counter.setText(contacts.count == 0 ? "Никого не найдено" : "Контактов · " + contacts.count);
                if (list.isLaidOut()) list.scrollToPosition(0);
            };
            search.getEditText().addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                public void afterTextChanged(Editable s) { update.run(); }
            });
            update.run();
        } else {
            rail.setMode(OfdFastScroller.Mode.HANDLE);
            list.setAdapter(new Archive(activity));
        }
        FrameLayout content = new FrameLayout(activity);
        content.addView(list, new FrameLayout.LayoutParams(-1, -1));
        content.addView(rail, new FrameLayout.LayoutParams(-2, -1, Gravity.END));
        rail.attachToRecyclerView(list);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        return root;
    }

    private abstract static class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        final Activity activity;
        Rows(Activity activity) {
            this.activity = activity;
            setHasStableIds(true);
        }

        TextView label(boolean header) {
            TextView text = new TextView(activity);
            text.setTextAppearance(header ? R.style.TextAppearance_Ofd_Label_Medium : R.style.TextAppearance_Ofd_Body_Large);
            text.setTextColor(ComparePages.attrColor(activity, header ? R.attr.ofdColorOnSurfaceVariant : R.attr.ofdColorOnSurface));
            text.setSingleLine();
            text.setEllipsize(TextUtils.TruncateAt.END);
            text.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            text.setPaddingRelative(ComparePages.dp(activity, 20), 0, ComparePages.dp(activity, 48), 0);
            text.setLayoutParams(new RecyclerView.LayoutParams(-1, ComparePages.dp(activity, header ? 36 : 52)));
            if (header) text.setBackgroundColor(ComparePages.attrColor(activity, R.attr.ofdColorSurface));
            return text;
        }
    }

    private static final class Archive extends Rows {
        final DateTimeFormatter format = DateTimeFormatter.ofPattern("d MMMM, EEEE", new Locale("ru"));
        Archive(Activity activity) { super(activity); }
        public int getItemCount() { return 365; }
        public long getItemId(int position) { return position + 1; }
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            return new RecyclerView.ViewHolder(label(false)) {};
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            ((TextView) holder.itemView).setText(LocalDate.ofYearDay(2026, position + 1).format(format));
        }
    }

    private static final class Contacts extends Rows implements SectionIndexer,
            OfdRecyclerView.RowAdapter, OfdPinnedHeaderDecoration.HeaderProvider {
        private static final String[] FAMILIES = {"Андреев", "Белов", "Воронов", "Громов", "Денисов",
                "Егоров", "Жуков", "Зайцев", "Иванов", "Кузнецов", "Лебедев", "Морозов", "Никитин",
                "Орлов", "Петров", "Романов", "Соколов", "Титов", "Ушаков", "Фёдоров", "Харитонов",
                "Цветков", "Чернов", "Шаров", "Щукин", "Эйхман", "Юдин", "Яковлев"};
        private static final String[] NAMES = {"Алексей", "Борис", "Виктор", "Григорий", "Денис", "Евгений",
                "Иван", "Константин", "Леонид", "Михаил", "Олег", "Павел", "Роман", "Сергей", "Филипп", "Юрий"};
        private final String[] labels = new String[FAMILIES.length];
        private final int[] starts = new int[FAMILIES.length];
        private final ArrayList<Integer> ids = new ArrayList<>();
        private int count;

        Contacts(Activity activity) {
            super(activity);
            for (int i = 0; i < labels.length; i++) labels[i] = FAMILIES[i].substring(0, 1);
        }

        void filter(String input) {
            String query = input.trim().toLowerCase(Locale.ROOT);
            ArrayList<Integer> previous = new ArrayList<>(ids);
            Arrays.fill(starts, RecyclerView.NO_POSITION);
            ids.clear();
            count = 0;
            for (int s = 0; s < labels.length; s++) {
                for (int i = 0; i < NAMES.length; i++) {
                    int id = s * NAMES.length + i;
                    if (!name(id).toLowerCase(Locale.ROOT).contains(query)) continue;
                    if (starts[s] == RecyclerView.NO_POSITION) {
                        starts[s] = ids.size();
                        ids.add(-2 - s);
                    }
                    ids.add(id);
                    count++;
                }
            }
            // Filtering preserves the order and text of every retained contact and section.
            DiffUtil.calculateDiff(new DiffUtil.Callback() {
                public int getOldListSize() { return previous.size(); }
                public int getNewListSize() { return ids.size(); }
                public boolean areItemsTheSame(int oldIndex, int newIndex) {
                    return previous.get(oldIndex).equals(ids.get(newIndex));
                }
                public boolean areContentsTheSame(int oldIndex, int newIndex) { return true; }
            }, false).dispatchUpdatesTo(this);
        }

        private String name(int id) { return FAMILIES[id / NAMES.length] + " " + NAMES[id % NAMES.length]; }
        public Object[] getSections() { return labels; }
        public int getPositionForSection(int section) { return starts[section]; }
        public int getSectionForPosition(int position) {
            int id = ids.get(position);
            return id < 0 ? -2 - id : id / NAMES.length;
        }
        public int getItemCount() { return ids.size(); }
        public long getItemId(int position) { return ids.get(position); }
        public int getItemViewType(int position) { return isEnabled(position) ? 0 : 1; }
        public boolean isEnabled(int position) { return ids.get(position) >= 0; }
        public OfdCheckBox getSelectionIndicator(View row) { return row.findViewById(android.R.id.checkbox); }

        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            if (type == 1) return new RecyclerView.ViewHolder(label(true)) {};
            LinearLayout row = new LinearLayout(activity);
            row.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            OfdCheckBox check = new OfdCheckBox(activity, null, 0, R.style.Widget_Ofd_CheckBox_ListIndicator);
            check.setId(android.R.id.checkbox);
            LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-2, -2);
            box.setMarginStart(ComparePages.dp(activity, 16));
            row.addView(check, box);
            TextView title = label(false);
            title.setId(android.R.id.text1);
            row.addView(title);
            return new RecyclerView.ViewHolder(row) {};
        }

        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            if (isEnabled(position)) {
                holder.itemView.<TextView>findViewById(android.R.id.text1).setText(name(ids.get(position)));
            } else ((TextView) holder.itemView).setText(labels[getSectionForPosition(position)]);
        }

        // The counter occupies one fixed row before the content in the outer adapter.
        public int getHeaderPositionForItem(int position) {
            if (position <= 0 || position > ids.size()) return RecyclerView.NO_POSITION;
            return 1 + starts[getSectionForPosition(position - 1)];
        }
        public boolean isHeader(int position) { return position == getHeaderPositionForItem(position); }
        public View getHeaderView(RecyclerView parent, int position) {
            TextView header = label(true);
            header.setText(labels[getSectionForPosition(position - 1)]);
            return header;
        }
    }
}
