package ru.neoncatrc.ofd.preference;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;
import androidx.preference.PreferenceCategory;

import ru.neoncatrc.ofd.R;

/**
 * A group of settings rows (spec: preference.md) whose title can take a top padding of its own
 * (attribute {@code ofdTopPadding}) in place of the one OfdPreferenceAdapter computes: 18 dp, 16 dp
 * more after a card, or a 16 dp gap for a group without a title.
 */
public class OfdPreferenceCategory extends PreferenceCategory {
    private int mTopPadding;

    public OfdPreferenceCategory(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdPreferenceCategory, defStyleAttr, defStyleRes);
        mTopPadding = a.getDimensionPixelSize(R.styleable.OfdPreferenceCategory_ofdTopPadding, 0);
        a.recycle();
    }

    public OfdPreferenceCategory(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public OfdPreferenceCategory(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, androidx.preference.R.attr.preferenceCategoryStyle);
    }

    public OfdPreferenceCategory(@NonNull Context context) {
        this(context, null);
    }

    /** @param px the title's top padding; 0 gives back the computed one */
    public void setTopPadding(@Px int px) {
        if (px == mTopPadding) return;
        mTopPadding = px;
        notifyChanged();
    }

    @Px
    public int getTopPadding() {
        return mTopPadding;
    }
}
