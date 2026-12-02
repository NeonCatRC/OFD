package ru.neoncatrc.ofd.widget;

import android.content.Context;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import ru.neoncatrc.ofd.R;

final class OfdTabStrip extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float indicatorWidth;
    private final float indicatorHeight;
    private final float indicatorBottom;
    private int selected = -1;
    private float left;
    private float right;
    private float targetLeft;
    private float targetRight;
    private ValueAnimator animator;
    private final PathInterpolator positionCurve = new PathInterpolator(.17f, .17f, .2f, 1f);
    private final PathInterpolator stretchCurve = new PathInterpolator(.33f, 0f, .83f, .83f);

    OfdTabStrip(Context context) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setWillNotDraw(false);
        TypedValue color = new TypedValue();
        boolean themed = context.getTheme().resolveAttribute(R.attr.ofdColorPrimary, color, true);
        paint.setColor(themed ? color.data : context.getColor(R.color.ofd_sys_color_primary_blue));
        indicatorWidth = getResources().getDimensionPixelSize(R.dimen.ofd_tab_indicator_width) / 2 * 2;
        indicatorHeight = getResources().getDimensionPixelSize(R.dimen.ofd_tab_indicator_height);
        indicatorBottom = getResources().getDimensionPixelSize(R.dimen.ofd_tab_indicator_bottom);
    }

    void setSelectedPosition(int position) {
        boolean animate = selected >= 0 && selected != position && isLaidOut() && ValueAnimator.areAnimatorsEnabled();
        selected = position;
        if (animator != null) animator.cancel();
        View tab = getChildAt(position);
        if (tab == null) { invalidate(); return; }
        targetLeft = (tab.getLeft() + tab.getRight() - indicatorWidth) / 2f;
        targetRight = targetLeft + indicatorWidth;
        if (!animate) { left = targetLeft; right = targetRight; invalidate(); return; }
        float fromLeft = left;
        float fromRight = right;
        animator = ValueAnimator.ofFloat(0, 1);
        animator.setDuration(400);
        animator.setInterpolator(null);
        animator.addUpdateListener(value -> {
            float progress = (float) value.getAnimatedValue();
            float movement = positionCurve.getInterpolation(progress);
            float stretch = progress < .325f ? stretchCurve.getInterpolation(progress / .325f)
                    : positionCurve.getInterpolation((1 - progress) / .675f);
            float width = indicatorWidth + (fromRight - fromLeft - indicatorWidth) * (1 - movement)
                    + indicatorWidth * stretch;
            if (targetLeft > fromLeft) {
                right = fromRight + (targetRight - fromRight) * movement;
                left = right - width;
            } else {
                left = fromLeft + (targetLeft - fromLeft) * movement;
                right = left + width;
            }
            invalidate();
        });
        animator.start();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        View tab = getChildAt(selected);
        if (tab != null && animator != null && animator.isRunning()
                && targetLeft == (tab.getLeft() + tab.getRight() - indicatorWidth) / 2f) return;
        setSelectedPosition(selected);
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        View tab = getChildAt(selected);
        if (tab == null) return;
        float top = getHeight() - indicatorBottom - indicatorHeight;
        if (tab instanceof TextView && ((TextView) tab).getLayout() != null) {
            TextView label = (TextView) tab;
            int contentHeight = label.getLayout().getHeight()
                    + label.getCompoundPaddingTop() + label.getCompoundPaddingBottom();
            top = Math.max(top, label.getTop() + (label.getHeight() + contentHeight) / 2);
        }
        top = Math.min(top, getHeight() - indicatorHeight);
        canvas.drawRoundRect(left, top,
                right, top + indicatorHeight, indicatorHeight / 2, indicatorHeight / 2, paint);
    }
}
