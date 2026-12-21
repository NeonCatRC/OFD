package ru.neoncatrc.ofd.playground;

import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdPress;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import ru.neoncatrc.ofd.widget.OfdSearchView;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

final class ElementDesign extends ElementPages {
    private static final String DEFAULT_TEXT = "Съешь же ещё этих мягких булок · OFD";
    private final List<LinearLayout> palettes = new ArrayList<>();
    private final List<TextView> specimens = new ArrayList<>();
    private final List<IntConsumer> variants = new ArrayList<>();
    private final LinearLayout samples = column();

    ElementDesign(CatalogPage page) { super(page); }

    void colors() {
        int mode = activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        page.section("Токены ofd_sys_color_* (" + (mode == Configuration.UI_MODE_NIGHT_YES ? "ночь" : "день") + ")");
        OfdSearchView filter = new OfdSearchView(activity);
        filter.setHint("Название или HEX");
        TextView result = status("");
        filter.setVisibility(View.GONE);
        result.setVisibility(View.GONE);
        page.body.addView(filter, MATCH_PARENT, WRAP_CONTENT);
        page.body.addView(result, MATCH_PARENT, WRAP_CONTENT);
        page.toolbar.getMenu().add(0, 2, 0, "Поиск").setOnMenuItemClickListener(item -> {
            boolean open = filter.getVisibility() == View.GONE;
            if (!open) filter.setQuery("");
            filter.setVisibility(open ? View.VISIBLE : View.GONE);
            result.setVisibility(open ? View.VISIBLE : View.GONE);
            if (open) {
                page.scroll.scrollTo(0, 0);
                filter.getEditText().requestFocus();
            }
            filter.getEditText().showIme(open);
            item.setTitle(open ? "Скрыть поиск" : "Поиск");
            return true;
        });
        palette("Поверхности",
                R.color.ofd_sys_color_surface,
                R.color.ofd_sys_color_surface_bright,
                R.color.ofd_sys_color_surface_dim,
                R.color.ofd_sys_color_surface_container_lowest,
                R.color.ofd_sys_color_surface_container_low,
                R.color.ofd_sys_color_surface_container,
                R.color.ofd_sys_color_surface_container_high,
                R.color.ofd_sys_color_surface_container_highest,
                R.color.ofd_sys_color_inverse_surface,
                R.color.ofd_sys_color_inverse_on_surface);
        palette("Текст, контуры и затемнение",
                R.color.ofd_sys_color_on_surface,
                R.color.ofd_sys_color_on_surface_variant,
                R.color.ofd_sys_color_outline,
                R.color.ofd_sys_color_outline_variant,
                R.color.ofd_sys_color_outline_variant_customized,
                R.color.ofd_sys_color_icon_outline,
                R.color.ofd_sys_color_scrim);
        palette("Состояния и ошибки",
                R.color.ofd_sys_color_state_pressed,
                R.color.ofd_sys_color_state_disabled,
                R.color.ofd_sys_color_state_disabled_variant,
                R.color.ofd_sys_color_error,
                R.color.ofd_sys_color_on_error,
                R.color.ofd_sys_color_error_container,
                R.color.ofd_sys_color_on_error_container);
        palette("Базовые цвета и тени",
                R.color.ofd_sys_color_black,
                R.color.ofd_sys_color_white,
                R.color.ofd_sys_color_shadow_ambient_large,
                R.color.ofd_sys_color_shadow_ambient_medium,
                R.color.ofd_sys_color_shadow_spot_large,
                R.color.ofd_sys_color_shadow_spot_medium,
                R.color.ofd_sys_color_shadow_small);
        palette("Бренд",
                R.color.ofd_sys_color_brand,
                R.color.ofd_sys_color_on_brand,
                R.color.ofd_sys_color_brand_container,
                R.color.ofd_sys_color_on_brand_container,
                R.color.ofd_sys_color_brand_tangerine,
                R.color.ofd_sys_color_on_brand_tangerine,
                R.color.ofd_sys_color_brand_container_tangerine,
                R.color.ofd_sys_color_on_brand_container_tangerine);
        palette("Выделение",
                R.color.ofd_sys_color_on_selected_blue,
                R.color.ofd_sys_color_on_selected_tangerine);
        palette("Синий",
                R.color.ofd_sys_color_primary_blue,
                R.color.ofd_sys_color_on_primary_blue,
                R.color.ofd_sys_color_primary_container_blue,
                R.color.ofd_sys_color_on_primary_container_blue);
        palette("Красный",
                R.color.ofd_sys_color_primary_red,
                R.color.ofd_sys_color_on_primary_red,
                R.color.ofd_sys_color_primary_container_red,
                R.color.ofd_sys_color_on_primary_container_red);
        palette("Оранжевый",
                R.color.ofd_sys_color_primary_orange,
                R.color.ofd_sys_color_on_primary_orange,
                R.color.ofd_sys_color_primary_container_orange,
                R.color.ofd_sys_color_on_primary_container_orange);
        palette("Жёлтый",
                R.color.ofd_sys_color_primary_yellow,
                R.color.ofd_sys_color_on_primary_yellow,
                R.color.ofd_sys_color_primary_container_yellow,
                R.color.ofd_sys_color_on_primary_container_yellow);
        palette("Зелёный",
                R.color.ofd_sys_color_primary_green,
                R.color.ofd_sys_color_on_primary_green,
                R.color.ofd_sys_color_primary_container_green,
                R.color.ofd_sys_color_on_primary_container_green);
        palette("Бирюзовый",
                R.color.ofd_sys_color_primary_cyan,
                R.color.ofd_sys_color_on_primary_cyan,
                R.color.ofd_sys_color_primary_container_cyan,
                R.color.ofd_sys_color_on_primary_container_cyan);
        palette("Фиолетовый",
                R.color.ofd_sys_color_primary_purple,
                R.color.ofd_sys_color_on_primary_purple,
                R.color.ofd_sys_color_primary_container_purple,
                R.color.ofd_sys_color_on_primary_container_purple);
        palette("Мандариновый",
                R.color.ofd_sys_color_primary_tangerine,
                R.color.ofd_sys_color_on_primary_tangerine,
                R.color.ofd_sys_color_primary_container_tangerine,
                R.color.ofd_sys_color_on_primary_container_tangerine);
        palette("Монохромный",
                R.color.ofd_sys_color_primary_mono,
                R.color.ofd_sys_color_on_primary_mono,
                R.color.ofd_sys_color_primary_container_mono,
                R.color.ofd_sys_color_on_primary_container_mono);

        LinearLayout theme = column();
        for (int attr : new int[]{R.attr.ofdColorPrimary, R.attr.ofdColorOnPrimary,
                R.attr.ofdColorPrimaryContainer, R.attr.ofdColorOnPrimaryContainer,
                R.attr.ofdColorSurface, R.attr.ofdColorOnSurface, R.attr.ofdColorOnSurfaceVariant}) {
            swatch(theme, attr, color(attr));
        }
        palettes.add(theme);
        page.sample("Акцент текущей темы", theme);

        Consumer<String> apply = query -> {
            String term = query.trim().toLowerCase(Locale.ROOT);
            int matches = 0;
            for (LinearLayout rows : palettes) {
                int visible = 0;
                for (int i = 0; i < rows.getChildCount(); i++) {
                    View row = rows.getChildAt(i);
                    boolean show = row.getContentDescription().toString().toLowerCase(Locale.ROOT).contains(term);
                    row.setVisibility(show ? View.VISIBLE : View.GONE);
                    if (show) visible++;
                }
                ((View) rows.getParent()).setVisibility(visible > 0 ? View.VISIBLE : View.GONE);
                matches += visible;
            }
            result.setText(matches == 0 ? "Совпадений нет" : "Образцов · " + matches);
        };
        watch(filter.getEditText(), apply);
        apply.accept("");
        page.note("Нажмите на образец, чтобы скопировать название и значение #AARRGGBB. Первые две цифры задают непрозрачность.");
        page.link("Цвета темы", "Сравнить основные роли", "cmp_colors");
    }

    private void palette(String title, int... resources) {
        LinearLayout rows = column();
        for (int id : resources) swatch(rows, id, activity.getColor(id));
        palettes.add(rows);
        page.sample(title, rows);
    }

    private void swatch(LinearLayout rows, int id, int value) {
        String name = activity.getResources().getResourceEntryName(id);
        String hex = String.format(Locale.ROOT, "#%08X", value);
        LinearLayout row = row();
        row.setMinimumHeight(dp(44));
        row.setContentDescription(name + " " + hex);
        row.setOnClickListener(v -> page.copy(name + " " + hex));
        OfdPress.attach(row, OfdPress.ALPHA);
        View paint = new View(activity);
        GradientDrawable background = rounded(value, 9);
        background.setStroke(1, color(R.attr.ofdColorOutline));
        paint.setBackground(background);
        row.addView(paint, dp(36), dp(36));
        TextView detail = label(name.replace("ofd_sys_color_", "") + "\n" + hex);
        detail.setTextAppearance(R.style.TextAppearance_Ofd_Body_Small);
        detail.setPaddingRelative(dp(12), dp(4), 0, dp(4));
        row.addView(detail, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
        rows.addView(row, MATCH_PARENT, WRAP_CONTENT);
    }

    void type() {
        page.note("Нажмите на текст, чтобы скопировать имя активного стиля. Ниже можно изменить текст и цвет сразу во всех образцах.");
        OfdDialogEditText input = new OfdDialogEditText(activity);
        input.setHint("Введите свой текст");
        input.setMaxLines(3);
        RadioGroup role = new RadioGroup(activity);
        for (String name : new String[]{"Основной", "Вторичный", "Акцентный"}) {
            RadioButton radio = new RadioButton(activity);
            radio.setId(View.generateViewId());
            radio.setText(name);
            radio.setMinHeight(dp(44));
            role.addView(radio);
        }
        role.check(role.getChildAt(0).getId());
        specimen("HeadLine.Large", R.style.TextAppearance_Ofd_HeadLine_Large,
                R.style.TextAppearance_Ofd_HeadLine_Large_Secondary, R.style.TextAppearance_Ofd_HeadLine_Large_Accent);
        specimen("HeadLine.Medium", R.style.TextAppearance_Ofd_HeadLine_Medium,
                R.style.TextAppearance_Ofd_HeadLine_Medium_Secondary, R.style.TextAppearance_Ofd_HeadLine_Medium_Accent);
        specimen("HeadLine.Small", R.style.TextAppearance_Ofd_HeadLine_Small,
                R.style.TextAppearance_Ofd_HeadLine_Small_Secondary, R.style.TextAppearance_Ofd_HeadLine_Small_Accent);
        specimen("HeadLine.Mini", R.style.TextAppearance_Ofd_HeadLine_Mini,
                R.style.TextAppearance_Ofd_HeadLine_Mini_Secondary, R.style.TextAppearance_Ofd_HeadLine_Mini_Accent);
        specimen("Body.Large", R.style.TextAppearance_Ofd_Body_Large,
                R.style.TextAppearance_Ofd_Body_Large_Secondary, R.style.TextAppearance_Ofd_Body_Large_Accent);
        specimen("Body.Medium", R.style.TextAppearance_Ofd_Body_Medium,
                R.style.TextAppearance_Ofd_Body_Medium_Secondary, R.style.TextAppearance_Ofd_Body_Medium_Accent);
        specimen("Body.Small", R.style.TextAppearance_Ofd_Body_Small,
                R.style.TextAppearance_Ofd_Body_Small_Secondary, R.style.TextAppearance_Ofd_Body_Small_Accent);
        specimen("Body.Mini", R.style.TextAppearance_Ofd_Body_Mini,
                R.style.TextAppearance_Ofd_Body_Mini_Secondary, R.style.TextAppearance_Ofd_Body_Mini_Accent);
        specimen("Label.Large", R.style.TextAppearance_Ofd_Label_Large,
                R.style.TextAppearance_Ofd_Label_Large_Secondary, R.style.TextAppearance_Ofd_Label_Large_Accent);
        specimen("Label.Medium", R.style.TextAppearance_Ofd_Label_Medium,
                R.style.TextAppearance_Ofd_Label_Medium_Secondary, R.style.TextAppearance_Ofd_Label_Medium_Accent);
        specimen("Label.Mini", R.style.TextAppearance_Ofd_Label_Mini,
                R.style.TextAppearance_Ofd_Label_Mini_Secondary, R.style.TextAppearance_Ofd_Label_Mini_Accent);
        page.sample("TextAppearance.Ofd", samples);
        page.sample("Текст и цвет всех образцов", column(input, role));
        role.setOnCheckedChangeListener((group, id) -> {
            int choice = group.indexOfChild(group.findViewById(id));
            if (choice >= 0) for (IntConsumer style : variants) style.accept(choice);
        });
        watch(input, value -> {
            for (TextView sample : specimens) sample.setText(value.isEmpty() ? DEFAULT_TEXT : value);
        });

        page.section("Роли текста в текущей теме");
        LinearLayout roles = column();
        for (int attr : new int[]{android.R.attr.textColorPrimary, android.R.attr.textColorSecondary,
                android.R.attr.textColorTertiary, R.attr.ofdColorOnSurfaceVariant}) {
            TextView text = label(activity.getResources().getResourceEntryName(attr));
            TypedArray appearance = activity.obtainStyledAttributes(new int[]{attr});
            if (appearance.hasValue(0)) text.setTextColor(appearance.getColorStateList(0));
            appearance.recycle();
            text.setMinHeight(dp(40));
            text.setGravity(Gravity.CENTER_VERTICAL);
            roles.addView(text, MATCH_PARENT, WRAP_CONTENT);
        }
        page.sample("Android и OFD", roles);
        page.link("Базовые размеры", "Сравнить стили на одной странице", "cmp_text");
    }

    private void specimen(String name, int... styles) {
        TextView caption = label(name);
        caption.setTextAppearance(R.style.TextAppearance_Ofd_Body_Mini_Secondary);
        caption.setPadding(0, dp(10), 0, 0);
        samples.addView(caption, MATCH_PARENT, WRAP_CONTENT);
        TextView preview = label(DEFAULT_TEXT);
        preview.setGravity(Gravity.CENTER_VERTICAL);
        samples.addView(preview, MATCH_PARENT, WRAP_CONTENT);
        IntConsumer apply = index -> {
            preview.setTextAppearance(styles[index]);
            String role = index == 0 ? "" : index == 1 ? ".Secondary" : ".Accent";
            preview.setOnClickListener(v -> page.copy("TextAppearance.Ofd." + name + role));
        };
        variants.add(apply);
        specimens.add(preview);
        apply.accept(0);
    }
}
