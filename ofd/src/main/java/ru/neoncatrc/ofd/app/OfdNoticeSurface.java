package ru.neoncatrc.ofd.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import ru.neoncatrc.ofd.R;

final class OfdNoticeSurface {
    private final Context context;
    private final FrameLayout panel;
    private final FrameLayout slidingContent;
    private final LinearLayout content;
    private final TextView text;
    private final ImageView icon;
    private View custom;
    private Activity activity;
    private FrameLayout host;
    private Runnable clickAction;
    private Runnable hideComplete;
    private boolean hiding;
    private boolean receivedInsets;
    private boolean adaptBottomMargin;
    View anchor;
    int gravity = Gravity.BOTTOM;
    int left;
    int yOffset;
    int width = ViewGroup.LayoutParams.MATCH_PARENT;
    int height = ViewGroup.LayoutParams.WRAP_CONTENT;
    int slideType;
    boolean animate;
    boolean belowActionBar;
    boolean overlaidByStatusBar;
    boolean statusBarModeExplicit;

    OfdNoticeSurface(Context context) {
        this.context = context;
        panel = new FrameLayout(context);
        slidingContent = new FrameLayout(context);
        panel.addView(slidingContent, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        panel.setId(R.id.ofd_notice_view);
        panel.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        panel.setOnApplyWindowInsetsListener((view, insets) -> {
            if (receivedInsets) adaptBottomMargin = true;
            receivedInsets = true;
            updatePosition();
            return insets;
        });
        content = new LinearLayout(context);
        content.setGravity(Gravity.CENTER);
        content.setOrientation(LinearLayout.HORIZONTAL);
        int padding = dimen(R.dimen.ofd_notice_padding);
        content.setPadding(padding, padding, padding, padding);
        content.setMinimumHeight(dimen(R.dimen.ofd_notice_min_height));
        icon = new ImageView(context);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setVisibility(View.GONE);
        int size = dimen(R.dimen.ofd_notice_icon_size);
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(size, size);
        imageParams.setMarginEnd(padding);
        content.addView(icon, imageParams);
        text = new TextView(context);
        text.setId(R.id.ofd_notice_text);
        text.setTextColor(context.getColor(R.color.ofd_notice_text));
        text.setGravity(Gravity.CENTER);
        content.addView(text, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        slidingContent.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        panel.setOnClickListener(view -> { if (clickAction != null) clickAction.run(); });
        setNoticeType(OfdSlideNotice.NOTICE_TYPE_FAILURE);
    }

    void setClickAction(Runnable action) { clickAction = action; }
    void setInteractive(boolean interactive) { panel.setClickable(interactive); panel.setFocusable(interactive); }
    void setText(CharSequence value) { text.setText(value); }
    void setIcon(Drawable drawable) {
        icon.setImageDrawable(drawable);
        icon.setVisibility(drawable == null ? View.GONE : View.VISIBLE);
        text.setLayoutParams(new LinearLayout.LayoutParams(drawable == null ? ViewGroup.LayoutParams.MATCH_PARENT : 0,
                ViewGroup.LayoutParams.WRAP_CONTENT, drawable == null ? 0 : 1));
    }
    void setBackgroundColor(int color) { content.setBackgroundColor(color); }
    void setNoticeType(int type) {
        if (isShowing()) return;
        setBackgroundColor(context.getColor(type == OfdSlideNotice.NOTICE_TYPE_FAILURE
                ? R.color.ofd_notice_failure : R.color.ofd_notice_success));
    }
    void setCustomView(View view) {
        if (view == custom) return;
        if (view != null && view.getParent() != null) throw new IllegalArgumentException("Custom notice content must be unattached");
        if (custom != null) slidingContent.removeView(custom);
        custom = view;
        content.setVisibility(view == null ? View.VISIBLE : View.GONE);
        if (view != null) slidingContent.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        updatePosition();
    }
    boolean isShowing() { return panel.getParent() != null && !hiding; }

    void show(Activity owner) {
        if (owner.isFinishing() || owner.isDestroyed() || panel.getParent() != null) return;
        activity = owner;
        host = (FrameLayout) owner.getWindow().getDecorView();
        hiding = false;
        receivedInsets = false;
        adaptBottomMargin = false;
        slidingContent.setTranslationY(0);
        host.addView(panel, new FrameLayout.LayoutParams(width, height, gravity));
        updatePosition();
        host.getViewTreeObserver().addOnGlobalLayoutListener(positionListener);
        host.getViewTreeObserver().addOnScrollChangedListener(scrollListener);
        if (animate) panel.getViewTreeObserver().addOnPreDrawListener(enterListener);
        panel.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
    }

    private final ViewTreeObserver.OnGlobalLayoutListener positionListener = this::updatePosition;
    private final ViewTreeObserver.OnScrollChangedListener scrollListener = this::updatePosition;
    private final ViewTreeObserver.OnPreDrawListener enterListener = new ViewTreeObserver.OnPreDrawListener() {
        @Override public boolean onPreDraw() {
            panel.getViewTreeObserver().removeOnPreDrawListener(this);
            if (hiding) return true;
            slidingContent.setTranslationY(slideDistance());
            slidingContent.animate().translationY(0).setDuration(OfdSlideNotice.SHOW_ANIMATION_DURATION)
                    .setInterpolator(new PathInterpolator(0.2f, 0.46f, 0.1f, 1f)).start();
            return false;
        }
    };

    void updatePosition() {
        if (host == null || panel.getParent() == null) return;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) panel.getLayoutParams();
        WindowInsets insets = host.getRootWindowInsets();
        int status = insets == null ? 0 : insets.getSystemWindowInsetTop();
        int navigation = insets == null ? 0 : insets.getSystemWindowInsetBottom();
        int padding = dimen(R.dimen.ofd_notice_padding);
        boolean fromTop = slideType == OfdSlideNotice.SLIDE_TYPE_FROM_TOP
                || (slideType == 0 && (gravity & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.TOP);
        boolean statusBarMode = statusBarModeExplicit ? overlaidByStatusBar : fromTop && yOffset < status;
        int coveredStatus = statusBarMode ? status : 0;
        if (content.getPaddingTop() != padding + coveredStatus)
            content.setPadding(padding, padding + coveredStatus, padding, padding);
        int minimumHeight = dimen(statusBarMode ? R.dimen.ofd_notice_min_height_no_title : R.dimen.ofd_notice_min_height) + coveredStatus;
        if (content.getMinimumHeight() != minimumHeight) content.setMinimumHeight(minimumHeight);
        // With legacy translucent system bars the panel starts at the decor edge.
        // Its content already reserves the status bar. Keep the separate margin on
        // Android 11+ and for custom content, which has no internal inset.
        boolean atDecorTop = statusBarMode && custom == null && !belowActionBar
                && (gravity & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.TOP
                && drawsBehindLegacyStatusBar();
        int y = yOffset + (atDecorTop ? 0 : status);
        if (belowActionBar) {
            TypedValue actionBarSize = new TypedValue();
            if (context.getTheme().resolveAttribute(androidx.appcompat.R.attr.actionBarSize, actionBarSize, true))
                y += TypedValue.complexToDimensionPixelSize(actionBarSize.data, context.getResources().getDisplayMetrics());
        }
        int bottom = navigation + yOffset;
        if (adaptBottomMargin && yOffset == 0) bottom += dimen(navigation == 0
                ? R.dimen.ofd_notice_bottom_margin : R.dimen.ofd_notice_bottom_margin_navigation);
        if (anchor != null && anchor.isAttachedToWindow() && anchor.isShown()
                && anchor.getRootView() == host.getRootView()) {
            int[] anchorPosition = new int[2];
            int[] hostPosition = new int[2];
            anchor.getLocationInWindow(anchorPosition);
            host.getLocationInWindow(hostPosition);
            // FrameLayout subtracts both margins before measuring a wrap-content child.
            // Reserve the anchor on the placement side and just the opposite system inset.
            int anchorTop = anchorPosition[1] - hostPosition[1];
            if ((gravity & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.BOTTOM) {
                y = status;
                bottom = host.getHeight() - anchorTop + yOffset;
            } else {
                y = anchorTop + anchor.getHeight() + yOffset;
                bottom = navigation;
            }
        }
        if (params.width == width && params.height == height && params.gravity == gravity
                && params.leftMargin == left && params.topMargin == y && params.bottomMargin == bottom) return;
        params.width = width;
        params.height = height;
        params.gravity = gravity;
        params.leftMargin = left;
        params.topMargin = y;
        params.bottomMargin = bottom;
        panel.setLayoutParams(params);
    }

    private boolean drawsBehindLegacyStatusBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return false;
        Window window = activity.getWindow();
        return (window.getAttributes().flags & WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS) != 0
                || Color.alpha(window.getStatusBarColor()) < 255;
    }

    void hide(boolean immediate, Runnable complete) {
        if (hideComplete != null) {
            Runnable previous = hideComplete;
            hideComplete = null;
            slidingContent.animate().withEndAction(null).cancel();
            detach();
            previous.run();
        }
        if (panel.getParent() == null) { complete.run(); return; }
        hiding = true;
        slidingContent.animate().withEndAction(null).cancel();
        if (immediate || !animate) { detach(); complete.run(); return; }
        hideComplete = complete;
        slidingContent.animate().translationY(slideDistance())
                .setInterpolator(new PathInterpolator(0.33f, 0.061f, 0.24f, 1f))
                .setDuration(OfdSlideNotice.SHOW_ANIMATION_DURATION).withEndAction(() -> {
                    Runnable done = hideComplete;
                    hideComplete = null;
                    detach();
                    if (done != null) done.run();
                }).start();
    }
    private float slideDistance() {
        boolean bottom = slideType == OfdSlideNotice.SLIDE_TYPE_FROM_BOTTOM
                || (slideType == 0 && (gravity & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.BOTTOM);
        return (bottom ? 1 : -1) * panel.getHeight();
    }
    private void detach() {
        if (host != null && host.getViewTreeObserver().isAlive()) {
            host.getViewTreeObserver().removeOnGlobalLayoutListener(positionListener);
            host.getViewTreeObserver().removeOnScrollChangedListener(scrollListener);
        }
        if (panel.getViewTreeObserver().isAlive()) panel.getViewTreeObserver().removeOnPreDrawListener(enterListener);
        if (panel.getParent() instanceof ViewGroup) ((ViewGroup) panel.getParent()).removeView(panel);
        activity = null;
        host = null;
        hiding = false;
    }
    private int dimen(int id) { return context.getResources().getDimensionPixelSize(id); }
}
