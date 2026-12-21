package ru.neoncatrc.ofd.playground;

import static org.junit.Assert.*;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.time.Duration;
import java.util.Collections;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdFastScroller;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdSearchView;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp-mdpi")
public class FastScrollTest {
    private ActivityController<MainActivity> activity;
    private OfdRecyclerView list;
    private OfdFastScroller rail;
    private LinearLayoutManager manager;

    @After public void close() {
        if (activity != null) activity.close();
    }

    @Test @Config(sdk = {26, 34})
    public void sectionOffsetsIncludeTheFixedHeaderAndFollowTheListAfterRecreation() {
        open("cmp_fast_scroll");
        assertEquals(0, rail.getCurrentSection());
        assertTrue(rail.scrollToSection(7));
        layout();
        assertEquals(1 + 7 * 17, manager.findFirstVisibleItemPosition());
        assertEquals(7, rail.getCurrentSection());
        list.getSelection().setItemSelected(2 + 7 * 17, true);
        layout();
        manager.scrollToPositionWithOffset(1 + 3 * 17, 0);
        layout();
        assertEquals(3, rail.getCurrentSection());
        activity.recreate();
        bindViews();
        assertEquals(3, rail.getCurrentSection());
        assertEquals(Collections.singletonList(2 + 7 * 17), list.getSelection().getSelectedPositions());
        assertFalse(rail.scrollToSection(28));
    }

    @Test public void filterCancelsAnInFlightJumpAndSkipsMissingSections() {
        open("cmp_fast_scroll");
        OfdSearchView search = activity.get().findViewById(ru.neoncatrc.ofd.playground.R.id.pg_search);
        list.getSelection().setItemSelected(2 + 14 * 17, true);
        layout();
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        send(MotionEvent.ACTION_MOVE, 1f);
        assertEquals(27, rail.getCurrentSection());
        search.setQuery("Петров");
        send(MotionEvent.ACTION_MOVE, .1f);
        send(MotionEvent.ACTION_UP, .1f);
        layout();
        assertEquals(0, manager.findFirstVisibleItemPosition());
        assertEquals(14, rail.getCurrentSection());
        assertEquals(Collections.singletonList(2), list.getSelection().getSelectedPositions());
        assertFalse(rail.scrollToSection(0));
        assertTrue(rail.scrollToSection(14));
        search.setQuery("Нет такого имени");
        layout();
        assertEquals(RecyclerView.NO_POSITION, rail.getCurrentSection());
        assertFalse(send(MotionEvent.ACTION_DOWN, .5f));
        assertFalse(rail.scrollToSection(14));
        search.setQuery("");
        layout();
        assertEquals(0, rail.getCurrentSection());
        assertEquals(0, list.getSelection().getSelectedCount());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void letterPreviewTracksTheFingerAndDisappearsOnReleaseWithoutChangingSelection() {
        open("cmp_fast_scroll");
        list.getSelection().setItemSelected(2, true);
        layout();
        int background = previewPixel();
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        assertEquals(14, rail.getCurrentSection());
        assertEquals(ComparePages.attrColor(activity.get(), R.attr.ofdColorPrimary), previewPixel());
        send(MotionEvent.ACTION_MOVE, 1f);
        layout();
        assertEquals(27, rail.getCurrentSection());
        assertEquals(1 + 27 * 17, manager.findFirstVisibleItemPosition());
        send(MotionEvent.ACTION_UP, 1f);
        assertEquals(background, previewPixel());
        assertEquals(Collections.singletonList(2), list.getSelection().getSelectedPositions());
    }

    @Test public void keyboardAndAccessibilityNavigateInRtlAndIgnoreDisabledInput() {
        open("cmp_fast_scroll");
        ((View) rail.getParent()).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        layout();
        assertEquals(0, rail.getLeft());
        assertTrue(rail.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
        layout();
        assertEquals(1, rail.getCurrentSection());
        assertEquals("Раздел Б", rail.createAccessibilityNodeInfo().getContentDescription().toString());
        assertTrue(rail.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)));
        layout();
        assertEquals(2, rail.getCurrentSection());
        assertTrue(rail.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
        layout();
        assertEquals(1, rail.getCurrentSection());
        rail.setEnabled(false);
        assertFalse(send(MotionEvent.ACTION_DOWN, .5f));
        assertFalse(rail.scrollToSection(5));
        assertFalse(rail.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
    }

    @Test @Config(sdk = {26, 34})
    public void handleWorksWithoutSectionsAtBothEndsAndSupportsSetProgress() {
        open("cmp_fast_scroll_handle");
        assertEquals(OfdFastScroller.Mode.HANDLE, rail.getMode());
        assertFalse(rail.scrollToSection(0));
        assertTrue(send(MotionEvent.ACTION_DOWN, .02f));
        send(MotionEvent.ACTION_MOVE, 1);
        send(MotionEvent.ACTION_UP, 1);
        layout();
        assertEquals(364, manager.findLastVisibleItemPosition());
        assertFalse(list.canScrollVertically(1));
        Bundle args = new Bundle();
        args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, 50f);
        assertTrue(rail.performAccessibilityAction(
                AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(), args));
        layout();
        assertTrue(manager.findFirstVisibleItemPosition() <= 182);
        assertTrue(manager.findLastVisibleItemPosition() >= 182);
        assertTrue(rail.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MOVE_HOME)));
        layout();
        assertEquals(0, manager.findFirstVisibleItemPosition());
        assertFalse(list.canScrollVertically(-1));
    }

    @Test public void cancellationAndUnbindingReleaseQueuedMoves() {
        open("cmp_fast_scroll");
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        send(MotionEvent.ACTION_CANCEL, .5f);
        layout();
        assertEquals(0, manager.findFirstVisibleItemPosition());
        assertTrue(rail.scrollToSection(12));
        rail.attachToRecyclerView(null);
        layout();
        assertEquals(0, manager.findFirstVisibleItemPosition());
        assertFalse(send(MotionEvent.ACTION_DOWN, .5f));
        rail.attachToRecyclerView(list);
        assertTrue(rail.scrollToSection(12));
        layout();
        assertEquals(12, rail.getCurrentSection());
    }

    @Test public void releaseUsesTheFinalCoordinateEvenWithoutAnIntermediateMove() {
        open("cmp_fast_scroll");
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        send(MotionEvent.ACTION_UP, 1f);
        layout();
        assertEquals(27, rail.getCurrentSection());
        rail.setMode(OfdFastScroller.Mode.HANDLE);
        manager.setSmoothScrollbarEnabled(false);
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        send(MotionEvent.ACTION_UP, 0f);
        layout();
        assertEquals(0, manager.findFirstVisibleItemPosition());
    }

    @Test public void replacingOrDetachingTheListDuringDragReleasesItsOldSectionIndex() {
        open("cmp_fast_scroll");
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        list.setAdapter(null);
        layout();
        assertFalse(rail.isPressed());
        assertFalse(rail.scrollToSection(7));
        list.setAdapter(adapter);
        layout();
        assertTrue(send(MotionEvent.ACTION_DOWN, .5f));
        ViewGroup parent = (ViewGroup) list.getParent();
        parent.removeView(list);
        assertFalse(rail.isPressed());
        assertFalse(rail.scrollToSection(7));
        parent.addView(list, 0);
        layout();
        assertEquals(0, manager.findFirstVisibleItemPosition());
        assertTrue(rail.scrollToSection(7));
        layout();
        assertEquals(7, rail.getCurrentSection());
    }

    private int previewPixel() {
        Bitmap frame = Bitmap.createBitmap(list.getWidth(), list.getHeight(), Bitmap.Config.ARGB_8888);
        list.draw(new Canvas(frame));
        int size = rail.getResources().getDimensionPixelSize(R.dimen.ofd_fast_scroll_preview);
        int color = frame.getPixel(frame.getWidth() - rail.getWidth() - size / 2, frame.getHeight() / 2 - size / 3);
        frame.recycle();
        return color;
    }

    private boolean send(int action, float position) {
        long time = SystemClock.uptimeMillis();
        MotionEvent event = MotionEvent.obtain(time, time, action, rail.getWidth() / 2f, rail.getHeight() * position, 0);
        boolean consumed = rail.dispatchTouchEvent(event);
        event.recycle();
        return consumed;
    }

    private void open(String route) {
        activity = Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("open", route)).setup().visible();
        bindViews();
    }

    private void bindViews() {
        layout();
        list = activity.get().findViewById(android.R.id.list);
        manager = (LinearLayoutManager) list.getLayoutManager();
        rail = (OfdFastScroller) ((ViewGroup) list.getParent()).getChildAt(1);
    }

    private void layout() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(80));
        View decor = activity.get().getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(80));
    }
}
