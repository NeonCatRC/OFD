package ru.neoncatrc.ofd.app;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.annotation.StyleRes;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdLoadingDots;

/**
 * The Flyme 12 loading dialog (spec: loading.md): a card in the middle of the screen with the jumping
 * dots and a message 24 dp below them, on a 0.2 dim. Back and a touch outside close it unless the app
 * says otherwise. The window comes from {@code ?ofdLoadingDialogTheme}
 * ({@code ThemeOverlay.Ofd.Dialog.Loading}), laid over the activity's theme.
 *
 * <p>Flyme's {@code LoadingAlertDialog} is this dialog with {@code setDimAmount(0.7f)} and
 * {@code setCanceledOnTouchOutside(false)}.
 */
public class OfdLoadingDialog extends Dialog {
    private CharSequence mMessage;
    private ColorStateList mMessageColor;
    private boolean mLoadingVisible = true;
    private boolean mCancelable = true;
    private OfdLoadingDots mDots;
    private TextView mMessageView;

    public OfdLoadingDialog(@NonNull Context context) {
        this(context, 0);
    }

    /** @param theme the window's theme; 0: {@code ?ofdLoadingDialogTheme} */
    public OfdLoadingDialog(@NonNull Context context, @StyleRes int theme) {
        super(context, theme != 0 ? theme : defaultTheme(context));
    }

    private static int defaultTheme(Context context) {
        TypedValue v = new TypedValue();
        return context.getTheme().resolveAttribute(R.attr.ofdLoadingDialogTheme, v, true) && v.resourceId != 0
                ? v.resourceId : R.style.ThemeOverlay_Ofd_Dialog_Loading;
    }

    /** Shows a dialog that back and a touch outside close. */
    @NonNull
    public static OfdLoadingDialog show(@NonNull Context context, @Nullable CharSequence message) {
        return show(context, message, true, null);
    }

    @NonNull
    public static OfdLoadingDialog show(@NonNull Context context, @Nullable CharSequence message, boolean cancelable) {
        return show(context, message, cancelable, null);
    }

    @NonNull
    public static OfdLoadingDialog show(@NonNull Context context, @Nullable CharSequence message, boolean cancelable,
            @Nullable DialogInterface.OnCancelListener onCancel) {
        OfdLoadingDialog d = new OfdLoadingDialog(context);
        d.setMessage(message);
        d.setCancelable(cancelable);
        d.setOnCancelListener(onCancel);
        d.show();
        return d;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ofd_loading_dialog);
        mDots = findViewById(R.id.ofd_loading_dots);
        mMessageView = findViewById(R.id.ofd_loading_message);
        updateMessage();
        updateDots();
    }

    // ------------------------------------------------------------------ public API

    /** The message under the dots, up to two lines; empty: none. */
    public void setMessage(@Nullable CharSequence message) {
        mMessage = message;
        updateMessage();
    }

    public void setMessage(@StringRes int message) {
        setMessage(getContext().getText(message));
    }

    @Nullable
    public CharSequence getMessage() {
        return mMessage;
    }

    /** The message's colour; on_surface by default. */
    public void setMessageTextColor(@ColorInt int color) {
        mMessageColor = ColorStateList.valueOf(color);
        updateMessage();
    }

    public void setMessageTextColorResource(@ColorRes int color) {
        mMessageColor = getContext().getColorStateList(color);
        updateMessage();
    }

    /** Off: only the message shows. On by default. */
    public void setLoadingAnimationVisible(boolean visible) {
        mLoadingVisible = visible;
        updateDots();
    }

    public boolean isLoadingAnimationVisible() {
        return mLoadingVisible;
    }

    /** The dim behind the card: 0.2 by default. */
    public void setDimAmount(float amount) {
        if (getWindow() != null) getWindow().setDimAmount(amount);
    }

    /** The card behind the content: a 16 dp rounded surface_container_lowest by default. */
    public void setBackgroundDrawable(@Nullable Drawable drawable) {
        if (getWindow() != null) getWindow().setBackgroundDrawable(drawable);
    }

    public void setBackgroundDrawableResource(@DrawableRes int drawable) {
        if (getWindow() != null) getWindow().setBackgroundDrawableResource(drawable);
    }

    @Override
    public void setCancelable(boolean cancelable) {
        super.setCancelable(cancelable);
        mCancelable = cancelable;
    }

    @Override
    public void setCanceledOnTouchOutside(boolean cancel) {
        super.setCanceledOnTouchOutside(cancel);
        // Dialog also enables Back here, without calling setCancelable().
        if (cancel) mCancelable = true;
    }

    public boolean isCancelable() {
        return mCancelable;
    }

    // ------------------------------------------------------------------ views

    private void updateMessage() {
        if (mMessageView == null) return;
        if (TextUtils.isEmpty(mMessage)) {
            mMessageView.setVisibility(View.GONE);
            return;
        }
        mMessageView.setVisibility(View.VISIBLE);
        mMessageView.setText(mMessage);
        if (mMessageColor != null) mMessageView.setTextColor(mMessageColor);
    }

    private void updateDots() {
        if (mDots != null) mDots.setVisibility(mLoadingVisible ? View.VISIBLE : View.GONE);
    }
}
