package ru.neoncatrc.ofd.playground;

import android.graphics.Rect;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckedTextView;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.PopupWindow;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import ru.neoncatrc.ofd.widget.OfdPopupMenu;
import ru.neoncatrc.ofd.widget.OfdToolbar;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class PopupMenuBehaviorTest {
    @Test public void choiceMenuHasSeparatorsAndNoWindowShadow() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdPopupMenu menu = new OfdPopupMenu(host.get(), anchor(host, 400));
            menu.setSingleChoice(true);
            menu.getMenu().add("First").setCheckable(true).setChecked(true);
            menu.getMenu().add("Second").setCheckable(true);
            menu.show();
            assertEquals(0f, popup().getElevation(), 0.01f);
            ListView list = list(popup().getContentView());
            assertNotNull(list.getDivider());
            assertEquals(1, list.getDividerHeight());
            assertEquals(0, list.getCheckedItemPosition());
            CheckedTextView text = (CheckedTextView) list.getAdapter().getView(0, null, list);
            assertEquals(15f, text.getTextSize(), 0.01f);
            assertTrue(text.isChecked());
            menu.dismiss();
        }
    }

    @Test @Config(sdk = {26, 34})
    public void toolbarOverflowUsesItsOwnCardAndRowSpacing() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdToolbar bar = new OfdToolbar(host.get());
            host.get().setContentView(bar);
            bar.getMenu().add("More").setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
            shadowOf(Looper.getMainLooper()).idle();
            View decor = host.get().getWindow().getDecorView();
            decor.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, 400, 800);
            assertTrue(bar.showOverflowMenu());
            assertEquals(16f, popup().getElevation(), 0.01f);
            ListView list = list(popup().getContentView());
            View row = list.getAdapter().getView(0, null, list);
            assertEquals(8, row.getPaddingTop());
            assertEquals(8, row.getPaddingBottom());
            CheckedTextView text = row.findViewById(android.R.id.title);
            assertEquals(15f, text.getTextSize(), 0.01f);
            assertEquals(18, text.getPaddingStart());
            assertEquals(12, text.getPaddingTop());
            assertTrue(bar.hideOverflowMenu());
        }
    }

    @Test public void repeatedShowOwnsOneWindowAndOneDismissal() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdPopupMenu menu = new OfdPopupMenu(host.get(), anchor(host, 400));
            menu.getMenu().add("Action");
            int[] dismissed = {0};
            menu.setOnDismissListener(value -> dismissed[0]++);
            menu.show();
            PopupWindow first = popup();
            menu.show();
            assertSame(first, popup());
            menu.dismiss();
            menu.dismiss();
            assertFalse(first.isShowing());
            assertEquals(1, dismissed[0]);
        }
    }

    @Test public void disabledAndStaleRowsCannotDismissOrDispatch() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdPopupMenu menu = new OfdPopupMenu(host.get(), anchor(host, 400));
            menu.getMenu().add("Disabled").setEnabled(false);
            menu.getMenu().add("Enabled");
            int[] clicked = {0};
            menu.setOnMenuItemClickListener(item -> { clicked[0]++; return true; });
            menu.show();
            ListView list = list(popup().getContentView());
            assertFalse(list.getAdapter().areAllItemsEnabled());
            View disabled = list.getAdapter().getView(0, null, list);
            assertFalse(disabled.isEnabled());
            assertFalse(disabled.findViewById(android.R.id.title).createAccessibilityNodeInfo().isCheckable());
            list.performItemClick(null, 0, 0);
            assertTrue(menu.isShowing());
            assertEquals(0, clicked[0]);
            menu.dismiss();
            list.performItemClick(null, 1, 1);
            assertEquals(0, clicked[0]);
        }
    }

    @Test public void detachedOrHiddenAnchorsCannotLeaveWindowsOpen() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            Button anchor = anchor(host, 400);
            OfdPopupMenu menu = new OfdPopupMenu(host.get(), anchor);
            menu.getMenu().add("Action");
            anchor.setVisibility(View.INVISIBLE);
            menu.show();
            assertFalse(menu.isShowing());
            anchor.setVisibility(View.VISIBLE);
            menu.show();
            assertTrue(menu.isShowing());
            ((ViewGroup) anchor.getParent()).removeView(anchor);
            assertFalse(menu.isShowing());
            menu.show();
            assertFalse(menu.isShowing());
        }
    }

    @Test public void checkableItemsRenderStateOwnedByMenuAction() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdPopupMenu menu = new OfdPopupMenu(host.get(), anchor(host, 400));
            MenuItem item = menu.getMenu().add("Option").setCheckable(true).setChecked(true);
            int[] clicked = {0};
            item.setOnMenuItemClickListener(value -> {
                assertTrue(value.isChecked());
                value.setChecked(false);
                clicked[0]++;
                return true;
            });
            menu.show();
            ListView list = list(popup().getContentView());
            View row = list.getAdapter().getView(0, null, list);
            CheckedTextView text = row.findViewById(android.R.id.title);
            assertTrue(text.isChecked());
            list.performItemClick(row, 0, 0);
            assertFalse(item.isChecked());
            assertEquals(1, clicked[0]);
            assertFalse(menu.isShowing());
            menu.show();
            ListView reopened = list(popup().getContentView());
            CheckedTextView updated = reopened.getAdapter().getView(0, null, reopened)
                    .findViewById(android.R.id.title);
            assertFalse(updated.isChecked());
            menu.dismiss();
        }
    }

    @Test @Config(qualifiers = "w160dp-h300dp-mdpi")
    public void longLabelsFitNarrowVisibleWindow() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            Button anchor = anchor(host, 160);
            OfdPopupMenu menu = new OfdPopupMenu(host.get(), anchor);
            menu.getMenu().add("A long action that cannot fit in this narrow window");
            menu.show();
            Rect frame = new Rect();
            anchor.getWindowVisibleDisplayFrame(frame);
            assertTrue(popup().getWidth() <= frame.width());
            assertTrue(popup().getWidth() > 0);
            menu.dismiss();
        }
    }

    private static Button anchor(ActivityController<MainActivity> host, int width) {
        FrameLayout content = new FrameLayout(host.get());
        Button button = new Button(host.get());
        button.setText("Open");
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(120, 48);
        params.topMargin = 64;
        content.addView(button, params);
        host.get().setContentView(content);
        View decor = host.get().getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, width, 800);
        return button;
    }

    private static PopupWindow popup() {
        return shadowOf(RuntimeEnvironment.getApplication()).getLatestPopupWindow();
    }

    private static ListView list(View view) {
        if (view instanceof ListView) return (ListView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ListView found = list(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }
}
