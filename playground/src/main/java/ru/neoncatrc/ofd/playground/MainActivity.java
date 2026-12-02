package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.app.OfdActivity;
import ru.neoncatrc.ofd.widget.OfdListSelection;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;

/**
 * Stand for OFD: the same pages as Flyme Playground, opened by the same ids
 * (`am start -n ru.neoncatrc.ofd.playground/.MainActivity --es open <id>`), so the two can be
 * compared screen by screen (tools/ofd/compare.py in the research folder). `--ei appNight -1|1|2`
 * sets the app's own night as in Flyme Playground: follow the system, day, night ({@link PlaygroundApp}).
 */
public class MainActivity extends OfdActivity {
    private FlymeCePlanPage planPage;
    private PopupPages popupPage;
    private NoticePages noticesPage;
    private TabsPages tabsPage;
    private ToolbarModePages toolbarModes;
    static final String[] PAGES = {"cmp_flymece_plan", "cmp_popup", "cmp_notice", "cmp_notice_top", "cmp_notice_bottom", "cmp_notice_action", "cmp_tabs", "cmp_tabs_large", "cmp_tabs_large_collapsed", "cmp_search", "cmp_search_filled", "cmp_text", "cmp_colors", "cmp_press", "cmp_corners", "cmp_switch", "cmp_checkbox", "cmp_button",
            "cmp_loading", "cmp_loading_card", "cmp_loading_dialog", "cmp_loading_motion",
            "cmp_empty", "cmp_empty_classic", "cmp_empty_motion",
            "cmp_dialog", "cmp_dialog_message", "cmp_dialog_three", "cmp_dialog_vertical", "cmp_dialog_red", "cmp_dialog_long",
            "cmp_dialog_list", "cmp_dialog_center", "cmp_dialog_single", "cmp_dialog_multi", "cmp_dialog_lines", "cmp_dialog_input",
            "cmp_dialog_bottom",
            "cmp_bar", "cmp_bar_plain", "cmp_bar_text", "cmp_bar_menu", "cmp_bar_modes", "cmp_bigbar_modes",
            "cmp_bigbar", "cmp_bigbar_plain", "cmp_bigbar_half", "cmp_bigbar_collapsed", "cmp_bigbar_settle",
            "cmp_list", "cmp_list_long", "cmp_list_cards", "cmp_list_selection", "cmp_list_sections", "cmp_prefs", "cmp_prefs_more"};

    @Override
    protected void onCreate(Bundle state) {
        // Only on a fresh launch: AppCompat recreates every live activity when the mode changes, and
        // a recreated one applying its own extra again would bounce the mode between two of them
        if (state == null && getIntent().hasExtra("appNight")) {
            PlaygroundApp.setAppNight(this, getIntent().getIntExtra("appNight", -1));
        }
        String page = getIntent().getStringExtra("open");
        if (page != null && page.startsWith("cmp_notice")) setTheme(R.style.Theme_Ofd_Blue);
        super.onCreate(state);
        if ("cmp_flymece_plan".equals(page)) {
            planPage = new FlymeCePlanPage(this, state);
            setContentView(planPage.build());
            return;
        }
        if ("cmp_popup".equals(page)) {
            popupPage = new PopupPages(this, state);
            setContentView(popupPage.build());
            return;
        }
        if (page != null && page.startsWith("cmp_notice")) {
            noticesPage = new NoticePages(this, page);
            setContentView(noticesPage.build());
            return;
        }
        if ("cmp_bar_modes".equals(page) || "cmp_bigbar_modes".equals(page)) {
            toolbarModes = new ToolbarModePages(this, page, state);
            setContentView(toolbarModes.build());
            return;
        }
        if (page != null && page.startsWith("cmp_tabs")) {
            tabsPage = new TabsPages(this, page, state);
            setContentView(tabsPage.build());
            return;
        }
        if (page != null) {
            setContentView(ComparePages.build(this, page));
            return;
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.addView(ComparePages.label(this, "OFD Playground: страницы сравнения"));
        for (String id : PAGES) {
            TextView t = new TextView(this);
            t.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
            t.setText(id);
            int pad = ComparePages.dp(this, 16);
            t.setPadding(pad, pad, pad, pad);
            t.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class).putExtra("open", id)));
            list.addView(t);
        }
        ScrollView s = new ScrollView(this);
        s.setFitsSystemWindows(true);
        s.addView(list);
        setContentView(s);
    }

    @Override
    protected void onStop() {
        if (popupPage != null) popupPage.dismiss();
        if (noticesPage != null) noticesPage.clear();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (planPage != null) planPage.save(state);
        if (popupPage != null) popupPage.save(state);
        if (tabsPage != null) tabsPage.save(state);
        if (toolbarModes != null) toolbarModes.save(state);
    }

    @Override
    public void onBackPressed() {
        if (toolbarModes != null && toolbarModes.onBackPressed()) return;
        ViewGroup content = findViewById(android.R.id.content);
        Object tag = content.getChildCount() == 0 ? null : content.getChildAt(0).getTag();
        if (tag instanceof OfdRecyclerView) {
            OfdListSelection selection = ((OfdRecyclerView) tag).getSelection();
            if (selection.isActive()) {
                selection.finish();
                return;
            }
        }
        super.onBackPressed();
    }
}
