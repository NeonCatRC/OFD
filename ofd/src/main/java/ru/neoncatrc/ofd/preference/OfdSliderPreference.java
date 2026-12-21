package ru.neoncatrc.ofd.preference;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import java.text.NumberFormat;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdSlider;

/**
 * Numeric setting backed by a Float. A drag previews the number, then asks the preference
 * listener once on release. Canceling a drag or rejecting a change keeps the accepted value.
 */
public class OfdSliderPreference extends Preference {
    private OfdSlider.Range range;
    private float value;

    public OfdSliderPreference(@NonNull Context context) { this(context, null); }

    public OfdSliderPreference(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdSliderPreferenceStyle);
    }

    public OfdSliderPreference(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Preference_Ofd_Slider);
    }

    public OfdSliderPreference(@NonNull Context context, @Nullable AttributeSet attrs,
                               int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSlider, defStyleAttr, defStyleRes);
        try {
            range = new OfdSlider.Range(a.getFloat(R.styleable.OfdSlider_ofdValueFrom, 0),
                    a.getFloat(R.styleable.OfdSlider_ofdValueTo, 100),
                    a.getFloat(R.styleable.OfdSlider_ofdStepSize, 0));
            value = range.from;
        } finally {
            a.recycle();
        }
    }

    @NonNull public OfdSlider.Range getRange() { return range; }
    public float getValue() { return value; }

    public void setRange(float from, float to, float stepSize) {
        range = new OfdSlider.Range(from, to, stepSize);
        float snapped = range.snap(value);
        if (value != snapped) setValue(snapped);
        else notifyChanged();
    }

    public void setValue(float requested) {
        float snapped = range.snap(requested);
        boolean changed = value != snapped;
        value = snapped;
        persistFloat(value);
        if (changed) notifyChanged();
    }

    @Override protected Object onGetDefaultValue(@NonNull TypedArray a, int index) {
        return a.getFloat(index, 0);
    }

    @Override protected void onSetInitialValue(@Nullable Object defaultValue) {
        float fallback = defaultValue instanceof Number ? ((Number) defaultValue).floatValue() : value;
        setValue(getPersistedFloat(fallback));
    }

    @Override public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        // AndroidX tints non-selectable rows like their summary. Only the slider takes input,
        // but the title of an active setting must keep the layout's text colors.
        TextView title = (TextView) holder.findViewById(android.R.id.title);
        ColorStateList colors = title == null ? null : title.getTextColors();
        super.onBindViewHolder(holder);
        if (title != null) title.setTextColor(colors);
        OfdSlider slider = (OfdSlider) holder.findViewById(R.id.ofd_preference_slider);
        TextView label = (TextView) holder.findViewById(R.id.ofd_slider_value);
        NumberFormat format = NumberFormat.getNumberInstance(getContext().getResources()
                .getConfiguration().getLocales().get(0));
        slider.setOnChangeListener(null);
        slider.setRange(range);
        slider.setValue(value);
        slider.setEnabled(isEnabled());
        slider.setContentDescription(getTitle());
        label.setText(format.format(value));
        slider.setOnChangeListener(new OfdSlider.OnChangeListener() {
            private float boundValue = value;

            @Override public void onValueChanged(@NonNull OfdSlider view, float next, boolean fromUser) {
                label.setText(format.format(next));
                if (fromUser && !view.isTrackingTouch()) commit(view);
            }

            @Override public void onStopTrackingTouch(@NonNull OfdSlider view, boolean canceled) {
                if (!canceled) commit(view);
            }

            private void commit(OfdSlider view) {
                float proposed = view.getValue();
                // A model update can precede RecyclerView's next bind. Do not write a stale drag back.
                if (proposed != value && isEnabled() && view.getRange() == range && value == boundValue
                        && callChangeListener(proposed) && view.getRange() == range && value == boundValue) {
                    setValue(proposed);
                }
                if (view.getRange() != range) view.setRange(range);
                view.setValue(value);
                boundValue = value;
            }
        });
    }

    @Override protected Parcelable onSaveInstanceState() {
        Parcelable parent = super.onSaveInstanceState();
        if (shouldPersist()) return parent;
        Bundle state = new Bundle();
        state.putParcelable("parent", parent);
        state.putFloat("value", value);
        return state;
    }

    @Override protected void onRestoreInstanceState(@Nullable Parcelable state) {
        if (!(state instanceof Bundle)) {
            super.onRestoreInstanceState(state);
            return;
        }
        Bundle saved = (Bundle) state;
        super.onRestoreInstanceState(saved.getParcelable("parent"));
        setValue(saved.getFloat("value"));
    }
}
