package ru.neoncatrc.ofd.playground;

import android.content.res.ColorStateList;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdPress;
import ru.neoncatrc.ofd.shape.OfdSmoothCornerLayout;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdEmptyView;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSlider;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

final class ElementSurfaces extends ElementPages {
    ElementSurfaces(CatalogPage page) { super(page); }

    void badges() {
        page.section("Значки и точки");
        TextView inbox = label("Входящие");
        inbox.setTextAppearance(R.style.TextAppearance_Ofd_Body_Large);
        View titled = inline(4, inbox, badge("Входящие", 0, 5));
        int gap = activity.getResources().getConfiguration().screenWidthDp < 350 ? 8 : 20;
        page.sample("Значки Android SDK · нажмите на счётчик, чтобы прочитать сообщения",
                scrollLine(inline(gap, badge("Поделиться", android.R.drawable.ic_menu_share, 7),
                        badge("Обновления", android.R.drawable.ic_menu_agenda, 3),
                        badge("Сообщения", 0, 120), titled)));
        page.section("Индикаторы страниц");
        page.sample("Точки · 5 страниц, выбрана 2-я", pages(5, false));
        page.sample("Индикатор Android SDK · 4 страницы", pages(4, true));

        page.section("Пустое состояние");
        OfdEmptyView empty = new OfdEmptyView(activity);
        empty.setMinimumHeight(dp(260));
        empty.setIgnoreSoftInput(true);
        empty.setImageResource(R.drawable.ofd_search_magnifier);
        empty.setTitle("Здесь пока пусто");
        empty.setSummary("OfdEmptyView показывает картинку, заголовок и пояснение");
        empty.setButtonText("Добавить");
        empty.setButtonVisible(true);
        OfdButton remove = button("Удалить заметку");
        LinearLayout filled = column(label("Моя первая заметка"), remove);
        filled.setVisibility(View.GONE);
        empty.setOnButtonClickListener(v -> {
            empty.setVisibility(View.GONE);
            filled.setVisibility(View.VISIBLE);
        });
        remove.setOnClickListener(v -> {
            filled.setVisibility(View.GONE);
            empty.setVisibility(View.VISIBLE);
        });
        page.sample("OfdEmptyView", column(empty, filled));
        page.link("Подсказки и кнопка", "Классическое оформление пустого экрана", "cmp_empty_classic");
    }

    private View badge(String name, int icon, int count) {
        FrameLayout item = new FrameLayout(activity);
        if (icon != 0) {
            ImageView image = image(icon);
            image.setPadding(dp(6), dp(6), dp(6), dp(6));
            item.addView(image, dp(40), dp(40));
        }
        TextView number = label(count > 99 ? "99+" : String.valueOf(count));
        number.setTextAppearance(R.style.TextAppearance_Ofd_Label_Mini);
        number.setBackground(rounded(color(R.attr.ofdColorError), 20));
        number.setTextColor(color(R.attr.ofdColorOnError));
        number.setGravity(Gravity.CENTER);
        number.setMinWidth(dp(18));
        number.setMinHeight(dp(18));
        number.setPadding(dp(4), 0, dp(4), 0);
        item.addView(number, new FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.TOP | Gravity.END));
        String unread = name + ", непрочитанных " + count;
        item.setContentDescription(unread);
        item.setOnClickListener(v -> {
            boolean read = !item.isSelected();
            item.setSelected(read);
            number.setText(read ? "0" : count > 99 ? "99+" : String.valueOf(count));
            number.setBackground(rounded(color(read ? R.attr.ofdColorSurfaceContainer : R.attr.ofdColorError), 20));
            number.setTextColor(color(read ? R.attr.ofdColorOnSurface : R.attr.ofdColorOnError));
            item.setContentDescription(read ? name + ", всё прочитано" : unread);
        });
        OfdPress.attach(item, OfdPress.ALPHA);
        return item;
    }

    private View pages(int count, boolean bars) {
        LinearLayout choices = row();
        choices.setGravity(Gravity.CENTER);
        TextView current = status("");
        current.setGravity(Gravity.CENTER);
        for (int i = 1; i <= count; i++) {
            FrameLayout target = new FrameLayout(activity);
            target.setContentDescription("Страница " + i + " из " + count);
            View mark = new View(activity);
            target.addView(mark, new FrameLayout.LayoutParams(dp(bars ? 32 : 9), dp(bars ? 4 : 9), Gravity.CENTER));
            choices.addView(target, new LinearLayout.LayoutParams(dp(bars ? 44 : 24), dp(24)));
            target.setOnClickListener(v -> {
                current.setText(target.getContentDescription());
                current.setVisibility(View.VISIBLE);
                for (int index = 0; index < count; index++) {
                    FrameLayout option = (FrameLayout) choices.getChildAt(index);
                    option.setSelected(option == target);
                    option.getChildAt(0).setBackground(rounded(color(option.isSelected()
                            ? R.attr.ofdColorPrimary : R.attr.ofdColorSurfaceContainerHigh), 5));
                }
            });
        }
        choices.getChildAt(1).callOnClick();
        current.setVisibility(View.GONE);
        return column(choices, current);
    }

    void containers() {
        page.section("Формы и тени");
        OfdSmoothCornerLayout tile = new OfdSmoothCornerLayout(activity);
        tile.setCornerRadius(dp(24));
        TextView radius = plate("");
        tile.addView(radius, MATCH_PARENT, WRAP_CONTENT);
        tile.setLayoutParams(new LinearLayout.LayoutParams(dp(120), dp(80)));
        tile.setContentDescription("Изменить радиус углов");
        OfdSlider corners = slider("Радиус углов", 0, 40, 1, 24);
        tile.setOnClickListener(v -> corners.setValue(corners.getValue() < 40 ? corners.getValue() + 8 : 0));
        corners.setOnChangeListener((s, value, user) -> {
            tile.setCornerRadius(dp(Math.round(value)));
            radius.setText("Радиус " + Math.round(value) + " dp");
        });
        OfdButton contour = toggleButton("Добавить обводку", "Убрать обводку", enabled ->
                tile.setStroke(enabled ? dp(2) : 0, color(R.attr.ofdColorPrimary)));
        page.sample("OfdSmoothCornerLayout · сглаженные углы", tile);

        TextView shade = plate("Содержимое с тенью");
        shade.setMinHeight(dp(64));
        shade.setBackground(rounded(color(R.attr.ofdColorSurfaceContainerLowest), 12));
        shade.setTextColor(color(R.attr.ofdColorOnSurface));
        shade.setElevation(dp(6));
        FrameLayout shadowFrame = new FrameLayout(activity);
        shadowFrame.addView(shade, MATCH_PARENT, WRAP_CONTENT);
        shadowFrame.setClipChildren(false);
        OfdSlider lift = slider("Высота над поверхностью", 0, 12, 1, 6);
        lift.setOnChangeListener((s, value, user) -> {
            shade.setElevation(dp(Math.round(value)));
            shade.setText("Тень " + Math.round(value) + " dp");
        });
        shade.setOnClickListener(v -> lift.setValue(lift.getValue() < 12 ? lift.getValue() + 3 : 0));
        page.sample("FrameLayout · тень Android SDK", shadowFrame);

        LinearLayout shapes = row();
        for (int radiusDp : new int[]{8, 18, 32}) {
            OfdSmoothCornerLayout clip = new OfdSmoothCornerLayout(activity);
            clip.setCornerRadius(dp(radiusDp));
            ImageView image = image(android.R.drawable.ic_menu_gallery);
            image.setBackground(gradient());
            image.setPadding(dp(16), dp(16), dp(16), dp(16));
            clip.addView(image, MATCH_PARENT, MATCH_PARENT);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(64), dp(64));
            if (shapes.getChildCount() != 0) params.setMarginStart(dp(12));
            shapes.addView(clip, params);
        }
        page.sample("Обрезка изображений OFD · градиент Android", shapes);
        TextView smooth = plate("Градиент");
        smooth.setMinHeight(dp(56));
        smooth.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{
                activity.getColor(R.color.ofd_sys_color_primary_blue), activity.getColor(R.color.ofd_sys_color_primary_cyan)}));
        smooth.setTextColor(color(R.attr.ofdColorOnSurface));
        TextView soft = plate("Градиент с закруглением");
        soft.setMinHeight(dp(56));
        soft.setBackground(gradient());
        page.sample("GradientDrawable · Android SDK", column(smooth, soft));
        page.section("Нажатие и раскрытие");
        TextView press = plate("Нажмите и подержите");
        press.setMinHeight(dp(64));
        press.setBackgroundColor(color(R.attr.ofdColorSurfaceContainer));
        press.setTextColor(color(R.attr.ofdColorOnSurface));
        press.setOnClickListener(v -> press.setText("Нажмите ещё раз"));
        OfdPress effect = OfdPress.attach(press, OfdPress.MASK | OfdPress.SCALE);
        page.onStop(effect::release);
        page.sample("OfdPress · сжатие и маска", press);
        TextView folded = label("Внутри можно разместить пояснение или дополнительные настройки. "
                + "При повторном нажатии блок скроется.");
        folded.setVisibility(View.GONE);
        OfdButton fold = button("Показать подробности");
        LinearLayout panel = column(folded, fold);
        fold.setOnClickListener(v -> {
            TransitionManager.beginDelayedTransition(panel);
            boolean opening = folded.getVisibility() == View.GONE;
            folded.setVisibility(opening ? View.VISIBLE : View.GONE);
            fold.setText(opening ? "Скрыть подробности" : "Показать подробности");
        });
        page.sample("Android SDK · раскрывающийся блок", panel);
        page.section("Прокрутка");
        LinearLayout chips = row();
        TextView current = status("Выберите номер");
        for (int i = 1; i <= 14; i++) {
            OfdButton item = button("Элемент " + i, R.style.Widget_Ofd_Button_Tonal);
            item.setOnClickListener(v -> current.setText("Выбран «" + item.getText() + "»"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            lp.setMarginEnd(dp(8));
            chips.addView(item, lp);
        }
        page.sample("Android SDK · HorizontalScrollView", column(scrollLine(chips), current));
        page.sample("OfdRecyclerView · вертикальный список", collection(false));
        page.sample("OfdRecyclerView · галерея с остановкой у центра", collection(true));

        page.section("Размытие");
        if (Build.VERSION.SDK_INT >= 31) {
            TextView target = plate("Горизонт");
            target.setBackground(gradient());
            OfdSlider blur = slider("Радиус размытия", 0, 12, 1, 0);
            blur.setOnChangeListener((s, value, user) -> {
                float distance = dp(Math.round(value));
                target.setRenderEffect(distance == 0 ? null
                        : RenderEffect.createBlurEffect(distance, distance, Shader.TileMode.CLAMP));
            });
            page.sample("Android SDK · RenderEffect на содержимом", column(target, blur));
        } else {
            page.note("Размытие содержимого через RenderEffect доступно с Android 12.");
        }
        page.section("Параметры образцов");
        page.sample("Радиус и обводка первой фигуры", column(corners, contour));
        page.sample("Высота над поверхностью", lift);
        page.link("Скругления", "Радиусы и контуры OFD", "cmp_corners");
        page.link("Нажатие", "Маска и изменение масштаба", "cmp_press");
    }

    private TextView plate(String text) {
        TextView view = label(text);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(80));
        view.setBackgroundColor(color(R.attr.ofdColorPrimaryContainer));
        view.setTextColor(color(R.attr.ofdColorOnPrimaryContainer));
        return view;
    }

    private GradientDrawable gradient() {
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{color(R.attr.ofdColorPrimaryContainer), color(R.attr.ofdColorSurfaceBright),
                        color(R.attr.ofdColorBrandContainer)});
        gradient.setCornerRadius(dp(8));
        return gradient;
    }

    private View collection(boolean horizontal) {
        OfdRecyclerView list = new OfdRecyclerView(activity);
        list.setLayoutParams(new LinearLayout.LayoutParams(MATCH_PARENT, dp(horizontal ? 96 : 200)));
        list.setLayoutManager(new LinearLayoutManager(activity, horizontal
                ? RecyclerView.HORIZONTAL : RecyclerView.VERTICAL, false));
        if (horizontal) new LinearSnapHelper().attachToRecyclerView(list);
        list.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override public int getItemCount() { return horizontal ? 12 : 40; }

            @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                TextView text = label("");
                text.setGravity(horizontal ? Gravity.CENTER : Gravity.CENTER_VERTICAL);
                text.setMinHeight(dp(48));
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                        horizontal ? dp(88) : MATCH_PARENT, horizontal ? dp(88) : WRAP_CONTENT);
                if (horizontal) lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                text.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(text) {};
            }

            @Override public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                TextView text = (TextView) holder.itemView;
                text.setText(horizontal ? String.valueOf(position + 1) : "Строка " + (position + 1));
                if (horizontal) {
                    int[] tones = {R.attr.ofdColorPrimaryContainer, R.attr.ofdColorSurfaceContainer,
                            R.attr.ofdColorErrorContainer};
                    text.setBackground(rounded(color(tones[position % tones.length]), 14));
                }
            }
        });
        return list;
    }

    void icons() {
        page.section("Значки OFD и символы Android");
        List<View> icons = new ArrayList<>();
        TextView chosen = status("Нажмите значок, чтобы скопировать имя ресурса или символ");
        page.sample("Навигация · OFD и Android", iconRow(icons, chosen, false,
                image(R.drawable.ofd_preference_arrow), label("⌄"), image(R.drawable.ofd_toolbar_back),
                label("×"), label("+")));
        page.sample("Действия · OFD и Android", iconRow(icons, chosen, true,
                image(R.drawable.ofd_search_magnifier), image(android.R.drawable.ic_menu_share),
                image(android.R.drawable.ic_menu_delete), label("☆"), image(android.R.drawable.ic_menu_recent_history)));
        page.sample("Меню · OFD и Android", iconRow(icons, chosen, false,
                label("⋯"), image(R.drawable.ofd_toolbar_more), image(android.R.drawable.ic_btn_speak_now),
                image(android.R.drawable.ic_menu_gallery)));
        page.note("В этих образцах используются векторные ресурсы OFD, системный шрифт и значки Android. Для работы не требуется FlymeIcon.");

        OfdSlider size = slider("Размер значка", 16, 40, 2, 28);
        TextView scale = label("Размер 28 dp");
        size.setOnChangeListener((s, value, user) -> {
            scale.setText("Размер " + Math.round(value) + " dp");
            for (View icon : icons) resize(icon, Math.round(value));
        });
        OfdButton tint = toggleButton("Акцентный цвет", "Цвет текста", enabled -> {
            int color = color(enabled ? R.attr.ofdColorPrimary : R.attr.ofdColorOnSurface);
            for (View icon : icons) tint(icon, color);
        });
        page.sample("Размер и цвет", column(scale, size, tint, chosen));
    }

    private View iconRow(List<View> icons, TextView selected, boolean accent, View... resources) {
        LinearLayout row = row();
        for (View icon : resources) {
            String name;
            if (icon instanceof TextView text) {
                name = text.getText().toString();
                text.setGravity(Gravity.CENTER);
                text.setIncludeFontPadding(false);
                text.setSingleLine();
            } else {
                ImageView image = (ImageView) icon;
                image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                name = image.getContentDescription().toString();
            }
            tint(icon, color(accent ? R.attr.ofdColorPrimary : R.attr.ofdColorOnSurface));
            icon.setOnClickListener(v -> {
                selected.setText(name);
                page.copy(name);
            });
            OfdPress.attach(icon, OfdPress.SCALE | OfdPress.ALPHA);
            icons.add(icon);
            row.addView(icon, dp(48), dp(40));
            resize(icon, 28);
        }
        return scrollLine(row);
    }

    private void tint(View icon, int color) {
        if (icon instanceof TextView text) text.setTextColor(color);
        else ((ImageView) icon).setImageTintList(ColorStateList.valueOf(color));
    }

    private ImageView image(int res) {
        ImageView image = new ImageView(activity);
        image.setImageResource(res);
        image.setContentDescription(activity.getResources().getResourceEntryName(res));
        image.setImageTintList(ColorStateList.valueOf(color(R.attr.ofdColorOnSurface)));
        return image;
    }

    private void resize(View icon, int size) {
        if (icon instanceof TextView text) {
            text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, size);
        } else {
            int pad = dp((40 - size) / 2);
            icon.setPadding(0, pad, 0, pad);
        }
    }

    private OfdButton toggleButton(String off, String on, java.util.function.Consumer<Boolean> action) {
        OfdButton button = button(off);
        button.setOnClickListener(v -> {
            button.setSelected(!button.isSelected());
            button.setText(button.isSelected() ? on : off);
            action.accept(button.isSelected());
        });
        return button;
    }
}
