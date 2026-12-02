package ru.neoncatrc.ofd.app;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Toast;

/** An Activity-owned transient notice. All operations must run on the UI thread. */
public final class OfdSlideNotice {
    public static final int LENGTH_SHORT = 0;
    public static final int LENGTH_LONG = 1;
    public static final int NOTICE_TYPE_FAILURE = 0;
    public static final int NOTICE_TYPE_SUCCESS = 1;
    public static final int SLIDE_TYPE_FROM_TOP = 1;
    public static final int SLIDE_TYPE_FROM_BOTTOM = 2;
    public static final int SHOW_ANIMATION_DURATION = 320;

    public interface OnClickNoticeListener { void onClick(OfdSlideNotice notice); }

    private final Context context;
    private final OfdNoticeSurface surface;
    private final OfdSlideNoticeManager manager = OfdSlideNoticeManager.getInstance();
    private Toast toast;
    private CharSequence text = "";
    private int duration = LENGTH_SHORT;
    private OnClickNoticeListener clickListener;
    private final OfdSlideNoticeManager.NoticeCallBack callback = new OfdSlideNoticeManager.NoticeCallBack() {
        @Override public void show() { surface.show(activity()); }
        @Override public void hide() { surface.hide(true, () -> {}); }
        @Override public void hide(boolean immediate, Runnable complete) { surface.hide(immediate, complete); }
    };

    public OfdSlideNotice(Context context) {
        this.context = context;
        surface = new OfdNoticeSurface(context);
        surface.setClickAction(() -> {
            if (clickListener != null) clickListener.onClick(this);
        });
        surface.setInteractive(false);
    }

    /** Creates the ordinary Android Toast variant, as does makeNotice. */
    public OfdSlideNotice(Context context, CharSequence text, int duration) {
        this(context);
        setText(text);
        setDuration(duration);
        toast = Toast.makeText(context, text, duration);
    }

    public static OfdSlideNotice makeNotice(Context context, CharSequence text) {
        return makeNotice(context, text, NOTICE_TYPE_SUCCESS, LENGTH_SHORT);
    }
    public static OfdSlideNotice makeNotice(Context context, CharSequence text, int type) {
        return makeNotice(context, text, type, LENGTH_SHORT);
    }
    public static OfdSlideNotice makeNotice(Context context, CharSequence text, int type, int duration) {
        return new OfdSlideNotice(context, text, duration);
    }
    public static OfdSlideNotice makeSlideNotice(Context context, CharSequence text) {
        return makeSlideNotice(context, text, NOTICE_TYPE_SUCCESS, LENGTH_SHORT);
    }
    public static OfdSlideNotice makeSlideNotice(Context context, CharSequence text, int type) {
        return makeSlideNotice(context, text, type, LENGTH_SHORT);
    }
    public static OfdSlideNotice makeSlideNotice(Context context, CharSequence text, int type, int duration) {
        OfdSlideNotice notice = new OfdSlideNotice(context);
        notice.setText(text);
        notice.setNoticeType(type);
        notice.setDuration(duration);
        return notice;
    }

    public void show() { checkThread(); if (toast != null) toast.show(); else showNotice(); }
    public void showNotice() { showNotice(false); }
    /** Persistent notices still belong to the Activity and disappear when it stops. */
    public void showNotice(boolean persistent) {
        checkThread();
        if (persistent) manager.showNoticeInActivity(callback, activity());
        else manager.enqueueNoticeInActivity(text, callback, duration, activity());
    }
    public void slideToShow() { showNotice(); }
    public void slideToShow(boolean persistent) { showNotice(persistent); }
    public void cancel() { checkThread(); if (toast != null) toast.cancel(); cancelNotice(); }
    public void cancelNotice() { checkThread(); manager.cancelNotice(callback); }
    public void slideToCancel() { cancelNotice(); }
    public void cancelWithoutAnim() { checkThread(); if (toast != null) toast.cancel(); manager.cancelNotice(callback, true); }
    public void finish() { cancel(); }
    public boolean isShowing() { return surface.isShowing(); }
    public int getDuration() { return duration; }
    public void setDuration(int value) {
        checkThread();
        duration = value;
        if (toast != null) toast.setDuration(value);
    }
    public void setText(CharSequence value) {
        checkThread(); text = value == null ? "" : value; surface.setText(text);
        if (toast != null) toast.setText(text);
    }
    public void setCustomView(View view) { checkThread(); surface.setCustomView(view); }
    /** Optional application icon; the reference's icon composition uses custom content. */
    public void setIcon(Drawable icon) { checkThread(); surface.setIcon(icon); }
    public void setOnClickNoticeListener(OnClickNoticeListener listener) {
        checkThread(); clickListener = listener; surface.setInteractive(listener != null);
    }
    public void setNoticeType(int type) { checkThread(); surface.setNoticeType(type); }
    public void setNoticeBackgroundColor(int color) { checkThread(); surface.setBackgroundColor(color); }
    public void setAnchorView(View anchor) { checkThread(); surface.anchor = anchor; surface.updatePosition(); }
    public void setGravity(int gravity) { checkThread(); surface.gravity = gravity; surface.updatePosition(); }
    public void setTop(int top) { setYOffset(top); }
    public void setLeft(int left) { checkThread(); surface.left = left; surface.updatePosition(); }
    public void setYOffset(int offset) { checkThread(); surface.yOffset = offset; surface.updatePosition(); }
    public void setWidth(int width) { checkThread(); surface.width = width; surface.updatePosition(); }
    public void setHeight(int height) { checkThread(); surface.height = height; surface.updatePosition(); }
    public void setBelowDefaultActionBar(boolean below) {
        checkThread(); surface.belowActionBar = below;
        if (below) surface.gravity = Gravity.TOP;
        surface.updatePosition();
    }
    public void setActionBarToTop(boolean below) { setBelowDefaultActionBar(below); }
    public void setBeginColor(int color) { setNoticeBackgroundColor(color); }
    public void setEndColor(int color) { setNoticeBackgroundColor(color); }
    public void setIsOverlaidByStatusBar(boolean overlaid) {
        checkThread(); surface.overlaidByStatusBar = overlaid; surface.statusBarModeExplicit = true;
        if (overlaid) surface.gravity = Gravity.TOP;
        surface.updatePosition();
    }
    public void setNoTitleBarStyle(boolean overlaid) { setIsOverlaidByStatusBar(overlaid); }
    public void setSlideType(int type) {
        checkThread();
        if (type != SLIDE_TYPE_FROM_TOP && type != SLIDE_TYPE_FROM_BOTTOM) throw new IllegalArgumentException("Unknown slide type");
        surface.slideType = type;
    }
    public void setSlideAnimEnable(boolean enabled) { checkThread(); surface.animate = enabled; }
    public void resetSlideFrom() { setYOffset(0); }

    private Activity activity() {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) return (Activity) current;
            Context next = ((ContextWrapper) current).getBaseContext();
            if (next == current) break;
            current = next;
        }
        throw new IllegalArgumentException("Slide notices require an Activity context");
    }
    private static void checkThread() {
        if (Looper.myLooper() != Looper.getMainLooper()) throw new IllegalStateException("Use slide notices on the main thread");
    }
}
