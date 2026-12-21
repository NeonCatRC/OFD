package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;

/** Search row with a native editor and a clear action that follows the current query. */
public class OfdSearchView extends LinearLayout {
    private final OfdSearchEditText mEditText;
    private final ImageButton mClear;

    public OfdSearchView(@NonNull Context context) {
        this(context, null);
    }

    public OfdSearchView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdSearchViewStyle);
    }

    public OfdSearchView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr, R.style.Widget_Ofd_SearchView);
        setOrientation(HORIZONTAL);
        LayoutInflater.from(context).inflate(R.layout.ofd_search_content, this, true);
        mEditText = findViewById(R.id.ofd_search_edit);
        mClear = findViewById(R.id.ofd_search_clear);
        if (getResources().getConfiguration().fontScale > 1f) {
            int inset = getResources().getDimensionPixelSize(R.dimen.ofd_search_icon_margin)
                    + getResources().getDimensionPixelSize(R.dimen.ofd_search_icon_size)
                    + getResources().getDimensionPixelSize(R.dimen.ofd_search_scaled_icon_gap);
            mEditText.setPaddingRelative(Math.max(inset, mEditText.getPaddingStart()), mEditText.getPaddingTop(),
                    mEditText.getPaddingEnd(), mEditText.getPaddingBottom());
        }
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSearchView,
                defStyleAttr, R.style.Widget_Ofd_SearchView);
        setHint(a.getText(R.styleable.OfdSearchView_android_hint));
        a.recycle();
        setEnabled(isEnabled());
        mClear.setOnClickListener(view -> {
            if (!isEnabled()) return;
            mEditText.getText().clear();
            mEditText.showIme(true);
        });
        mEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable text) {
                mClear.setVisibility(text.length() == 0 ? GONE : VISIBLE);
            }
        });
    }

    /** Use native text watchers, editor action listeners, selection and input configuration here. */
    @NonNull
    public OfdSearchEditText getEditText() {
        return mEditText;
    }

    public void setHint(@Nullable CharSequence hint) {
        mEditText.setHint(hint);
    }

    @NonNull
    public CharSequence getQuery() {
        return mEditText.getText();
    }

    public void setQuery(@Nullable CharSequence query) {
        mEditText.setText(query);
        mEditText.setSelection(mEditText.length());
    }

    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        SavedState state = new SavedState(super.onSaveInstanceState());
        state.editorState = mEditText.onSaveInstanceState();
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }
        SavedState saved = (SavedState) state;
        super.onRestoreInstanceState(saved.getSuperState());
        mEditText.onRestoreInstanceState(saved.editorState);
    }

    public static class SavedState extends BaseSavedState {
        Parcelable editorState;

        SavedState(Parcelable parent) {
            super(parent);
        }

        SavedState(Parcel source) {
            super(source);
            editorState = source.readParcelable(OfdSearchView.class.getClassLoader());
        }

        @Override
        public void writeToParcel(Parcel out, int flags) {
            super.writeToParcel(out, flags);
            out.writeParcelable(editorState, flags);
        }

        public static final Parcelable.Creator<SavedState> CREATOR = new Parcelable.Creator<SavedState>() {
            @Override public SavedState createFromParcel(Parcel source) { return new SavedState(source); }
            @Override public SavedState[] newArray(int size) { return new SavedState[size]; }
        };
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        // View can invoke this before the child hierarchy has been inflated.
        if (mEditText != null) mEditText.setEnabled(enabled);
        if (mClear != null) mClear.setEnabled(enabled);
    }
}
