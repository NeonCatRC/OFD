package ru.neoncatrc.ofd.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.Test;

public class SlideNoticeQueueTest {
    private final TestClock clock = new TestClock();
    private final SlideNoticeQueue queue = new SlideNoticeQueue(clock);

    @Test public void directNoticeCoexistsWithTimedQueueWithoutExpiring() {
        Notice direct = new Notice();
        queue.showDirect(direct, new Object());
        Notice timed = enqueue("timed", 0, null);
        assertTrue(direct.visible);
        assertTrue(timed.visible);
        clock.advance(2000);
        assertEquals(1, timed.hides);
        clock.advance(60000);
        assertEquals(0, direct.hides);
    }

    @Test public void directExitRemainsTrackedUntilHostRelease() {
        Object host = new Object();
        Notice direct = new Notice();
        queue.showDirect(direct, host);
        queue.cancel(direct, false);
        queue.clearHost(host);
        assertTrue(direct.immediate);
        assertFalse(direct.visible);
    }

    @Test public void directRepeatDuringExitSurvivesObsoleteCompletion() {
        Object host = new Object();
        Notice direct = new Notice();
        queue.showDirect(direct, host);
        queue.showDirect(direct, host);
        assertEquals(1, direct.shows);
        queue.cancel(direct, false);
        Runnable obsoleteCompletion = direct.complete;
        queue.showDirect(direct, host);
        obsoleteCompletion.run();
        assertEquals(2, direct.shows);
        queue.clearHost(host);
        assertFalse(direct.visible);
    }

    @Test public void activitySwitchImmediatelyRemovesEveryDirectNotice() {
        Notice first = new Notice();
        Notice second = new Notice();
        queue.showDirect(first, new Object());
        queue.showDirect(second, new Object());
        queue.clearActivityNotices();
        assertFalse(first.visible);
        assertFalse(second.visible);
    }

    @Test public void timeoutShowsNextAtDeadlineWhilePreviousExitIsIncomplete() {
        Notice first = enqueue("first", 0, null);
        Notice next = enqueue("next", 1, null);
        clock.advance(1999);
        assertFalse(next.visible);
        clock.advance(1);
        assertEquals(1, first.hides);
        assertTrue(next.visible);
        clock.advance(3499);
        assertEquals(0, next.hides);
        first.complete.run();
        clock.advance(1);
        assertEquals(1, next.hides);
    }

    @Test public void repeatedCallbackRefreshesTimeoutWithoutAnotherAppearance() {
        Notice notice = enqueue("one", 0, null);
        clock.advance(1900);
        queue.enqueue("one", notice, 1, null);
        clock.advance(3499);
        assertEquals(0, notice.hides);
        clock.advance(1);
        assertEquals(1, notice.hides);
        assertEquals(1, notice.shows);
    }

    @Test public void consecutiveEqualMessagesAreSuppressedButLaterRepeatsRemain() {
        Notice first = enqueue("same", 0, null);
        Notice duplicate = enqueue("same", 0, null);
        Notice middle = enqueue("other", 0, null);
        Notice repeated = enqueue("same", 0, null);
        queue.cancel(first, true);
        assertTrue(middle.visible);
        queue.cancel(middle, true);
        assertTrue(repeated.visible);
        assertEquals(0, duplicate.shows);
    }

    @Test public void waitingNoticeUsesUpdatedTextWhenComparingTheNextEntry() {
        Notice current = enqueue("current", 0, null);
        Notice waiting = enqueue("A", 0, null);
        queue.enqueue("B", waiting, 0, null);
        Notice duplicate = enqueue("B", 0, null);
        Notice next = enqueue("A", 0, null);
        queue.cancel(current, true);
        assertTrue(waiting.visible);
        queue.cancel(waiting, true);
        assertEquals(0, duplicate.shows);
        assertTrue(next.visible);
    }

    @Test public void cancellingPendingNoticeDoesNotRestartCurrentTimeout() {
        Notice first = enqueue("first", 0, null);
        Notice pending = enqueue("pending", 0, null);
        clock.advance(1500);
        queue.cancel(pending, false);
        clock.advance(500);
        assertEquals(1, first.hides);
        first.complete.run();
        assertEquals(0, pending.shows);
    }

    @Test public void hostReleaseRemovesVisiblePendingAndExitingNotices() {
        Object host = new Object();
        Notice first = enqueue("first", 0, host);
        Notice pending = enqueue("pending", 0, host);
        Notice waiting = enqueue("waiting", 0, host);
        Notice unshown = enqueue("unshown", 0, host);
        Notice other = enqueue("other", 0, new Object());
        queue.cancel(first, false);
        queue.cancel(pending, false);
        Runnable obsoleteCompletion = first.complete;
        queue.clearHost(host);
        assertTrue(first.immediate);
        assertTrue(pending.immediate);
        assertTrue(other.visible);
        obsoleteCompletion.run();
        clock.advance(2000);
        assertEquals(1, other.hides);
        assertFalse(pending.visible);
        assertFalse(waiting.visible);
        assertEquals(0, unshown.shows);
    }

    @Test public void timedRepeatDuringExitSurvivesOldCompletionAndUsesNewDeadline() {
        Object host = new Object();
        Notice notice = enqueue("repeat", 0, host);
        clock.advance(2000);
        Runnable previousCompletion = notice.complete;
        queue.enqueue("repeat", notice, 1, host);
        previousCompletion.run();
        assertEquals(2, notice.shows);
        assertTrue(notice.visible);
        clock.advance(3499);
        assertEquals(2, notice.hides);
        clock.advance(1);
        assertEquals(3, notice.hides);
        queue.clearHost(host);
        assertFalse(notice.visible);
    }

    @Test public void activitySwitchKeepsUnboundNotices() {
        Notice first = enqueue("activity", 0, new Object());
        Notice global = enqueue("global", 0, null);
        Notice pending = enqueue("old host", 0, new Object());
        queue.clearActivityNotices();
        assertTrue(first.immediate);
        assertTrue(global.visible);
        queue.cancel(global, true);
        assertEquals(0, pending.shows);
    }

    @Test public void unknownDurationsUseShortTimeout() {
        for (int duration : new int[]{-1, -2, 2, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            Notice notice = enqueue("unknown duration", duration, null);
            clock.advance(1999);
            assertEquals(0, notice.hides);
            clock.advance(1);
            assertEquals(1, notice.hides);
            notice.complete.run();
        }
    }

    @Test public void reentrantShowCancellationDoesNotLeaveTimerOrBlockQueue() {
        Notice first = new Notice() {
            @Override public void show() {
                super.show();
                queue.cancel(this, true);
            }
        };
        queue.enqueue("first", first, 0, null);
        Notice next = enqueue("next", 1, null);
        clock.advance(2000);
        assertTrue(next.visible);
        assertEquals(0, next.hides);
    }

    @Test public void failingShowOrHideDoesNotStrandFollowingNotices() {
        Notice broken = new Notice() {
            @Override public void show() { throw new IllegalStateException("detached host"); }
            @Override public void hide(boolean immediate, Runnable complete) {
                throw new IllegalStateException("detached host");
            }
        };
        queue.enqueue("broken", broken, 0, null);
        Notice next = enqueue("next", 0, null);
        assertTrue(next.visible);
        queue.cancel(next, true);
        assertFalse(next.visible);
    }

    private Notice enqueue(String text, int duration, Object host) {
        Notice notice = new Notice();
        queue.enqueue(text, notice, duration, host);
        return notice;
    }

    private static class Notice implements SlideNoticeQueue.Callback {
        boolean visible;
        boolean immediate;
        int shows;
        int hides;
        Runnable complete;
        @Override public void show() { visible = true; shows++; }
        @Override public void hide(boolean immediate, Runnable complete) {
            this.immediate = immediate;
            this.complete = complete;
            hides++;
            if (immediate) { visible = false; complete.run(); }
        }
    }

    private static final class TestClock implements SlideNoticeQueue.Clock {
        private record Alarm(Runnable task, long deadline) {}
        private final List<Alarm> alarms = new ArrayList<>();
        private long now;
        @Override public void execute(Runnable task) { task.run(); }
        @Override public void postDelayed(Runnable task, long delayMillis) {
            alarms.add(new Alarm(task, now + delayMillis));
        }
        @Override public void remove(Runnable task) { alarms.removeIf(alarm -> alarm.task == task); }
        void advance(long elapsed) {
            long end = now + elapsed;
            while (true) {
                Alarm next = alarms.stream().min(Comparator.comparingLong(Alarm::deadline)).orElse(null);
                if (next == null || next.deadline > end) break;
                alarms.remove(next);
                now = next.deadline;
                next.task.run();
            }
            now = end;
        }
    }
}
