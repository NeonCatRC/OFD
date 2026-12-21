package ru.neoncatrc.ofd.playground;

import android.graphics.Canvas;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Isolate a broken demonstration without changing how exceptions are handled in OFD. */
final class SampleCard extends LinearLayout {
    private final String label;
    private boolean broken;

    SampleCard(MainActivity activity, String label) {
        super(activity);
        this.label = label;
    }

    private void fail(RuntimeException failure) {
        if (broken || !PlaygroundApp.guarded(getContext())) throw failure;
        broken = true;
        PlaygroundLog.record(label, failure);
        post(() -> {
            removeAllViews();
            TextView error = new TextView(getContext());
            error.setTextAppearance(ru.neoncatrc.ofd.R.style.TextAppearance_Ofd_Body_Small);
            error.setText(label + "\n" + failure.getClass().getSimpleName() + " · См. диагностику");
            addView(error);
            broken = false;
        });
    }

    @Override protected void onMeasure(int w, int h) {
        if (!broken) {
            try { super.onMeasure(w, h); return; }
            catch (RuntimeException error) { fail(error); }
        }
        setMeasuredDimension(resolveSize(0, w), resolveSize(getPaddingTop() + getPaddingBottom(), h));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (broken) return;
        try { super.onLayout(changed, l, t, r, b); }
        catch (RuntimeException error) { fail(error); }
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (broken) return;
        int count = canvas.save();
        try { super.dispatchDraw(canvas); }
        catch (RuntimeException error) { fail(error); }
        finally { canvas.restoreToCount(count); }
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (broken) return false;
        try { return super.dispatchTouchEvent(event); }
        catch (RuntimeException error) { fail(error); return true; }
    }
}
