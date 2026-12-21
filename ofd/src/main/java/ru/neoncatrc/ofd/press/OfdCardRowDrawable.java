package ru.neoncatrc.ofd.press;

import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

import ru.neoncatrc.ofd.R;

/**
 * Background of a row in a card-style list (settings): its piece of the card plus the press
 * highlight of the same shape. The position in the group picks the rounded corners: HEAD the top
 * ones, FOOT the bottom ones, ALONE all, MIDDLE none. Defaults: 16 dp side inset, 10 dp radius
 * (plain arc), card colour surface_container_lowest, highlight state_pressed at full alpha.
 */
public class OfdCardRowDrawable extends OfdPressDrawable {
    public static final int HEAD = 0;
    public static final int MIDDLE = 1;
    public static final int FOOT = 2;
    public static final int ALONE = 3;

    private final Paint mCardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mCardPath = new Path();
    private final RectF mCard = new RectF();
    private int mPosition = ALONE;
    private float mInset;

    public OfdCardRowDrawable() {
    }

    public OfdCardRowDrawable(Resources r, int position) {
        float dp = r.getDisplayMetrics().density;
        mPosition = position;
        mInset = 16 * dp;
        mRadius = r.getDimension(R.dimen.ofd_sys_radius_small);
        mCardPaint.setColor(r.getColor(R.color.ofd_sys_color_surface_container_lowest, null));
        setTint(r.getColor(R.color.ofd_sys_color_state_pressed, null), 0f, 1f);
    }

    @Override
    public void inflate(@NonNull Resources r, @NonNull XmlPullParser parser, @NonNull AttributeSet attrs,
                        @Nullable Resources.Theme theme) throws XmlPullParserException, IOException {
        mInset = 16 * r.getDisplayMetrics().density;
        mRadius = r.getDimension(R.dimen.ofd_sys_radius_small);
        mCardPaint.setColor(r.getColor(R.color.ofd_sys_color_surface_container_lowest, theme));
        setTint(r.getColor(R.color.ofd_sys_color_state_pressed, theme), 0f, 1f);
        super.inflate(r, parser, attrs, theme);
        TypedArray a = obtain(r, theme, attrs, R.styleable.OfdCardRowDrawable);
        mPosition = a.getInt(R.styleable.OfdCardRowDrawable_ofdRowPosition, mPosition);
        mInset = a.getDimension(R.styleable.OfdCardRowDrawable_ofdRowInset, mInset);
        mCardPaint.setColor(a.getColor(R.styleable.OfdCardRowDrawable_ofdRowColor, mCardPaint.getColor()));
        a.recycle();
    }

    public int getPosition() {
        return mPosition;
    }

    /** HEAD, MIDDLE, FOOT or ALONE: a list that moves its rows tells each one its new place. */
    public void setPosition(int position) {
        if (position == mPosition) return;
        mPosition = position;
        invalidateSelf();
    }

    @Override
    protected void shapeBounds(Rect b, RectF out) {
        out.set(b.left + mInset, b.top, b.right - mInset, b.bottom);
    }

    @Override
    protected float[] radii() {
        float r = mRadius;
        float top = mPosition == HEAD || mPosition == ALONE ? r : 0;
        float bottom = mPosition == FOOT || mPosition == ALONE ? r : 0;
        return new float[]{top, top, top, top, bottom, bottom, bottom, bottom};
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        shapeBounds(getBounds(), mCard);
        mCardPath.reset();
        mCardPath.addRoundRect(mCard, radii(), Path.Direction.CW);
        int alpha = mCardPaint.getAlpha();
        mCardPaint.setAlpha((alpha * getAlpha() + 127) / 255);
        mCardPaint.setColorFilter(getColorFilter());
        canvas.drawPath(mCardPath, mCardPaint);
        mCardPaint.setAlpha(alpha);
        super.draw(canvas);
    }

    /** The highlight stays inside the row's piece of the card. */
    @Override
    public boolean isProjected() {
        return false;
    }
}
