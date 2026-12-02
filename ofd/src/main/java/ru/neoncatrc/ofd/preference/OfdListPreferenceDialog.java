package ru.neoncatrc.ofd.preference;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceDialogFragmentCompat;
import ru.neoncatrc.ofd.app.OfdAlertDialog;

/** Single selection commits on a row tap, just as AndroidX ListPreference does. */
public class OfdListPreferenceDialog extends PreferenceDialogFragmentCompat {
    private CharSequence[] entries;
    private CharSequence[] values;
    private int selected;

    @Override public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        ListPreference preference = (ListPreference) getPreference();
        entries = state == null ? preference.getEntries() : state.getCharSequenceArray("entries");
        values = state == null ? preference.getEntryValues() : state.getCharSequenceArray("values");
        selected = state == null ? preference.findIndexOfValue(preference.getValue()) : state.getInt("selected");
        if (entries == null || values == null || entries.length != values.length) {
            throw new IllegalStateException("ListPreference requires matching entries and entryValues");
        }
    }

    @Override public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putCharSequenceArray("entries", entries);
        state.putCharSequenceArray("values", values);
        state.putInt("selected", selected);
    }

    @NonNull @Override public Dialog onCreateDialog(@Nullable Bundle state) {
        ListPreference preference = (ListPreference) getPreference();
        onClick(null, DialogInterface.BUTTON_NEGATIVE);
        return new OfdAlertDialog.Builder(requireContext())
                .setTitle(preference.getDialogTitle()).setIcon(preference.getDialogIcon())
                .setMessage(preference.getDialogMessage())
                .setNegativeButton(preference.getNegativeButtonText(), this)
                .setSingleChoiceItems(entries, selected, (dialog, which) -> {
                    selected = which;
                    onClick(dialog, DialogInterface.BUTTON_POSITIVE);
                    dialog.dismiss();
                }).create();
    }

    @Override public void onDialogClosed(boolean positiveResult) {
        if (positiveResult && selected >= 0) {
            ListPreference preference = (ListPreference) getPreference();
            String value = values[selected].toString();
            if (preference.callChangeListener(value)) preference.setValue(value);
        }
    }
}
