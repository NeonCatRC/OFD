package ru.neoncatrc.ofd.playground;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import java.text.NumberFormat;

import ru.neoncatrc.ofd.preference.OfdPreferenceFragment;
import ru.neoncatrc.ofd.preference.OfdSliderPreference;
import ru.neoncatrc.ofd.widget.OfdSlider;

/** Slider values are illustrative and never change phone settings. */
public final class SliderPages {
    private SliderPages() {}

    static View build(Activity activity, String page) {
        if ("cmp_slider_prefs".equals(page)) {
            FrameLayout root = new FrameLayout(activity);
            root.setId(R.id.pg_prefs);
            root.setFitsSystemWindows(true);
            FragmentManager fm = ((FragmentActivity) activity).getSupportFragmentManager();
            if (fm.findFragmentById(root.getId()) == null) {
                fm.beginTransaction().replace(root.getId(), new Settings()).commit();
            }
            return root;
        }
        View root = activity.getLayoutInflater().inflate(R.layout.pg_slider,
                activity.findViewById(android.R.id.content), false);
        bind(root, R.id.pg_level, R.id.pg_level_title);
        bind(root, R.id.pg_balance, R.id.pg_balance_title);
        bind(root, R.id.pg_volume, R.id.pg_volume_title);
        return root;
    }

    private static void bind(View root, int id, int title) {
        OfdSlider slider = root.findViewById(id);
        TextView text = root.findViewById(title);
        CharSequence label = text.getText();
        NumberFormat number = NumberFormat.getNumberInstance(root.getResources().getConfiguration().getLocales().get(0));
        number.setMaximumFractionDigits(1);
        OfdSlider.OnChangeListener change = (view, value, fromUser) ->
                text.setText(root.getResources().getString(R.string.pg_slider_value, label, number.format(value)));
        slider.setOnChangeListener(change);
        change.onValueChanged(slider, slider.getValue(), false);
    }

    public static final class Settings extends OfdPreferenceFragment {
        @Override public void onCreatePreferences(Bundle state, String rootKey) {
            setPreferencesFromResource(R.xml.pg_slider_settings, rootKey);
            OfdSliderPreference volume = findPreference("pg_volume_limit");
            volume.setOnPreferenceChangeListener((preference, value) -> (Float) value <= 80f);
        }
    }
}
