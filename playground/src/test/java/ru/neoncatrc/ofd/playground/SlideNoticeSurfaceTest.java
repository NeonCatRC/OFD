package ru.neoncatrc.ofd.playground;

import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.core.graphics.Insets;
import androidx.core.view.WindowInsetsCompat;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowToast;
import org.robolectric.shadows.ShadowView;
import java.time.Duration;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.app.OfdSlideNotice;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp")
public class SlideNoticeSurfaceTest {
    // Give both platform versions the same nonzero inset, independently of the
    // default simulated display. A zero inset masks duplicate top margins.
    @Implements(View.class)
    public static class InsetView extends ShadowView {
        static final int STATUS = 96;

        // DecorView uses ShadowViewGroup. A static implementation also covers
        // views whose concrete Robolectric shadow differs from this one.
        @Implementation
        protected static WindowInsets getRootWindowInsets() {
            return new WindowInsetsCompat.Builder()
                    .setSystemWindowInsets(Insets.of(0, STATUS, 0, 0))
                    .build().toWindowInsets();
        }
    }

    @Test
    @Config(sdk = {26, 36}, qualifiers = "w360dp-h744dp-xxhdpi", shadows = InsetView.class)
    public void topNoticeReservesTheStatusBarInsideLegacyTranslucentWindows() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            Window window = host.get().getWindow();
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            window.setStatusBarColor(Color.TRANSPARENT);
            View decor = window.getDecorView();
            assertEquals(InsetView.STATUS, decor.getRootWindowInsets().getSystemWindowInsetTop());
            OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(host.get(), "Saved");
            notice.setSlideType(OfdSlideNotice.SLIDE_TYPE_FROM_TOP);
            notice.setGravity(Gravity.TOP);
            notice.showNotice(true);
            layout(decor);
            View panel = decor.findViewById(R.id.ofd_notice_view);
            View text = panel.findViewById(R.id.ofd_notice_text);
            View row = (View) text.getParent();
            int padding = host.get().getResources().getDimensionPixelSize(R.dimen.ofd_notice_padding);
            int height = host.get().getResources().getDimensionPixelSize(R.dimen.ofd_notice_min_height_no_title);
            int top = Build.VERSION.SDK_INT < 30 ? 0 : InsetView.STATUS;
            assertEquals(top, panel.getTop());
            assertEquals(top + InsetView.STATUS + height, panel.getBottom());
            assertEquals(InsetView.STATUS + padding, row.getPaddingTop());
            assertTrue(text.getTop() >= InsetView.STATUS);
            decor.getViewTreeObserver().dispatchOnGlobalLayout();
            layout(decor);
            assertEquals(top + InsetView.STATUS + height, panel.getBottom());

            // A custom view and an explicit opt-out have no inset of their own.
            notice.setYOffset(4);
            notice.setCustomView(new TextView(host.get()));
            layout(decor);
            assertEquals(InsetView.STATUS + 4, panel.getTop());
            notice.setCustomView(null);
            layout(decor);
            assertEquals(top + 4, panel.getTop());
            notice.setIsOverlaidByStatusBar(false);
            layout(decor);
            assertEquals(InsetView.STATUS + 4, panel.getTop());
            assertEquals(padding, row.getPaddingTop());
            notice.cancelWithoutAnim();
        }
    }

    @Test public void animatedNoticeClipsEntranceToItsFixedBoundsAndDetachesAfterExit() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(host.get(), "Animated");
            notice.setGravity(Gravity.BOTTOM);
            notice.setYOffset(100);
            notice.setSlideAnimEnable(true);
            notice.showNotice(true);
            View decor = host.get().getWindow().getDecorView();
            decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, 400, 800);
            View panel = decor.findViewById(R.id.ofd_notice_view);
            panel.getViewTreeObserver().dispatchOnPreDraw();
            View text = panel.findViewById(R.id.ofd_notice_text);
            assertEquals(0f, panel.getTranslationY(), 0.01f);
            assertFalse(text.getGlobalVisibleRect(new Rect()));
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
            assertTrue(text.getGlobalVisibleRect(new Rect()));
            notice.cancelNotice();
            assertNotNull(panel.getParent());
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400));
            assertNull(panel.getParent());
        }
    }

    @Test public void directNoticeDoesNotBlockTimedNoticeAndHostStopRemovesBoth() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice direct = OfdSlideNotice.makeSlideNotice(host.get(), "Direct");
            direct.setGravity(Gravity.TOP);
            direct.showNotice(true);
            OfdSlideNotice timed = OfdSlideNotice.makeSlideNotice(host.get(), "Timed");
            timed.showNotice();
            assertTrue(direct.isShowing());
            assertTrue(timed.isShowing());
            host.pause().stop();
            assertFalse(direct.isShowing());
            assertFalse(timed.isShowing());
            assertNull(host.get().getWindow().getDecorView().findViewById(R.id.ofd_notice_view));
        }
    }

    @Test public void attachedNoticeRendersAndUpdatesTextThenDetachesOnCancel() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(host.get(), "First", 2);
            notice.showNotice(true);
            TextView text = host.get().getWindow().getDecorView().findViewById(R.id.ofd_notice_text);
            assertEquals("First", text.getText().toString());
            View content = (View) text.getParent();
            int successColor = host.get().getColor(R.color.ofd_notice_success);
            assertEquals(successColor, ((ColorDrawable) content.getBackground()).getColor());
            notice.setNoticeType(OfdSlideNotice.NOTICE_TYPE_FAILURE);
            assertEquals(successColor, ((ColorDrawable) content.getBackground()).getColor());
            notice.setText("Updated");
            assertEquals("Updated", text.getText().toString());
            assertEquals(Color.WHITE, text.getCurrentTextColor());
            assertTrue(notice.isShowing());
            notice.cancelWithoutAnim();
            assertNull(host.get().getWindow().getDecorView().findViewById(R.id.ofd_notice_view));
        }
    }

    @Test public void customActionReplacesTextAndCancelsTheVisibleNotice() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(host.get(), "Hidden text");
            TextView action = new TextView(host.get());
            action.setText("Undo");
            action.setBackground(new ColorDrawable(Color.MAGENTA));
            action.setOnClickListener(view -> notice.cancelWithoutAnim());
            notice.setCustomView(action);
            notice.showNotice(true);
            assertTrue(action.isShown());
            TextView standard = host.get().getWindow().getDecorView().findViewById(R.id.ofd_notice_text);
            assertFalse(standard.isShown());
            assertEquals(Color.MAGENTA, ((ColorDrawable) action.getBackground()).getColor());
            action.performClick();
            assertFalse(notice.isShowing());
            assertFalse(action.isShown());
        }
    }

    @Test public void noticeClickDeliversTheInstanceWithoutImplicitDismissal() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(host.get(), "Open");
            OfdSlideNotice[] clicked = new OfdSlideNotice[1];
            notice.setOnClickNoticeListener(value -> clicked[0] = value);
            notice.showNotice(true);
            host.get().getWindow().getDecorView().findViewById(R.id.ofd_notice_view).performClick();
            assertSame(notice, clicked[0]);
            assertTrue(notice.isShowing());
            notice.cancelWithoutAnim();
        }
    }

    @Test public void repeatedNoticeUsesUpdatedTextForDeduplication() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice first = OfdSlideNotice.makeSlideNotice(host.get(), "A");
            first.showNotice();
            first.setText("B");
            first.showNotice();
            OfdSlideNotice duplicate = OfdSlideNotice.makeSlideNotice(host.get(), "B");
            duplicate.showNotice();
            OfdSlideNotice next = OfdSlideNotice.makeSlideNotice(host.get(), "A");
            next.showNotice();
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2100));
            assertFalse(first.isShowing());
            assertFalse(duplicate.isShowing());
            assertTrue(next.isShowing());
        }
    }

    @Test public void anchoredNoticeStaysVisibleAboveAndBelowWhileScrollingAndAfterDetach() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            FrameLayout container = new FrameLayout(host.get());
            View anchor = new View(host.get());
            FrameLayout.LayoutParams anchorParams = new FrameLayout.LayoutParams(120, 40);
            anchorParams.topMargin = 300;
            container.addView(anchor, anchorParams);
            host.get().setContentView(container);
            View decor = host.get().getWindow().getDecorView();
            layout(decor);
            OfdSlideNotice notice = OfdSlideNotice.makeSlideNotice(host.get(), "Anchored");
            notice.setGravity(Gravity.TOP | Gravity.LEFT);
            notice.setAnchorView(anchor);
            notice.setWidth(220);
            notice.showNotice(true);
            layout(decor);
            View panel = decor.findViewById(R.id.ofd_notice_view);
            int[] position = new int[2];
            anchor.getLocationInWindow(position);
            assertEquals(220, panel.getWidth());
            assertEquals(position[1] + anchor.getHeight(), panel.getTop());
            assertVisibleText(panel);
            container.scrollTo(0, 48);
            decor.getViewTreeObserver().dispatchOnGlobalLayout();
            layout(decor);
            anchor.getLocationInWindow(position);
            assertEquals(position[1] + anchor.getHeight(), panel.getTop());
            assertVisibleText(panel);
            notice.setGravity(Gravity.BOTTOM);
            notice.setYOffset(10);
            layout(decor);
            assertEquals(position[1] - 10, panel.getBottom());
            assertVisibleText(panel);
            container.removeView(anchor);
            decor.getViewTreeObserver().dispatchOnGlobalLayout();
            layout(decor);
            assertTrue(panel.getBottom() > position[1]);
            assertVisibleText(panel);
            notice.cancelWithoutAnim();
        }
    }

    private static void layout(View decor) {
        decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);
    }

    private static void assertVisibleText(View panel) {
        assertTrue(panel.getHeight() > 0);
        assertTrue(panel.findViewById(R.id.ofd_notice_text).getGlobalVisibleRect(new Rect()));
    }

    @Test public void ordinaryNoticeUsesToastWithoutAddingAnActivityPanel() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdSlideNotice notice = OfdSlideNotice.makeNotice(host.get(), "Saved", OfdSlideNotice.NOTICE_TYPE_SUCCESS);
            assertEquals(OfdSlideNotice.LENGTH_SHORT, notice.getDuration());
            assertEquals(OfdSlideNotice.LENGTH_LONG, OfdSlideNotice.makeNotice(host.get(), "Long",
                    OfdSlideNotice.NOTICE_TYPE_SUCCESS, OfdSlideNotice.LENGTH_LONG).getDuration());
            notice.show();
            assertEquals("Saved", ShadowToast.getTextOfLatestToast());
            assertNull(host.get().getWindow().getDecorView().findViewById(R.id.ofd_notice_view));
            notice.cancel();
        }
    }
}
