package ru.neoncatrc.ofd.playground;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdCardRowDrawable;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdTabLayout;

/** Exact test states are separate from the broader interactive demonstrations. */
final class ComparisonIndex extends RecyclerView.Adapter<ComparisonIndex.Pair> {
    static final String[] SHORTCUTS = {"cmp_search", "cmp_search_filled", "cmp_notice",
            "cmp_notice_top", "cmp_notice_bottom", "cmp_notice_action", "cmp_tabs", "cmp_tabs_large",
            "cmp_tabs_large_collapsed", "cmp_bar_modes", "cmp_bigbar_modes", "cmp_list_selection", "cmp_list_sections"};

    static String title(String id) {
        return switch (id) {
            case "cmp_search" -> "Поиск приложений";
            case "cmp_search_filled" -> "Поиск по запросу ca";
            case "cmp_notice" -> "Короткое уведомление";
            case "cmp_notice_top" -> "Уведомление сверху";
            case "cmp_notice_bottom" -> "Уведомление снизу";
            case "cmp_notice_action" -> "Уведомление с отменой";
            case "cmp_tabs" -> "Вкладки приложений";
            case "cmp_tabs_large" -> "Вкладки с большим заголовком";
            case "cmp_tabs_large_collapsed" -> "Вкладки со свёрнутым заголовком";
            case "cmp_bar_modes" -> "Поиск и выбор на панели";
            case "cmp_bigbar_modes" -> "Поиск и выбор с большим заголовком";
            case "cmp_list_selection" -> "Выбор сообщений";
            case "cmp_list_sections" -> "Выбор в списке с разделами";
            case "cmp_text" -> "Типографика";
            case "cmp_colors" -> "Цвета";
            case "cmp_press" -> "Эффекты нажатия";
            case "cmp_corners" -> "Скругления";
            case "cmp_switch" -> "Переключатели";
            case "cmp_checkbox" -> "Флажки";
            case "cmp_button" -> "Кнопки";
            case "cmp_loading" -> "Индикатор загрузки";
            case "cmp_loading_card" -> "Карточка загрузки";
            case "cmp_loading_dialog" -> "Диалог загрузки";
            case "cmp_loading_motion" -> "Анимация загрузки";
            case "cmp_empty" -> "Пустое состояние";
            case "cmp_empty_classic" -> "Пустое состояние Classic";
            case "cmp_empty_motion" -> "Анимация пустого состояния";
            case "cmp_dialog" -> "Диалог с заголовком";
            case "cmp_dialog_message" -> "Диалог с сообщением";
            case "cmp_dialog_three" -> "Диалог с тремя кнопками";
            case "cmp_dialog_vertical" -> "Диалог с вертикальными кнопками";
            case "cmp_dialog_red" -> "Диалог с предупреждением";
            case "cmp_dialog_long" -> "Диалог с длинным текстом";
            case "cmp_dialog_list" -> "Диалог со списком";
            case "cmp_dialog_center" -> "Диалог со списком по центру";
            case "cmp_dialog_single" -> "Диалог с одиночным выбором";
            case "cmp_dialog_multi" -> "Диалог с множественным выбором";
            case "cmp_dialog_lines" -> "Диалог с подписями";
            case "cmp_dialog_input" -> "Диалог с полем ввода";
            case "cmp_dialog_bottom" -> "Нижний диалог";
            case "cmp_bar" -> "Панель с действиями";
            case "cmp_bar_plain" -> "Панель с заголовком";
            case "cmp_bar_text" -> "Панель с текстовыми действиями";
            case "cmp_bar_menu" -> "Меню панели";
            case "cmp_bigbar" -> "Большая панель с действиями";
            case "cmp_bigbar_plain" -> "Большой заголовок";
            case "cmp_bigbar_half" -> "Заголовок на половине высоты";
            case "cmp_bigbar_collapsed" -> "Свёрнутый заголовок";
            case "cmp_bigbar_settle" -> "Анимация сворачивания";
            case "cmp_list" -> "Список";
            case "cmp_list_long" -> "Длинный список";
            case "cmp_list_cards" -> "Список карточек";
            case "cmp_prefs" -> "Настройки";
            case "cmp_prefs_more" -> "Меню и ввод в настройках";
            case "cmp_fast_scroll" -> "Буквенный указатель";
            case "cmp_fast_scroll_handle" -> "Ручка быстрой прокрутки";
            case "cmp_slider" -> "Ползунки";
            case "cmp_slider_prefs" -> "Числовая настройка";
            case "cmp_popup" -> "Всплывающее меню";
            case "cmp_flymece_plan" -> "План FlymeCE";
            default -> throw new IllegalArgumentException(id);
        };
    }

    private final CatalogPage page;
    private final ReferenceApp companion;
    private final Map<String, FrameReport.Result> measurements;
    private final LinkedHashMap<String, PlaygroundCatalog.Entry> demos = new LinkedHashMap<>();
    private final OfdTabLayout tabs;
    private final List<String> visible = new ArrayList<>();
    private final TextView info;
    private final OfdRecyclerView rows;

    static void build(CatalogPage page) { new ComparisonIndex(page); }

    private ComparisonIndex(CatalogPage page) {
        this.page = page;
        MainActivity host = page.activity;
        companion = new ReferenceApp(host);
        measurements = FrameReport.load(host);
        for (PlaygroundCatalog.Section section : PlaygroundCatalog.SECTIONS)
            for (PlaygroundCatalog.Entry entry : section.pages()) demos.put(entry.id(), entry);
        tabs = new OfdTabLayout(host);
        tabs.setId(ru.neoncatrc.ofd.playground.R.id.pg_comparison_tabs);
        tabs.setTabs("Экраны", "Каталог", "Замеры");
        page.toolbar.setTabs(tabs);
        LinearLayout content = new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setFocusableInTouchMode(true);
        OfdSearchView search = new OfdSearchView(host);
        search.setHint("Название или cmp_*");
        search.setId(ru.neoncatrc.ofd.playground.R.id.pg_comparison_filter);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(page.dp(16), page.dp(8), page.dp(16), 0);
        content.addView(search, lp);
        info = new TextView(host);
        info.setPadding(page.dp(20), page.dp(10), page.dp(20), page.dp(10));
        info.setTextAppearance(R.style.TextAppearance_Ofd_Body_Mini_Secondary);
        content.addView(info);
        rows = new OfdRecyclerView(host);
        rows.setLayoutManager(new LinearLayoutManager(host));
        rows.setAdapter(this);
        rows.setId(android.R.id.list);
        rows.setItemAnimator(null);
        content.addView(rows, new LinearLayout.LayoutParams(-1, 0, 1));
        page.replaceScroll(content);
        tabs.setOnTabSelectedListener((v, position) -> {
            search.setHint(position == 1 ? "Название или ID страницы" : "Название или cmp_*");
            filter(search.getQuery().toString());
        });
        search.getEditText().addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { filter(s.toString()); }
        });
        search.getEditText().setOnEditorActionListener((v, action, event) -> {
            search.getEditText().showIme(false);
            content.requestFocus();
            return true;
        });
        filter("");
    }

    private void filter(String query) {
        String term = query.trim().toLowerCase(Locale.ROOT);
        visible.clear();
        int paired = 0;
        boolean catalogue = tabs.getSelectedTab() == 1;
        boolean report = tabs.getSelectedTab() == 2;
        if (catalogue) {
            for (PlaygroundCatalog.Entry entry : demos.values()) {
                if ((entry.id() + " " + entry.title() + " " + entry.summary()).toLowerCase(Locale.ROOT).contains(term))
                    visible.add(entry.id());
            }
        } else {
            for (String id : MainActivity.PAGES) {
                if (report && !measurements.containsKey(id)) continue;
                if (!id.contains(term) && !title(id).toLowerCase(Locale.ROOT).contains(term)) continue;
                if (companion.unavailable(id) == null) paired++;
                visible.add(id);
            }
        }
        // Surface shared examples first without changing the order of the machine-readable routes.
        if (report) visible.sort((a, b) -> Integer.compare(measurements.get(b).difference(),
                measurements.get(a).difference()));
        else visible.sort(java.util.Comparator.comparing(id -> companion.unavailable(id) != null));
        String status;
        if (report && measurements.isEmpty()) status = "Архив замеров недоступен";
        else if (visible.isEmpty()) status = "Нет подходящих экранов";
        else if (report) {
            status = "Архив · 16s · 21.12.2026\nFlyme Playground " + ReferenceApp.NOVEMBER_29
                    + "\nПиксели с разницей > 8 из 255 по каналу RGB. Всего 2 306 880 пикселей.";
        }
        else if (companion.version == null) status = "OFD · " + visible.size() + "   —   Flyme Playground не установлен";
        else if (catalogue) status = "Страниц · " + visible.size() + "   —   общий ID, разный набор компонентов";
        else {
            boolean known = ReferenceApp.NOVEMBER_5.equals(companion.version)
                    || ReferenceApp.NOVEMBER_29.equals(companion.version);
            status = "OFD · " + visible.size() + "     " + (known ? "Общих экранов · " + paired
                    : "Версия Flyme не проверена") + "\nFlyme Playground " + companion.version;
        }
        info.setText(status);
        notifyDataSetChanged();
        rows.scrollToPosition(0);
    }

    @Override public int getItemCount() { return visible.size(); }
    @Override public Pair onCreateViewHolder(ViewGroup parent, int type) { return new Pair(page); }

    @Override public void onBindViewHolder(Pair card, int position) {
        String id = visible.get(position);
        String issue = companion.unavailable(id);
        PlaygroundCatalog.Entry demo = demos.get(id);
        String name = demo != null ? demo.title() : title(id);
        card.title.setText(name);
        String description = demo == null ? id : id + " · " + demo.summary();
        boolean report = tabs.getSelectedTab() == 2;
        if (report) description += "\n" + measurements.get(id).description();
        if (issue != null && (report || companion.version != null || ReferenceApp.ofdOnly(id)))
            description += "\n" + issue;
        card.route.setText(description);
        card.route.setOnLongClickListener(v -> { page.copy(id); return true; });
        card.ofd.setContentDescription("OFD · " + name);
        card.ofd.setOnClickListener(v -> page.open(id));
        card.flyme.setContentDescription("Flyme · " + name);
        card.flyme.setEnabled(issue == null);
        card.flyme.setOnClickListener(issue == null ? v -> ReferenceApp.open(page.activity, id) : null);
    }

    static final class Pair extends RecyclerView.ViewHolder {
        final TextView title, route;
        final OfdButton ofd, flyme;

        Pair(CatalogPage page) {
            super(new LinearLayout(page.activity));
            LinearLayout card = (LinearLayout) itemView;
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(new OfdCardRowDrawable(page.activity.getResources(), OfdCardRowDrawable.ALONE));
            card.setPadding(page.dp(32), page.dp(12), page.dp(32), page.dp(12));
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(-1, -2);
            lp.bottomMargin = page.dp(8);
            card.setLayoutParams(lp);
            title = new TextView(page.activity);
            title.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
            card.addView(title);
            route = new TextView(page.activity);
            route.setTextAppearance(R.style.TextAppearance_Ofd_Body_Mini_Secondary);
            route.setPadding(0, page.dp(2), 0, page.dp(10));
            card.addView(route);
            LinearLayout buttons = new LinearLayout(page.activity);
            buttons.setGravity(Gravity.CENTER_VERTICAL);
            ofd = new OfdButton(page.activity, null, 0, R.style.Widget_Ofd_Button_Large);
            ofd.setText("OFD");
            buttons.addView(ofd, new LinearLayout.LayoutParams(0, -2, 1));
            flyme = new OfdButton(page.activity, null, 0, R.style.Widget_Ofd_Button_Large_Tonal);
            flyme.setText("Flyme");
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1);
            half.setMarginStart(page.dp(12));
            buttons.addView(flyme, half);
            card.addView(buttons, new LinearLayout.LayoutParams(-1, -2));
        }
    }
}
