package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.preference.CheckBoxPreference;
import androidx.preference.EditTextPreference;
import ru.neoncatrc.ofd.preference.OfdDropDownPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.preference.OfdPreferenceCategory;
import ru.neoncatrc.ofd.preference.OfdPreferenceFragment;
import ru.neoncatrc.ofd.preference.OfdSwitchPreference;

/**
 * cmp_prefs and cmp_prefs_more: a settings screen of OFD, built 1:1 with PrefsPage of Flyme
 * Playground. OFD puts the card corners and the group spacing itself; the Meizu side sets them by hand.
 */
public class PrefsPage extends OfdPreferenceFragment {
    static final String LONG_TITLE = "Длинный заголовок строки, который не помещается в одну строку";
    static final String LONG_SUMMARY = "Подпись тоже длинная: она переносится на вторую строку и показывает межстрочный интервал";
    static final int ICON_COLOR = 0xff2a82e4;

    static PrefsPage create(String page) {
        PrefsPage f = new PrefsPage();
        Bundle b = new Bundle();
        b.putString("page", page);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onCreatePreferences(@Nullable Bundle state, @Nullable String rootKey) {
        Context c = getPreferenceManager().getContext();
        PreferenceScreen s = getPreferenceManager().createPreferenceScreen(c);
        setPreferenceScreen(s);
        if ("cmp_prefs_more".equals(requireArguments().getString("page"))) {
            more(c, s);
        } else {
            main(c, s);
        }
    }

    private static void main(Context c, PreferenceScreen s) {
        PreferenceGroup g = category(c, s, null);
        g.addPreference(row(new Preference(c), "Строка", "Подпись строки"));
        g.addPreference(toggle(c, "Переключатель", null, true));
        g.addPreference(toggle(c, "Выключен", "С подписью", false));
        CheckBoxPreference box = row(new CheckBoxPreference(c), "Флажок", null);
        box.setChecked(true);
        g.addPreference(box);
        g.addPreference(row(new Preference(c, null, 0, R.style.Preference_Ofd_Arrow), "Стрелка", null));

        g = category(c, s, "Группа");
        Preference icon = row(new Preference(c), "Значок", "Подпись");
        GradientDrawable dot = new GradientDrawable();
        dot.setColor(ICON_COLOR);
        icon.setIcon(dot);
        g.addPreference(icon);
        ListPreference pick = row(new ListPreference(c), "Выбор", "Значение");
        pick.setDialogTitle("Выбор");
        pick.setKey("comparison_choice");
        pick.setEntries(new CharSequence[]{"Значение", "Другое"});
        pick.setEntryValues(new CharSequence[]{"a", "b"});
        pick.setPersistent(true);
        pick.setDefaultValue("a");
        pick.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        g.addPreference(pick);
        OfdSwitchPreference off = toggle(c, "Недоступно", "Выключенная строка", true);
        off.setEnabled(false);
        g.addPreference(off);
    }

    private static void more(Context c, PreferenceScreen s) {
        PreferenceGroup inputs = category(c, s, "Значения");
        OfdDropDownPreference popup = row(new OfdDropDownPreference(c), "Выбор в меню", null);
        popup.setKey("comparison_popup");
        popup.setPersistent(true);
        popup.setEntries(new CharSequence[]{"Значение", "Другое"});
        popup.setEntryValues(new CharSequence[]{"a", "b"});
        popup.setDefaultValue("a");
        popup.setSummaryProvider(ListPreference.SimpleSummaryProvider.getInstance());
        inputs.addPreference(popup);
        EditTextPreference text = row(new EditTextPreference(c), "Текст", null);
        text.setDialogTitle("Текст");
        text.setKey("comparison_text");
        text.setPersistent(true);
        text.setDefaultValue("Значение");
        text.setDialogMessage("Введите значение");
        text.setSummaryProvider(EditTextPreference.SimpleSummaryProvider.getInstance());
        text.setOnBindEditTextListener(editor -> editor.setSingleLine(true));
        inputs.addPreference(text);
        PreferenceGroup g = category(c, s, "Однострочные");
        OfdSwitchPreference one = toggle(c, "Однострочная", null, true);
        one.setLayoutResource(R.layout.ofd_preference_single_line);
        g.addPreference(one);
        Preference oneArrow = row(new Preference(c, null, 0, R.style.Preference_Ofd_Arrow), "Однострочная со стрелкой", null);
        oneArrow.setLayoutResource(R.layout.ofd_preference_single_line);
        g.addPreference(oneArrow);

        g = category(c, s, "Длинный текст");
        g.addPreference(row(new Preference(c, null, 0, R.style.Preference_Ofd_Arrow), LONG_TITLE, LONG_SUMMARY));

        g = category(c, s, null);
        g.addPreference(row(new CheckBoxPreference(c), "Флажок снят", null));
        Preference dim = row(new Preference(c, null, 0, R.style.Preference_Ofd_Arrow), "Недоступная стрелка", "Подпись");
        dim.setEnabled(false);
        g.addPreference(dim);
    }

    private static PreferenceGroup category(Context c, PreferenceScreen s, @Nullable String title) {
        OfdPreferenceCategory g = new OfdPreferenceCategory(c);
        g.setTitle(title);
        s.addPreference(g);
        return g;
    }

    private static <P extends Preference> P row(P p, String title, @Nullable String summary) {
        p.setPersistent(false);
        p.setTitle(title);
        if (summary != null) p.setSummary(summary);
        return p;
    }

    private static OfdSwitchPreference toggle(Context c, String title, @Nullable String summary, boolean on) {
        OfdSwitchPreference p = row(new OfdSwitchPreference(c), title, summary);
        p.setChecked(on);
        return p;
    }
}
