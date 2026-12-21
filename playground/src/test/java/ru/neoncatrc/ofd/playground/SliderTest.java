package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.SparseArray;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ru.neoncatrc.ofd.preference.OfdSliderPreference;
import ru.neoncatrc.ofd.widget.OfdSlider;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class SliderTest {
    private Context context() {
        return new ContextThemeWrapper(RuntimeEnvironment.getApplication(), ru.neoncatrc.ofd.R.style.Theme_Ofd);
    }

    @Test public void xmlControlsKeyboardAndDisabledInput() {
        try (ActivityController<MainActivity> host = open("cmp_slider")) {
            OfdSlider level = host.get().findViewById(R.id.pg_level);
            assertTrue(level.isFocusable());
            assertTrue(key(level, KeyEvent.KEYCODE_DPAD_RIGHT));
            assertEquals(36f, level.getValue(), .0001f);
            OfdSlider balance = host.get().findViewById(R.id.pg_balance);
            assertTrue(key(balance, KeyEvent.KEYCODE_DPAD_LEFT));
            assertEquals(-.5f, balance.getValue(), 0);
            assertTrue(key(balance, KeyEvent.KEYCODE_MOVE_END));
            assertEquals(2f, balance.getValue(), 0);
            assertTrue(key(balance, KeyEvent.KEYCODE_MOVE_HOME));
            assertEquals(-2f, balance.getValue(), 0);
            OfdSlider disabled = host.get().findViewById(R.id.pg_disabled_slider);
            assertFalse(disabled.isEnabled());
            assertFalse(key(disabled, KeyEvent.KEYCODE_DPAD_LEFT));
            touch(disabled, MotionEvent.ACTION_DOWN, 0, 20);
            touch(disabled, MotionEvent.ACTION_UP, 0, 20);
            assertEquals(70f, disabled.getValue(), 0);
            OfdSlider volume = host.get().findViewById(R.id.pg_volume);
            assertEquals(OfdSlider.VERTICAL, volume.getOrientation());
            assertTrue(key(volume, KeyEvent.KEYCODE_DPAD_UP));
            assertEquals(70f, volume.getValue(), 0);
            host.recreate();
            OfdSlider restored = host.get().findViewById(R.id.pg_volume);
            assertEquals(70f, restored.getValue(), 0);
            TextView label = host.get().findViewById(R.id.pg_volume_title);
            assertEquals(restored.getId(), label.getLabelFor());
            assertNull(restored.getContentDescription());
            assertEquals(host.get().getString(R.string.pg_slider_value, host.get().getString(R.string.pg_volume), "70"),
                    label.getText().toString());
        }
    }

    @Test public void previewSnapsAndTicksOnlyWhenStepChangesAndCancelRollsBack() {
        final List<String> events = new ArrayList<>();
        OfdSlider slider = new OfdSlider(context()) {
            @Override public boolean performHapticFeedback(int effect) {
                events.add("tick");
                return true;
            }
        };
        size(slider, 230, 48);
        slider.setRange(0, 10, 2);
        slider.setValue(2);
        slider.setOnChangeListener(new OfdSlider.OnChangeListener() {
            @Override public void onStartTrackingTouch(OfdSlider view) { events.add("start"); }
            @Override public void onValueChanged(OfdSlider view, float value, boolean fromUser) {
                events.add((fromUser ? "user " : "app ") + value);
            }
            @Override public void onStopTrackingTouch(OfdSlider view, boolean canceled) {
                events.add(canceled ? "cancel" : "commit");
            }
        });
        touch(slider, MotionEvent.ACTION_DOWN, 55, 24);
        touch(slider, MotionEvent.ACTION_MOVE, 132, 24);
        touch(slider, MotionEvent.ACTION_MOVE, 134, 24);
        touch(slider, MotionEvent.ACTION_CANCEL, 134, 24);
        assertEquals(Arrays.asList("start", "user 6.0", "tick", "app 2.0", "cancel"), events);
        assertEquals(2f, slider.getValue(), 0);
        events.clear();
        slider.setHapticFeedbackEnabled(false);
        touch(slider, MotionEvent.ACTION_DOWN, 229, 24);
        touch(slider, MotionEvent.ACTION_UP, 229, 24);
        assertEquals(Arrays.asList("start", "user 10.0", "commit"), events);
        touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
        slider.setEnabled(false);
        assertFalse(slider.isTrackingTouch());
        assertEquals(10f, slider.getValue(), 0);
        assertEquals("cancel", events.get(events.size() - 1));
    }

    @Test public void accessibilityControlsUseNumericDirectionAndDisabledState() {
        try (ActivityController<MainActivity> host = open("cmp_slider")) {
            OfdSlider slider = host.get().findViewById(R.id.pg_balance);
            slider.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            AccessibilityNodeInfo info = slider.createAccessibilityNodeInfo();
            assertEquals("android.widget.SeekBar", info.getClassName().toString());
            assertEquals(-2f, info.getRangeInfo().getMin(), 0);
            assertEquals(2f, info.getRangeInfo().getMax(), 0);
            assertTrue(info.getActionList().contains(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS));
            assertTrue(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
            assertEquals(.5f, slider.getValue(), 0);
            assertTrue(setProgress(slider, 1.8f));
            assertEquals(2f, slider.createAccessibilityNodeInfo().getRangeInfo().getCurrent(), 0);
            assertFalse(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
            assertFalse(setProgress(slider, Float.NaN));
            slider.setEnabled(false);
            assertFalse(setProgress(slider, -2f));
            assertFalse(slider.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
            assertFalse(slider.createAccessibilityNodeInfo().getActionList().contains(
                    AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS));
            assertEquals(2f, slider.getValue(), 0);
        }
    }

    @Test public void rangeReplacementAndHidingCancelBeforeTheNextRelease() {
        try (ActivityController<MainActivity> host = open("cmp_slider")) {
            OfdSlider slider = host.get().findViewById(R.id.pg_level);
            List<Boolean> canceled = new ArrayList<>();
            slider.setOnChangeListener(new OfdSlider.OnChangeListener() {
                @Override public void onValueChanged(OfdSlider view, float value, boolean fromUser) {}
                @Override public void onStopTrackingTouch(OfdSlider view, boolean cancel) { canceled.add(cancel); }
            });
            touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
            slider.setRange(0, 20, 2);
            touch(slider, MotionEvent.ACTION_UP, 0, 24);
            assertEquals(20f, slider.getValue(), 0);
            touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
            slider.setVisibility(View.INVISIBLE);
            assertEquals(20f, slider.getValue(), 0);
            assertEquals(Arrays.asList(true, true), canceled);
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void inputAndTrackAgreeInRtlAndVerticalModes() {
        OfdSlider slider = new OfdSlider(context());
        slider.setValue(25);
        size(slider, 230, 48);
        Bitmap bitmap = Bitmap.createBitmap(230, 48, Bitmap.Config.ARGB_8888);
        slider.draw(new Canvas(bitmap));
        int active = bitmap.getPixel(35, 24);
        int track = bitmap.getPixel(195, 24);
        assertNotEquals(active, track);
        slider.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        size(slider, 230, 48);
        slider.draw(new Canvas(bitmap));
        assertEquals(track, bitmap.getPixel(35, 24));
        assertEquals(active, bitmap.getPixel(195, 24));
        touch(slider, MotionEvent.ACTION_DOWN, 15, 24);
        touch(slider, MotionEvent.ACTION_UP, 15, 24);
        assertEquals(100f, slider.getValue(), 0);
        assertTrue(key(slider, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertEquals(99f, slider.getValue(), .0001f);
        slider.setOrientation(OfdSlider.VERTICAL);
        size(slider, 48, 230);
        touch(slider, MotionEvent.ACTION_DOWN, 24, 215);
        assertEquals(0f, slider.getValue(), 0);
        touch(slider, MotionEvent.ACTION_UP, 24, 165);
        assertEquals(25f, slider.getValue(), 0);
        bitmap = Bitmap.createBitmap(48, 230, Bitmap.Config.ARGB_8888);
        slider.draw(new Canvas(bitmap));
        assertEquals(active, bitmap.getPixel(24, 195));
        assertEquals(track, bitmap.getPixel(24, 35));
    }

    @Test public void parcelRestoresCommittedValueAndProgrammaticRangeDuringDrag() {
        OfdSlider slider = new OfdSlider(context());
        slider.setId(R.id.pg_balance);
        slider.setRange(-5, 5, 0.5f);
        slider.setValue(-1.5f);
        slider.setOrientation(OfdSlider.VERTICAL);
        size(slider, 48, 230);
        touch(slider, MotionEvent.ACTION_DOWN, 24, 10);
        assertEquals(5f, slider.getValue(), 0);
        SparseArray<Parcelable> hierarchy = new SparseArray<>();
        slider.saveHierarchyState(hierarchy);
        Parcel parcel = Parcel.obtain();
        parcel.writeSparseArray(hierarchy);
        parcel.setDataPosition(0);
        SparseArray<Parcelable> restored = parcel.readSparseArray(getClass().getClassLoader());
        parcel.recycle();
        OfdSlider replacement = new OfdSlider(context());
        replacement.setId(R.id.pg_balance);
        replacement.restoreHierarchyState(restored);
        assertEquals(-1.5f, replacement.getValue(), 0);
        assertEquals(.5f, replacement.getRange().stepSize, 0);
        assertEquals(OfdSlider.VERTICAL, replacement.getOrientation());
        assertFalse(replacement.isTrackingTouch());
    }

    @Test public void preferencePersistsOnceAtReleaseAndRevertsRejectedValues() {
        try (ActivityController<MainActivity> host = open("cmp_slider_prefs")) {
            SliderPages.Settings page = settings(host);
            OfdSliderPreference preference = page.findPreference("pg_volume_limit");
            preference.setValue(50);
            layout(host);
            OfdSlider slider = row(page, 0);
            TextView volume = page.getListView().findViewHolderForAdapterPosition(0).itemView
                    .findViewById(android.R.id.title);
            TextView balance = page.getListView().findViewHolderForAdapterPosition(1).itemView
                    .findViewById(android.R.id.title);
            assertEquals(balance.getCurrentTextColor(), volume.getCurrentTextColor());
            assertEquals(50f, slider.getValue(), 0);
            touch(slider, MotionEvent.ACTION_DOWN, slider.getWidth(), 24);
            assertEquals(100f, slider.getValue(), 0);
            assertEquals(50f, preference.getValue(), 0);
            touch(slider, MotionEvent.ACTION_UP, slider.getWidth(), 24);
            assertEquals(50f, slider.getValue(), 0);
            assertFalse(setProgress(slider, 100));
            assertEquals(50f, preference.getValue(), 0);
            List<Object> changes = new ArrayList<>();
            preference.setOnPreferenceChangeListener((p, value) -> changes.add(value));
            touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
            touch(slider, MotionEvent.ACTION_CANCEL, 0, 24);
            assertTrue(changes.isEmpty());
            touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
            touch(slider, MotionEvent.ACTION_MOVE, slider.getWidth(), 24);
            touch(slider, MotionEvent.ACTION_UP, slider.getWidth(), 24);
            assertEquals(Arrays.asList(100f), changes);
            assertEquals(100f, preference.getSharedPreferences().getFloat("pg_volume_limit", 0), 0);
            assertTrue(key(row(page, 1), KeyEvent.KEYCODE_DPAD_LEFT));
            host.recreate();
            layout(host);
            assertEquals(100f, row(settings(host), 0).getValue(), 0);
            assertEquals(-.5f, row(settings(host), 1).getValue(), 0);
        }
    }

    @Test public void modelUpdateBetweenDragAndRebindWinsOverStaleGesture() {
        try (ActivityController<MainActivity> host = open("cmp_slider_prefs")) {
            SliderPages.Settings page = settings(host);
            OfdSliderPreference pref = page.findPreference("pg_volume_limit");
            pref.setValue(50);
            layout(host);
            OfdSlider slider = row(page, 0);
            touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
            pref.setValue(60);
            touch(slider, MotionEvent.ACTION_UP, 0, 24);
            assertEquals(60f, pref.getValue(), 0);
            assertEquals(60f, slider.getValue(), 0);
            touch(slider, MotionEvent.ACTION_DOWN, 0, 24);
            pref.setRange(20, 100, 20);
            touch(slider, MotionEvent.ACTION_UP, 0, 24);
            assertEquals(60f, pref.getValue(), 0);
            assertEquals(60f, slider.getValue(), 0);
        }
    }

    @Test @Config(qualifiers = "w320dp-h800dp-mdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void longSettingTitleWrapsAndLeavesTheValueAndSliderAccessibleAtLargeFont() {
        float original = RuntimeEnvironment.getFontScale();
        RuntimeEnvironment.setFontScale(1.8f);
        try (ActivityController<MainActivity> host = open("cmp_slider_prefs")) {
            SliderPages.Settings page = settings(host);
            OfdSliderPreference setting = page.findPreference("pg_volume_limit");
            setting.setTitle("Максимальная громкость воспроизведения музыки в наушниках");
            layout(host);
            View content = host.get().findViewById(android.R.id.content);
            size(content, 320, 800);
            View item = page.getListView().findViewHolderForAdapterPosition(0).itemView;
            TextView title = item.findViewById(android.R.id.title);
            TextView number = item.findViewById(ru.neoncatrc.ofd.R.id.ofd_slider_value);
            OfdSlider slider = row(page, 0);
            assertEquals(setting.getTitle(), title.getText().toString());
            assertTrue("Long setting must wrap", title.getLineCount() > 1);
            assertTrue(number.getWidth() > 0 && title.getRight() <= number.getLeft());
            assertTrue(slider.getHeight() >= 48 && slider.getBottom() <= item.getHeight());
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, title.getImportantForAccessibility());
            assertEquals(setting.getTitle(), slider.createAccessibilityNodeInfo().getContentDescription());
        } finally {
            RuntimeEnvironment.setFontScale(original);
        }
    }

    private static boolean setProgress(OfdSlider slider, float value) {
        Bundle args = new Bundle();
        args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value);
        return slider.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(), args);
    }

    private static boolean key(OfdSlider slider, int code) {
        return slider.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
    }

    private static void touch(OfdSlider slider, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(0, 10, action, x, y, 0);
        slider.dispatchTouchEvent(event);
        event.recycle();
    }

    private static ActivityController<MainActivity> open(String page) {
        ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class,
                new Intent().putExtra("open", page)).setup();
        layout(host);
        return host;
    }

    private static void layout(ActivityController<MainActivity> host) {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        host.get().getSupportFragmentManager().executePendingTransactions();
        size(host.get().findViewById(android.R.id.content), 400, 800);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static void size(View view, int width, int height) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, width, height);
    }

    private static SliderPages.Settings settings(ActivityController<MainActivity> host) {
        return (SliderPages.Settings) host.get().getSupportFragmentManager().findFragmentById(R.id.pg_prefs);
    }

    private static OfdSlider row(SliderPages.Settings page, int position) {
        return page.getListView().findViewHolderForAdapterPosition(position).itemView
                .findViewById(ru.neoncatrc.ofd.R.id.ofd_preference_slider);
    }
}
