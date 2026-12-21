package ru.neoncatrc.ofd.playground;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableContainer;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.CheckedTextView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.SeekBar;
import android.widget.TextView;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import ru.neoncatrc.ofd.widget.OfdLoadingDots;
import ru.neoncatrc.ofd.widget.OfdLoadingView;
import ru.neoncatrc.ofd.widget.OfdSlider;
import ru.neoncatrc.ofd.widget.OfdSwitch;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

final class ElementControls extends ElementPages {
    ElementControls(CatalogPage page) { super(page); }

    void buttons() {
        page.section("OfdButton · стили кнопок библиотеки");
        OfdButton primary = button("Основная", R.style.Widget_Ofd_Button_Large);
        OfdButton secondary = button("Вторичная");
        page.sample("Button.Color / Button.LightColor.Color", cellsWithGap(12, primary, secondary));

        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        Context blue = night ? activity : new ContextThemeWrapper(activity,
                ru.neoncatrc.ofd.playground.R.style.PgElementBlue);
        OfdButton stroke = new OfdButton(blue, null, 0, R.style.Widget_Ofd_Button_Outlined);
        stroke.setText("КОНТУР");
        OfdButton brand = button("MEIZU", R.style.Widget_Ofd_Button);
        brand.setMinHeight(dp(48));
        // The rectangular swatch has a transparent hairline around the fill.
        int brandColor = night ? color(R.attr.ofdColorPrimary) : 0xff32a5e7;
        brand.setBackground(new InsetDrawable(new ColorDrawable(brandColor), 1));
        page.sample("Button.Stroke.Color.Blue / Button.Meizu", cellsWithGap(12, stroke, brand));

        OfdButton filled = new OfdButton(blue, null, 0, R.style.Widget_Ofd_Button);
        filled.setText("ЦВЕТ");
        OfdButton tonal = button("ТОН", R.style.Widget_Ofd_Button_Tonal);
        OfdButton outline = new OfdButton(blue, null, 0, R.style.Widget_Ofd_Button_Outlined);
        outline.setText("КОНТУР");
        float radius = activity.getResources().getDimension(R.dimen.ofd_sys_radius_regular);
        for (OfdButton sample : new OfdButton[]{stroke, filled, outline}) {
            setRadius(sample.getBackground().mutate(), radius);
        }
        float size = activity.getResources().getDimension(R.dimen.ofd_sys_typescale_label_large_size);
        for (OfdButton sample : new OfdButton[]{filled, tonal, outline}) {
            sample.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
        page.sample("CornerButton: Color / LightColor / Stroke", scrollLine(inline(4, filled, tonal, outline)));

        OfdButton disabled = button("Недоступна", R.style.Widget_Ofd_Button_Large);
        disabled.setEnabled(false);
        OfdButton still = button("Без анимации");
        still.setPressAnimationEnabled(false);
        page.sample("Неактивная · без анимации нажатия", cellsWithGap(12, disabled, still));
        Button platform = new Button(activity);
        platform.setText("ANDROID.WIDGET.BUTTON");
        page.sample("Обычный Button в теме OFD", wrap(platform));
        int[] count = {0};
        for (Button b : new Button[]{primary, secondary, stroke, brand, filled, tonal, outline, still, platform}) {
            b.setOnClickListener(v -> android.widget.Toast.makeText(activity,
                    b.getText() + " · нажатий " + ++count[0], android.widget.Toast.LENGTH_SHORT).show());
        }

        page.section("Кнопки с состоянием");
        page.sample("Круговой прогресс · нажмите для запуска и сброса", task("Скачать", "Готово", true));
        OfdButton follow = toggleButton("Подписаться", "Вы подписаны");
        follow.setMinWidth(dp(128));
        follow.setMinHeight(dp(32));
        page.sample("Подписка · повторное нажатие отменяет выбор", wrap(follow));
        int[] selected = {3};
        OfdButton selection = button("Выбрано 3 из 10", R.style.Widget_Ofd_Button_Tonal);
        selection.setOnClickListener(v -> {
            selected[0] = (selected[0] + 1) % 11;
            selection.setText(selected[0] == 10 ? "Выбраны все" : "Выбрано " + selected[0] + " из 10");
        });
        page.sample("Счётчик выбора · нажмите, чтобы добавить один", wrap(selection));
        page.sample("Установка · нажмите на результат для повтора", task("Установить", "Установлено", false));
        page.sample("Реакции · кнопки OFD", cells(toggleButton("Нравится", "Убрать отметку"),
                toggleButton("Сохранить", "Сохранено")));
        page.note("Состояния собраны на OfdButton. Загрузка и установка имитируются локально.");
        page.link("Все стили кнопок", "Сравнить активные и недоступные состояния", "cmp_button");
    }

    // Keep the OFD selector and both pressed layers, changing only the specimen's corner style.
    private static void setRadius(Drawable background, float radius) {
        if (background instanceof GradientDrawable shape) {
            shape.setCornerRadius(radius);
        } else if (background instanceof LayerDrawable layers) {
            for (int i = 0; i < layers.getNumberOfLayers(); i++) setRadius(layers.getDrawable(i), radius);
        } else if (background.getConstantState() instanceof DrawableContainer.DrawableContainerState states) {
            for (int i = 0; i < states.getChildCount(); i++) setRadius(states.getChild(i), radius);
        }
    }

    private OfdButton toggleButton(String off, String on) {
        OfdButton b = button(off);
        b.setOnClickListener(v -> {
            b.setSelected(!b.isSelected());
            b.setText(b.isSelected() ? on : off);
        });
        return b;
    }

    private View task(String initial, String done, boolean circular) {
        OfdButton start = button(initial, R.style.Widget_Ofd_Button_Large);
        OfdLoadingView ring = new OfdLoadingView(activity);
        ring.stopAnimator();
        ring.setRadius(dp(16));
        OfdLinearProgressIndicator line = new OfdLinearProgressIndicator(activity);
        View indicator = circular ? ring : line;
        indicator.setVisibility(View.GONE);
        ValueAnimator timer = ValueAnimator.ofInt(1, 100);
        timer.setInterpolator(new LinearInterpolator());
        timer.setDuration(2400);
        timer.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            if (circular) ring.setSweepAngle(value * 3.6f);
            else line.setProgress(value);
            start.setText(value == 100 ? done : initial + " · " + value + "%");
        });
        Runnable clear = () -> {
            timer.cancel();
            indicator.setVisibility(View.GONE);
            start.setText(initial);
        };
        start.setOnClickListener(v -> {
            if (indicator.getVisibility() == View.VISIBLE) clear.run();
            else {
                indicator.setVisibility(View.VISIBLE);
                timer.start();
            }
        });
        page.onStop(clear);
        return column(start, indicator);
    }

    void toggles() {
        page.section("Switch");
        int gap = activity.getResources().getConfiguration().screenWidthDp < 350 ? 12 : 24;
        page.sample("OfdSwitch · вкл / выкл / недоступен", scrollLine(inline(gap,
                toggle("Уведомления", true, true), toggle("Вибрация", false, true),
                toggle("Звук", true, false), toggle("Подсветка", false, false))));
        OfdSwitch blue = new OfdSwitch(new ContextThemeWrapper(activity, R.style.Theme_Ofd_Blue));
        blue.setContentDescription("Синий переключатель");
        blue.setChecked(true, false);
        page.sample("OfdSwitch · Theme.Ofd.Blue", wrap(blue));
        page.section("Флажки");
        View first = indicator("Документы", true);
        View second = indicator("Загрузки", false);
        TextView hint = status("нажмите, чтобы переключить");
        hint.setOnClickListener(v -> first.performClick());
        page.sample("OfdCheckBox · checked задаёт режим выбора, activated отмечает строку",
                inline(gap, first, second, hint));

        OfdCheckBox regular = new OfdCheckBox(activity);
        regular.setText("CheckBox");
        regular.setChecked(true, false);
        OfdCheckBox filled = new OfdCheckBox(activity, null, 0, R.style.Widget_Ofd_CheckBox_Filled);
        filled.setText("Layer");
        filled.setChecked(true, false);
        RadioGroup group = new RadioGroup(activity);
        group.setOrientation(LinearLayout.HORIZONTAL);
        for (String name : new String[]{"Один", "Два"}) {
            RadioButton radio = new RadioButton(activity);
            radio.setText(name);
            radio.setId(View.generateViewId());
            group.addView(radio, WRAP_CONTENT, WRAP_CONTENT);
        }
        group.check(group.getChildAt(0).getId());
        page.sample("OfdCheckBox / RadioButton из Android SDK",
                column(inline(12, regular, filled), group));
        page.sample("CheckedTextView · MultiChoice / SingleChoice (Android SDK)",
                column(checkedLine("Множественный выбор", android.R.attr.listChoiceIndicatorMultiple),
                        checkedLine("Одиночный выбор", android.R.attr.listChoiceIndicatorSingle)));
        TextView state = label("Два состояния");
        state.setOnClickListener(v -> {
            state.setSelected(!state.isSelected());
            state.setTextColor(color(state.isSelected() ? R.attr.ofdColorPrimary : R.attr.ofdColorOnSurface));
        });
        page.sample("TextView · два состояния на Android SDK", wrap(state));
        page.link("Переключатели", "Проверить перетаскивание и недоступные состояния", "cmp_switch");
        page.link("Стили флажков", "Сравнить отметки и индикаторы строк", "cmp_checkbox");
    }

    private OfdSwitch toggle(String name, boolean on, boolean enabled) {
        OfdSwitch control = new OfdSwitch(activity);
        control.setContentDescription(name);
        control.setChecked(on, false);
        control.setEnabled(enabled);
        return control;
    }

    private View indicator(String name, boolean selected) {
        OfdCheckBox box = new OfdCheckBox(activity, null, 0, R.style.Widget_Ofd_CheckBox_ListIndicator);
        box.setChecked(true, false);
        box.setActivated(selected);
        box.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        // Keep the list indicator in choice mode while the overlay exposes its actual checked state.
        CheckedTextView target = new CheckedTextView(activity);
        target.setContentDescription(name);
        target.setChecked(selected);
        target.setOnClickListener(v -> {
            target.toggle();
            box.setActivated(target.isChecked());
        });
        FrameLayout item = new FrameLayout(activity);
        item.addView(box, WRAP_CONTENT, WRAP_CONTENT);
        item.addView(target, MATCH_PARENT, MATCH_PARENT);
        item.setOnClickListener(v -> target.performClick());
        item.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return item;
    }

    private View checkedLine(String name, int attribute) {
        CheckedTextView view = new CheckedTextView(activity);
        view.setText(name);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setMinHeight(dp(48));
        TypedArray style = activity.obtainStyledAttributes(new int[]{attribute});
        view.setCheckMarkDrawable(style.getDrawable(0));
        style.recycle();
        view.setChecked(true);
        view.setOnClickListener(v -> view.toggle());
        return view;
    }

    void sliders() {
        page.section("Ползунки");
        OfdSlider filled = new OfdSlider(activity, null, 0, R.style.Widget_Ofd_Slider_Filled);
        filled.setContentDescription("Яркость");
        filled.setValue(40);
        filledSample("OfdSlider", filled);
        SeekBar seek = new SeekBar(activity, null, 0, R.style.Widget_Ofd_SeekBar_Filled);
        seek.setContentDescription("Регулировка");
        seek.setProgress(60);
        filledSample("SeekBar · Android SDK, стиль Widget.Ofd.SeekBar.Filled", seek);
        page.sample("OfdSlider · значение над бегунком при касании. Градиент и центральная отметка из стиля Aura",
                trackingValue());
        OfdSlider aura = auraSlider("Подсветка", 70, 18);
        page.sample("OfdSlider · Aura", aura);
        page.sample("OfdSlider · 5 делений", adjustable("Уровень", 0, 4, 1, 2, ""));
        page.sample("OfdSlider · 6 шагов", adjustable("Интервал", 0, 30, 5, 10, " мин"));
        page.sample("OfdSlider · нулевая отметка", adjustable("Баланс", -10, 10, 1, 0, ""));
        OfdSlider vertical = slider("Громкость", 0, 100, 1, 50);
        vertical.setOrientation(OfdSlider.VERTICAL);
        TextView volume = label("50%");
        vertical.setOnChangeListener((s, value, user) -> volume.setText(Math.round(value) + "%"));
        LinearLayout volumeRow = row();
        volumeRow.addView(vertical, WRAP_CONTENT, dp(160));
        volumeRow.addView(volume);
        page.sample("OfdSlider · вертикальная шкала", volumeRow);

        page.section("Оценка и шкалы");
        RatingBar rating = new RatingBar(activity, null, android.R.attr.ratingBarStyleIndicator);
        rating.setIsIndicator(false);
        rating.setNumStars(5);
        rating.setStepSize(.5f);
        rating.setRating(3.5f);
        rating.setContentDescription("Оценка");
        TextView stars = status("3,5 из 5");
        rating.setOnRatingBarChangeListener((r, value, user) ->
                stars.setText(Float.toString(value).replace('.', ',') + " из 5"));
        LinearLayout line = row();
        line.addView(rating, WRAP_CONTENT, WRAP_CONTENT);
        page.sample("RatingBar · Android SDK", column(line, stars));
        LinearLayout scale = row();
        TextView mark = status("Деление 50");
        for (int i = 0; i <= 100; i += 5) {
            OfdButton tick = button(String.valueOf(i), R.style.Widget_Ofd_Button_Outlined);
            tick.setOnClickListener(v -> mark.setText("Деление " + tick.getText()));
            scale.addView(tick);
        }
        page.sample("Горизонтальная шкала · кнопки OFD в HorizontalScrollView",
                column(scrollLine(scale), mark));
        OfdSlider fixed = slider("Недоступно", 0, 100, 5, 35);
        fixed.setEnabled(false);
        page.sample("Недоступный ползунок", fixed);
        page.link("Ползунки", "Проверить непрерывный и дискретный режимы", "cmp_slider");
        page.link("Настройки", "Ползунки с сохранением значения", "cmp_slider_prefs");
    }

    private void filledSample(String label, View control) {
        // The specimen has 4 dp above and below its track. Use the card margins for the hit area.
        int height = activity.getResources().getDimensionPixelSize(R.dimen.ofd_slider_filled_height) + dp(8);
        int extra = dp(48) - height;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH_PARENT, dp(48));
        lp.topMargin = -extra / 2;
        lp.bottomMargin = -extra - lp.topMargin;
        control.setLayoutParams(lp);
        page.sample(label, control);
    }

    private OfdSlider auraSlider(String name, int value, int padding) {
        OfdSlider slider = new OfdSlider(activity, null, 0, R.style.Widget_Ofd_Slider_Aura);
        slider.setContentDescription(name);
        slider.setPaddingRelative(dp(padding), 0, dp(padding), 0);
        slider.setValue(value);
        return slider;
    }

    private View trackingValue() {
        OfdSlider slider = auraSlider("Предпросмотр", 30, 9);
        FrameLayout panel = new FrameLayout(activity);
        // Keep the 70 dp value-preview area even while its label is hidden.
        panel.setPadding(0, dp(1), 0, dp(1));
        TextView bubble = label("30");
        bubble.setTextAppearance(R.style.TextAppearance_Ofd_Label_Medium_Accent);
        bubble.setBackground(rounded(color(R.attr.ofdColorPrimaryContainer), 12));
        bubble.setGravity(Gravity.CENTER);
        bubble.setVisibility(View.INVISIBLE);
        panel.addView(bubble, dp(40), dp(24));
        FrameLayout.LayoutParams track = new FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        track.topMargin = dp(20);
        panel.addView(slider, track);
        slider.setOnChangeListener(new OfdSlider.OnChangeListener() {
            @Override public void onStartTrackingTouch(OfdSlider view) {
                onValueChanged(view, view.getValue(), true);
                bubble.setVisibility(View.VISIBLE);
            }
            @Override public void onValueChanged(OfdSlider view, float value, boolean user) {
                bubble.setText(String.valueOf(Math.round(value)));
                float start = view.getThumbPosition() - bubble.getWidth() / 2f;
                bubble.setX(Math.max(0, Math.min(start, view.getWidth() - bubble.getWidth())));
            }
            @Override public void onStopTrackingTouch(OfdSlider view, boolean canceled) {
                bubble.setVisibility(View.INVISIBLE);
            }
        });
        return panel;
    }

    private View adjustable(String title, int min, int max, int step, int value, String unit) {
        OfdSlider slider = slider(title, min, max, step, value);
        TextView display = label(title + " · " + value + unit);
        slider.setOnChangeListener((s, current, user) ->
                display.setText(title + " · " + Math.round(current) + unit));
        return column(display, slider);
    }

    void progress() {
        page.section("Прогресс");
        OfdLoadingView ring = new OfdLoadingView(activity);
        ring.stopAnimator();
        ring.setRadius(dp(28));
        ring.setRingWidth(dp(4));
        OfdLinearProgressIndicator line = new OfdLinearProgressIndicator(activity);
        line.setProgress(45);
        line.setSecondaryProgress(70);
        ProgressBar androidLine = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        androidLine.setProgress(40);
        OfdSlider position = slider("Готовность", 0, 100, 1, 65);
        TextView current = label("65%");
        current.setTextAppearance(R.style.TextAppearance_Ofd_Label_Medium);
        current.setGravity(Gravity.CENTER);
        ring.setContentDescription("Увеличить прогресс на 15");
        ring.setSweepAngle(65 * 3.6f);
        position.setOnChangeListener((s, value, user) -> {
            int percent = Math.round(value);
            current.setText(percent + "%");
            ring.setSweepAngle(3.6f * percent);
            line.setProgress(percent);
            androidLine.setProgress(percent);
        });
        ring.setOnClickListener(v -> position.setValue(position.getValue() == 100
                ? 0 : Math.min(100, position.getValue() + 15)));
        FrameLayout circle = new FrameLayout(activity);
        circle.addView(ring, dp(64), dp(64));
        circle.addView(current, dp(64), dp(64));
        page.sample("OfdLoadingView · 65 % · нажмите на кольцо", wrap(circle));
        page.sample("OfdLinearProgressIndicator · стиль из темы", line);
        ProgressBar indefinite = new ProgressBar(activity);
        LinearLayout nativeProgress = column(androidLine);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lp.topMargin = dp(12);
        nativeProgress.addView(indefinite, lp);
        page.sample("ProgressBar · горизонтальный и неопределённый (Android SDK)", nativeProgress);

        page.section("Загрузка");
        OfdLoadingView spinner = new OfdLoadingView(activity);
        OfdLoadingDots dots = new OfdLoadingDots(activity);
        page.sample("OfdLoadingView · стиль из темы", wrap(spinner));
        TextView title = label("Загрузка");
        title.setGravity(Gravity.CENTER);
        title.setMinHeight(dp(48));
        page.sample("Текст с анимированными точками OFD", inline(8, title, dots));
        OfdButton pause = button("Приостановить");
        pause.setOnClickListener(v -> {
            pause.setSelected(!pause.isSelected());
            if (pause.isSelected()) {
                spinner.stopAnimator();
                dots.stopAnimator();
                pause.setText("Продолжить");
            } else {
                spinner.startAnimator();
                dots.startAnimator();
                pause.setText("Приостановить");
            }
        });
        page.sample("Кольцо и точки OFD", pause);
        page.sample("Имитация установки · кнопка и шкала OFD", task("Установить", "Установлено", false));
        page.sample("Изменить значение всех трёх индикаторов прогресса", position);
        page.link("Варианты загрузки", "Размеры, цвета и толщина кольца", "cmp_loading");
        page.link("Загрузка в диалоге", "Индикатор внутри окна", "cmp_loading_dialog");
    }
}
