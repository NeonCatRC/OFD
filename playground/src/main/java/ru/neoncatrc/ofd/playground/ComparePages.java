package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Arrays;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.app.OfdLoadingDialog;
import ru.neoncatrc.ofd.press.OfdCardRowDrawable;
import ru.neoncatrc.ofd.press.OfdPress;
import ru.neoncatrc.ofd.press.OfdPressDrawable;
import ru.neoncatrc.ofd.shape.OfdSmoothCornerLayout;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdEmptyView;
import ru.neoncatrc.ofd.widget.OfdLargeTitleLayout;
import ru.neoncatrc.ofd.widget.OfdLoadingDots;
import ru.neoncatrc.ofd.widget.OfdLoadingView;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSwitch;
import ru.neoncatrc.ofd.widget.OfdToolbar;

/**
 * Pages built 1:1 with the compare pages of Flyme Playground: the same layout, sizes and labels, only
 * the drawing comes from OFD instead of the Meizu library. Ids: cmp_text, cmp_colors, cmp_press,
 * cmp_corners, cmp_switch, cmp_checkbox, cmp_button, cmp_loading, cmp_loading_card, cmp_loading_dialog,
 * cmp_loading_motion, cmp_empty, cmp_empty_classic, cmp_empty_motion, cmp_dialog* (DialogPages), cmp_list, cmp_list_long, cmp_list_cards,
 * cmp_prefs, cmp_prefs_more (the last two in PrefsPage). Keep both sides in step when changing one.
 */
final class ComparePages {
    static final String SAMPLE = "Съешь же ещё этих мягких булок · 0123456789";

    private ComparePages() {}

    static View build(Activity a, String id) {
        if (id.equals("cmp_search") || id.equals("cmp_search_filled")) return SearchPages.build(a, id.equals("cmp_search_filled"));
        if (id.equals("cmp_list_selection") || id.equals("cmp_list_sections")) return ListSelectionPages.build(a, id.equals("cmp_list_sections"));
        if (id.startsWith("cmp_list")) return list(a, id);
        if (id.startsWith("cmp_prefs")) return prefs(a, id);
        if (id.equals("cmp_empty") || id.equals("cmp_empty_motion")) return emptyScreen(a, id.equals("cmp_empty_motion"));
        if (id.startsWith("cmp_bigbar")) return bigBarPage(a, id);
        if (id.startsWith("cmp_bar")) return barPage(a, id);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, dp(a, 16), 0, dp(a, 16));
        switch (id) {
            case "cmp_text": text(a, col); break;
            case "cmp_colors": colors(a, col); break;
            case "cmp_press": press(a, col); break;
            case "cmp_corners": corners(a, col); break;
            case "cmp_switch": switches(a, col); break;
            case "cmp_checkbox": checkboxes(a, col); break;
            case "cmp_button": buttons(a, col); break;
            case "cmp_loading": loading(a, col); break;
            case "cmp_loading_card": loadingCards(a, col); break;
            case "cmp_loading_dialog": loadingDialog(a, col); break;
            case "cmp_loading_motion": loadingMotion(a, col); break;
            case "cmp_empty_classic": emptyClassic(a, col); break;
            default:
                if (id.startsWith("cmp_dialog")) dialogPage(a, col, id);
                else col.addView(label(a, "Нет страницы " + id), wrap(a, 0, 0, 0));
        }
        ScrollView s = new ScrollView(a);
        s.setFitsSystemWindows(true);
        s.addView(col);
        return s;
    }

    // ------------------------------------------------------------------ pages

    private static final String[] TEXT_NAMES = {"HeadLine.Large", "HeadLine.Medium", "HeadLine.Small", "HeadLine.Mini",
            "Body.Large", "Body.Medium", "Body.Small", "Body.Mini", "Label.Large", "Label.Medium", "Label.Mini"};
    private static final int[] TEXT_STYLES = {R.style.TextAppearance_Ofd_HeadLine_Large, R.style.TextAppearance_Ofd_HeadLine_Medium,
            R.style.TextAppearance_Ofd_HeadLine_Small, R.style.TextAppearance_Ofd_HeadLine_Mini, R.style.TextAppearance_Ofd_Body_Large,
            R.style.TextAppearance_Ofd_Body_Medium, R.style.TextAppearance_Ofd_Body_Small, R.style.TextAppearance_Ofd_Body_Mini,
            R.style.TextAppearance_Ofd_Label_Large, R.style.TextAppearance_Ofd_Label_Medium, R.style.TextAppearance_Ofd_Label_Mini};

    private static void text(Activity a, LinearLayout col) {
        for (int i = 0; i < TEXT_NAMES.length; i++) {
            col.addView(label(a, TEXT_NAMES[i]), wrap(a, 0, 0, 0));
            TextView t = new TextView(a);
            t.setTextAppearance(TEXT_STYLES[i]);
            t.setText(SAMPLE);
            col.addView(t, wrap(a, 0, 0, dp(a, 12)));
        }
    }

    private static final String[] COLOR_NAMES = {"primary", "onPrimary", "primaryContainer", "onPrimaryContainer", "surface",
            "surfaceBright", "surfaceContainerLowest", "surfaceContainerLow", "surfaceContainer", "surfaceContainerHigh",
            "surfaceContainerHighest", "onSurface", "onSurfaceVariant", "outline", "outlineVariant", "statePressed",
            "stateDisabled", "error", "brand"};
    private static final int[] COLOR_ATTRS = {R.attr.ofdColorPrimary, R.attr.ofdColorOnPrimary, R.attr.ofdColorPrimaryContainer,
            R.attr.ofdColorOnPrimaryContainer, R.attr.ofdColorSurface, R.attr.ofdColorSurfaceBright,
            R.attr.ofdColorSurfaceContainerLowest, R.attr.ofdColorSurfaceContainerLow, R.attr.ofdColorSurfaceContainer,
            R.attr.ofdColorSurfaceContainerHigh, R.attr.ofdColorSurfaceContainerHighest, R.attr.ofdColorOnSurface,
            R.attr.ofdColorOnSurfaceVariant, R.attr.ofdColorOutline, R.attr.ofdColorOutlineVariant, R.attr.ofdColorStatePressed,
            R.attr.ofdColorStateDisabled, R.attr.ofdColorError, R.attr.ofdColorBrand};

    private static void colors(Activity a, LinearLayout col) {
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            View sw = new View(a);
            sw.setBackground(new ColorDrawable(attrColor(a, COLOR_ATTRS[i])));
            row.addView(sw, new LinearLayout.LayoutParams(dp(a, 96), dp(a, 28)));
            TextView l = label(a, COLOR_NAMES[i]);
            l.setPadding(dp(a, 12), 0, 0, 0);
            row.addView(l);
            col.addView(row, wrap(a, 0, 0, dp(a, 6)));
        }
    }

    private static void press(Activity a, LinearLayout col) {
        col.addView(label(a, "Блок: сжатие + маска"), wrap(a, 0, 0, 0));
        View block = new View(a);
        block.setBackground(new ColorDrawable(attrColor(a, R.attr.ofdColorPrimary)));
        block.setClickable(true);
        OfdPress.attach(block, OfdPress.SCALE | OfdPress.MASK);
        col.addView(block, wrap(a, dp(a, 160), dp(a, 56), dp(a, 16)));

        col.addView(label(a, "Строки-карточки"), wrap(a, 0, 0, 0));
        int[] pos = {OfdCardRowDrawable.HEAD, OfdCardRowDrawable.MIDDLE, OfdCardRowDrawable.FOOT};
        String[] names = {"Первая", "Средняя", "Последняя"};
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < pos.length; i++) {
            TextView row = rowText(a, names[i]);
            row.setBackground(new OfdCardRowDrawable(a.getResources(), pos[i]));
            card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 56)));
        }
        col.addView(card, full(dp(a, 16)));

        col.addView(label(a, "Строка списка во всю ширину"), wrap(a, 0, 0, 0));
        TextView full = rowText(a, "Строка");
        full.setBackground(new OfdPressDrawable().setTint(attrColor(a, R.attr.ofdColorStatePressed), 0f, 1f));
        col.addView(full, full(0));
    }

    private static void corners(Activity a, LinearLayout col) {
        float d = a.getResources().getDisplayMetrics().density;
        col.addView(label(a, "46 dp, радиус 7 dp"), wrap(a, 0, 0, 0));
        col.addView(corner(a, 7 * d, false, 0), wrap(a, dp(a, 46), dp(a, 46), dp(a, 16)));
        col.addView(label(a, "160 dp, радиус 32 dp"), wrap(a, 0, 0, 0));
        col.addView(corner(a, 32 * d, false, 0), wrap(a, dp(a, 160), dp(a, 160), dp(a, 16)));
        col.addView(label(a, "160 dp, как значки лаунчера, обводка 1 dp"), wrap(a, 0, 0, 0));
        col.addView(corner(a, 0, true, d), wrap(a, dp(a, 160), dp(a, 160), dp(a, 16)));
    }

    private static View corner(Activity a, float radius, boolean fitLauncher, float stroke) {
        OfdSmoothCornerLayout c = new OfdSmoothCornerLayout(a);
        c.setCornerRadius(radius);
        c.setFitLauncher(fitLauncher);
        if (stroke > 0) c.setStroke(stroke, attrColor(a, R.attr.ofdColorOutlineVariant));
        View fill = new View(a);
        fill.setBackground(new ColorDrawable(attrColor(a, R.attr.ofdColorPrimary)));
        c.addView(fill, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return c;
    }

    /**
     * Static states, then a switch for videos (content description "test_switch"), flipped by the
     * row below it ("Переключить") or dragged directly.
     */
    private static void switches(Activity a, LinearLayout col) {
        col.addView(label(a, "Выкл · вкл"), wrap(a, 0, 0, 0));
        col.addView(pair(a, true), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Недоступен: выкл · вкл"), wrap(a, 0, 0, 0));
        col.addView(pair(a, false), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Для видео: строка ниже переключает"), wrap(a, 0, 0, 0));
        OfdSwitch test = new OfdSwitch(a);
        test.setContentDescription("test_switch");
        col.addView(test, wrap(a, 0, 0, dp(a, 8)));
        TextView flip = rowText(a, "Переключить");
        flip.setOnClickListener(v -> test.toggle());
        col.addView(flip, full(0));
    }

    private static final int BOX = 0;
    private static final int BOX_FILLED = 1;
    private static final int INDICATOR = 2;
    private static final int INDICATOR_ARROW = 3;
    private static final int INDICATOR_ARROW_CIRCLE = 4;

    /**
     * Static states of every style (no motion), then two boxes for videos: "test_checkbox", flipped by
     * the row below it, and "test_indicator", a checked list indicator whose activated the next row flips.
     */
    private static void checkboxes(Activity a, LinearLayout col) {
        col.addView(label(a, "Выкл · вкл · недоступен выкл · вкл"), wrap(a, 0, 0, 0));
        col.addView(boxes(a, BOX), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "С заливкой"), wrap(a, 0, 0, 0));
        col.addView(boxes(a, BOX_FILLED), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "С подписью"), wrap(a, 0, 0, 0));
        OfdCheckBox text = box(a, BOX, true, false, true);
        text.setText("Флажок с подписью");
        col.addView(text, wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Отметка строки: пусто · кольцо · выбрана · недоступна кольцо · выбрана"), wrap(a, 0, 0, 0));
        col.addView(indicators(a, INDICATOR), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Со стрелкой"), wrap(a, 0, 0, 0));
        col.addView(indicators(a, INDICATOR_ARROW), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Со стрелкой в кружке"), wrap(a, 0, 0, 0));
        col.addView(indicators(a, INDICATOR_ARROW_CIRCLE), wrap(a, 0, 0, dp(a, 16)));

        col.addView(label(a, "Для видео: строка ниже отмечает"), wrap(a, 0, 0, 0));
        OfdCheckBox test = new OfdCheckBox(a);
        test.setContentDescription("test_checkbox");
        col.addView(test, wrap(a, 0, 0, dp(a, 8)));
        TextView flip = rowText(a, "Отметить");
        flip.setOnClickListener(v -> test.toggle());
        col.addView(flip, full(dp(a, 16)));
        col.addView(label(a, "Для видео: строка ниже выбирает отметку строки"), wrap(a, 0, 0, 0));
        OfdCheckBox indicator = new OfdCheckBox(a, null, 0, R.style.Widget_Ofd_CheckBox_ListIndicator);
        indicator.setChecked(true);
        indicator.setContentDescription("test_indicator");
        col.addView(indicator, wrap(a, dp(a, 24), dp(a, 24), dp(a, 8)));
        TextView choose = rowText(a, "Выбрать");
        choose.setOnClickListener(v -> indicator.setActivated(!indicator.isActivated()));
        col.addView(choose, full(0));
    }

    /** off, on, disabled off, disabled on */
    private static LinearLayout boxes(Activity a, int kind) {
        LinearLayout row = new LinearLayout(a);
        boolean[][] states = {{false, true}, {true, true}, {false, false}, {true, false}};
        for (boolean[] s : states) row.addView(box(a, kind, s[0], false, s[1]), gap(a, 0));
        return row;
    }

    /** empty, ring, chosen, disabled ring, disabled chosen; each 24 x 24 dp, as in the apps' rows */
    private static LinearLayout indicators(Activity a, int kind) {
        LinearLayout row = new LinearLayout(a);
        boolean[][] states = {{false, false, true}, {true, false, true}, {true, true, true}, {true, false, false}, {true, true, false}};
        for (boolean[] s : states) row.addView(box(a, kind, s[0], s[1], s[2]), gap(a, dp(a, 24)));
        return row;
    }

    private static OfdCheckBox box(Activity a, int kind, boolean checked, boolean activated, boolean enabled) {
        int[] styles = {R.style.Widget_Ofd_CheckBox, R.style.Widget_Ofd_CheckBox_Filled, R.style.Widget_Ofd_CheckBox_ListIndicator,
                R.style.Widget_Ofd_CheckBox_ListIndicator_Arrow, R.style.Widget_Ofd_CheckBox_ListIndicator_ArrowCircle};
        OfdCheckBox b = new OfdCheckBox(a, null, 0, styles[kind]);
        b.setAnimationEnabled(false);
        b.setChecked(checked);
        b.setActivated(activated);
        b.setEnabled(enabled);
        return b;
    }

    /** a box in a row of boxes: 24 dp apart; size 0 = its own */
    private static LinearLayout.LayoutParams gap(Activity a, int size) {
        int s = size == 0 ? ViewGroup.LayoutParams.WRAP_CONTENT : size;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(s, s);
        lp.rightMargin = dp(a, 24);
        return lp;
    }

    /**
     * Static: each style enabled and disabled, the apps' bar of two, a full-width one and a plain
     * Button; "test_button" for videos. The large buttons take their 44 dp from the style here, from
     * the layout on the Flyme side.
     */
    private static void buttons(Activity a, LinearLayout col) {
        int[] small = {R.style.Widget_Ofd_Button, R.style.Widget_Ofd_Button_Tonal, R.style.Widget_Ofd_Button_Outlined};
        int[] large = {R.style.Widget_Ofd_Button_Large, R.style.Widget_Ofd_Button_Large_Tonal};
        col.addView(label(a, "Маленькие: основная · тон · контур"), wrap(a, 0, 0, 0));
        col.addView(buttonRow(a, small, true, false), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Недоступные"), wrap(a, 0, 0, 0));
        col.addView(buttonRow(a, small, false, false), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Большие: основная · тон"), wrap(a, 0, 0, 0));
        col.addView(buttonRow(a, large, true, true), wide(a, dp(a, 16)));
        col.addView(label(a, "Недоступные"), wrap(a, 0, 0, 0));
        col.addView(buttonRow(a, large, false, true), wide(a, dp(a, 16)));

        col.addView(label(a, "Две снизу, как в приложениях: 142 dp, между ними 20 dp"), wrap(a, 0, 0, 0));
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER);
        bar.setMinimumHeight(dp(a, 64));
        bar.addView(button(a, R.style.Widget_Ofd_Button_Large_Tonal), new LinearLayout.LayoutParams(dp(a, 142),
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(dp(a, 142), ViewGroup.LayoutParams.WRAP_CONTENT);
        second.leftMargin = dp(a, 20);
        bar.addView(button(a, R.style.Widget_Ofd_Button_Large), second);
        col.addView(bar, full(dp(a, 16)));

        col.addView(label(a, "Во всю ширину, поля 44 dp"), wrap(a, 0, 0, 0));
        LinearLayout.LayoutParams lp = full(dp(a, 16));
        lp.leftMargin = lp.rightMargin = dp(a, 44);
        col.addView(button(a, R.style.Widget_Ofd_Button_Large), lp);

        col.addView(label(a, "Обычный Button в теме"), wrap(a, 0, 0, 0));
        Button plain = new Button(a);
        plain.setText("Button");
        col.addView(plain, wrap(a, 0, 0, dp(a, 16)));

        col.addView(label(a, "Для видео: нажатие"), wrap(a, 0, 0, 0));
        OfdButton test = button(a, R.style.Widget_Ofd_Button_Large);
        test.setText("Нажать");
        test.setContentDescription("test_button");
        col.addView(test, wrap(a, dp(a, 160), 0, 0));
    }

    /** Buttons of the given styles 12 dp apart: by their text, or sharing the width. */
    private static LinearLayout buttonRow(Activity a, int[] styles, boolean enabled, boolean share) {
        LinearLayout row = new LinearLayout(a);
        for (int i = 0; i < styles.length; i++) {
            OfdButton b = button(a, styles[i]);
            b.setEnabled(enabled);
            LinearLayout.LayoutParams lp = share
                    ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1)
                    : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(a, 12);
            row.addView(b, lp);
        }
        return row;
    }

    private static OfdButton button(Activity a, int style) {
        OfdButton b = new OfdButton(a, null, 0, style);
        b.setText("Кнопка");
        return b;
    }

    /** Frames of the ring at 0, 0.2, 0.5 and 0.7 of its cycle: head angle, sweep. */
    private static final float[][] RING_FRAMES = {{-90f, 0f}, {78f, -57.6f}, {330f, -144f}, {450f, -86.4f}};
    private static final int RING_DARK = 0xff202020;
    private static final String LOADING_MESSAGE = "Применение патчей";
    private static final String LOADING_LONG = "Применение патчей к системным приложениям и службам";
    /** The Flyme side stops its ring and dots a little after they show, as showing restarts them; so here too. */
    private static final long FREEZE_MS = 300;

    private static void loading(Activity a, LinearLayout col) {
        col.addView(label(a, "Кольцо: доля цикла 0 · 0,2 · 0,5 · 0,7"), wrap(a, 0, 0, 0));
        LinearLayout row = new LinearLayout(a);
        for (int i = 0; i < RING_FRAMES.length; i++) {
            OfdLoadingView v = new OfdLoadingView(a);
            freeze(v, RING_FRAMES[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) lp.leftMargin = dp(a, 24);
            row.addView(v, lp);
        }
        col.addView(row, wrap(a, 0, 0, dp(a, 16)));

        col.addView(label(a, "Большое: радиус 24 dp, толщина 6 dp"), wrap(a, 0, 0, 0));
        OfdLoadingView large = new OfdLoadingView(a);
        // cut to whole pixels as a style's sizes are (Flyme's side sets them by a style): 6 dp is 19.5 px at 3.25x
        float density = a.getResources().getDisplayMetrics().density;
        large.setRadius((int) (24 * density));
        large.setRingWidth((int) (6 * density));
        freeze(large, RING_FRAMES[1]);
        col.addView(large, wrap(a, 0, 0, dp(a, 16)));

        col.addView(label(a, "Дорожка того же цвета"), wrap(a, 0, 0, 0));
        OfdLoadingView same = new OfdLoadingView(a);
        same.setBarBackgroundColor(same.getBarColor());
        freeze(same, RING_FRAMES[2]);
        col.addView(same, wrap(a, 0, 0, dp(a, 16)));

        col.addView(label(a, "С подписью над тёмным"), wrap(a, 0, 0, 0));
        FrameLayout dark = new FrameLayout(a);
        dark.setBackgroundColor(RING_DARK);
        dark.setPadding(0, dp(a, 16), 0, dp(a, 16));
        View onDark = a.getLayoutInflater().inflate(R.layout.ofd_loading_view_layout_on_dark, dark, false);
        freeze(onDark.findViewById(R.id.ofd_loading_view), RING_FRAMES[1]);
        dark.addView(onDark, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        col.addView(dark, wide(a, dp(a, 16)));

        col.addView(label(a, "С подписью"), wrap(a, 0, 0, 0));
        View withText = a.getLayoutInflater().inflate(R.layout.ofd_loading_view_layout, col, false);
        freeze(withText.findViewById(R.id.ofd_loading_view), RING_FRAMES[1]);
        col.addView(withText, wrap(a, 0, 0, dp(a, 16)));

        col.addView(label(a, "Точки в покое"), wrap(a, 0, 0, 0));
        OfdLoadingDots dots = new OfdLoadingDots(a);
        rest(dots);
        col.addView(dots, wrap(a, 0, 0, 0));
    }

    private static void loadingCards(Activity a, LinearLayout col) {
        col.addView(label(a, "Карточка диалога с подписью"), wrap(a, 0, 0, 0));
        col.addView(loadingCard(a, LOADING_MESSAGE), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Без подписи"), wrap(a, 0, 0, 0));
        col.addView(loadingCard(a, null), wrap(a, 0, 0, dp(a, 16)));
        col.addView(label(a, "Подпись в две строки и многоточие"), wrap(a, 0, 0, 0));
        col.addView(loadingCard(a, LOADING_LONG), wrap(a, 0, 0, 0));
    }

    /** The dialog's card without its window: the dialog's theme, layout and background, the message as it sets it. */
    private static View loadingCard(Activity a, String message) {
        Context t = new ContextThemeWrapper(a, R.style.ThemeOverlay_Ofd_Dialog_Loading);
        FrameLayout card = new FrameLayout(t);
        card.setBackground(t.getDrawable(R.drawable.ofd_loading_dialog_background));
        View content = LayoutInflater.from(t).inflate(R.layout.ofd_loading_dialog, card, false);
        if (!TextUtils.isEmpty(message)) {
            TextView m = content.findViewById(R.id.ofd_loading_message);
            m.setVisibility(View.VISIBLE);
            m.setText(message);
        }
        rest(content.findViewById(R.id.ofd_loading_dots));
        card.addView(content);
        return card;
    }

    private static void loadingDialog(Activity a, LinearLayout col) {
        col.addView(label(a, "Под диалогом"), wrap(a, 0, 0, 0));
        col.post(() -> {
            OfdLoadingDialog d = new OfdLoadingDialog(a);
            d.setMessage(LOADING_MESSAGE);
            d.show();
            rest(d.findViewById(R.id.ofd_loading_dots));
            col.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(@NonNull View v) {}

                @Override
                public void onViewDetachedFromWindow(@NonNull View v) {
                    d.dismiss();
                }
            });
        });
    }

    // ------------------------------------------------------------------ title bar

    /**
     * cmp_bar*: an OfdToolbar over an empty page, built 1:1 with Flyme Playground's window bar: «back»
     * and a title, buttons with the same plain icons on both sides and ⋮; cmp_bar_plain the title alone;
     * cmp_bar_text a subtitle and a text button; cmp_bar_menu ⋮ opened.
     */
    private static View barPage(Activity a, String id) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        OfdToolbar bar = new OfdToolbar(a);
        bar.setTitle("Журнал");
        if (!id.equals("cmp_bar_plain")) bar.setNavigationBack();
        Menu menu = bar.getMenu();
        if (id.equals("cmp_bar") || id.equals("cmp_bar_menu")) {
            menu.add(0, 1, 0, "Поиск").setIcon(barIcon(a, true)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            menu.add(0, 2, 0, "Сортировка").setIcon(barIcon(a, false)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            menu.add(0, 3, 0, "Настройки");
            menu.add(0, 4, 0, "О приложении");
            menu.add(0, 5, 0, "Очистить журнал");
        } else if (id.equals("cmp_bar_text")) {
            bar.setSubtitle("Применено: 12");
            menu.add(0, 1, 0, "Готово").setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        }
        bar.invalidateMenu();
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, dp(a, 16), 0, dp(a, 16));
        // an empty page, as Flyme Playground's: its window bar lies over the content
        root.addView(col, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (id.equals("cmp_bar_menu")) col.postDelayed(bar::showOverflowMenu, 300);
        return root;
    }

    /**
     * cmp_bigbar*: an OfdLargeTitleLayout with the bar of cmp_bar over a list of rows, built 1:1 with
     * Flyme Playground's window bar with the large title. cmp_bigbar expanded; cmp_bigbar_plain the
     * title alone; cmp_bigbar_half collapsed by half its range; cmp_bigbar_collapsed collapsed. The
     * list moves the bar by a nested scroll it never stops, so the bar does not settle.
     */
    private static View bigBarPage(Activity a, String id) {
        OfdLargeTitleLayout root = new OfdLargeTitleLayout(a);
        root.setFitsSystemWindows(true);
        OfdToolbar bar = new OfdToolbar(a);
        bar.setTitle("Журнал");
        if (!id.equals("cmp_bigbar_plain")) {
            bar.setNavigationBack();
            Menu menu = bar.getMenu();
            menu.add(0, 1, 0, "Поиск").setIcon(barIcon(a, true)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            menu.add(0, 2, 0, "Сортировка").setIcon(barIcon(a, false)).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            menu.add(0, 3, 0, "Настройки");
            menu.add(0, 4, 0, "О приложении");
            menu.add(0, 5, 0, "Очистить журнал");
            bar.invalidateMenu();
        }
        root.addView(bar);
        OfdRecyclerView list = new OfdRecyclerView(a);
        list.setLayoutManager(new LinearLayoutManager(a));
        list.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override
            public int getItemCount() {
                return LIST_ROWS;
            }

            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                View v = listRow(a);
                v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 56)));
                return new RecyclerView.ViewHolder(v) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
                ((TextView) h.itemView).setText("Строка " + (position + 1));
            }
        });
        root.addView(list);
        if (id.equals("cmp_bigbar_settle")) list.postDelayed(() -> settleSteps(root, list), 500);
        // cmp_bigbar: every move of the bar to logcat pg_bigbar, for drags and flings (settlecmp.py --swipe)
        if (id.equals("cmp_bigbar")) root.addOnOffsetChangedListener((l, offset) ->
                Log.i("pg_bigbar", "t " + SystemClock.uptimeMillis() + " off " + offset));
        if (id.equals("cmp_bigbar_half") || id.equals("cmp_bigbar_collapsed")) list.postDelayed(() -> {
            int range = root.getCollapseRange();
            int dy = id.equals("cmp_bigbar_half") ? range / 2 : range;
            list.startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL, ViewCompat.TYPE_TOUCH);
            list.dispatchNestedPreScroll(0, dy, new int[2], null, ViewCompat.TYPE_TOUCH);
            Log.i("pg_bigbar", "range " + range + " moved " + dy);
        }, 300);
        return root;
    }

    /**
     * cmp_bigbar_settle: the bar settling, logged frame by frame as Flyme Playground's page (logcat
     * pg_bigbar «t <ms> off <px>»): the list moves the bar 40 % of its range and lets go, then 60 %,
     * then setExpanded(true, true), 1 s apart.
     */
    private static void settleSteps(OfdLargeTitleLayout root, OfdRecyclerView list) {
        long start = SystemClock.uptimeMillis();
        root.addOnOffsetChangedListener((l, offset) ->
                Log.i("pg_bigbar", "t " + (SystemClock.uptimeMillis() - start) + " off " + offset));
        int range = root.getCollapseRange();
        Log.i("pg_bigbar", "range " + range);
        list.post(() -> moveAndLetGo(list, range * 40 / 100));
        list.postDelayed(() -> moveAndLetGo(list, range * 60 / 100), 1000);
        list.postDelayed(() -> {
            Log.i("pg_bigbar", "t " + (SystemClock.uptimeMillis() - start) + " expand");
            root.setExpanded(true, true);
        }, 2000);
    }

    /** A touch scroll of the list, all of it taken by the bar, then the finger lifts. */
    private static void moveAndLetGo(OfdRecyclerView list, int dy) {
        list.startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL, ViewCompat.TYPE_TOUCH);
        list.dispatchNestedPreScroll(0, dy, new int[2], null, ViewCompat.TYPE_TOUCH);
        list.stopNestedScroll(ViewCompat.TYPE_TOUCH);
    }

    /** A plain icon both sides draw the same: a disc or a rounded square of on_surface. */
    private static Drawable barIcon(Activity a, boolean round) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(round ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        if (!round) d.setCornerRadius(dp(a, 4));
        d.setColor(attrColor(a, R.attr.ofdColorOnSurface));
        d.setSize(dp(a, 20), dp(a, 20));
        return d;
    }

    /** One dialog of DialogPages over an empty page, gone with the page. */
    private static void dialogPage(Activity a, LinearLayout col, String id) {
        col.addView(label(a, "Под диалогом"), wrap(a, 0, 0, 0));
        col.post(() -> {
            OfdAlertDialog d = DialogPages.build(a, id);
            d.show();
            col.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(@NonNull View v) {}

                @Override
                public void onViewDetachedFromWindow(@NonNull View v) {
                    d.dismiss();
                }
            });
        });
    }

    // texts of the empty screens, the same in Flyme Playground
    static final String EMPTY_TITLE = "Журнал пуст";
    static final String EMPTY_SUMMARY = "Патчи ещё не применялись";
    static final String EMPTY_BUTTON = "Обновить";
    static final String CLASSIC_SUMMARY = "Подробнее: flyme.com";
    static final long EMPTY_REPEAT_MS = 2000;

    /**
     * Flyme 12's empty list on the whole screen: the view places it as Files does by itself. The picture's
     * place is blank, as Flyme's PAG view without a file. For the video the fade replays every 2 s.
     */
    private static View emptyScreen(Activity a, boolean motion) {
        OfdEmptyView empty = new OfdEmptyView(a);
        empty.setFitsSystemWindows(true);
        empty.setContentDescription("test_empty");
        empty.setImageDrawable(new ColorDrawable(0));
        empty.setTitle(EMPTY_TITLE);
        empty.setSummary(EMPTY_SUMMARY);
        empty.setButtonText(EMPTY_BUTTON);
        empty.setButtonVisible(true);
        if (motion) {
            empty.postDelayed(new Runnable() {
                @Override
                public void run() {
                    empty.start();
                    empty.postDelayed(this, EMPTY_REPEAT_MS);
                }
            }, EMPTY_REPEAT_MS);
        }
        return empty;
    }

    /** The older empty view in three boxes. */
    private static void emptyClassic(Activity a, LinearLayout col) {
        OfdEmptyView full = new OfdEmptyView(a, null, 0, R.style.Widget_Ofd_EmptyView_Classic);
        full.setImageDrawable(circle(a, dp(a, 64)));
        full.setTitle("Нет сети");
        full.setSummary(CLASSIC_SUMMARY);
        full.setTips(Arrays.asList("Проверьте Wi-Fi", "Включите мобильные данные"));
        col.addView(label(a, "Картинка, заголовок, подпись со ссылкой, советы"), wrap(a, 0, 0, 0));
        col.addView(full, box(a, 260));

        OfdEmptyView dark = new OfdEmptyView(a, null, 0, R.style.Widget_Ofd_EmptyView_Classic_OnDark);
        dark.setBackgroundColor(RING_DARK);
        dark.setTitle("Нет соединения");
        col.addView(label(a, "Над тёмным, без картинки: верх на 48 % высоты"), wrap(a, 0, 0, 0));
        col.addView(dark, box(a, 140));

        OfdEmptyView tips = new OfdEmptyView(a, null, 0, R.style.Widget_Ofd_EmptyView_Classic);
        tips.setTipDotsShown(false);
        tips.setTitle("Ничего не найдено");
        tips.setTips(Arrays.asList("Проверьте запрос", "Попробуйте другое слово"));
        col.addView(label(a, "Без картинки: заголовок и советы без точек"), wrap(a, 0, 0, 0));
        col.addView(tips, box(a, 200));
    }

    private static LinearLayout.LayoutParams box(Activity a, int heightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, heightDp));
        lp.leftMargin = lp.rightMargin = dp(a, 16);
        lp.bottomMargin = dp(a, 16);
        return lp;
    }

    /** The older view's picture on both sides: a disc in the accent's container colour. */
    private static Drawable circle(Activity a, int size) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(attrColor(a, R.attr.ofdColorPrimaryContainer));
        d.setSize(size, size);
        return d;
    }

    private static void loadingMotion(Activity a, LinearLayout col) {
        col.addView(label(a, "Для видео: кольцо и точки"), wrap(a, 0, 0, 0));
        OfdLoadingView ring = new OfdLoadingView(a);
        ring.setContentDescription("test_loading");
        col.addView(ring, wrap(a, 0, 0, dp(a, 24)));
        OfdLoadingDots dots = new OfdLoadingDots(a);
        dots.setContentDescription("test_dots");
        col.addView(dots, wrap(a, 0, 0, 0));
    }

    private static void freeze(OfdLoadingView v, float[] frame) {
        v.postDelayed(() -> {
            v.stopAnimator();
            v.setStartAngle(frame[0]);
            v.setSweepAngle(frame[1]);
        }, FREEZE_MS);
    }

    private static void rest(OfdLoadingDots v) {
        v.postDelayed(v::stopAnimator, FREEZE_MS);
    }

    static final int LIST_ROWS = 24;

    /**
     * A full-screen list: a marker row (a brand bar 48 x 8 dp, 16 dp from the left), 24 text rows,
     * another marker row. The markers let tools/ofd/listcmp.py follow the list's offset on video.
     * cmp_list_long takes every long press; cmp_list_cards shows the text rows as one card.
     */
    private static View list(Activity a, String id) {
        FrameLayout root = new FrameLayout(a);
        root.setFitsSystemWindows(true);
        // logcat pg_list on cmp_list_long: how long after the finger landed the press showed and the long press came
        long[] down = {0};
        OfdRecyclerView list = new OfdRecyclerView(a) {
            @Override
            public void setPressed(boolean pressed) {
                if (pressed != isPressed() && down[0] != 0) {
                    Log.i("pg_list", "press " + (pressed ? "shown " : "removed ") + (SystemClock.uptimeMillis() - down[0]) + " ms after down");
                }
                super.setPressed(pressed);
            }
        };
        list.setLayoutManager(new LinearLayoutManager(a));
        boolean cards = "cmp_list_cards".equals(id);
        if ("cmp_list_long".equals(id)) {
            list.setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) down[0] = e.getDownTime();
                return false;
            });
            list.setOnItemLongClickListener((p, v, position, rowId) -> {
                Log.i("pg_list", "long press " + (SystemClock.uptimeMillis() - down[0]) + " ms after down");
                return true;
            });
        }
        if (cards) list.setCardRows(true);
        list.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override
            public int getItemCount() {
                return LIST_ROWS + 2;
            }

            @Override
            public int getItemViewType(int position) {
                return position == 0 || position == LIST_ROWS + 1 ? 1 : 0;
            }

            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                View v = type == 1 ? marker(a) : listRow(a);
                v.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 56)));
                return new RecyclerView.ViewHolder(v) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
                if (!(h.itemView instanceof TextView)) return;
                ((TextView) h.itemView).setText("Строка " + position);
                if (cards) {
                    int pos = position == 1 ? OfdCardRowDrawable.HEAD : position == LIST_ROWS ? OfdCardRowDrawable.FOOT
                            : OfdCardRowDrawable.MIDDLE;
                    h.itemView.setBackground(new OfdCardRowDrawable(a.getResources(), pos));
                }
            }
        });
        root.addView(list, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return root;
    }

    /** cmp_prefs, cmp_prefs_more: a settings screen (PrefsPage) in a container the fragment comes back to after a recreate. */
    private static View prefs(Activity a, String id) {
        FrameLayout root = new FrameLayout(a);
        root.setId(ru.neoncatrc.ofd.playground.R.id.pg_prefs);
        root.setFitsSystemWindows(true);
        FragmentManager fm = ((FragmentActivity) a).getSupportFragmentManager();
        if (fm.findFragmentById(root.getId()) == null) {
            fm.beginTransaction().replace(root.getId(), PrefsPage.create(id)).commit();
        }
        return root;
    }

    private static View marker(Activity a) {
        FrameLayout row = new FrameLayout(a);
        View bar = new View(a);
        bar.setBackground(new ColorDrawable(attrColor(a, R.attr.ofdColorBrand)));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(a, 48), dp(a, 8), Gravity.CENTER_VERTICAL);
        lp.leftMargin = dp(a, 16);
        row.addView(bar, lp);
        return row;
    }

    /** A list row: like rowText, but not clickable — the list handles the touch. */
    private static TextView listRow(Activity a) {
        TextView t = rowText(a, "");
        t.setClickable(false);
        return t;
    }

    private static LinearLayout pair(Activity a, boolean enabled) {
        LinearLayout row = new LinearLayout(a);
        for (boolean on : new boolean[]{false, true}) {
            OfdSwitch s = new OfdSwitch(a);
            s.setChecked(on);
            s.setEnabled(enabled);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(a, 24);
            row.addView(s, lp);
        }
        return row;
    }

    // ------------------------------------------------------------------ parts (same on both sides)

    /** Captions: fixed 12 sp grey, the same in both stands. */
    static TextView label(Activity a, String s) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTextColor(Color.rgb(0x8a, 0x8a, 0x8a));
        t.setPadding(0, 0, 0, dp(a, 4));
        return t;
    }

    private static TextView rowText(Activity a, String s) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(a, 32), 0, dp(a, 32), 0);
        t.setClickable(true);
        t.setMinHeight(dp(a, 56));
        return t;
    }

    /** A page element: 16 dp from both sides of the screen. */
    private static LinearLayout.LayoutParams wrap(Activity a, int w, int h, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w == 0 ? ViewGroup.LayoutParams.WRAP_CONTENT : w,
                h == 0 ? ViewGroup.LayoutParams.WRAP_CONTENT : h);
        lp.leftMargin = lp.rightMargin = dp(a, 16);
        lp.bottomMargin = bottom;
        return lp;
    }

    /** A page element across the page, 16 dp from both sides of the screen. */
    private static LinearLayout.LayoutParams wide(Activity a, int bottom) {
        LinearLayout.LayoutParams lp = full(bottom);
        lp.leftMargin = lp.rightMargin = dp(a, 16);
        return lp;
    }

    /** A full-width element (card rows, list rows). */
    private static LinearLayout.LayoutParams full(int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = bottom;
        return lp;
    }

    static int attrColor(Activity a, int attr) {
        TypedArray t = a.obtainStyledAttributes(new int[]{attr});
        int c = t.getColor(0, Color.MAGENTA);
        t.recycle();
        return c;
    }

    static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }
}
