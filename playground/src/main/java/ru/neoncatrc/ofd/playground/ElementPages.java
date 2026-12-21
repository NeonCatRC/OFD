package ru.neoncatrc.ofd.playground;

import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Consumer;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdSlider;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Shared layout primitives for specimens in the Elements and Appearance sections. */
abstract class ElementPages {
    final CatalogPage page;
    final MainActivity activity;

    ElementPages(CatalogPage page) {
        this.page = page;
        activity = page.activity;
    }

    static void build(CatalogPage page) {
        switch (page.id) {
            case "buttons" -> new ElementControls(page).buttons();
            case "toggles" -> new ElementControls(page).toggles();
            case "sliders" -> new ElementControls(page).sliders();
            case "progress" -> new ElementControls(page).progress();
            case "text" -> new ElementInputs(page).text();
            case "pickers" -> new ElementInputs(page).pickers();
            case "badges" -> new ElementSurfaces(page).badges();
            case "containers" -> new ElementSurfaces(page).containers();
            case "icons" -> new ElementSurfaces(page).icons();
            case "colors" -> new ElementDesign(page).colors();
            case "type" -> new ElementDesign(page).type();
            default -> throw new IllegalArgumentException(page.id);
        }
    }

    final int dp(int value) { return page.dp(value); }

    final int color(int attr) { return ComparePages.attrColor(activity, attr); }

    final TextView label(CharSequence text) {
        TextView view = new TextView(activity);
        view.setTextAppearance(R.style.TextAppearance_Ofd_Body_Medium);
        view.setText(text);
        return view;
    }

    final TextView status(String text) {
        TextView view = label(text);
        view.setTextAppearance(R.style.TextAppearance_Ofd_Body_Small_Secondary);
        view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        return view;
    }

    final OfdButton button(String text) {
        return button(text, R.style.Widget_Ofd_Button_Large_Tonal);
    }

    final OfdButton button(String text, int style) {
        OfdButton button = new OfdButton(activity, null, 0, style);
        button.setText(text);
        return button;
    }

    final OfdSlider slider(String name, int min, int max, int step, int value) {
        OfdSlider slider = new OfdSlider(activity);
        slider.setContentDescription(name);
        slider.setRange(min, max, step);
        slider.setValue(value);
        return slider;
    }

    final LinearLayout column(View... views) {
        LinearLayout group = new LinearLayout(activity);
        group.setOrientation(LinearLayout.VERTICAL);
        for (View view : views) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
            if (group.getChildCount() != 0) lp.topMargin = dp(8);
            group.addView(view, lp);
        }
        return group;
    }

    final LinearLayout row() {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    final LinearLayout cells(View... views) {
        return cellsWithGap(8, views);
    }

    final LinearLayout cellsWithGap(int gap, View... views) {
        LinearLayout line = row();
        for (View view : views) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
            if (line.getChildCount() != 0) lp.setMarginStart(dp(gap));
            line.addView(view, lp);
        }
        return line;
    }

    final LinearLayout inline(int gap, View... views) {
        LinearLayout line = row();
        for (View view : views) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            if (line.getChildCount() != 0) lp.setMarginStart(dp(gap));
            line.addView(view, lp);
        }
        return line;
    }

    final <T extends View> T wrap(T view) {
        view.setLayoutParams(new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        return view;
    }

    final HorizontalScrollView scrollLine(LinearLayout line) {
        HorizontalScrollView scroll = new HorizontalScrollView(activity);
        scroll.addView(line, WRAP_CONTENT, WRAP_CONTENT);
        return scroll;
    }

    final GradientDrawable rounded(int fill, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    static void watch(TextView input, Consumer<String> changed) {
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable text) { changed.accept(text.toString()); }
        });
    }
}
