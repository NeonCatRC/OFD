package ru.neoncatrc.ofd.playground;

import android.animation.ValueAnimator;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.ColorDrawable;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.shadows.ShadowValueAnimator;
import org.robolectric.util.ReflectionHelpers;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.app.OfdLoadingDialog;
import ru.neoncatrc.ofd.widget.OfdButton;
import ru.neoncatrc.ofd.widget.OfdEmptyView;
import ru.neoncatrc.ofd.widget.OfdLoadingDots;
import ru.neoncatrc.ofd.widget.OfdLoadingView;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class MotionLifecycleTest {
    private float originalScale;

    @Before public void configureFrames() throws ClassNotFoundException {
        // DynamicAnimation 1.0 caches a Choreographer per thread. Robolectric resets
        // the frame queue between tests but reuses the thread and this AndroidX cache.
        ThreadLocal<?> springClock = ReflectionHelpers.getStaticField(
                Class.forName("androidx.dynamicanimation.animation.AnimationHandler"), "sAnimatorHandler");
        springClock.remove();
        originalScale = ValueAnimator.getDurationScale();
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
    }

    @After public void restoreMotion() {
        DurationScale.set(originalScale);
    }

    @Test public void manualStopSurvivesParentVisibilityAndIndicatorsRestartAfterReattachment() {
        try (ActivityController<MainActivity> host = open()) {
            LinearLayout parent = new LinearLayout(host.get());
            OfdLoadingView ring = new OfdLoadingView(host.get());
            OfdLoadingDots dots = new OfdLoadingDots(host.get());
            parent.addView(ring);
            parent.addView(dots);
            host.get().setContentView(parent);
            sendWindowVisibility(ring, dots);
            idle(300);
            assertTrue(ring.isAnimating());
            assertTrue(dots.isAnimating());
            assertTrue(ring.getSweepAngle() < 0);
            ring.stopAnimator();
            dots.stopAnimator();
            float angle = ring.getStartAngle();
            parent.setVisibility(View.GONE);
            sendWindowVisibility(ring, dots);
            parent.setVisibility(View.VISIBLE);
            sendWindowVisibility(ring, dots);
            idle(1100);
            assertFalse(ring.isAnimating());
            assertFalse(dots.isAnimating());
            assertEquals(angle, ring.getStartAngle(), 0f);
            ring.startAnimator();
            dots.startAnimator();
            idle(100);
            assertTrue(ring.isAnimating());
            assertTrue(dots.isAnimating());
            parent.removeAllViews();
            idle(1100);
            assertFalse(ring.isAnimating());
            assertFalse(dots.isAnimating());
            parent.addView(ring);
            parent.addView(dots);
            sendWindowVisibility(ring, dots);
            idle(100);
            assertTrue(ring.isAnimating());
            assertTrue(dots.isAnimating());
        }
    }

    @Test public void loadingDialogStopsDotsOnHideAndDismissAndHonorsBothCancellationPaths() {
        try (ActivityController<MainActivity> host = open()) {
            AtomicInteger canceled = new AtomicInteger();
            OfdLoadingDialog dialog = OfdLoadingDialog.show(host.get(), "Loading", false,
                    ignored -> canceled.incrementAndGet());
            idle(100);
            OfdLoadingDots dots = dialog.findViewById(R.id.ofd_loading_dots);
            TextView label = dialog.findViewById(R.id.ofd_loading_message);
            sendWindowVisibility(dots);
            assertTrue(dots.isAnimating());
            dialog.setLoadingAnimationVisible(false);
            dialog.setMessage("Almost there");
            assertEquals(View.GONE, dots.getVisibility());
            sendWindowVisibility(dots);
            idle(100);
            assertFalse(dots.isAnimating());
            assertEquals("Almost there", label.getText().toString());
            dialog.setLoadingAnimationVisible(true);
            sendWindowVisibility(dots);
            dialog.setMessage(null);
            dialog.onBackPressed();
            idle(100);
            assertTrue(dialog.isShowing());
            assertTrue(dots.isAnimating());
            assertEquals(View.GONE, label.getVisibility());
            dialog.setCancelable(true);
            dialog.onBackPressed();
            idle(1100);
            assertFalse(dialog.isShowing());
            assertFalse(dots.isAnimating());
            assertEquals(1, canceled.get());
            dialog.show();
            idle(100);
            sendWindowVisibility(dots);
            assertTrue(dots.isAnimating());
            MotionEvent outside = MotionEvent.obtain(0, 0, MotionEvent.ACTION_OUTSIDE, -100, -100, 0);
            dialog.onTouchEvent(outside);
            outside.recycle();
            idle(100);
            assertFalse(dialog.isShowing());
            assertFalse(dots.isAnimating());
            assertEquals(2, canceled.get());
        }
    }

    @Test public void allowingOutsideCancelAlsoRestoresTheReportedBackBehavior() {
        try (ActivityController<MainActivity> host = open()) {
            OfdLoadingDialog dialog = OfdLoadingDialog.show(host.get(), "Loading", false);
            assertFalse(dialog.isCancelable());
            dialog.setCanceledOnTouchOutside(true);
            dialog.onBackPressed();
            idle(100);
            assertFalse(dialog.isShowing());
            assertTrue(dialog.isCancelable());
        }
    }

    @Test public void emptyStopCancelsPendingEntranceAndCompletesInterruptedText() {
        try (ActivityController<MainActivity> host = open()) {
            OfdEmptyView empty = new OfdEmptyView(host.get());
            empty.setTitle("Empty");
            Picture image = new Picture();
            empty.setImageDrawable(image);
            host.get().setContentView(empty);
            empty.startDelay(300);
            idle(100);
            empty.stop();
            idle(500);
            assertEquals(0, image.starts);
            assertEquals(1f, empty.getTitleView().getAlpha(), 0);
            assertEquals(View.VISIBLE, empty.getImageView().getVisibility());
            empty.start();
            idle(200);
            assertTrue(image.isRunning());
            float alpha = empty.getTitleView().getAlpha();
            assertTrue(alpha > 0 && alpha < 1);
            empty.stop();
            assertFalse(image.isRunning());
            assertEquals(1f, empty.getTitleView().getAlpha(), 0);
            empty.start();
            idle(600);
            assertEquals(2, image.starts);
            assertEquals(1f, empty.getTitleView().getAlpha(), 0);
        }
    }

    @Test public void emptyReleasesItsAnimatingPictureOnHideReplacementAndDetach() {
        try (ActivityController<MainActivity> host = open()) {
            OfdEmptyView empty = new OfdEmptyView(host.get());
            empty.setTitle("Empty");
            Picture image = new Picture();
            empty.setImageDrawable(image);
            host.get().setContentView(empty);
            idle(100);
            assertTrue(image.isRunning());
            empty.setVisibility(View.GONE);
            assertFalse(image.isRunning());
            empty.setVisibility(View.VISIBLE);
            idle(100);
            assertTrue(image.isRunning());
            Picture next = new Picture();
            empty.setImageDrawable(next);
            assertFalse(image.isRunning());
            empty.start();
            idle(100);
            assertTrue(next.isRunning());
            host.get().setContentView(new View(host.get()));
            assertFalse(next.isRunning());
            assertEquals(1f, empty.getTitleView().getAlpha(), 0);
        }
    }

    @Test public void buttonReleasesAfterCancelAndMidGestureDisable() {
        try (ActivityController<MainActivity> host = open()) {
            OfdButton button = new OfdButton(host.get());
            host.get().setContentView(button);
            idle(100);
            touch(button, MotionEvent.ACTION_DOWN);
            idle(350);
            assertTrue(button.getScaleX() < 1);
            touch(button, MotionEvent.ACTION_CANCEL);
            idle(500);
            assertResting(button);
            touch(button, MotionEvent.ACTION_DOWN);
            idle(350);
            button.setEnabled(false);
            touch(button, MotionEvent.ACTION_UP);
            idle(500);
            assertResting(button);
            button.setEnabled(true);
            touch(button, MotionEvent.ACTION_DOWN);
            idle(150);
            button.setPressAnimationEnabled(false);
            idle(500);
            assertResting(button);
            touch(button, MotionEvent.ACTION_UP);
            touch(button, MotionEvent.ACTION_DOWN);
            idle(350);
            assertResting(button);
        }
    }

    @Test public void reducedMotionLeavesStaticIndicatorsAndReadableEmptyText() {
        try (ActivityController<MainActivity> host = open()) {
            DurationScale.set(0);
            assertFalse(ValueAnimator.areAnimatorsEnabled());
            LinearLayout parent = new LinearLayout(host.get());
            parent.setOrientation(LinearLayout.VERTICAL);
            OfdLoadingView ring = new OfdLoadingView(host.get());
            OfdLoadingDots dots = new OfdLoadingDots(host.get());
            OfdEmptyView empty = new OfdEmptyView(host.get());
            empty.setTitle("Empty");
            Picture image = new Picture();
            empty.setImageDrawable(image);
            parent.addView(ring);
            parent.addView(dots);
            parent.addView(empty);
            host.get().setContentView(parent);
            sendWindowVisibility(ring, dots);
            idle(300);
            assertFalse(ring.isAnimating());
            assertEquals(0f, ring.getSweepAngle(), 0);
            assertFalse(dots.isAnimating());
            assertEquals(1f, empty.getTitleView().getAlpha(), 0);
            assertFalse(image.isRunning());
        }
    }

    @Test public void reducedMotionSuppressesButtonSpringWithoutSuppressingClicks() {
        try (ActivityController<MainActivity> host = open()) {
            DurationScale.set(0);
            OfdButton button = new OfdButton(host.get());
            AtomicInteger clicks = new AtomicInteger();
            button.setOnClickListener(v -> clicks.incrementAndGet());
            host.get().setContentView(button);
            idle(100);
            touch(button, MotionEvent.ACTION_DOWN);
            idle(250);
            assertResting(button);
            touch(button, MotionEvent.ACTION_UP);
            idle(100);
            assertEquals(1, clicks.get());
        }
    }

    @Test public void disablingSystemMotionDuringPressResetsBothMovingAndSettledSprings() {
        try (ActivityController<MainActivity> host = open()) {
            OfdButton button = new OfdButton(host.get());
            host.get().setContentView(button);
            idle(100);
            for (int held : new int[]{80, 500}) {
                DurationScale.set(1);
                touch(button, MotionEvent.ACTION_DOWN);
                idle(held);
                assertTrue(button.getScaleX() < 1);
                DurationScale.set(0);
                touch(button, MotionEvent.ACTION_CANCEL);
                assertResting(button);
                idle(500);
                assertResting(button);
            }
        }
    }

    private static void sendWindowVisibility(View... indicators) {
        // Robolectric's window manager does not deliver the initial aggregated visibility.
        // Use the real parent hierarchy to decide which views are shown.
        idle(48);
        for (View view : indicators) {
            assertTrue(view.isAttachedToWindow());
            view.onVisibilityAggregated(view.isShown());
        }
    }

    private static ActivityController<MainActivity> open() {
        ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup().visible();
        // A test runner may globally disable system animation. Exercise the normal path explicitly.
        DurationScale.set(1);
        assertTrue(ValueAnimator.areAnimatorsEnabled());
        return host;
    }

    private static void idle(long ms) {
        // Infinite indicators schedule a new frame at each vsync.
        for (long left = ms; left > 0; left -= 16) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(Math.min(left, 16)));
            shadowOf(Looper.getMainLooper()).idle();
        }
    }

    private static void assertResting(OfdButton button) {
        assertEquals(1f, button.getScaleX(), .001f);
        assertEquals(1f, button.getScaleY(), .001f);
        assertNull(button.getBackground().getColorFilter());
    }

    private static void touch(View view, int action) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, 10, 10, 0);
        view.dispatchTouchEvent(event);
        event.recycle();
    }

    private static final class Picture extends ColorDrawable implements Animatable {
        int starts;
        boolean running;
        @Override public void start() { starts++; running = true; }
        @Override public void stop() { running = false; }
        @Override public boolean isRunning() { return running; }
    }

    private static final class DurationScale extends ShadowValueAnimator {
        static void set(float scale) { setDurationScale(scale); }
    }
}
