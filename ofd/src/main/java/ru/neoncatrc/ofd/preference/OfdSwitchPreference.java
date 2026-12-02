package ru.neoncatrc.ofd.preference;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceViewHolder;
import androidx.preference.SwitchPreferenceCompat;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdSwitch;

/**
 * A settings row with a switch (spec: preference.md). Beyond SwitchPreferenceCompat:
 * {@link #setChecked(boolean, boolean)} can flip the switch without its spring, and
 * {@link #setShowDivider} keeps the 16 dp gap before the switch that other rows have (attribute
 * {@code ofdShowDivider}). The haptic tick of a touch comes from OfdPreferenceAdapter.
 */
public class OfdSwitchPreference extends SwitchPreferenceCompat {
    /** for the next bind; any later setChecked(boolean) animates again */
    private boolean mAnimate = true;
    private boolean mShowDivider;

    public OfdSwitchPreference(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSwitchPreference, defStyleAttr, defStyleRes);
        mShowDivider = a.getBoolean(R.styleable.OfdSwitchPreference_ofdShowDivider, false);
        a.recycle();
    }

    public OfdSwitchPreference(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public OfdSwitchPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, androidx.preference.R.attr.switchPreferenceCompatStyle);
    }

    public OfdSwitchPreference(@NonNull Context context) {
        this(context, null);
    }

    @Override
    public void setChecked(boolean checked) {
        setChecked(checked, true);
    }

    /** @param animate false: the switch takes the new state at once, without the spring */
    public void setChecked(boolean checked, boolean animate) {
        mAnimate = animate;
        super.setChecked(checked);
    }

    public void setShowDivider(boolean show) {
        if (show == mShowDivider) return;
        mShowDivider = show;
        notifyChanged();
    }

    public boolean isShowDivider() {
        return mShowDivider;
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        View widget = holder.findViewById(androidx.preference.R.id.switchWidget);
        // set ahead of the base class: its setChecked then finds the state in place and does not animate
        if (!mAnimate && widget instanceof OfdSwitch) ((OfdSwitch) widget).setChecked(isChecked(), false);
        mAnimate = true;
        super.onBindViewHolder(holder);
    }
}
