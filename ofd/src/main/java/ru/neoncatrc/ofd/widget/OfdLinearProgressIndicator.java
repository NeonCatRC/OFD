package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;

/** Horizontal progress using standard ProgressBar ranges, tints and accessibility. */
public class OfdLinearProgressIndicator extends ProgressBar {
    public OfdLinearProgressIndicator(@NonNull Context context) {
        this(context, null);
    }

    public OfdLinearProgressIndicator(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdLinearProgressIndicatorStyle);
    }

    public OfdLinearProgressIndicator(@NonNull Context context, @Nullable AttributeSet attrs,
                                      int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_LinearProgressIndicator);
    }

    public OfdLinearProgressIndicator(@NonNull Context context, @Nullable AttributeSet attrs,
                                      int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    @Override public Parcelable onSaveInstanceState() {
        SavedState state = new SavedState(super.onSaveInstanceState());
        state.min = getMin();
        state.max = getMax();
        return state;
    }

    @Override public void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }
        SavedState saved = (SavedState) state;
        setMin(Math.min(getMin(), saved.min));
        setMax(saved.max);
        setMin(saved.min);
        super.onRestoreInstanceState(saved.getSuperState());
    }

    public static final class SavedState extends BaseSavedState {
        int min;
        int max;

        SavedState(Parcelable parent) { super(parent); }

        SavedState(Parcel source) {
            super(source);
            min = source.readInt();
            max = source.readInt();
        }

        @Override public void writeToParcel(@NonNull Parcel out, int flags) {
            super.writeToParcel(out, flags);
            out.writeInt(min);
            out.writeInt(max);
        }

        public static final Parcelable.Creator<SavedState> CREATOR = new Parcelable.Creator<SavedState>() {
            @Override public SavedState createFromParcel(Parcel source) { return new SavedState(source); }
            @Override public SavedState[] newArray(int size) { return new SavedState[size]; }
        };
    }
}
