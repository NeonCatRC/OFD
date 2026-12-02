package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.SparseArray;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.widget.OfdLinearProgressIndicator;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h800dp-mdpi")
public class LinearProgressIndicatorTest {
    private Context context() {
        return new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_Ofd);
    }

    @Test public void xmlRangeAndClampingUseStandardProgressBarContract() {
        OfdLinearProgressIndicator progress = new OfdLinearProgressIndicator(context(),
                Robolectric.buildAttributeSet().addAttribute(android.R.attr.max, "10")
                        .addAttribute(android.R.attr.progress, "6")
                        .addAttribute(android.R.attr.secondaryProgress, "8").build());
        assertFalse(progress.isIndeterminate());
        assertEquals(6, progress.getProgress());
        assertEquals(8, progress.getSecondaryProgress());
        progress.setProgress(20);
        progress.setSecondaryProgress(-2);
        assertEquals(10, progress.getProgress());
        assertEquals(0, progress.getSecondaryProgress());
        progress.setMax(0);
        progress.setProgress(100);
        assertEquals(0, progress.getProgress());
        assertEquals(0, progress.getMax());
    }

    @Test public void hierarchyParcelRestoresRangeBeforePrimaryAndBufferedProgress() {
        OfdLinearProgressIndicator progress = new OfdLinearProgressIndicator(context());
        progress.setId(1234);
        progress.setMax(1000);
        progress.setMin(200);
        progress.setProgress(550);
        progress.setSecondaryProgress(800);
        SparseArray<Parcelable> hierarchy = new SparseArray<>();
        progress.saveHierarchyState(hierarchy);
        Parcel parcel = Parcel.obtain();
        parcel.writeSparseArray(hierarchy);
        parcel.setDataPosition(0);
        SparseArray<Parcelable> restored = parcel.readSparseArray(getClass().getClassLoader());
        parcel.recycle();
        OfdLinearProgressIndicator replacement = new OfdLinearProgressIndicator(context());
        replacement.setId(1234);
        replacement.restoreHierarchyState(restored);
        assertEquals(200, replacement.getMin());
        assertEquals(1000, replacement.getMax());
        assertEquals(550, replacement.getProgress());
        assertEquals(800, replacement.getSecondaryProgress());
    }

    @Test public void accessibilityExposesDeterminateRangeAndProgressBarRole() {
        try (ActivityController<MainActivity> host = Robolectric.buildActivity(MainActivity.class).setup()) {
            OfdLinearProgressIndicator progress = new OfdLinearProgressIndicator(host.get());
            host.get().setContentView(progress);
            progress.setMax(4);
            progress.setProgress(2);
            AccessibilityNodeInfo node = progress.createAccessibilityNodeInfo();
            assertEquals("android.widget.ProgressBar", node.getClassName().toString());
            assertEquals(0f, node.getRangeInfo().getMin(), 0f);
            assertEquals(4f, node.getRangeInfo().getMax(), 0f);
            assertEquals(2f, node.getRangeInfo().getCurrent(), 0f);
            assertFalse(node.isClickable());
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void primaryBufferAndTrackDrawDistinctTintsAndMirrorInRtl() {
        OfdLinearProgressIndicator progress = new OfdLinearProgressIndicator(context());
        progress.setProgressTintList(ColorStateList.valueOf(Color.RED));
        progress.setSecondaryProgressTintList(ColorStateList.valueOf(Color.GREEN));
        progress.setProgressBackgroundTintList(ColorStateList.valueOf(Color.BLUE));
        progress.setProgress(25);
        progress.setSecondaryProgress(50);
        progress.measure(View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        assertEquals(6, progress.getMeasuredHeight());
        progress.layout(0, 0, 200, 6);
        Bitmap ltr = Bitmap.createBitmap(200, 6, Bitmap.Config.ARGB_8888);
        progress.draw(new Canvas(ltr));
        assertEquals(Color.RED, ltr.getPixel(20, 3));
        assertEquals(Color.GREEN, ltr.getPixel(70, 3));
        assertEquals(Color.BLUE, ltr.getPixel(150, 3));
        progress.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        progress.layout(0, 0, 200, 6);
        Bitmap rtl = Bitmap.createBitmap(200, 6, Bitmap.Config.ARGB_8888);
        progress.draw(new Canvas(rtl));
        assertEquals(Color.BLUE, rtl.getPixel(20, 3));
        assertEquals(Color.GREEN, rtl.getPixel(130, 3));
        assertEquals(Color.RED, rtl.getPixel(180, 3));
    }
}
