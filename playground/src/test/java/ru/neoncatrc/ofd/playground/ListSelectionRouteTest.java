package ru.neoncatrc.ofd.playground;

import static org.junit.Assert.*;

import android.content.Intent;
import android.graphics.Rect;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdToolbarModes;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp-mdpi")
public class ListSelectionRouteTest {
    @Test public void selectAllAndReadAffectOnlyTheTwentyThreeEnabledMessages() {
        for (boolean sections : new boolean[]{false, true}) {
            String route = sections ? "cmp_list_sections" : "cmp_list_selection";
            try (ActivityController<MainActivity> screen = open(route)) {
                OfdRecyclerView list = screen.get().findViewById(android.R.id.list);
                click(screen, "Сообщения · Выбрать");
                click(screen, "Выбрать все");
                List<Integer> positions = new ArrayList<>();
                for (int message = 0; message < 24; message++) {
                    if (message != 4) positions.add(position(message, sections));
                }
                assertEquals(positions, list.getSelection().getSelectedPositions());
                screen.recreate();
                layout(screen);
                list = screen.get().findViewById(android.R.id.list);
                assertEquals(positions, list.getSelection().getSelectedPositions());
                click(screen, "Прочитано");
                assertFalse(list.getSelection().isActive());
                LinearLayoutManager manager = (LinearLayoutManager) list.getLayoutManager();
                for (int message = 0; message < 24; message++) {
                    int position = position(message, sections);
                    if (list.findViewHolderForAdapterPosition(position) == null) {
                        manager.scrollToPositionWithOffset(position, 0);
                        layout(screen);
                    }
                    View row = list.findViewHolderForAdapterPosition(position).itemView;
                    String status = message == 4 ? "недоступно" : "прочитано";
                    assertEquals("Сообщение " + (message + 1) + " · " + status,
                            row.<TextView>findViewById(android.R.id.text1).getText().toString());
                }
            }
        }
    }

    private static int position(int message, boolean sections) {
        return sections ? message + 2 + message / 12 : message;
    }

    @Test public void dragBackAcrossTheDisabledMessageRestoresEarlierSelection() {
        try (ActivityController<MainActivity> screen = open("cmp_list_selection")) {
            OfdRecyclerView list = screen.get().findViewById(android.R.id.list);
            longPress(list, 1);
            layout(screen);
            long time = SystemClock.uptimeMillis();
            touchIndicator(list, time, MotionEvent.ACTION_DOWN, 2);
            for (int position : new int[]{3, 5, 6}) touchIndicator(list, time, MotionEvent.ACTION_MOVE, position);
            assertEquals(Arrays.asList(1, 2, 3, 5, 6), list.getSelection().getSelectedPositions());
            touchIndicator(list, time, MotionEvent.ACTION_MOVE, 5);
            touchIndicator(list, time, MotionEvent.ACTION_MOVE, 3);
            touchIndicator(list, time, MotionEvent.ACTION_UP, 3);
            layout(screen);
            assertEquals(Arrays.asList(1, 2), list.getSelection().getSelectedPositions());
            screen.get().onBackPressed();
            assertFalse(list.getSelection().isActive());
            assertFalse(screen.get().isFinishing());
        }
    }

    @Test public void applyingFilteredSelectionMarksOnlyTheFiveMatchesOnEitherToolbar() {
        for (String route : new String[]{"cmp_bar_modes", "cmp_bigbar_modes"}) {
            try (ActivityController<MainActivity> screen = open(route)) {
                OfdRecyclerView list = screen.get().findViewById(android.R.id.list);
                OfdToolbarModes host = ancestor(list, OfdToolbarModes.class);
                host.startSearch();
                host.getSearchView().setQuery("ca");
                layout(screen);
                assertEquals(5, list.getAdapter().getItemCount());
                assertEquals(22L, list.getAdapter().getItemId(3));
                longPress(list, 3);
                layout(screen);
                assertEquals(OfdToolbarModes.Mode.SELECTION, host.getMode());
                click(screen, "Выбрать все");
                List<Long> marked = new ArrayList<>();
                for (int position : list.getSelection().getSelectedPositions()) {
                    marked.add(list.getAdapter().getItemId(position));
                }
                assertEquals(Arrays.asList(0L, 1L, 2L, 22L, 23L), marked);
                click(screen, "Отметить");
                assertEquals(24, list.getAdapter().getItemCount());
                click(screen, "Отмеченные");
                assertEquals(5, list.getAdapter().getItemCount());
                for (int i = 0; i < marked.size(); i++) {
                    assertEquals(marked.get(i).longValue(), list.getAdapter().getItemId(i));
                    ViewGroup row = (ViewGroup) list.findViewHolderForAdapterPosition(i).itemView;
                    assertTrue(((TextView) row.getChildAt(1)).getText().toString().endsWith(" · Отмечено"));
                }
            }
        }
    }

    private static <T> T ancestor(View child, Class<T> type) {
        while (!type.isInstance(child)) child = (View) child.getParent();
        return type.cast(child);
    }

    private static void longPress(OfdRecyclerView list, int position) {
        View row = list.findViewHolderForAdapterPosition(position).itemView;
        long time = SystemClock.uptimeMillis();
        int y = row.getTop() + row.getHeight() / 2;
        send(list, time, MotionEvent.ACTION_DOWN, list.getWidth() / 2, y);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ViewConfiguration.getLongPressTimeout() + 200));
        send(list, time, MotionEvent.ACTION_UP, list.getWidth() / 2, y);
    }

    private static void touchIndicator(OfdRecyclerView list, long time, int action, int position) {
        View row = list.findViewHolderForAdapterPosition(position).itemView;
        View box = row.findViewById(android.R.id.checkbox);
        Rect bounds = new Rect(0, 0, box.getWidth(), box.getHeight());
        list.offsetDescendantRectToMyCoords(box, bounds);
        send(list, time, action, bounds.centerX(), bounds.centerY());
    }

    private static void send(View list, long time, int action, int x, int y) {
        MotionEvent event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action, x, y, 0);
        list.dispatchTouchEvent(event);
        event.recycle();
    }

    private static void click(ActivityController<MainActivity> screen, String label) {
        ArrayList<View> matches = new ArrayList<>();
        screen.get().findViewById(android.R.id.content).findViewsWithText(matches, label, View.FIND_VIEWS_WITH_TEXT);
        for (View match : matches) {
            if (match.isShown() && match.isClickable()) {
                assertTrue(match.performClick());
                layout(screen);
                return;
            }
        }
        fail("No visible action " + label);
    }

    private static ActivityController<MainActivity> open(String route) {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", route)).setup().visible();
        layout(screen);
        return screen;
    }

    private static void layout(ActivityController<MainActivity> screen) {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View decor = screen.get().getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
}
