package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.os.Looper;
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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class NavigationRegressionTest {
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
