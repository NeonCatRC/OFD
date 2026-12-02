package ru.neoncatrc.ofd.widget;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.animation.DecelerateInterpolator;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.NestedScrollingParent3;
import androidx.core.view.NestedScrollingParentHelper;
import androidx.core.view.ViewCompat;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * A screen with Flyme 12's large title (spec: toolbar.md, «Большой заголовок»): an {@link OfdToolbar}
 * in its large mode above scrolling content, as Meizu's window with {@code mzNestedScrollActionBar}.
 * The content stands right under the bar. Scrolling it up collapses the bar first, then moves the
 * content; scrolling down moves the content to its top first, then expands the bar, flings too.
 * When the finger lifts, or a fling ends, the bar settles at the nearer end: it collapses when it is
 * more than half way there. The bar itself can be dragged and flung while the content is at its top.
 *
 * <p>Children: the {@link OfdToolbar} and one scrolling view (a RecyclerView, a NestedScrollView —
 * any view of the androidx nested scrolling), both filling the width; margins are not read. With
 * {@code android:fitsSystemWindows} the layout draws under the status bar, as CoordinatorLayout does
 * for Meizu's window: the bar takes the status bar's height as its top padding and its colour shows
 * under it; the other insets become this layout's padding.
 */
public class OfdLargeTitleLayout extends ViewGroup implements NestedScrollingParent3, NestedPullParent {
    private final NestedScrollingParentHelper mNested = new NestedScrollingParentHelper(this);
    private final List<OnOffsetChangedListener> mListeners = new ArrayList<>();
    private final int mTouchSlop;
    @Nullable private OfdToolbar mBar;
    @Nullable private View mContent;
    private int mBarPaddingTop = -1;
    private int mTopInset;
    /** How far the bar is collapsed: 0 expanded, {@link #getCollapseRange()} collapsed. */
    private int mOffset;
    private int mPendingOffset = -1;
    private int mPendingSettle = -1;
    @Nullable private ValueAnimator mSettle;
    private int mLastStartedType;
    @Nullable private WeakReference<View> mLastTarget;
    // dragging the bar
    private boolean mDragging;
    /** The finger has gone past the touch slop: the bar follows it from there, as Flyme's. */
    private boolean mDragStarted;
    private int mPointer = -1;
    private int mLastY;
    @Nullable private VelocityTracker mVelocity;
    @Nullable private OverScroller mScroller;
    @Nullable private Runnable mFling;

    public interface OnOffsetChangedListener {
        /** {@code offset}: how far the bar is collapsed, 0 to {@code layout.getCollapseRange()}. */
        void onOffsetChanged(@NonNull OfdLargeTitleLayout layout, int offset);
    }

    public OfdLargeTitleLayout(@NonNull Context context) {
        this(context, null);
    }

    public OfdLargeTitleLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    // ------------------------------------------------------------------ the children

    @Override
    public void onViewAdded(View child) {
        super.onViewAdded(child);
        if (mBar == null && child instanceof OfdToolbar) {
            mBar = (OfdToolbar) child;
            mBar.setLargeTitle(true);
            mBar.setCollapseOffset(mOffset);
        } else if (mContent == null && !(child instanceof OfdToolbar)) {
            mContent = child;
        }
    }

    @Override
    public void onViewRemoved(View child) {
        super.onViewRemoved(child);
        if (child == mBar) mBar = null;
        if (child == mContent) mContent = null;
    }

    @Nullable
    public OfdToolbar getToolbar() {
        return mBar;
    }

    // ------------------------------------------------------------------ the offset

    /** How far the bar may collapse: its expanded height less its row, 64 dp. */
    public int getCollapseRange() {
        return mBar != null ? mBar.getCollapseRange() : 0;
    }

    public int getCollapseOffset() {
        return mOffset;
    }

    /** Restores an exact offset and stops header motion, including while temporarily hidden. */
    public void setCollapseOffset(int offset) {
        stopSettle();
        mPendingSettle = -1;
        mPendingOffset = -1;
        if (mFling != null) { removeCallbacks(mFling); mFling = null; }
        if (mScroller != null) mScroller.abortAnimation();
        setOffset(offset);
        requestLayout();
    }

    public void addOnOffsetChangedListener(@NonNull OnOffsetChangedListener listener) {
        if (!mListeners.contains(listener)) mListeners.add(listener);
    }

    public void removeOnOffsetChangedListener(@NonNull OnOffsetChangedListener listener) {
        mListeners.remove(listener);
    }

    /**
     * Expands or collapses the bar; animated, it takes the time of a settle and starts with the next
     * layout pass, a frame later, as Material's AppBarLayout.
     */
    public void setExpanded(boolean expanded, boolean animate) {
        if (!isLaidOut() || getCollapseRange() == 0) {
            mPendingOffset = expanded ? 0 : Integer.MAX_VALUE;
            requestLayout();
            return;
        }
        int target = expanded ? 0 : getCollapseRange();
        if (animate) {
            mPendingSettle = target;
            requestLayout();
        } else {
            stopSettle();
            setOffset(target);
        }
    }

    private void setOffset(int offset) {
        int clamped = Math.max(0, Math.min(getCollapseRange(), offset));
        if (clamped == mOffset) return;
        int delta = clamped - mOffset;
        mOffset = clamped;
        if (mContent != null) mContent.offsetTopAndBottom(-delta);
        if (mBar != null) mBar.setCollapseOffset(clamped);
        for (int i = mListeners.size() - 1; i >= 0; i--) mListeners.get(i).onOffsetChanged(this, clamped);
    }

    /**
     * Moves the bar by {@code dy} (up collapses) within [min, max] of how far it is collapsed; returns
     * how much it moved.
     */
    private int scrollBy(int dy, int min, int max) {
        int was = mOffset;
        if (was < min || was > max) return 0;
        int to = Math.max(min, Math.min(max, was + dy));
        if (to == was) return 0;
        setOffset(to);
        return mOffset - was;
    }

    /**
     * Settles at the nearer end, as Flyme's bar (Material's AppBarLayout with snap): the half way
     * point is taken from the bar's top with its inset, the halving cut toward zero; half way exactly
     * expands.
     */
    private void settle() {
        int range = getCollapseRange();
        if (range == 0) return;
        int inset = mBar != null ? mBar.getPaddingTop() : 0;
        int from = -mOffset - inset;
        int collapsedEnd = -(inset + range);
        int expandedEnd = -inset;
        int end = (from < (collapsedEnd + expandedEnd) / 2 ? collapsedEnd : expandedEnd) + inset;
        settleTo(-Math.max(-range, Math.min(0, end)));
    }

    /**
     * Animates to an offset: decelerating, for (distance / bar height + 1) x 150 ms, at most 600.
     * Flyme's library means a curve of its own (0, 0, 0.6, 1) for this, but swaps it in by a field
     * name the apps' builds have shrunk away, so on the phone it is Material's decelerate.
     */
    private void settleTo(int target) {
        if (mOffset == target) {
            stopSettle();
            return;
        }
        int height = mBar != null && mBar.getHeight() > 0 ? mBar.getHeight() : 1;
        int duration = (int) ((Math.abs(mOffset - target) / (float) height + 1f) * 150f);
        stopSettle();
        // in the bar's offset as Material counts it (up is negative): the animated whole pixels are
        // cut toward zero the same way
        ValueAnimator a = ValueAnimator.ofInt(-mOffset, -target);
        a.setInterpolator(new DecelerateInterpolator());
        a.setDuration(Math.min(duration, 600));
        a.addUpdateListener(v -> setOffset(-(int) v.getAnimatedValue()));
        mSettle = a;
        a.start();
    }

    private void stopSettle() {
        if (mSettle != null) {
            mSettle.cancel();
            mSettle = null;
        }
    }

    // ------------------------------------------------------------------ insets, measure, layout

    @Override
    @SuppressWarnings("deprecation")
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getFitsSystemWindows()) {
            // the window lays this layout under the status bar, as CoordinatorLayout asks it to
            setSystemUiVisibility(getSystemUiVisibility() | SYSTEM_UI_FLAG_LAYOUT_STABLE | SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
            requestApplyInsets();
        }
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        if (!getFitsSystemWindows()) return super.onApplyWindowInsets(insets);
        mTopInset = insets.getSystemWindowInsetTop();
        setPadding(insets.getSystemWindowInsetLeft(), 0, insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
        applyBarInset();
        return insets.consumeSystemWindowInsets();
    }

    private void applyBarInset() {
        if (mBar == null) return;
        if (mBarPaddingTop < 0) mBarPaddingTop = mBar.getPaddingTop();
        int top = mBarPaddingTop + mTopInset;
        if (mBar.getPaddingTop() != top) mBar.setPadding(mBar.getPaddingLeft(), top, mBar.getPaddingRight(), mBar.getPaddingBottom());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        applyBarInset();
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int innerWidth = Math.max(0, width - getPaddingLeft() - getPaddingRight());
        int innerHeight = Math.max(0, height - getPaddingTop() - getPaddingBottom());
        int exact = MeasureSpec.makeMeasureSpec(innerWidth, MeasureSpec.EXACTLY);
        int barHeight = 0;
        if (mBar != null && mBar.getVisibility() != GONE) {
            mBar.measure(exact, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            barHeight = mBar.getMeasuredHeight();
        }
        if (mContent != null && mContent.getVisibility() != GONE) {
            // as tall as the space under the collapsed bar: it fills the screen once the bar is up
            int room = Math.max(0, innerHeight - (barHeight - getCollapseRange()));
            LayoutParams lp = mContent.getLayoutParams();
            int mode = lp != null && lp.height != LayoutParams.MATCH_PARENT ? MeasureSpec.AT_MOST : MeasureSpec.EXACTLY;
            mContent.measure(exact, MeasureSpec.makeMeasureSpec(room, mode));
        }
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int left = getPaddingLeft();
        int top = getPaddingTop();
        if (mPendingOffset >= 0) {
            mOffset = Math.min(mPendingOffset, getCollapseRange());
            mPendingOffset = -1;
        }
        mOffset = Math.max(0, Math.min(getCollapseRange(), mOffset));
        int barHeight = 0;
        if (mBar != null && mBar.getVisibility() != GONE) {
            mBar.layout(left, top, left + mBar.getMeasuredWidth(), top + mBar.getMeasuredHeight());
            mBar.setCollapseOffset(mOffset);
            barHeight = mBar.getMeasuredHeight();
        }
        if (mContent != null && mContent.getVisibility() != GONE) {
            int y = top + barHeight - mOffset;
            mContent.layout(left, y, left + mContent.getMeasuredWidth(), y + mContent.getMeasuredHeight());
        }
        if (mPendingSettle >= 0) {
            int target = mPendingSettle;
            mPendingSettle = -1;
            settleTo(target);
        }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }

    // ------------------------------------------------------------------ nested scrolling

    @Override
    public boolean onStartNestedScroll(@NonNull View child, @NonNull View target, int axes, int type) {
        boolean started = (axes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0 && getCollapseRange() > 0;
        if (started) stopSettle();
        mLastTarget = null;
        mLastStartedType = type;
        return started;
    }

    @Override
    public void onNestedScrollAccepted(@NonNull View child, @NonNull View target, int axes, int type) {
        mNested.onNestedScrollAccepted(child, target, axes, type);
    }

    @Override
    public void onNestedPreScroll(@NonNull View target, int dx, int dy, @NonNull int[] consumed, int type) {
        // up: the bar collapses before the content moves; down waits for the content's top
        if (dy > 0) consumed[1] = scrollBy(dy, 0, getCollapseRange());
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed, int dxUnconsumed, int dyUnconsumed,
                               int type, @NonNull int[] consumed) {
        if (dyUnconsumed < 0) consumed[1] = scrollBy(dyUnconsumed, 0, getCollapseRange());
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed, int dxUnconsumed, int dyUnconsumed, int type) {
        onNestedScroll(target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, type, new int[2]);
    }

    @Override
    public void onStopNestedScroll(@NonNull View target, int type) {
        // a touch that turns into a fling settles when the fling ends
        if (mLastStartedType == ViewCompat.TYPE_TOUCH || type == ViewCompat.TYPE_NON_TOUCH) settle();
        mLastTarget = new WeakReference<>(target);
        mNested.onStopNestedScroll(target, type);
    }

    @Override
    public boolean onStartNestedScroll(@NonNull View child, @NonNull View target, int axes) {
        return onStartNestedScroll(child, target, axes, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onNestedScrollAccepted(@NonNull View child, @NonNull View target, int axes) {
        onNestedScrollAccepted(child, target, axes, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onNestedPreScroll(@NonNull View target, int dx, int dy, @NonNull int[] consumed) {
        onNestedPreScroll(target, dx, dy, consumed, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public void onNestedScroll(@NonNull View target, int dxConsumed, int dyConsumed, int dxUnconsumed, int dyUnconsumed) {
        onNestedScroll(target, dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, ViewCompat.TYPE_TOUCH, new int[2]);
    }

    @Override
    public void onStopNestedScroll(@NonNull View target) {
        onStopNestedScroll(target, ViewCompat.TYPE_TOUCH);
    }

    @Override
    public boolean onNestedFling(@NonNull View target, float velocityX, float velocityY, boolean consumed) {
        return false;
    }

    @Override
    public boolean onNestedPreFling(@NonNull View target, float velocityX, float velocityY) {
        return false;
    }

    @Override
    public int getNestedScrollAxes() {
        return mNested.getNestedScrollAxes();
    }

    @Override
    public boolean takesPull(View child, boolean towardTop) {
        return child == mContent && (towardTop ? mOffset > 0 : mOffset < getCollapseRange());
    }

    // ------------------------------------------------------------------ dragging the bar

    /** While the content is at its top, or before it was ever scrolled. */
    private boolean canDragBar() {
        if (mLastTarget == null) return true;
        View target = mLastTarget.get();
        return target != null && target.isShown() && !target.canScrollVertically(-1);
    }

    private boolean inBar(MotionEvent ev) {
        return mBar != null && ev.getX() >= mBar.getLeft() && ev.getX() < mBar.getRight()
                && ev.getY() >= mBar.getTop() && ev.getY() < mBar.getBottom() - mOffset;
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE && mDragging) {
            int index = mPointer < 0 ? -1 : ev.findPointerIndex(mPointer);
            if (index < 0) return false;
            int y = (int) ev.getY(index);
            if (Math.abs(y - mLastY) > mTouchSlop) {
                mLastY = y;
                mDragStarted = true;
                return true;
            }
        }
        if (action == MotionEvent.ACTION_DOWN) {
            mPointer = -1;
            mDragStarted = false;
            mDragging = getCollapseRange() > 0 && canDragBar() && inBar(ev);
            if (mDragging) {
                mLastY = (int) ev.getY();
                mPointer = ev.getPointerId(0);
                if (mVelocity == null) mVelocity = VelocityTracker.obtain();
                // a fling of the bar under way: catch it
                if (mScroller != null && !mScroller.isFinished()) {
                    mScroller.abortAnimation();
                    mDragStarted = true;
                    return true;
                }
            }
        }
        if (mVelocity != null) mVelocity.addMovement(ev);
        return false;
    }

    // the layout is not clicked: a touch on the bar only drags it
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int action = ev.getActionMasked();
        boolean up = false;
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                return mDragging;
            case MotionEvent.ACTION_MOVE: {
                int index = mPointer < 0 ? -1 : ev.findPointerIndex(mPointer);
                if (index < 0) return false;
                int y = (int) ev.getY(index);
                // the way to the touch slop is lost, as when Flyme's bar takes the touch from the list
                // under it or from its row
                if (!mDragStarted) {
                    if (Math.abs(y - mLastY) <= mTouchSlop) break;
                    mDragStarted = true;
                    mLastY = y;
                    break;
                }
                int dy = mLastY - y;
                mLastY = y;
                stopSettle();
                scrollBy(dy, 0, getCollapseRange());
                break;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                int index = ev.getActionIndex() == 0 ? 1 : 0;
                mPointer = ev.getPointerId(index);
                mLastY = (int) (ev.getY(index) + 0.5f);
                break;
            }
            case MotionEvent.ACTION_UP:
                if (mVelocity != null) {
                    up = true;
                    mVelocity.addMovement(ev);
                    mVelocity.computeCurrentVelocity(1000);
                    fling(mVelocity.getYVelocity(mPointer));
                }
                // fall through
            case MotionEvent.ACTION_CANCEL:
                mDragging = false;
                mDragStarted = false;
                mPointer = -1;
                if (mVelocity != null) {
                    mVelocity.recycle();
                    mVelocity = null;
                }
                return up;
            default:
                break;
        }
        if (mVelocity != null) mVelocity.addMovement(ev);
        return mDragging;
    }

    /** Flings the bar as Material's header does, in its offset (up is negative), then settles. */
    private void fling(float velocityY) {
        if (mFling != null) {
            removeCallbacks(mFling);
            mFling = null;
        }
        if (mScroller == null) mScroller = new OverScroller(getContext());
        mScroller.fling(0, -mOffset, 0, Math.round(velocityY), 0, 0, -getCollapseRange(), 0);
        if (!mScroller.computeScrollOffset()) {
            settle();
            return;
        }
        mFling = new Runnable() {
            @Override
            public void run() {
                if (mScroller == null) return;
                if (mScroller.computeScrollOffset()) {
                    setOffset(-mScroller.getCurrY());
                    postOnAnimation(this);
                } else {
                    mFling = null;
                    settle();
                }
            }
        };
        postOnAnimation(mFling);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopSettle();
        if (mFling != null) {
            removeCallbacks(mFling);
            mFling = null;
        }
        super.onDetachedFromWindow();
    }

    // ------------------------------------------------------------------ state

    @Override
    protected Parcelable onSaveInstanceState() {
        SavedState s = new SavedState(super.onSaveInstanceState());
        s.offset = mOffset;
        return s;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof SavedState)) {
            super.onRestoreInstanceState(state);
            return;
        }
        SavedState s = (SavedState) state;
        super.onRestoreInstanceState(s.getSuperState());
        mPendingOffset = s.offset;
        requestLayout();
    }

    public static class SavedState extends BaseSavedState {
        int offset;

        SavedState(Parcelable superState) {
            super(superState);
        }

        SavedState(Parcel in) {
            super(in);
            offset = in.readInt();
        }

        @Override
        public void writeToParcel(Parcel out, int flags) {
            super.writeToParcel(out, flags);
            out.writeInt(offset);
        }

        public static final Creator<SavedState> CREATOR = new Creator<SavedState>() {
            @Override
            public SavedState createFromParcel(Parcel in) {
                return new SavedState(in);
            }

            @Override
            public SavedState[] newArray(int size) {
                return new SavedState[size];
            }
        };
    }
}
