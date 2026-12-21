package ru.neoncatrc.ofd.playground;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.TextView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.recyclerview.widget.RecyclerView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.preference.OfdDropDownPreference;
import ru.neoncatrc.ofd.preference.OfdPreferenceFragment;
import ru.neoncatrc.ofd.widget.OfdDialogEditText;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w400dp-h800dp")
public class PreferenceIntegrationTest {
    @Test public void explanationAndChoicesAreVisibleTogetherWithoutChangingItemIndices() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs")) {
            ListPreference choice = page(activity).findPreference("comparison_choice");
            for (String hint : new String[]{null, "", "Подсказка", "Подробная подсказка. ".repeat(120)}) {
                choice.setDialogMessage(hint);
                choice.setValue("a");
                choice.performClick();
                OfdAlertDialog dialog = dialog(activity);
                View card = dialog.findViewById(ru.neoncatrc.ofd.R.id.ofd_alert_parent);
                card.measure(View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.AT_MOST));
                card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
                ListView list = dialog.getListView();
                assertTrue(list.isAttachedToWindow());
                assertTrue(list.getHeight() > 0);
                assertEquals(0, list.getCheckedItemPosition());
                if (hint != null && !hint.isEmpty()) {
                    TextView text = card.findViewById(ru.neoncatrc.ofd.R.id.ofd_alert_message);
                    assertEquals(hint, text.getText().toString());
                    View scroll = card.findViewById(ru.neoncatrc.ofd.R.id.ofd_alert_scroll);
                    assertTrue(scroll.getHeight() > 0);
                    assertTrue(scroll.getBottom() <= list.getTop());
                }
                assertNotNull(list.getChildAt(1));
                list.performItemClick(list.getChildAt(1), 1, list.getItemIdAtPosition(1));
                idle();
                assertEquals("b", choice.getValue());
            }
        }
    }

    @Test public void listVetoCancelAndRecreationKeepOnlyAcceptedValue() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs")) {
            ListPreference choice = page(activity).findPreference("comparison_choice");
            choice.setValue("a");
            choice.setDialogMessage("Подсказка");
            choice.setOnPreferenceChangeListener((p, value) -> false);
            choice.performClick();
            ListView list = dialog(activity).getListView();
            assertTrue(list.isAttachedToWindow());
            list.performItemClick(null, 1, 1);
            idle();
            assertEquals("a", choice.getValue());
            choice.setOnPreferenceChangeListener(null);
            choice.performClick();
            dialog(activity).cancel();
            idle();
            assertEquals("a", choice.getValue());
            choice.performClick();
            dialog(activity);
            activity.recreate();
            idle();
            OfdAlertDialog restored = dialog(activity);
            assertEquals(0, restored.getListView().getCheckedItemPosition());
            restored.getListView().performItemClick(null, 1, 1);
            idle();
            activity.recreate();
            idle();
            ListPreference persisted = page(activity).findPreference("comparison_choice");
            assertEquals("b", persisted.getValue());
            assertEquals("Другое", persisted.getSummary());
        }
    }

    @Test public void editorBindsConfigurationAndPreservesDraftAcrossRecreation() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs_more")) {
            EditTextPreference preference = page(activity).findPreference("comparison_text");
            preference.setText("original");
            preference.setDialogTitle("Editor title");
            preference.setDialogMessage("Editor message");
            preference.setPositiveButtonText("Apply");
            preference.setNegativeButtonText("Leave");
            preference.setOnBindEditTextListener(editor -> {
                editor.setInputType(InputType.TYPE_CLASS_NUMBER);
                editor.setHint("number");
            });
            preference.setOnPreferenceChangeListener((p, value) -> false);
            preference.performClick();
            OfdAlertDialog first = dialog(activity);
            EditText editor = first.findViewById(android.R.id.edit);
            assertTrue(editor instanceof OfdDialogEditText);
            assertEquals(InputType.TYPE_CLASS_NUMBER, editor.getInputType());
            assertEquals("number", editor.getHint().toString());
            assertEquals("Apply", first.getButton(DialogInterface.BUTTON_POSITIVE).getText().toString());
            assertEquals("Leave", first.getButton(DialogInterface.BUTTON_NEGATIVE).getText().toString());
            java.util.ArrayList<View> labels = new java.util.ArrayList<>();
            first.getWindow().getDecorView().findViewsWithText(labels, "Editor title", View.FIND_VIEWS_WITH_TEXT);
            assertEquals(1, labels.size());
            labels.clear();
            first.getWindow().getDecorView().findViewsWithText(labels, "Editor message", View.FIND_VIEWS_WITH_TEXT);
            assertEquals(1, labels.size());
            editor.setText("42");
            first.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
            idle();
            assertEquals("original", preference.getText());
            preference.setOnPreferenceChangeListener(null);
            preference.performClick();
            dialog(activity).<EditText>findViewById(android.R.id.edit).setText("cancelled");
            dialog(activity).getButton(DialogInterface.BUTTON_NEGATIVE).performClick();
            idle();
            assertEquals("original", preference.getText());
            preference.performClick();
            dialog(activity).<EditText>findViewById(android.R.id.edit).setText("draft");
            activity.recreate();
            idle();
            OfdAlertDialog restored = dialog(activity);
            assertEquals("draft", restored.<EditText>findViewById(android.R.id.edit).getText().toString());
            restored.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
            idle();
            activity.recreate();
            idle();
            EditTextPreference persisted = page(activity).findPreference("comparison_text");
            assertEquals("draft", persisted.getText());
            assertEquals("draft", persisted.getSummary());
        }
    }

    @Test public void hiddenAttachedAnchorFallsBackToDialogAndCanShowPopupAgain() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs_more")) {
            PrefsPage page = page(activity);
            OfdDropDownPreference preference = page.findPreference("comparison_popup");
            layout(activity);
            RecyclerView list = page.getListView();
            int index = ((PreferenceGroup.PreferencePositionCallback) list.getAdapter())
                    .getPreferenceAdapterPosition(preference);
            View anchor = list.findViewHolderForAdapterPosition(index).itemView;
            anchor.setVisibility(View.INVISIBLE);
            assertTrue(anchor.isAttachedToWindow());
            preference.performClick();
            OfdAlertDialog fallback = dialog(activity);
            assertTrue(fallback.getListView().isAttachedToWindow());
            assertTrue(popup() == null || !popup().isShowing());
            fallback.cancel();
            idle();
            anchor.setVisibility(View.VISIBLE);
            layout(activity);
            assertTrue(anchor.getGlobalVisibleRect(new Rect()));
            preference.performClick();
            assertTrue(popup().isShowing());
            popup().dismiss();
        }
    }

    @Test public void popupChoosesVetoesCancelsAndFallsBackWhenRowDetached() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs_more")) {
            PrefsPage page = page(activity);
            OfdDropDownPreference preference = page.findPreference("comparison_popup");
            preference.setValue("a");
            layout(activity);
            preference.performClick();
            PopupWindow popup = popup();
            assertNotNull(popup);
            assertTrue(popup.isShowing());
            assertNull(activity.get().getSupportFragmentManager().findFragmentByTag("androidx.preference.PreferenceFragment.DIALOG"));
            ListView list = findList(popup.getContentView());
            assertNotNull(list);
            assertEquals(0, list.getCheckedItemPosition());
            View selectedRow = list.getAdapter().getView(0, null, list);
            assertTrue(selectedRow.createAccessibilityNodeInfo().isCheckable());
            assertTrue(selectedRow.createAccessibilityNodeInfo().isChecked());
            assertEquals("Другое", list.getAdapter().getItem(1).toString());
            list.performItemClick(null, 1, 1);
            idle();
            assertEquals("b", preference.getValue());
            preference.setOnPreferenceChangeListener((p, value) -> false);
            preference.performClick();
            ListView reopened = findList(popup().getContentView());
            assertEquals(1, reopened.getCheckedItemPosition());
            reopened.performItemClick(null, 0, 0);
            idle();
            assertEquals("b", preference.getValue());
            preference.performClick();
            popup().dismiss();
            assertEquals("b", preference.getValue());
            preference.setOnPreferenceChangeListener(null);
            preference.performClick();
            PopupWindow disabled = popup();
            ListView disabledList = findList(disabled.getContentView());
            preference.setEnabled(false);
            assertFalse(disabled.isShowing());
            disabledList.performItemClick(null, 0, 0);
            assertEquals("b", preference.getValue());
            preference.setEnabled(true);
            preference.performClick();
            PopupWindow detached = popup();
            ((ViewGroup) page.getListView().getParent()).removeView(page.getListView());
            assertFalse(detached.isShowing());
            preference.performClick();
            assertTrue(dialog(activity).isShowing());
        }
    }

    @Test public void fragmentCallbackInterceptsAndCustomListKeepsAndroidxDialog() {
        try (ActivityController<MainActivity> activity = open("cmp_prefs")) {
            CallbackPage callback = new CallbackPage();
            activity.get().getSupportFragmentManager().beginTransaction()
                    .replace(R.id.pg_prefs, callback).commitNow();
            callback.findPreference("choice").performClick();
            assertEquals(1, callback.calls);
            assertNull(activity.get().getSupportFragmentManager().findFragmentByTag("androidx.preference.PreferenceFragment.DIALOG"));
            callback.intercept = false;
            callback.findPreference("custom").performClick();
            activity.get().getSupportFragmentManager().executePendingTransactions();
            DialogFragment fragment = (DialogFragment) activity.get().getSupportFragmentManager()
                    .findFragmentByTag("androidx.preference.PreferenceFragment.DIALOG");
            assertTrue(fragment.requireDialog() instanceof androidx.appcompat.app.AlertDialog);
            assertEquals(2, callback.calls);
        }
    }

    public static class CallbackPage extends OfdPreferenceFragment
            implements PreferenceFragmentCompat.OnPreferenceDisplayDialogCallback {
        int calls;
        boolean intercept = true;
        @Override public void onCreatePreferences(Bundle state, String root) {
            setPreferenceScreen(getPreferenceManager().createPreferenceScreen(requireContext()));
            ListPreference standard = new ListPreference(requireContext());
            standard.setKey("choice");
            standard.setEntries(new CharSequence[]{"A", "B"});
            standard.setEntryValues(new CharSequence[]{"a", "b"});
            getPreferenceScreen().addPreference(standard);
            ListPreference custom = new ListPreference(requireContext()) {};
            custom.setKey("custom");
            custom.setEntries(new CharSequence[]{"C", "D"});
            custom.setEntryValues(new CharSequence[]{"c", "d"});
            getPreferenceScreen().addPreference(custom);
        }
        @Override public boolean onPreferenceDisplayDialog(PreferenceFragmentCompat caller, Preference preference) {
            calls++;
            return intercept;
        }
    }

    private static ActivityController<MainActivity> open(String route) {
        ActivityController<MainActivity> activity = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", route)).setup();
        idle();
        activity.get().getSupportFragmentManager().executePendingTransactions();
        return activity;
    }
    private static PrefsPage page(ActivityController<MainActivity> activity) {
        return (PrefsPage) activity.get().getSupportFragmentManager().findFragmentById(R.id.pg_prefs);
    }
    private static OfdAlertDialog dialog(ActivityController<MainActivity> activity) {
        FragmentManager fragments = activity.get().getSupportFragmentManager();
        fragments.executePendingTransactions();
        idle();
        DialogFragment fragment = (DialogFragment) fragments.findFragmentByTag("androidx.preference.PreferenceFragment.DIALOG");
        assertNotNull(fragment);
        assertTrue(fragment.requireDialog() instanceof OfdAlertDialog);
        return (OfdAlertDialog) fragment.requireDialog();
    }
    private static void idle() { Shadows.shadowOf(Looper.getMainLooper()).idle(); }
    private static PopupWindow popup() {
        return Shadows.shadowOf(RuntimeEnvironment.getApplication()).getLatestPopupWindow();
    }
    private static void layout(ActivityController<MainActivity> activity) {
        View root = activity.get().findViewById(android.R.id.content);
        root.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 400, 800);
        idle();
    }
    private static ListView findList(View view) {
        if (view instanceof ListView) return (ListView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ListView list = findList(group.getChildAt(i));
                if (list != null) return list;
            }
        }
        return null;
    }
}
