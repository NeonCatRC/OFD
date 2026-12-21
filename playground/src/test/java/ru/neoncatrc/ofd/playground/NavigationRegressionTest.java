package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.recyclerview.widget.RecyclerView;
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
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class NavigationRegressionTest {
    @Test public void plainAndCollapsedToolbarsInsetScrollableAndCenteredTabsEqually() {
        for (String route : new String[]{"cmp_tabs", "cmp_tabs_large_collapsed"}) {
            try (ActivityController<MainActivity> activity = open(route)) {
                OfdTabLayout tabs = activity.get().findViewById(R.id.pg_tabs);
                OfdToolbar bar = (OfdToolbar) tabs.getParent();
                assertEquals(route, route.equals("cmp_tabs_large_collapsed"), bar.isLargeTitle());
                assertEquals(route, bar.getCollapseRange(), bar.getCollapseOffset());
                int inset = ComparePages.dp(activity.get(), 15);
                for (int direction : new int[]{View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL}) {
                    bar.setLayoutDirection(direction);
                    bar.setPaddingRelative(ComparePages.dp(activity.get(), 3), 0,
                            ComparePages.dp(activity.get(), 7), 0);
                    for (int dp : new int[]{360, 420}) {
                        int width = ComparePages.dp(activity.get(), dp);
                        bar.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                        bar.layout(0, 0, width, bar.getMeasuredHeight());
                        String state = route + " width=" + dp + " direction=" + direction;
                        assertEquals(state, direction, tabs.getLayoutDirection());
                        assertEquals(state, inset, tabs.getLeft() - bar.getPaddingLeft());
                        assertEquals(state, inset, width - bar.getPaddingRight() - tabs.getRight());
                        // Three 108 dp tabs overflow the 320 dp viewport, but fit the 380 dp one.
                        assertEquals(state, dp == 360, tabs.getChildAt(0).getWidth() > tabs.getWidth());
                    }
                }
            }
        }
    }

    @Test public void keyboardUsesTheUpdatedSelectionWhenTheListenerReplacesTabs() {
        try (ActivityController<MainActivity> activity = open("cmp_tabs")) {
            OfdTabLayout tabs = activity.get().findViewById(R.id.pg_tabs);
            ViewGroup strip = (ViewGroup) tabs.getChildAt(0);
            for (int direction : new int[]{View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL}) {
                tabs.setLayoutDirection(direction);
                int forward = direction == View.LAYOUT_DIRECTION_RTL
                        ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
                for (int remaining : new int[]{1, 0}) {
                    tabs.setTabs("One", "Two");
                    tabs.setOnTabSelectedListener((view, position) -> {
                        assertEquals(1, position);
                        if (remaining == 0) view.setTabs();
                        else view.setTabs("Updated");
                    });
                    assertTrue(strip.getChildAt(0).dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, forward)));
                    assertEquals(remaining - 1, tabs.getSelectedTab());
                    assertEquals(remaining, strip.getChildCount());
                    if (remaining == 1) assertTrue(strip.getChildAt(0).isSelected());
                }
            }
        }
    }

    @Test public void menuChangesStillReachTheToolbarAfterGarbageCollection() {
        try (ActivityController<MainActivity> activity = open("cmp_bar")) {
            OfdToolbar bar = new OfdToolbar(activity.get());
            activity.get().setContentView(bar);
            MenuItem item = bar.getMenu().add(0, 7, 0, "Export");
            item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
            assertEquals(1, actionViews(bar).size());
            System.gc();
            item.setEnabled(false);
            assertFalse(actionViews(bar).get(0).isEnabled());
            bar.getMenu().removeItem(7);
            assertTrue(actionViews(bar).isEmpty());
        }
    }

    private static List<View> actionViews(OfdToolbar bar) {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        ArrayList<View> buttons = new ArrayList<>();
        bar.findViewsWithText(buttons, "Export", View.FIND_VIEWS_WITH_TEXT);
        return buttons;
    }

    @Test public void choosingAnotherPreferenceValueUpdatesThePreference() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs")) {
            FragmentManager fragments = activity.get().getSupportFragmentManager();
            PrefsPage page = (PrefsPage) fragments.findFragmentById(R.id.pg_prefs);
            assertNotNull(page);
            ListPreference choice = findChoice(page.getPreferenceScreen());
            assertNotNull(choice);

            choice.performClick();
            fragments.executePendingTransactions();
            OfdAlertDialog alert = null;
            for (Fragment fragment : fragments.getFragments()) {
                if (fragment instanceof DialogFragment) {
                    alert = (OfdAlertDialog) ((DialogFragment) fragment).requireDialog();
                }
            }
            assertNotNull("The preference opens its choice dialog", alert);
            assertTrue(alert.isShowing());
            assertEquals("Другое", alert.getListView().getAdapter().getItem(1));
            alert.getListView().performItemClick(null, 1, 1);
            Shadows.shadowOf(Looper.getMainLooper()).idle();

            assertEquals("b", choice.getValue());
            assertEquals("Другое", choice.getEntry());
        }
    }

    @Test public void thirdPartyCategoryAndRowsSurviveRecreationOnBothToolbarRoutes() {
        List<String> expected = Arrays.asList("Блокнот", "Карты", "Подкасты", "Книги",
                "Переводчик", "Плеер", "Редактор", "Сканер", "Задачи", "Транспорт",
                "Шахматы", "Рисование");
        for (String route : new String[]{"cmp_tabs", "cmp_tabs_large"}) {
            try (ActivityController<MainActivity> activity = open(route)) {
                View root = activity.get().findViewById(android.R.id.content);
                OfdTabLayout tabs = activity.get().findViewById(R.id.pg_tabs);
                ArrayList<View> labels = new ArrayList<>();
                tabs.findViewsWithText(labels, "Сторонние", View.FIND_VIEWS_WITH_TEXT);
                assertEquals(route, 1, labels.size());
                labels.get(0).performClick();
                assertTrue(route, labels.get(0).isSelected());
                assertEquals(route, expected, rows(findList(root)));

                activity.recreate();
                Shadows.shadowOf(Looper.getMainLooper()).idle();

                OfdTabLayout restored = activity.get().findViewById(R.id.pg_tabs);
                assertEquals(route, 1, restored.getSelectedTab());
                labels.clear();
                restored.findViewsWithText(labels, "Сторонние", View.FIND_VIEWS_WITH_TEXT);
                assertEquals(route, 1, labels.size());
                assertTrue(route, labels.get(0).isSelected());
                assertEquals(route, expected,
                        rows(findList(activity.get().findViewById(android.R.id.content))));
            }
        }
    }

    private static ActivityController<MainActivity> open(String route) {
        ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", route)).setup();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        activity.get().getSupportFragmentManager().executePendingTransactions();
        return activity;
    }

    private static ListPreference findChoice(PreferenceGroup group) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference preference = group.getPreference(i);
            if (preference instanceof ListPreference) return (ListPreference) preference;
            if (preference instanceof PreferenceGroup) {
                ListPreference child = findChoice((PreferenceGroup) preference);
                if (child != null) return child;
            }
        }
        return null;
    }

    private static OfdRecyclerView findList(View view) {
        if (view instanceof OfdRecyclerView) return (OfdRecyclerView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                OfdRecyclerView child = findList(group.getChildAt(i));
                if (child != null) return child;
            }
        }
        return null;
    }

    private static List<String> rows(OfdRecyclerView list) {
        assertNotNull("The route displays an application list", list);
        return rows(list, list.getAdapter());
    }

    private static <H extends RecyclerView.ViewHolder> List<String> rows(
            OfdRecyclerView list, RecyclerView.Adapter<H> adapter) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < adapter.getItemCount(); i++) {
            H holder = adapter.createViewHolder(list, adapter.getItemViewType(i));
            adapter.bindViewHolder(holder, i);
            result.add(((TextView) holder.itemView).getText().toString());
        }
        return result;
    }
}
