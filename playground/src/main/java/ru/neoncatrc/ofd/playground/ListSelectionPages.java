package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdHeaderFooterAdapter;
import ru.neoncatrc.ofd.widget.OfdPinnedHeaderDecoration;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSelectionBar;
import ru.neoncatrc.ofd.widget.OfdSelectionActionBar;

final class ListSelectionPages {
    static View build(Activity a, boolean sections) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        OfdRecyclerView list = new OfdRecyclerView(a);
        list.setId(android.R.id.list);
        list.setLayoutManager(new LinearLayoutManager(a));
        root.setTag(list);
        Rows rows = new Rows(a, sections);
        OfdSelectionBar top = new OfdSelectionBar(a);
        OfdSelectionActionBar bottom = new OfdSelectionActionBar(a);
        TextView enter = text(a, "Сообщения · Выбрать", 64);
        enter.setOnClickListener(v -> list.getSelection().start());
        root.addView(enter);
        root.addView(top);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(bottom);
        if (sections) {
            OfdHeaderFooterAdapter wrapper = new OfdHeaderFooterAdapter(rows);
            wrapper.addHeader(text(a, "Входящие · удерживайте строку для выбора", 56));
            wrapper.addFooter(text(a, "Конец списка", 56));
            list.setAdapter(wrapper);
            list.addItemDecoration(new OfdPinnedHeaderDecoration(new OfdPinnedHeaderDecoration.HeaderProvider() {
                public int getHeaderPositionForItem(int position) {
                    if (position < 1 || position > rows.getItemCount()) return RecyclerView.NO_POSITION;
                    return ((position - 1) / 13) * 13 + 1;
                }
                public boolean isHeader(int position) { return position == 1 || position == 14; }
                public View getHeaderView(RecyclerView parent, int position) {
                    return text(a, position == 1 ? "Сегодня" : "Вчера", 40);
                }
            }));
        } else list.setAdapter(rows);
        list.getSelection().setEnabled(true);
        top.setOnCancelClickListener(v -> list.getSelection().finish());
        top.setOnSelectAllClickListener(v -> {
            if (list.getSelection().getSelectedCount() == 23) list.getSelection().clear();
            else list.getSelection().selectAll();
        });
        bottom.addAction(1, "Прочитано", null, v -> {
            for (int position : list.getSelection().getSelectedPositions()) {
                int local = sections ? position - 1 : position;
                int message = rows.messageAt(local);
                if (message >= 0 && message != 4) rows.read[message] = true;
            }
            list.getSelection().finish();
            rows.notifyDataSetChanged();
        });
        Runnable update = () -> {
            boolean active = list.getSelection().isActive();
            top.setVisibility(active ? View.VISIBLE : View.GONE);
            bottom.setVisibility(active ? View.VISIBLE : View.GONE);
            enter.setVisibility(active ? View.GONE : View.VISIBLE);
            top.setSelection(list.getSelection().getSelectedCount(), 23);
            bottom.setActionEnabled(1, list.getSelection().getSelectedCount() > 0);
        };
        list.getSelection().setOnSelectionChangedListener(s -> update.run());
        update.run();
        return root;
    }

    private static TextView text(Activity a, String title, int height) {
        TextView text = new TextView(a);
        text.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
        text.setText(title);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setPadding(ComparePages.dp(a, 16), 0, ComparePages.dp(a, 16), 0);
        text.setLayoutParams(new ViewGroup.LayoutParams(-1, ComparePages.dp(a, height)));
        TypedValue color = new TypedValue();
        a.getTheme().resolveAttribute(R.attr.ofdColorSurface, color, true);
        text.setBackgroundColor(color.data);
        return text;
    }

    private static final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements OfdRecyclerView.RowAdapter {
        final Activity activity;
        final boolean sections;
        final boolean[] read = new boolean[24];
        Rows(Activity activity, boolean sections) { this.activity = activity; this.sections = sections; setHasStableIds(true); }
        int messageAt(int position) {
            if (!sections) return position;
            return position % 13 == 0 ? -1 : position - position / 13 - 1;
        }
        public int getItemCount() { return sections ? 26 : 24; }
        public int getItemViewType(int position) { return messageAt(position) < 0 ? 1 : 0; }
        public long getItemId(int position) { int message = messageAt(position); return message < 0 ? -100 - position : message + 1; }
        public boolean isEnabled(int position) { int message = messageAt(position); return message >= 0 && message != 4; }
        public OfdCheckBox getSelectionIndicator(View row) { return row.findViewById(android.R.id.checkbox); }
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            if (type == 1) return new RecyclerView.ViewHolder(text(activity, "", 40)) {};
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutParams(new RecyclerView.LayoutParams(-1, ComparePages.dp(activity, 56)));
            TextView title = text(activity, "", 56);
            title.setId(android.R.id.text1);
            row.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
            OfdCheckBox box = new OfdCheckBox(activity, null, 0, R.style.Widget_Ofd_CheckBox_ListIndicator);
            box.setId(android.R.id.checkbox);
            box.setClickable(false);
            box.setFocusable(false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ComparePages.dp(activity, 32), ComparePages.dp(activity, 32));
            lp.rightMargin = ComparePages.dp(activity, 16);
            row.addView(box, lp);
            return new RecyclerView.ViewHolder(row) {};
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            int message = messageAt(position);
            if (message < 0) { ((TextView) holder.itemView).setText(position == 0 ? "Сегодня" : "Вчера"); return; }
            ((TextView) holder.itemView.findViewById(android.R.id.text1)).setText("Сообщение " + (message + 1)
                    + (message == 4 ? " · недоступно" : read[message] ? " · прочитано" : " · новое"));
            holder.itemView.setEnabled(isEnabled(position));
            holder.itemView.setFocusable(isEnabled(position));
            holder.itemView.setAlpha(isEnabled(position) ? 1f : .4f);
        }
    }
}
