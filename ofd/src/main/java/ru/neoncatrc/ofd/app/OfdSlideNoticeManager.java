package ru.neoncatrc.ofd.app;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.WeakHashMap;

/** Application-wide FIFO for slide notices. Callbacks always run on the main thread. */
public final class OfdSlideNoticeManager {
    public interface NoticeCallBack extends SlideNoticeQueue.Callback {
        void show();
        void hide();

        /** Complete after detaching the notice; immediate hides must detach synchronously. */
        default void hide(boolean immediate, Runnable complete) {
            hide();
            complete.run();
        }
    }

    private static final class Holder {
        static final OfdSlideNoticeManager INSTANCE = new OfdSlideNoticeManager();
    }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SlideNoticeQueue queue = new SlideNoticeQueue(new SlideNoticeQueue.Clock() {
        @Override public void execute(Runnable task) { onMain(task); }
        @Override public void postDelayed(Runnable task, long delayMillis) {
            handler.postDelayed(task, delayMillis);
        }
        @Override public void remove(Runnable task) { handler.removeCallbacks(task); }
    });
    private final WeakHashMap<Activity, Boolean> stopped = new WeakHashMap<>();
    private WeakReference<Activity> currentActivity = new WeakReference<>(null);
    private Application application;
    private final ArrayDeque<Runnable> operations = new ArrayDeque<>();
    private boolean draining;

    public static OfdSlideNoticeManager getInstance() { return Holder.INSTANCE; }

    private OfdSlideNoticeManager() {}

    public void enqueueNotice(CharSequence message, NoticeCallBack callback, int duration) {
        if (callback == null) return;
        String snapshot = message == null ? null : message.toString();
        onMain(() -> queue.enqueue(snapshot, callback, duration, null));
    }

    public void enqueueNoticeInActivity(CharSequence message, NoticeCallBack callback,
                                        int duration, Activity activity) {
        if (callback == null || activity == null) return;
        String snapshot = message == null ? null : message.toString();
        onMain(() -> {
            if (prepareHost(activity)) queue.enqueue(snapshot, callback, duration, activity);
        });
    }

    public void showNoticeInActivity(NoticeCallBack callback, Activity activity) {
        if (callback == null || activity == null) return;
        onMain(() -> {
            if (prepareHost(activity)) queue.showDirect(callback, activity);
        });
    }

    private boolean prepareHost(Activity activity) {
        observe(activity.getApplication());
        if (activity.isFinishing() || activity.isDestroyed() || stopped.containsKey(activity)) return false;
        if (currentActivity.get() != activity) {
            currentActivity = new WeakReference<>(activity);
            queue.clearActivityNotices();
        }
        return true;
    }

    public void cancelNotice(NoticeCallBack callback) { cancelNotice(callback, false); }

    public void cancelNotice(NoticeCallBack callback, boolean immediate) {
        if (callback != null) onMain(() -> queue.cancel(callback, immediate));
    }

    private void onMain(Runnable action) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post(() -> onMain(action));
            return;
        }
        operations.add(action);
        if (draining) return;
        draining = true;
        try {
            while (!operations.isEmpty()) operations.remove().run();
        } finally {
            draining = false;
        }
    }

    private void observe(Application hostApplication) {
        if (application == hostApplication) return;
        if (application != null) application.unregisterActivityLifecycleCallbacks(lifecycle);
        application = hostApplication;
        application.registerActivityLifecycleCallbacks(lifecycle);
    }

    private final Application.ActivityLifecycleCallbacks lifecycle = new Application.ActivityLifecycleCallbacks() {
        @Override public void onActivityCreated(Activity activity, Bundle state) {}
        @Override public void onActivityStarted(Activity activity) { stopped.remove(activity); }
        @Override public void onActivityResumed(Activity activity) {}
        @Override public void onActivityPaused(Activity activity) {}
        @Override public void onActivityStopped(Activity activity) { release(activity); }
        @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
        @Override public void onActivityDestroyed(Activity activity) { release(activity); }
    };

    private void release(Activity activity) {
        onMain(() -> {
            stopped.put(activity, Boolean.TRUE);
            if (currentActivity.get() == activity) currentActivity.clear();
            queue.clearHost(activity);
        });
    }
}
