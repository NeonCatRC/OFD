package ru.neoncatrc.ofd.playground;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Supplier;

import ru.neoncatrc.ofd.app.OfdAlertDialogLayout;
import ru.neoncatrc.ofd.shape.OfdSmoothCornerLayout;
import ru.neoncatrc.ofd.widget.*;

/** Explicit factories work with R8 and cover views that require a host or non-default parameters. */
final class ViewCatalogue {
    private final CatalogPage page;
    private final MainActivity host;

    private ViewCatalogue(CatalogPage page) {
        this.page = page;
        host = page.activity;
    }

    static void build(CatalogPage page) { new ViewCatalogue(page).populate(); }

    private void populate() {
        page.section("Компоненты OFD");
        page.note("Удерживайте подпись, чтобы скопировать имя класса. Нажмите на образец, чтобы проверить его поведение.");
        add(OfdButton.class, () -> {
            OfdButton button = new OfdButton(host);
            button.setText("Кнопки");
            button.setOnClickListener(v -> page.open("buttons"));
            return button;
        });
        add(OfdSwitch.class, () -> new OfdSwitch(host));
        add(OfdCheckBox.class, () -> {
            OfdCheckBox box = new OfdCheckBox(host);
            box.setText("Выбрать");
            return box;
        });
        add(OfdSlider.class, () -> {
            OfdSlider slider = new OfdSlider(host);
            slider.setValue(50);
            return slider;
        });
        add(OfdLinearProgressIndicator.class, () -> {
            OfdLinearProgressIndicator bar = new OfdLinearProgressIndicator(host);
            bar.setProgress(50);
            return bar;
        });
        add(OfdLoadingView.class, () -> new OfdLoadingView(host));
        add(OfdLoadingDots.class, () -> new OfdLoadingDots(host));
        add(OfdSearchView.class, () -> new OfdSearchView(host));
        add(OfdSearchEditText.class, () -> new OfdSearchEditText(host));
        add(OfdDialogEditText.class, () -> {
            OfdDialogEditText field = new OfdDialogEditText(host);
            field.setHint("Название");
            return field;
        });
        add(OfdAlertDialogLayout.class, () -> {
            OfdAlertDialogLayout layout = new OfdAlertDialogLayout(host);
            layout.addView(text("Текст диалога"));
            return layout;
        });
        add(OfdStatusBanner.class, () -> {
            OfdStatusBanner banner = new OfdStatusBanner(host);
            banner.setStatus(OfdStatusBanner.Severity.INFO, "Выполняется шаг", "Два из четырёх");
            return banner;
        });
        add(OfdEmptyView.class, () -> {
            OfdEmptyView empty = new OfdEmptyView(host);
            empty.setTitle("Список пуст");
            return sized(empty, 180);
        });
        add(OfdSmoothCornerLayout.class, () -> {
            OfdSmoothCornerLayout card = new OfdSmoothCornerLayout(host);
            card.setBackgroundColor(ComparePages.attrColor(host, ru.neoncatrc.ofd.R.attr.ofdColorPrimaryContainer));
            card.addView(text("Сглаженные углы"));
            return sized(card, 64);
        });
        add(OfdTabLayout.class, () -> {
            OfdTabLayout tabs = new OfdTabLayout(host);
            tabs.setTabs("Все", "Избранное");
            return tabs;
        });
        add(OfdToolbar.class, () -> toolbar("Заголовок"));
        add(OfdLargeTitleLayout.class, () -> {
            OfdLargeTitleLayout large = new OfdLargeTitleLayout(host);
            large.addView(toolbar("Приложения"));
            large.addView(text("Большая панель"));
            return sized(large, 180);
        });
        add(OfdToolbarModes.class, () -> {
            OfdToolbar bar = toolbar("Режимы");
            OfdToolbarModes modes = new OfdToolbarModes(host, bar, text("Содержимое"), false);
            bar.getMenu().add("Поиск").setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS);
            bar.setOnMenuItemClickListener(item -> { modes.startSearch(); return true; });
            return sized(modes, 118);
        });
        add(OfdSelectionBar.class, () -> {
            OfdSelectionBar bar = new OfdSelectionBar(host);
            bar.setSelection(1, 3);
            bar.setOnSelectAllClickListener(v -> bar.setSelection(3, 3));
            bar.setOnCancelClickListener(v -> bar.setSelection(0, 3));
            return bar;
        });
        add(OfdSelectionActionBar.class, () -> {
            OfdSelectionActionBar actions = new OfdSelectionActionBar(host);
            actions.addAction(1, "Открыть список", null, v -> page.open("list"));
            return actions;
        });
        // The rail has no visual state without a bound list. Show both working together.
        View archive = FastScrollPages.build(host, "cmp_fast_scroll_handle");
        archive.setFitsSystemWindows(false);
        page.sample("OfdRecyclerView + OfdFastScroller", sized(archive, 316));
    }

    private OfdToolbar toolbar(String name) {
        OfdToolbar bar = new OfdToolbar(host);
        bar.setTitle(name);
        return bar;
    }

    private TextView text(String value) {
        TextView text = new TextView(host);
        text.setTextAppearance(ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_Body_Medium);
        text.setText(value);
        text.setGravity(Gravity.CENTER);
        return text;
    }

    private View sized(View v, int height) {
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, page.dp(height)));
        return v;
    }

    private void add(Class<? extends View> type, Supplier<View> make) {
        String name = type.getSimpleName();
        int count = page.body.getChildCount();
        PlaygroundLog.run(host, name, () -> page.sample(name, make.get()));
        if (count == page.body.getChildCount()) page.note(name + " · Не удалось создать. См. диагностику.");
    }
}
