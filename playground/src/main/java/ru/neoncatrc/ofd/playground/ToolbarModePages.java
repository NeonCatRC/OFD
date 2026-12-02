package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;
import ru.neoncatrc.ofd.widget.OfdToolbarModes;

final class ToolbarModePages {
    private static final String[] APPS = {"Calculator", "Calendar", "Camera", "Clock", "Contacts", "Files",
            "Gallery", "Mail", "Maps", "Music", "Notes", "Settings", "Weather", "Books", "Browser", "Recorder",
            "Downloads", "Videos", "Messages", "Phone", "Tasks", "Compass", "Scanner", "Podcasts"};
    private final Activity activity;
    private final Bundle restored;
    private final boolean large;
    private final Set<Integer> marked = new HashSet<>();
    private final ArrayList<Integer> visible = new ArrayList<>();
    private final Rows rows = new Rows();
    private int tab;
    private OfdToolbarModes host;
    private LinearLayoutManager layout;
    private OfdRecyclerView list;
    private String selectionQuery = "";
    private boolean restoringSelection;

    ToolbarModePages(Activity activity, String page, Bundle state) {
        this.activity = activity; restored = state; large = page.equals("cmp_bigbar_modes");
        if (state != null) {
            tab = state.getInt("modes.tab");
            int[] done = state.getIntArray("modes.marked");
            if (done != null) for (int id : done) marked.add(id);
            selectionQuery = state.getString("modes.selectionQuery", "");
        }
    }

    View build() {
        OfdToolbar toolbar = new OfdToolbar(activity);
        toolbar.setTitle("Приложения");
        toolbar.setNavigationBack();
        toolbar.setNavigationOnClickListener(v -> activity.onBackPressed());
        toolbar.getMenu().add(0, 1, 0, "Поиск").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.getMenu().add(0, 2, 1, "Выбрать").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) host.startSearch(); else list.getSelection().start();
            return true;
        });
        OfdTabLayout tabs = new OfdTabLayout(activity);
        tabs.setTabs("Все", "Отмеченные");
        tabs.setSelectedTab(tab);
        tabs.setOnTabSelectedListener((view, position) -> { tab = position; filter(); });
        toolbar.setTabs(tabs);
        list = new OfdRecyclerView(activity);
        list.setId(android.R.id.list);
        layout = new LinearLayoutManager(activity);
        list.setLayoutManager(layout);
        list.setAdapter(rows);
        host = new OfdToolbarModes(activity, toolbar, list, large);
        host.setFitsSystemWindows(true);
        host.getSearchView().setHint("Поиск приложений");
        host.getSearchView().getEditText().addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { filter(); }
            public void afterTextChanged(Editable s) {}
        });
        host.getSearchView().getEditText().setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            host.getSearchView().getEditText().showIme(false);
            return true;
        });
        host.getSelectionBar().setOnSelectAllClickListener(v -> {
            if (list.getSelection().getSelectedCount() == visible.size()) list.getSelection().clear();
            else list.getSelection().selectAll();
        });
        host.getSelectionActionBar().addAction(1, "Отметить", null, v -> {
            for (int position : list.getSelection().getSelectedPositions()) marked.add(visible.get(position));
            list.getSelection().finish();
        });
        list.getSelection().setEnabled(true);
        list.getSelection().setOnSelectionChangedListener(selection -> {
            if (restoringSelection) return;
            if (selection.isActive() && host.getMode() != OfdToolbarModes.Mode.SELECTION) {
                selectionQuery = host.getMode() == OfdToolbarModes.Mode.SEARCH
                        ? host.getSearchView().getQuery().toString() : "";
                host.startSelection();
            } else if (!selection.isActive() && host.getMode() == OfdToolbarModes.Mode.SELECTION) host.finish();
            updateSelection();
        });
        host.setOnModeChangedListener(mode -> {
            if (mode != OfdToolbarModes.Mode.SELECTION) list.getSelection().finish();
            filter();
        });
        if (restored != null) {
            restoringSelection = true;
            Bundle savedHost = restored.getBundle("modes.host");
            if (savedHost != null) host.restoreState(savedHost);
            int[] checked = restored.getIntArray("modes.selected");
            if (host.getMode() == OfdToolbarModes.Mode.SELECTION) {
                list.getSelection().start();
                if (checked != null) for (int id : checked) {
                    int position = visible.indexOf(id);
                    if (position >= 0) list.getSelection().setItemSelected(position, true);
                }
            }
            layout.onRestoreInstanceState(restored.getParcelable("modes.scroll"));
            restoringSelection = false;
        }
        filter();
        return host;
    }

    boolean onBackPressed() { return host.onBackPressed(); }

    void save(Bundle state) {
        state.putBundle("modes.host", host.saveState());
        state.putInt("modes.tab", tab);
        state.putIntArray("modes.selected", list.getSelection().getSelectedPositions().stream()
                .mapToInt(position -> visible.get(position)).toArray());
        state.putString("modes.selectionQuery", selectionQuery);
        state.putIntArray("modes.marked", marked.stream().mapToInt(Integer::intValue).toArray());
        state.putParcelable("modes.scroll", layout.onSaveInstanceState());
    }

    private void filter() {
        if (host == null) return;
        visible.clear();
        String query = host.getMode() == OfdToolbarModes.Mode.SEARCH
                ? host.getSearchView().getQuery().toString() : host.getMode() == OfdToolbarModes.Mode.SELECTION ? selectionQuery : "";
        query = query.trim().toLowerCase(Locale.ROOT);
        for (int id = 0; id < APPS.length; id++) {
            if ((tab == 0 || marked.contains(id)) && APPS[id].toLowerCase(Locale.ROOT).contains(query)) visible.add(id);
        }
        updateSelection(); rows.notifyDataSetChanged();
    }

    private void updateSelection() {
        host.getSelectionBar().setSelection(list.getSelection().getSelectedCount(), visible.size());
        host.getSelectionActionBar().setActionEnabled(1, list.getSelection().getSelectedCount() > 0);
    }

    private final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements OfdRecyclerView.RowAdapter {
        Rows() { setHasStableIds(true); }
        public int getItemCount() { return visible.size(); }
        public long getItemId(int position) { return visible.get(position); }
        public OfdCheckBox getSelectionIndicator(View row) { return (OfdCheckBox) ((ViewGroup) row).getChildAt(0); }
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(ComparePages.dp(activity, 20), 0, ComparePages.dp(activity, 20), 0);
            row.setLayoutParams(new RecyclerView.LayoutParams(-1, ComparePages.dp(activity, 56)));
            OfdCheckBox check = new OfdCheckBox(activity, null, 0, R.style.Widget_Ofd_CheckBox_ListIndicator);
            check.setClickable(false); check.setFocusable(false);
            check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(check);
            TextView text = new TextView(activity);
            text.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large_Secondary);
            row.addView(text, new LinearLayout.LayoutParams(-1, -2));
            return new RecyclerView.ViewHolder(row) {};
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            int id = visible.get(position);
            LinearLayout row = (LinearLayout) holder.itemView;
            OfdCheckBox check = (OfdCheckBox) row.getChildAt(0);
            check.setVisibility(host.getMode() == OfdToolbarModes.Mode.SELECTION ? View.VISIBLE : View.GONE);
            check.setChecked(list.getSelection().isActive(), false);
            check.setActivated(list.getSelection().isItemSelected(position));
            row.setFocusable(true);
            ((TextView) row.getChildAt(1)).setText(APPS[id] + (marked.contains(id) ? " · Отмечено" : ""));
        }
    }
}
