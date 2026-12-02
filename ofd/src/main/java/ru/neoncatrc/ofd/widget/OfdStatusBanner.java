package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import java.util.Objects;
import ru.neoncatrc.ofd.R;

/** Inline status owned by its screen; it stays visible until updated or cleared. */
public class OfdStatusBanner extends LinearLayout {
    public enum Severity { INFO, WARNING, ERROR, SUCCESS }

    private final TextView titleView;
    private final TextView messageView;
    private final OfdButton actionView;
    private Severity severity = Severity.INFO;

    public OfdStatusBanner(@NonNull Context context) { this(context, null); }
    public OfdStatusBanner(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }
    public OfdStatusBanner(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(VERTICAL);
        setGravity(Gravity.START);
        int padding = getResources().getDimensionPixelSize(R.dimen.ofd_status_banner_padding);
        setPaddingRelative(padding, padding, padding, padding);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        ViewCompat.setScreenReaderFocusable(this, true);
        setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        titleView = new TextView(context);
        titleView.setTextAppearance(R.style.TextAppearance_Ofd_Label_Large);
        titleView.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(titleView, new LayoutParams(-1, -2));
        messageView = new TextView(context);
        messageView.setTextAppearance(R.style.TextAppearance_Ofd_Body_Medium);
        messageView.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        LayoutParams messageParams = new LayoutParams(-1, -2);
        messageParams.topMargin = getResources().getDimensionPixelSize(R.dimen.ofd_status_banner_gap);
        addView(messageView, messageParams);
        actionView = new OfdButton(context);
        actionView.setAllCaps(false);
        actionView.setMinHeight(getResources().getDimensionPixelSize(R.dimen.ofd_status_banner_action_height));
        LayoutParams actionParams = new LayoutParams(-2, -2);
        actionParams.topMargin = getResources().getDimensionPixelSize(R.dimen.ofd_status_banner_gap);
        actionParams.gravity = Gravity.START;
        addView(actionView, actionParams);
        clear();
    }

    public void setStatus(@NonNull Severity severity, @NonNull CharSequence title,
            @NonNull CharSequence message) {
        this.severity = Objects.requireNonNull(severity, "severity");
        titleView.setText(Objects.requireNonNull(title, "title"));
        messageView.setText(Objects.requireNonNull(message, "message"));
        titleView.setVisibility(title.length() == 0 ? GONE : VISIBLE);
        messageView.setVisibility(message.length() == 0 ? GONE : VISIBLE);
        int background;
        int foreground;
        switch (severity) {
            case WARNING:
                background = R.color.ofd_status_warning_background;
                foreground = R.color.ofd_status_warning_foreground;
                break;
            case ERROR:
                background = R.color.ofd_status_error_background;
                foreground = R.color.ofd_status_error_foreground;
                break;
            case SUCCESS:
                background = R.color.ofd_status_success_background;
                foreground = R.color.ofd_status_success_foreground;
                break;
            default:
                background = R.color.ofd_status_info_background;
                foreground = R.color.ofd_status_info_foreground;
        }
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(getResources().getColor(background, getContext().getTheme()));
        shape.setCornerRadius(getResources().getDimension(R.dimen.ofd_status_banner_radius));
        setBackground(shape);
        int textColor = getResources().getColor(foreground, getContext().getTheme());
        titleView.setTextColor(textColor);
        messageView.setTextColor(textColor);
        setContentDescription(title.length() == 0 ? message
                : message.length() == 0 ? title : title + ". " + message);
        setVisibility(VISIBLE);
    }

    public void setAction(@NonNull CharSequence label, @NonNull View.OnClickListener listener) {
        Objects.requireNonNull(label, "label");
        if (label.length() == 0) throw new IllegalArgumentException("Action label must not be empty");
        actionView.setOnClickListener(Objects.requireNonNull(listener, "listener"));
        actionView.setText(label);
        actionView.setVisibility(VISIBLE);
    }

    public void clearAction() {
        actionView.setOnClickListener(null);
        actionView.setText(null);
        actionView.setVisibility(GONE);
    }

    public void clear() {
        clearAction();
        titleView.setText(null);
        messageView.setText(null);
        setContentDescription(null);
        setVisibility(GONE);
    }

    @NonNull public Severity getSeverity() { return severity; }
    @NonNull public CharSequence getTitle() { return titleView.getText(); }
    @NonNull public CharSequence getMessage() { return messageView.getText(); }
}