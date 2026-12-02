package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.widget.OfdRecyclerView;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;
import ru.neoncatrc.ofd.widget.OfdToolbarModes;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class ToolbarModesTest {
    @Test public void filteredAccessibilitySelectionAndMarkSurviveRecreationOnBothHeaders() {
        for (String route : new String[]{"cmp_bar_modes", "cmp_bigbar_modes"}) {
            try (ActivityController<MainActivity> activity = open(route)) {
                OfdToolbar toolbar = find(activity, OfdToolbar.class);
                OfdToolbarModes host = find(activity, OfdToolbarModes.class);
                assertTrue(toolbar.getMenu().performIdentifierAction(1, 0));
                assertEquals(OfdToolbarModes.Mode.SEARCH, host.getMode());
                assertFalse(toolbar.isShown());
                host.getSearchView().setQuery("ca");
                layout(activity);
                OfdRecyclerView list = find(activity, OfdRecyclerView.class);
                assertEquals(5, list.getAdapter().getItemCount());
                View scanner = list.findViewHolderForAdapterPosition(3).itemView;
                assertTrue(AccessibilityNodeInfoCompat.wrap(scanner.createAccessibilityNodeInfo()).getActionList()
                        .contains(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK));
                assertTrue(ViewCompat.performAccessibilityAction(scanner, AccessibilityNodeInfoCompat.ACTION_LONG_CLICK, null));
                assertEquals(OfdToolbarModes.Mode.SELECTION, host.getMode());
                assertEquals(1, list.getSelection().getSelectedCount());
                assertEquals(22L, list.getAdapter().getItemId(list.getSelection().getSelectedPositions().get(0)));
                layout(activity);
                View first = list.findViewHolderForAdapterPosition(0).itemView;
                assertTrue(ViewCompat.performAccessibilityAction(first, AccessibilityNodeInfoCompat.ACTION_CLICK, null));
                assertEquals(2, list.getSelection().getSelectedCount());
                assertEquals(0L, list.getAdapter().getItemId(list.getSelection().getSelectedPositions().get(0)));
                assertTrue(ViewCompat.performAccessibilityAction(first, AccessibilityNodeInfoCompat.ACTION_CLICK, null));
                assertEquals(1, list.getSelection().getSelectedCount());
                assertEquals(22L, list.getAdapter().getItemId(list.getSelection().getSelectedPositions().get(0)));

                activity.recreate(); layout(activity);
                host = find(activity, OfdToolbarModes.class);
                list = find(activity, OfdRecyclerView.class);
                assertEquals(OfdToolbarModes.Mode.SELECTION, host.getMode());
                assertEquals("ca", host.getSearchView().getQuery().toString());
                assertEquals(5, list.getAdapter().getItemCount());
                assertEquals(1, list.getSelection().getSelectedCount());
                assertEquals(22L, list.getAdapter().getItemId(list.getSelection().getSelectedPositions().get(0)));
                clickText(host.getSelectionActionBar(), "Отметить"); layout(activity);
                assertEquals(OfdToolbarModes.Mode.NORMAL, host.getMode());
                assertEquals(24, list.getAdapter().getItemCount());
                assertEquals("Scanner · Отмечено", rowText(list, 22));
                clickText(find(activity, OfdTabLayout.class), "Отмеченные"); layout(activity);
                assertEquals(1, list.getAdapter().getItemCount());
                activity.recreate(); layout(activity);
                assertEquals(1, find(activity, OfdTabLayout.class).getSelectedTab());
                assertEquals("Scanner · Отмечено", rowText(find(activity, OfdRecyclerView.class), 0));
            }
        }
    }

    @Test public void cancelRestoresMenuTabsAndExactLargeOffsetWithoutMarking() {
        try (ActivityController<MainActivity> activity = open("cmp_bigbar_modes")) {
            OfdToolbarModes host = find(activity, OfdToolbarModes.class);
            OfdToolbar toolbar = find(activity, OfdToolbar.class);
            OfdTabLayout tabs = toolbar.getTabs();
            int[] consumed = new int[2];
            host.getLargeTitleLayout().onNestedPreScroll(find(activity, OfdRecyclerView.class), 0, 29, consumed, ViewCompat.TYPE_TOUCH);
            assertEquals(29, consumed[1]);
            assertTrue(toolbar.getMenu().performIdentifierAction(2, 0));
            assertEquals(OfdToolbarModes.Mode.SELECTION, host.getMode());
            clickText(host.getSelectionBar(), "Выбрать все");
            assertEquals(24, find(activity, OfdRecyclerView.class).getSelection().getSelectedCount());
            activity.get().onBackPressed(); layout(activity);
            assertEquals(OfdToolbarModes.Mode.NORMAL, host.getMode());
            assertSame(tabs, toolbar.getTabs());
            assertEquals(29, host.getLargeTitleLayout().getCollapseOffset());
            assertTrue(toolbar.isShown());
            assertEquals("Camera", rowText(find(activity, OfdRecyclerView.class), 2));
            toolbar.getMenu().performIdentifierAction(1, 0);
            host.getSearchView().setQuery("music");
            activity.recreate(); layout(activity);
            host = find(activity, OfdToolbarModes.class);
            assertEquals(OfdToolbarModes.Mode.SEARCH, host.getMode());
            assertEquals("music", host.getSearchView().getQuery().toString());
            assertEquals(1, find(activity, OfdRecyclerView.class).getAdapter().getItemCount());
            clickText(host, "Отмена"); layout(activity);
            assertEquals(29, host.getLargeTitleLayout().getCollapseOffset());
            assertEquals(OfdToolbarModes.Mode.NORMAL, host.getMode());
        }
    }

    private static ActivityController<MainActivity> open(String route) {
        Shadows.shadowOf(RuntimeEnvironment.getApplication().getSystemService(AccessibilityManager.class)).setEnabled(true);
        ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", route)).setup().visible();
        layout(activity);
        return activity;
    }
    private static void layout(ActivityController<MainActivity> activity) {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View decor = activity.get().getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    private static void clickText(View root, String text) {
        ArrayList<View> matches = new ArrayList<>();
        root.findViewsWithText(matches, text, View.FIND_VIEWS_WITH_TEXT);
        for (View match : matches) if (match.isShown() && match.isClickable()) { assertTrue(match.performClick()); return; }
        fail("No visible clickable text: " + text);
    }
    private static String rowText(OfdRecyclerView list, int position) { return rowText(list, list.getAdapter(), position); }
    private static <H extends RecyclerView.ViewHolder> String rowText(OfdRecyclerView list, RecyclerView.Adapter<H> adapter, int position) {
        H holder = adapter.createViewHolder(list, adapter.getItemViewType(position));
        adapter.bindViewHolder(holder, position);
        assertNotNull(holder);
        return ((TextView) ((ViewGroup) holder.itemView).getChildAt(1)).getText().toString();
    }
    private static <T extends View> T find(ActivityController<MainActivity> activity, Class<T> type) {
        T found = find(activity.get().findViewById(android.R.id.content), type);
        assertNotNull(found); return found;
    }
    private static <T extends View> T find(View view, Class<T> type) {
        if (type.isInstance(view)) return type.cast(view);
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            T found = find(((ViewGroup) view).getChildAt(i), type);
            if (found != null) return found;
        }
        return null;
    }
}
