package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.fragment.app.FragmentManager;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;

import ru.neoncatrc.ofd.preference.OfdDropDownPreference;
import ru.neoncatrc.ofd.preference.OfdPreferenceCategory;
import ru.neoncatrc.ofd.preference.OfdPreferenceFragment;
import ru.neoncatrc.ofd.preference.OfdSwitchPreference;

/** Real OFD preference groups. Selections belong to this fragment, not application settings. */
public final class WindowRows extends OfdPreferenceFragment {
    private static final int[] COLORS = {0xff306bdd, 0xffc67409, 0xff138665};

    static void build(CatalogPage page) {
        LinearLayout root = WindowPages.column(page.activity);
        root.setFitsSystemWindows(true);
        root.addView(WindowPages.toolbar(page, "Строки настроек"), -1, -2);
        FrameLayout container = new FrameLayout(page.activity);
        container.setId(R.id.pg_window_rows);
        root.addView(container, new LinearLayout.LayoutParams(-1, 0, 1));
        page.replace(root);
        FragmentManager manager = page.activity.getSupportFragmentManager();
        if (manager.findFragmentById(container.getId()) == null) {
            manager.beginTransaction().add(container.getId(), new WindowRows()).commit();
        }
    }

    @Override public void onCreatePreferences(Bundle state, String rootKey) {
        Context c = getPreferenceManager().getContext();
        PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(c);
        setPreferenceScreen(screen);

        PreferenceGroup single = category(screen, "Одна строка");
        arrow(single, "Один альбом", "Скругления со всех сторон");
        PreferenceGroup group = category(screen, "Карточка из нескольких строк");
        arrow(group, "Обложка", "Начало группы");
        arrow(group, "Подписи", "Середина группы");
        arrow(group, "Нумерация", "Конец группы");

        PreferenceGroup settings = category(screen, "Управление");
        OfdSwitchPreference sync = new OfdSwitchPreference(c);
        sync.setKey("window_rows_auto");
        sync.setTitle("Автосохранение");
        sync.setPersistent(false);
        sync.setChecked(true);
        settings.addPreference(sync);
        OfdDropDownPreference value = new OfdDropDownPreference(c);
        choice(settings, value, "window_rows_size", "Размер эскиза",
                new String[]{"Маленький", "Средний", "Большой"}, 1);

        String[] shades = {"Синий", "Янтарный", "Зелёный"};
        ListPreference ink = new ListPreference(c);
        choice(settings, ink, "window_rows_color", "Цвет метки", shades, 0);
        ink.setOnPreferenceChangeListener((p, next) -> setSwatch(ink, (String) next));
        Preference unavailable = arrow(settings, "Синхронизация", "Пример недоступной команды");
        unavailable.setEnabled(false);
        Preference info = new Preference(c);
        info.setTitle("Локальный пример");
        info.setSummary("Настройки действуют только на этой странице.");
        info.setSelectable(false);
        settings.addPreference(info);
    }

    @Override public void onViewStateRestored(Bundle state) {
        super.onViewStateRestored(state);
        ListPreference ink = findPreference("window_rows_color");
        if (ink != null) setSwatch(ink, ink.getValue());
    }

    private boolean setSwatch(ListPreference ink, String value) {
        int index = ink.findIndexOfValue(value);
        if (index < 0) return false;
        ink.setIcon(WindowPages.swatch(COLORS[index], ComparePages.dp(requireActivity(), 24)));
        return true;
    }

    private static PreferenceGroup category(PreferenceScreen screen, String title) {
        OfdPreferenceCategory group = new OfdPreferenceCategory(screen.getContext());
        group.setTitle(title);
        screen.addPreference(group);
        return group;
    }

    private static Preference arrow(PreferenceGroup group, String title, String subtitle) {
        Preference row = new Preference(group.getContext(), null, 0,
                ru.neoncatrc.ofd.R.style.Preference_Ofd_Arrow);
        row.setTitle(title);
        row.setSummary(subtitle);
        row.setOnPreferenceClickListener(p -> {
            Toast.makeText(p.getContext(), p.getTitle(), Toast.LENGTH_SHORT).show();
            return true;
        });
        group.addPreference(row);
        return row;
    }

    private static void choice(PreferenceGroup group, ListPreference row, String key,
                               String title, String[] choices, int current) {
        row.setKey(key);
        row.setPersistent(false);
        row.setTitle(title);
        row.setEntries(choices);
        row.setEntryValues(choices);
        row.setValue(choices[current]);
        row.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        group.addPreference(row);
    }
}
