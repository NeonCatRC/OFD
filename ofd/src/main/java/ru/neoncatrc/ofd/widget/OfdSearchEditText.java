package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.database.ContentObserver;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;

/** Native search input; selection, composition, text watchers and editor actions belong to EditText. */
@SuppressLint("AppCompatCustomView")
public class OfdSearchEditText extends EditText {
    private static final String NIGHT_BACKGROUND_SETTING = "flyme_dark_mode_preference_color";
    private final Drawable mNormalBackground;
    private final Drawable mSoftNightBackground;
    private boolean mObservingNight;
    private final ContentObserver mNightObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange) { updateBackground(); }
    };

    public OfdSearchEditText(@NonNull Context context) {
        this(context, null);
    }

    public OfdSearchEditText(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdSearchEditTextStyle);
    }

    public OfdSearchEditText(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr, R.style.Widget_Ofd_SearchEditText);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSearchEditText,
                defStyleAttr, R.style.Widget_Ofd_SearchEditText);
        mNormalBackground = a.getDrawable(R.styleable.OfdSearchEditText_ofdSearchNormalBackground);
        mSoftNightBackground = a.getDrawable(R.styleable.OfdSearchEditText_ofdSearchSoftNightBackground);
        a.recycle();
        updateBackground();
    }

    protected boolean isSoftNightMode() {
        if ((getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES) return false;
        try {
            return "#262626".equals(Settings.Global.getString(getContext().getContentResolver(),
                    NIGHT_BACKGROUND_SETTING));
        } catch (SecurityException unavailableSetting) {
            return false;
        }
    }

    private void updateBackground() {
        setBackground(isSoftNightMode() ? mSoftNightBackground : mNormalBackground);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        try {
            getContext().getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor(NIGHT_BACKGROUND_SETTING), false, mNightObserver);
            mObservingNight = true;
            getContext().getContentResolver().registerContentObserver(
                    Settings.Global.getUriFor("flymelab_flyme_night_mode"), false, mNightObserver);
        } catch (SecurityException unavailableSetting) {
            // Keep any successful registration balanced when firmware denies the other URI.
        }
        updateBackground();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mObservingNight) {
            getContext().getContentResolver().unregisterContentObserver(mNightObserver);
            mObservingNight = false;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        updateBackground();
    }

    /** Whether the IME has finished composing the current input. */
    public boolean isInputComplete() {
        return BaseInputConnection.getComposingSpanStart(getEditableText()) == -1;
    }

    /** Requests focus and the keyboard, or clears focus and hides the keyboard. */
    public void showIme(boolean show) {
        InputMethodManager ime = getContext().getSystemService(InputMethodManager.class);
        if (show) {
            requestFocus();
            ime.showSoftInput(this, 0);
        } else {
            clearFocus();
            ime.hideSoftInputFromWindow(getWindowToken(), InputMethodManager.HIDE_NOT_ALWAYS);
        }
    }
}
