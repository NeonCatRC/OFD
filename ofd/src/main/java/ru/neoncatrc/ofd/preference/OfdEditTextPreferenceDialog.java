package ru.neoncatrc.ofd.preference;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.DialogPreference;
import androidx.preference.EditTextPreferenceDialogFragmentCompat;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;

/** OFD presentation; AndroidX retains binding, listener veto and persistence ownership. */
public class OfdEditTextPreferenceDialog extends EditTextPreferenceDialogFragmentCompat {
    @NonNull @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        DialogPreference preference = getPreference();
        OfdAlertDialog.Builder builder = new OfdAlertDialog.Builder(requireContext());
        OfdDialogEditText editor = new OfdDialogEditText(builder.getContext());
        editor.setId(android.R.id.edit);
        onBindDialogView(editor);
        onClick(null, DialogInterface.BUTTON_NEGATIVE);
        return builder.setTitle(preference.getDialogTitle())
                .setIcon(preference.getDialogIcon())
                .setMessage(preference.getDialogMessage())
                .setView(editor)
                .setPositiveButton(preference.getPositiveButtonText(), this)
                .setNegativeButton(preference.getNegativeButtonText(), this)
                .create();
    }
}
