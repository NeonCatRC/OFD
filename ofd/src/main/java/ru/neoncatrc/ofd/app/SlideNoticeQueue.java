package ru.neoncatrc.ofd.app;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Objects;

final class SlideNoticeQueue {
    interface Callback {
        void show();
        void hide(boolean immediate, Runnable complete);
    }

    interface Clock {
        void execute(Runnable task);
        void postDelayed(Runnable task, long delayMillis);
        void remove(Runnable task);
    }

    private static final class Entry {
        String text;
        final Callback callback;
        final Object host;
        int duration;
        Runnable timeout;
        int generation;
        boolean dismissing;

        Entry(String text, Callback callback, int duration, Object host) {
            this.text = text;
            this.callback = callback;
            this.duration = duration;
            this.host = host;
        }
    }

    private final Clock clock;
    private final ArrayList<Entry> waiting = new ArrayList<>();
    private final ArrayList<Entry> direct = new ArrayList<>();
    private final ArrayList<Entry> outgoing = new ArrayList<>();
    private final ArrayDeque<Runnable> operations = new ArrayDeque<>();
    private Entry visible;
    private boolean draining;

    SlideNoticeQueue(Clock clock) { this.clock = clock; }

    void enqueue(CharSequence text, Callback callback, int duration, Object host) {
        String snapshot = text == null ? null : text.toString();
        dispatch(() -> {
            for (Entry entry : new ArrayList<>(direct)) {
                if (entry.callback == callback) dismissDirect(entry, true);
            }
            finishOutgoing(callback);
            if (visible != null && visible.callback == callback) {
                visible.text = snapshot;
                visible.duration = duration;
                schedule(visible);
                return;
            }
            for (Entry entry : waiting) {
                if (entry.callback == callback) {
                    entry.text = snapshot;
                    entry.duration = duration;
                    return;
                }
            }
            Entry tail = waiting.isEmpty() ? visible : waiting.get(waiting.size() - 1);
            if (tail != null && Objects.equals(tail.text, snapshot)) {
                if (tail == visible) schedule(tail);
                return;
            }
            waiting.add(new Entry(snapshot, callback, duration, host));
            advance();
        });
    }

    void showDirect(Callback callback, Object host) {
        dispatch(() -> {
            for (Entry entry : new ArrayList<>(direct)) {
                if (entry.callback != callback) continue;
                if (!entry.dismissing) return;
                dismissDirect(entry, true);
            }
            waiting.removeIf(entry -> entry.callback == callback);
            if (visible != null && visible.callback == callback) dismiss(true);
            finishOutgoing(callback);
            Entry entry = new Entry(null, callback, 0, host);
            direct.add(entry);
            try {
                callback.show();
            } catch (RuntimeException failure) {
                dismissDirect(entry, true);
            }
        });
    }

    private void dismissDirect(Entry entry, boolean immediate) {
        if (entry.dismissing && !immediate) return;
        entry.dismissing = true;
        if (immediate) direct.remove(entry);
        hide(entry, immediate, () -> clock.execute(() -> dispatch(() -> direct.remove(entry))));
    }

    void cancel(Callback callback, boolean immediate) {
        dispatch(() -> {
            for (Entry entry : new ArrayList<>(direct)) {
                if (entry.callback == callback) dismissDirect(entry, immediate);
            }
            waiting.removeIf(entry -> entry.callback == callback);
            if (visible != null && visible.callback == callback) dismiss(immediate);
            if (immediate) finishOutgoing(callback);
        });
    }

    void clearHost(Object host) {
        dispatch(() -> clearMatching(host, false));
    }

    void clearActivityNotices() {
        dispatch(() -> clearMatching(null, true));
    }

    private void clearMatching(Object host, boolean allActivities) {
        for (Entry entry : new ArrayList<>(direct)) {
            if (matches(entry, host, allActivities)) dismissDirect(entry, true);
        }
        waiting.removeIf(entry -> matches(entry, host, allActivities));
        for (Entry entry : new ArrayList<>(outgoing)) {
            if (matches(entry, host, allActivities)) finishOutgoing(entry);
        }
        if (visible != null && matches(visible, host, allActivities)) dismiss(true);
        advance();
    }

    private boolean matches(Entry entry, Object host, boolean allActivities) {
        return allActivities ? entry.host != null : entry.host == host;
    }

    private void schedule(Entry entry) {
        int generation = ++entry.generation;
        if (entry.timeout != null) clock.remove(entry.timeout);
        entry.timeout = null;
        Runnable timeout = () -> dispatch(() -> {
            if (visible == entry && entry.generation == generation) dismiss(false);
        });
        entry.timeout = timeout;
        clock.postDelayed(timeout, entry.duration == 1 ? 3500 : 2000);
    }

    private void advance() {
        while (visible == null && !waiting.isEmpty()) {
            Entry next = waiting.remove(0);
            visible = next;
            try {
                next.callback.show();
                schedule(next);
            } catch (RuntimeException failure) {
                visible = null;
                hide(next, true, () -> {});
            }
        }
    }

    private void dismiss(boolean immediate) {
        Entry entry = visible;
        visible = null;
        if (!immediate) outgoing.add(entry);
        if (entry.timeout != null) clock.remove(entry.timeout);
        hide(entry, immediate, () -> clock.execute(() -> dispatch(() -> outgoing.remove(entry))));
        advance();
    }

    private void finishOutgoing(Callback callback) {
        for (Entry entry : new ArrayList<>(outgoing)) {
            if (entry.callback == callback) finishOutgoing(entry);
        }
    }

    private void finishOutgoing(Entry entry) {
        outgoing.remove(entry);
        hide(entry, true, () -> {});
    }

    private void hide(Entry entry, boolean immediate, Runnable complete) {
        try {
            entry.callback.hide(immediate, complete);
        } catch (RuntimeException failure) {
            complete.run();
        }
    }

    private void dispatch(Runnable action) {
        operations.add(action);
        if (draining) return;
        draining = true;
        try {
            while (!operations.isEmpty()) operations.remove().run();
        } finally {
            draining = false;
        }
    }
}
