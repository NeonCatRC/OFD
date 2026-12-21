package ru.neoncatrc.ofd.preference;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;
import ru.neoncatrc.ofd.widget.OfdPopupMenu;

/** A ListPreference presented by OfdPreferenceFragment as an anchored OFD popup. */
public class OfdDropDownPreference extends ListPreference {
    private OfdPopupMenu popup;

    public OfdDropDownPreference(@NonNull Context context) { this(context, null); }
    public OfdDropDownPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    boolean showPopup(View anchor) {
        if (!isEnabled() || !anchor.isAttachedToWindow()) return false;
        if (popup != null && popup.isShowing()) return true;
        CharSequence[] entries = getEntries();
        CharSequence[] values = getEntryValues();
        if (entries == null || values == null || entries.length != values.length) {
            throw new IllegalStateException("ListPreference requires matching entries and entryValues");
        }
        if (entries.length == 0) return false;
        popup = new OfdPopupMenu(getContext(), anchor);
        popup.setSingleChoice(true);
        int selected = findIndexOfValue(getValue());
        for (int i = 0; i < entries.length; i++) {
            popup.getMenu().add(0, i, i, entries[i]).setCheckable(true)
                    .setChecked(i == selected);
        }
        popup.setOnMenuItemClickListener(item -> {
            String value = values[item.getItemId()].toString();
            if (isEnabled() && callChangeListener(value)) setValue(value);
            return true;
        });
        // OfdPopupMenu owns the detach listener only while its anchor can host a window.
        popup.setOnDismissListener(menu -> popup = null);
        popup.show();
        if (popup != null && popup.isShowing()) return true;
        popup = null;
        return false;
    }

    @Override public void onDetached() {
        if (popup != null) popup.dismiss();
        super.onDetached();
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled && popup != null) popup.dismiss();
    }
}
