package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckedTextView;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class PopupRouteTest {
    @Test public void edgeAnchorDispatchesRealActionIntoPageResult() {
        try (ActivityController<MainActivity> host = open()) {
            click(host, "Низ · конец");
            PopupWindow window = popup();
            assertTrue(window.isShowing());
            ListView list = list(window.getContentView());
            list.performItemClick(list.getAdapter().getView(0, null, list), 0, 0);
            assertNotNull(text(host.get().findViewById(android.R.id.content), "Проект открыт"));
            assertFalse(window.isShowing());
        }
    }

    @Test public void selectedSortRestoresCheckedChoiceAfterRecreation() {
        try (ActivityController<MainActivity> host = open()) {
            click(host, "Порядок: По имени");
            ListView choices = list(popup().getContentView());
            choices.performItemClick(choices.getAdapter().getView(1, null, choices), 1, 1);
            host.recreate();
            layout(host);
            click(host, "Порядок: По дате");
            ListView restored = list(popup().getContentView());
            for (int i = 0; i < restored.getAdapter().getCount(); i++) {
                View row = restored.getAdapter().getView(i, null, restored);
                CheckedTextView checked = row.findViewById(android.R.id.text1);
                assertNotNull(checked);
                assertEquals(i == 1, checked.isChecked());
            }
            assertNotNull(text(host.get().findViewById(android.R.id.content), "Выбран порядок: По дате"));
        }
    }

    @Test public void lastOfTwentyFourProjectsDispatchesItsOwnResult() {
        try (ActivityController<MainActivity> host = open()) {
            click(host, "Список · 24 проекта");
            ListView projects = list(popup().getContentView());
            assertEquals(24, projects.getAdapter().getCount());
            projects.setSelection(23);
            View row = projects.getAdapter().getView(23, null, projects);
            projects.performItemClick(row, 23, projects.getAdapter().getItemId(23));
            assertNotNull(text(host.get().findViewById(android.R.id.content), "Открыт проект 24"));
            assertFalse(popup().isShowing());
        }
    }

    private static ActivityController<MainActivity> open() {
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), MainActivity.class)
                .putExtra("open", "cmp_popup");
        ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class, intent).setup();
        layout(host);
        return host;
    }

    private static void layout(ActivityController<MainActivity> host) {
        shadowOf(Looper.getMainLooper()).idle();
        View decor = host.get().getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 400, 800);
    }

    private static void click(ActivityController<MainActivity> host, String label) {
        TextView target = text(host.get().findViewById(android.R.id.content), label);
        assertNotNull(label, target);
        assertTrue(target.performClick());
    }

    private static PopupWindow popup() {
        PopupWindow window = shadowOf(RuntimeEnvironment.getApplication()).getLatestPopupWindow();
        assertNotNull(window);
        return window;
    }

    private static TextView text(View root, String label) {
        if (root instanceof TextView && label.contentEquals(((TextView) root).getText())) return (TextView) root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = text(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static ListView list(View root) {
        if (root instanceof ListView) return (ListView) root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                ListView found = list(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }
}