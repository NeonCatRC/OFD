package ru.neoncatrc.ofd.widget;

import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.annotation.Nullable;
import androidx.annotation.StyleRes;
import androidx.core.text.TextDirectionHeuristicsCompat;

/**
 * The large title of {@link OfdToolbar} (spec: toolbar.md, «Большой заголовок»), drawn by the bar as
 * Flyme's collapsing toolbar draws it. Two places: expanded — at the start, its baseline on the bottom
 * of the expanded box; collapsed — the title's place in the bar's row, centred on the font's ascent and
 * descent. Between them the position moves in step with the fraction and the size along (0.4, 0,
 * 0.4, 1). Between the ends the expanded font is drawn scaled from the start of its baseline; at the
 * collapsed end the collapsed font is drawn as it is. The text is cut with an ellipsis to its place.
 */
final class CollapsingTitle {
    private static final Interpolator SIZE = new PathInterpolator(0.4f, 0f, 0.4f, 1f);

    private final View mView;
    private final TextPaint mPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Rect mCollapsed = new Rect();
    private final Rect mExpanded = new Rect();
    @Nullable private CharSequence mText;
    @Nullable private CharSequence mTextToDraw;
    private boolean mTextRtl;
    private boolean mDraw;
    private boolean mBoundsChanged;
    private float mCollapsedSize = 15f;
    private float mExpandedSize = 15f;
    @Nullable private Typeface mCollapsedTypeface;
    @Nullable private Typeface mExpandedTypeface;
    @Nullable private Typeface mTypeface;
    @Nullable private ColorStateList mCollapsedColor;
    @Nullable private ColorStateList mExpandedColor;
    @Nullable private int[] mState;
    private float mFraction;
    private float mSize;
    private float mScale = 1f;
    private float mCollapsedX;
    private float mCollapsedY;
    private float mExpandedX;
    private float mExpandedY;
    private float mX;
    private float mY;

    CollapsingTitle(View view) {
        mView = view;
    }

    void setText(@Nullable CharSequence text) {
        if (text != null && text.equals(mText)) return;
        mText = text;
        mTextToDraw = null;
        recalculate();
    }

    @Nullable
    CharSequence getText() {
        return mText;
    }

    /**
     * The colour, the size (whole pixels) and the font family of both ends. The family makes a plain
     * face of it ({@code Typeface.create(family, NORMAL)}); other attributes, letter spacing among
     * them, are not read.
     */
    void setTextAppearances(@StyleRes int collapsed, @StyleRes int expanded) {
        TypedArray a = mView.getContext().obtainStyledAttributes(collapsed,
                new int[]{android.R.attr.textSize, android.R.attr.textColor, android.R.attr.fontFamily});
        mCollapsedSize = a.getDimensionPixelSize(0, (int) mCollapsedSize);
        if (a.hasValue(1)) mCollapsedColor = a.getColorStateList(1);
        mCollapsedTypeface = family(a.getString(2));
        a.recycle();
        a = mView.getContext().obtainStyledAttributes(expanded,
                new int[]{android.R.attr.textSize, android.R.attr.textColor, android.R.attr.fontFamily});
        mExpandedSize = a.getDimensionPixelSize(0, (int) mExpandedSize);
        if (a.hasValue(1)) mExpandedColor = a.getColorStateList(1);
        mExpandedTypeface = family(a.getString(2));
        a.recycle();
        recalculate();
    }

    @Nullable
    private static Typeface family(@Nullable String name) {
        return name != null ? Typeface.create(name, Typeface.NORMAL) : null;
    }

    boolean setState(int[] state) {
        mState = state;
        boolean stateful = (mCollapsedColor != null && mCollapsedColor.isStateful())
                || (mExpandedColor != null && mExpandedColor.isStateful());
        if (stateful) recalculate();
        return stateful;
    }

    void setBounds(int cl, int ct, int cr, int cb, int el, int et, int er, int eb) {
        if (!same(mCollapsed, cl, ct, cr, cb) || !same(mExpanded, el, et, er, eb)) {
            mCollapsed.set(cl, ct, cr, cb);
            mExpanded.set(el, et, er, eb);
            mBoundsChanged = true;
            mDraw = mCollapsed.width() > 0 && mCollapsed.height() > 0 && mExpanded.width() > 0 && mExpanded.height() > 0;
        }
        recalculate();
    }

    private static boolean same(Rect r, int l, int t, int right, int b) {
        return r.left == l && r.top == t && r.right == right && r.bottom == b;
    }

    /** 0 expanded, 1 collapsed. */
    void setFraction(float fraction) {
        float f = Math.max(0f, Math.min(1f, fraction));
        if (f == mFraction) return;
        mFraction = f;
        offsets(f);
    }

    void recalculate() {
        if (mView.getWidth() <= 0 || mView.getHeight() <= 0) return;
        baseOffsets();
        offsets(mFraction);
    }

    void draw(Canvas canvas) {
        if (mTextToDraw == null || !mDraw) return;
        int save = canvas.save();
        if (mScale != 1f) canvas.scale(mScale, mScale, mX, mY);
        canvas.drawText(mTextToDraw, 0, mTextToDraw.length(), mX, mY, mPaint);
        canvas.restoreToCount(save);
    }

    // ------------------------------------------------------------------ the arithmetic

    /** Where the text stands at either end: its start and its baseline. */
    private void baseOffsets() {
        float size = mSize;
        textSize(mCollapsedSize);
        float width = measure();
        mCollapsedY = mCollapsed.centerY() + ((mPaint.descent() - mPaint.ascent()) / 2f - mPaint.descent());
        mCollapsedX = mTextRtl ? mCollapsed.right - width : mCollapsed.left;
        textSize(mExpandedSize);
        width = measure();
        mExpandedY = mExpanded.bottom;
        mExpandedX = mTextRtl ? mExpanded.right - width : mExpanded.left;
        interpolatedSize(size);
    }

    private float measure() {
        return mTextToDraw != null ? mPaint.measureText(mTextToDraw, 0, mTextToDraw.length()) : 0f;
    }

    private void offsets(float f) {
        mX = lerp(mExpandedX, mCollapsedX, f, null);
        mY = lerp(mExpandedY, mCollapsedY, f, null);
        interpolatedSize(lerp(mExpandedSize, mCollapsedSize, f, SIZE));
        int collapsed = color(mCollapsedColor);
        int expanded = color(mExpandedColor);
        // one colour at both ends is drawn as it is: blending it would lose a step to the cut
        mPaint.setColor(expanded != collapsed ? blend(expanded, collapsed, f) : collapsed);
        mView.postInvalidateOnAnimation();
    }

    private void interpolatedSize(float size) {
        textSize(size);
        mView.postInvalidateOnAnimation();
    }

    /**
     * The face, the paint's size and the scale for a size: the collapsed font at the collapsed size,
     * otherwise the expanded font, scaled. The text is cut to the width it may take there.
     */
    private void textSize(float size) {
        if (mText == null) return;
        float collapsedWidth = mCollapsed.width();
        float expandedWidth = mExpanded.width();
        float paintSize;
        boolean changed = false;
        float width;
        if (close(size, mCollapsedSize)) {
            paintSize = mCollapsedSize;
            mScale = 1f;
            if (differ(mTypeface, mCollapsedTypeface)) {
                mTypeface = mCollapsedTypeface;
                changed = true;
            }
            width = collapsedWidth;
        } else {
            paintSize = mExpandedSize;
            if (differ(mTypeface, mExpandedTypeface)) {
                mTypeface = mExpandedTypeface;
                changed = true;
            }
            mScale = close(size, mExpandedSize) ? 1f : size / mExpandedSize;
            // the expanded text may not be longer than the collapsed place allows once scaled down
            float ratio = mCollapsedSize / mExpandedSize;
            width = expandedWidth * ratio > collapsedWidth ? Math.min(collapsedWidth / ratio, expandedWidth) : expandedWidth;
        }
        if (width > 0f) {
            changed = mSize != paintSize || mBoundsChanged || changed;
            mSize = paintSize;
            mBoundsChanged = false;
        }
        if (mTextToDraw == null || changed) {
            mPaint.setTextSize(mSize);
            mPaint.setTypeface(mTypeface);
            mPaint.setLinearText(mScale != 1f);
            CharSequence cut = TextUtils.ellipsize(mText, mPaint, width, TextUtils.TruncateAt.END);
            if (TextUtils.equals(cut, mTextToDraw)) return;
            mTextToDraw = cut;
            mTextRtl = rtl(cut);
        }
    }

    private boolean rtl(CharSequence text) {
        return (mView.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                ? TextDirectionHeuristicsCompat.FIRSTSTRONG_RTL : TextDirectionHeuristicsCompat.FIRSTSTRONG_LTR)
                .isRtl(text, 0, text.length());
    }

    private int color(@Nullable ColorStateList c) {
        if (c == null) return Color.BLACK;
        return mState != null ? c.getColorForState(mState, 0) : c.getDefaultColor();
    }

    private static boolean differ(@Nullable Typeface a, @Nullable Typeface b) {
        return (a != null && !a.equals(b)) || (a == null && b != null);
    }

    private static boolean close(float a, float b) {
        return Math.abs(a - b) < 0.001f;
    }

    private static float lerp(float from, float to, float f, @Nullable Interpolator i) {
        if (i != null) f = i.getInterpolation(f);
        return from + (f * (to - from));
    }

    /** Channel by channel, each cut to a whole number. */
    private static int blend(int from, int to, float f) {
        float g = 1f - f;
        return Color.argb((int) (Color.alpha(from) * g + Color.alpha(to) * f), (int) (Color.red(from) * g + Color.red(to) * f),
                (int) (Color.green(from) * g + Color.green(to) * f), (int) (Color.blue(from) * g + Color.blue(to) * f));
    }
}
