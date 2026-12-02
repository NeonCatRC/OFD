package ru.neoncatrc.ofd.preference;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.preference.Preference;
import androidx.preference.ListPreference;
import androidx.preference.EditTextPreference;
import androidx.preference.PreferenceGroup;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;

/**
 * A Flyme 12 settings screen (spec: preference.md): the groups are cards, the list is an
 * OfdRecyclerView with Flyme's row press and rubber overscroll. Build it as any
 * PreferenceFragmentCompat, in onCreatePreferences; the OFD theme's preferenceTheme styles the
 * rows of the androidx preference classes.
 */
public abstract class OfdPreferenceFragment extends PreferenceFragmentCompat {
    private static final String DIALOG_TAG = "androidx.preference.PreferenceFragment.DIALOG";

    @Override
    public void onDisplayPreferenceDialog(@NonNull Preference preference) {
        boolean list = preference.getClass() == ListPreference.class
                && ((ListPreference) preference).getDialogLayoutResource() == 0;
        boolean edit = preference.getClass() == EditTextPreference.class
                && ((EditTextPreference) preference).getDialogLayoutResource()
                == androidx.preference.R.layout.preference_dialog_edittext;
        boolean popup = preference instanceof OfdDropDownPreference;
        if (!list && !edit && !popup) {
            super.onDisplayPreferenceDialog(preference);
            return;
        }
        // Match PreferenceFragmentCompat's callback order, including its context/activity passes.
        @SuppressLint("RestrictedApi") Fragment callback = getCallbackFragment();
        if (dispatchDialogCallback(callback, preference)) return;
        for (Fragment fragment = this; fragment != null; fragment = fragment.getParentFragment()) {
            if (dispatchDialogCallback(fragment, preference)) return;
        }
        if (dispatchDialogCallback(getContext(), preference)
                || dispatchDialogCallback(getActivity(), preference)) return;
        if (getParentFragmentManager().findFragmentByTag(DIALOG_TAG) != null) return;
        if (popup && getView() != null) {
            RecyclerView listView = getListView();
            RecyclerView.Adapter<?> adapter = listView.getAdapter();
            if (adapter instanceof PreferenceGroup.PreferencePositionCallback) {
                int position = ((PreferenceGroup.PreferencePositionCallback) adapter)
                        .getPreferenceAdapterPosition(preference);
                RecyclerView.ViewHolder holder = listView.findViewHolderForAdapterPosition(position);
                if (holder != null && ((OfdDropDownPreference) preference).showPopup(holder.itemView)) return;
            }
        }
        DialogFragment dialog = edit ? new OfdEditTextPreferenceDialog() : new OfdListPreferenceDialog();
        Bundle args = new Bundle();
        args.putString("key", preference.getKey());
        dialog.setArguments(args);
        dialog.setTargetFragment(this, 0);
        dialog.show(getParentFragmentManager(), DIALOG_TAG);
    }

    private boolean dispatchDialogCallback(@Nullable Object callback, Preference preference) {
        return callback instanceof OnPreferenceDisplayDialogCallback
                && ((OnPreferenceDisplayDialogCallback) callback).onPreferenceDisplayDialog(this, preference);
    }

    @NonNull
    @Override
    public RecyclerView onCreateRecyclerView(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent, @Nullable Bundle savedInstanceState) {
        OfdRecyclerView list = (OfdRecyclerView) inflater.inflate(R.layout.ofd_preference_list, parent, false);
        list.setLayoutManager(onCreateLayoutManager());
        // a row changes in place: its switch rides the spring instead of cross-fading to the new state
        RecyclerView.ItemAnimator animator = list.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        list.setOnItemClickListener((l, row, position, id) -> {
            RecyclerView.Adapter<?> adapter = l.getAdapter();
            if (adapter instanceof OfdPreferenceAdapter) {
                ((OfdPreferenceAdapter) adapter).performRowClick(row, position);
            } else {
                row.callOnClick();
            }
        });
        return list;
    }

    @NonNull
    @Override
    protected RecyclerView.Adapter<?> onCreateAdapter(@NonNull PreferenceScreen preferenceScreen) {
        return new OfdPreferenceAdapter(preferenceScreen);
    }

    /** The list of this screen, an OfdRecyclerView. */
    @NonNull
    public OfdRecyclerView getOfdListView() {
        return (OfdRecyclerView) getListView();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // an app theme without the OFD fragment style still gets no dividers between the cards
        setDivider(null);
    }
}
