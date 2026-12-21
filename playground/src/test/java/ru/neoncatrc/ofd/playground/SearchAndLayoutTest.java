package ru.neoncatrc.ofd.playground;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import ru.neoncatrc.ofd.widget.OfdCheckBox;
import ru.neoncatrc.ofd.widget.OfdSearchEditText;
import ru.neoncatrc.ofd.widget.OfdSearchView;
import ru.neoncatrc.ofd.widget.OfdSelectionBar;
import ru.neoncatrc.ofd.widget.OfdTabLayout;
import ru.neoncatrc.ofd.widget.OfdToolbar;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w320dp-h600dp-mdpi")
public class SearchAndLayoutTest {
    @Test @Config(sdk = {26, 34})
    public void composeReplaceSelectionSubmitRestoreAndClear() {
        try (ActivityController<MainActivity> host = open()) {
            OfdSearchView search = host.get().findViewById(R.id.pg_search);
            OfdSearchEditText editor = search.getEditText();
            editor.showIme(true);
            assertTrue(editor.isFocused());
            EditorInfo info = new EditorInfo();
            InputConnection input = editor.onCreateInputConnection(info);
            assertNotNull(input);
            assertEquals(EditorInfo.IME_ACTION_SEARCH, info.imeOptions & EditorInfo.IME_MASK_ACTION);
            assertTrue(input.setComposingText("пог", 1));
            assertFalse(editor.isInputComplete());
            assertTrue(input.finishComposingText());
            assertTrue(editor.isInputComplete());
            editor.selectAll();
            String query = "very long query ".repeat(20);
            assertTrue(input.commitText(query, 1));
            editor.setSelection(4, 28);
            editor.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
            assertFalse(editor.isFocused());

            host.recreate();
            search = host.get().findViewById(R.id.pg_search);
            editor = search.getEditText();
            assertEquals(query, editor.getText().toString());
            assertEquals(4, editor.getSelectionStart());
            assertEquals(28, editor.getSelectionEnd());
            View clear = search.findViewById(ru.neoncatrc.ofd.R.id.ofd_search_clear);
            assertEquals(View.VISIBLE, clear.getVisibility());
            assertTrue(clear.getContentDescription().length() > 0);
            search.setEnabled(false);
            assertFalse(editor.isEnabled());
            assertFalse(clear.isEnabled());
            clear.performClick();
            assertEquals(query, editor.getText().toString());
            search.setEnabled(true);
            assertTrue(clear.performClick());
            assertEquals(0, editor.length());
            assertEquals(View.GONE, clear.getVisibility());
            assertTrue(editor.isFocused());
        }
    }

    @Test @Config(qualifiers = "ru-rRU-w320dp-h600dp-night-mdpi")
    public void softNightBackgroundFollowsTheSettingOnlyWhileAttached() {
        String setting = "flyme_dark_mode_preference_color";
        try (ActivityController<MainActivity> host = open()) {
            OfdSearchView search = host.get().findViewById(R.id.pg_search);
            OfdSearchEditText editor = search.getEditText();
            Drawable normal = editor.getBackground();
            Settings.Global.putString(editor.getContext().getContentResolver(), setting, "#262626");
            shadowOf(Looper.getMainLooper()).idle();
            Drawable soft = editor.getBackground();
            assertNotSame(normal, soft);
            ViewGroup parent = (ViewGroup) search.getParent();
            parent.removeView(search);
            Settings.Global.putString(editor.getContext().getContentResolver(), setting, "#000000");
            shadowOf(Looper.getMainLooper()).idle();
            assertSame(soft, editor.getBackground());
            parent.addView(search);
            assertSame(normal, editor.getBackground());
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void narrowLargeTextKeepsCommandsCounterSearchAndTabIndicatorVisible() {
        float original = RuntimeEnvironment.getFontScale();
        RuntimeEnvironment.setFontScale(2f);
        try (ActivityController<MainActivity> host = open()) {
            OfdSelectionBar bar = new OfdSelectionBar(host.get());
            OfdSearchView search = host.get().findViewById(R.id.pg_search);
            OfdTabLayout tabs = new OfdTabLayout(host.get());
            tabs.setTabs("Установленные приложения", "Другие", "Система");
            for (int direction : new int[]{View.LAYOUT_DIRECTION_LTR, View.LAYOUT_DIRECTION_RTL}) {
                bar.setLayoutDirection(direction);
                bar.setSelection(23, 24);
                measure(bar, 320);
                TextView cancel = (TextView) bar.getChildAt(0);
                TextView count = (TextView) bar.getChildAt(1);
                TextView all = (TextView) bar.getChildAt(2);
                for (TextView label : new TextView[]{cancel, count, all}) {
                    assertTrue(label.getWidth() > 0 && label.getBottom() <= bar.getHeight());
                    assertTrue(label.getLineCount() > 0);
                    assertEquals(0, label.getLayout().getEllipsisCount(label.getLineCount() - 1));
                }
                assertTrue(count.getTop() >= Math.max(cancel.getBottom(), all.getBottom()));
                assertTrue(direction == View.LAYOUT_DIRECTION_RTL
                        ? all.getRight() <= cancel.getLeft() : cancel.getRight() <= all.getLeft());
                search.setLayoutDirection(direction);
                measure(search, 320);
                OfdSearchEditText editor = search.getEditText();
                View icon = ((ViewGroup) editor.getParent()).getChildAt(1);
                assertTrue(editor.getPaddingStart() >= 8 + icon.getWidth() + 6);
                assertTrue(editor.getHeight() >= editor.getLayout().getHeight());
                tabs.setLayoutDirection(direction);
                measure(tabs, 320);
                TextView label = (TextView) ((ViewGroup) tabs.getChildAt(0)).getChildAt(0);
                assertTrue(label.getWidth() <= 214);
                assertTrue(label.getLayout().getEllipsisCount(0) > 0);
                assertTrue(tabs.getHeight() >= label.getLayout().getHeight() + 6);
            }
        } finally {
            RuntimeEnvironment.setFontScale(original);
        }
    }

    @Test @Config(qualifiers = "ru-rRU-w391dp-h850dp-560dpi")
    public void clearIconUsesTwoIndependentlyRoundedInsets() {
        try (ActivityController<MainActivity> host = open()) {
            OfdSearchView search = host.get().findViewById(R.id.pg_search);
            search.getEditText().setText("ca");
            measure(search, 1256);
            View clear = search.findViewById(ru.neoncatrc.ofd.R.id.ofd_search_clear);
            assertEquals(32, clear.getPaddingStart());
            assertEquals(32, clear.getPaddingEnd());
            assertEquals(120, clear.getWidth());
            assertEquals(224, clear.getHeight());
        }
    }

    @Test @Config(qualifiers = "ru-rRU-w391dp-h850dp-560dpi")
    public void rowIndicatorReservesTheSameWidthAcrossAllSelectionStates() {
        try (ActivityController<MainActivity> host = open()) {
            OfdCheckBox box = new OfdCheckBox(host.get(), null, 0,
                    ru.neoncatrc.ofd.R.style.Widget_Ofd_CheckBox_ListIndicator);
            for (int state : new int[]{0, 1, 2, 1, 0}) {
                box.setChecked(state != 0, false);
                box.setActivated(state == 2);
                box.jumpDrawablesToCurrentState();
                box.measure(0, 0);
                assertEquals(86, box.getMeasuredWidth());
            }
        }
    }

    @Test public void toolbarWithLessSpaceThanTabsCannotProduceANegativeMeasureSpec() {
        try (ActivityController<MainActivity> host = open()) {
            OfdToolbar bar = new OfdToolbar(host.get());
            bar.setNavigationBack();
            OfdTabLayout tabs = new OfdTabLayout(host.get());
            tabs.setTabs("One", "Two");
            bar.setTabs(tabs);
            bar.measure(View.MeasureSpec.makeMeasureSpec(320, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(10, View.MeasureSpec.EXACTLY));
            bar.layout(0, 0, 320, 10);
            for (int i = 0; i < bar.getChildCount(); i++) {
                assertTrue(bar.getChildAt(i).getMeasuredHeight() < 100);
            }
        }
    }

    private static ActivityController<MainActivity> open() {
        return Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("open", "cmp_search")).setup();
    }

    private static void measure(View view, int width) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), 0);
        view.layout(0, 0, width, view.getMeasuredHeight());
    }
}
