package ru.neoncatrc.ofd.playground;

import static org.junit.Assert.*;

import android.os.Looper;
import android.os.Parcelable;
import android.os.SystemClock;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.RecyclerView.Adapter.StateRestorationPolicy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdHeaderFooterAdapter;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class ListInteractionTest {
    private ActivityController<MainActivity> activity;

    @Before public void open() {
        activity = Robolectric.buildActivity(MainActivity.class).setup();
    }

    @After public void close() {
        activity.close();
    }

    @Test public void delayedTapNeverTargetsTheReplacementRow() {
        for (boolean stable : new boolean[]{true, false}) {
            for (boolean selection : new boolean[]{true, false}) {
                Rows rows = new Rows(17L);
                rows.setHasStableIds(stable);
                OfdRecyclerView list = list(rows);
                list.getSelection().setEnabled(selection);
                List<Long> clicks = new ArrayList<>();
                list.setOnItemClickListener((v, row, position, id) -> clicks.add((Long) row.getTag()));
                tap(list);
                idle();
                assertEquals(Collections.singletonList(17L), clicks);

                tap(list);
                rows.ids.set(0, 29L);
                rows.notifyDataSetChanged();
                layout(list);
                assertEquals(29L, list.getChildAt(0).getTag());
                idle();
                assertEquals(Collections.singletonList(17L), clicks);

                tap(list);
                idle();
                assertEquals(Arrays.asList(17L, 29L), clicks);
            }
        }
    }

    @Test public void headersAndFootersNeverReachTheContentIndicator() {
        Rows rows = new Rows(17L, 29L);
        OfdHeaderFooterAdapter wrapper = new OfdHeaderFooterAdapter(rows);
        TextView header = new TextView(activity.get());
        wrapper.addHeader(header);
        wrapper.addFooter(new TextView(activity.get()));
        OfdRecyclerView list = list(wrapper);
        list.getSelection().setEnabled(true);
        list.getSelection().selectAll();
        assertEquals(Arrays.asList(1, 2), list.getSelection().getSelectedPositions());
        assertTrue(wrapper.removeHeader(header));
        layout(list);
        assertEquals(Arrays.asList(0, 1), list.getSelection().getSelectedPositions());
        assertEquals(29L, wrapper.getSelectionId(1, wrapper.getItemId(1)));
    }

    @Test public void pendingIdsWaitForContentAndAreConsumedOnlyOnce() {
        SparseArray<Parcelable> saved = selectedState();
        Rows rows = new Rows();
        rows.setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
        OfdHeaderFooterAdapter wrapper = new OfdHeaderFooterAdapter(rows);
        wrapper.addHeader(new TextView(activity.get()));
        OfdRecyclerView list = list(wrapper);
        list.restoreHierarchyState(saved);
        assertEquals(0, list.getSelection().getSelectedCount());
        rows.ids.addAll(Arrays.asList(29L, 17L));
        rows.notifyItemRangeInserted(0, 2);
        assertEquals(Collections.singletonList(2), list.getSelection().getSelectedPositions());
        rows.ids.clear();
        rows.notifyItemRangeRemoved(0, 2);
        rows.ids.add(17L);
        rows.notifyItemInserted(0);
        assertEquals(0, list.getSelection().getSelectedCount());
    }

    @Test public void pendingIdsSurviveAnotherSaveAndRespectExplicitPolicyAndCancel() {
        SparseArray<Parcelable> saved = selectedState();
        OfdRecyclerView pending = list(null);
        pending.restoreHierarchyState(saved);
        SparseArray<Parcelable> next = new SparseArray<>();
        pending.saveHierarchyState(next);
        for (boolean cancel : new boolean[]{false, true}) {
            Rows rows = new Rows(29L, 17L);
            rows.setStateRestorationPolicy(StateRestorationPolicy.PREVENT);
            OfdRecyclerView list = list(rows);
            list.restoreHierarchyState(next);
            assertEquals(0, list.getSelection().getSelectedCount());
            if (cancel) list.getSelection().finish();
            rows.setStateRestorationPolicy(StateRestorationPolicy.ALLOW);
            assertEquals(!cancel, list.getSelection().isItemSelected(1));
        }
    }

    @Test public void eitherEdgeCanRelaxWhenTheOppositeEdgeIsDisabledIncludingHorizontalRtl() {
        for (boolean horizontal : new boolean[]{false, true}) {
            for (boolean start : new boolean[]{false, true}) {
                OfdRecyclerView list = list(new Rows(17L));
                if (horizontal) {
                    list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                    list.setLayoutManager(new LinearLayoutManager(activity.get(), RecyclerView.HORIZONTAL, false));
                    layout(list);
                }
                list.setOverscrollEnabled(start, !start);
                int sign = start != horizontal ? 1 : -1;
                long time = SystemClock.uptimeMillis();
                send(list, time, MotionEvent.ACTION_DOWN, 200, 200);
                send(list, time, MotionEvent.ACTION_MOVE, 200 + (horizontal ? 70 * sign : 0),
                        200 + (horizontal ? 0 : 70 * sign));
                float pulled = (horizontal ? list.getTranslationX() : list.getTranslationY()) * sign;
                assertTrue(pulled > 0);
                send(list, time, MotionEvent.ACTION_MOVE, 200 + (horizontal ? 50 * sign : 0),
                        200 + (horizontal ? 0 : 50 * sign));
                float relaxed = (horizontal ? list.getTranslationX() : list.getTranslationY()) * sign;
                assertTrue(relaxed > 0 && relaxed < pulled);
                send(list, time, MotionEvent.ACTION_CANCEL, 200, 200);
            }
        }
    }

    private SparseArray<Parcelable> selectedState() {
        OfdRecyclerView list = list(new Rows(17L));
        list.getSelection().setEnabled(true);
        list.getSelection().setItemSelected(0, true);
        SparseArray<Parcelable> saved = new SparseArray<>();
        list.saveHierarchyState(saved);
        return saved;
    }

    private OfdRecyclerView list(RecyclerView.Adapter<?> adapter) {
        OfdRecyclerView list = new OfdRecyclerView(activity.get());
        list.setId(android.R.id.list);
        list.setItemAnimator(null);
        list.setLayoutManager(new LinearLayoutManager(activity.get()));
        list.setAdapter(adapter);
        activity.get().setContentView(list);
        if (adapter != null) layout(list);
        return list;
    }

    private static void layout(View list) {
        list.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        list.layout(0, 0, 400, 800);
    }

    private static void idle() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200));
    }

    private static void tap(View list) {
        long time = SystemClock.uptimeMillis();
        send(list, time, MotionEvent.ACTION_DOWN, 200, 50);
        send(list, time, MotionEvent.ACTION_UP, 200, 50);
    }

    private static void send(View list, long time, int action, int x, int y) {
        MotionEvent event = MotionEvent.obtain(time, time, action, x, y, 0);
        list.dispatchTouchEvent(event);
        event.recycle();
    }

    private static final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder>
            implements OfdRecyclerView.RowAdapter {
        final List<Long> ids;

        Rows(Long... ids) {
            this.ids = new ArrayList<>(Arrays.asList(ids));
            setHasStableIds(true);
        }

        public int getItemCount() { return ids.size(); }
        public long getItemId(int position) { return ids.get(position); }

        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
            LinearLayout row = new LinearLayout(parent.getContext());
            row.addView(new OfdCheckBox(parent.getContext()));
            row.setLayoutParams(new RecyclerView.LayoutParams(-1, 120));
            return new RecyclerView.ViewHolder(row) {};
        }

        public OfdCheckBox getSelectionIndicator(View row) {
            return (OfdCheckBox) ((ViewGroup) row).getChildAt(0);
        }

        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            holder.itemView.setTag(ids.get(position));
        }
    }
}
