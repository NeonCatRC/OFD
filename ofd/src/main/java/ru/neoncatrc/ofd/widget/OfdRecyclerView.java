package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.RecyclerViewAccessibilityDelegate;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdPressDrawable;
import ru.neoncatrc.ofd.system.FlymeHaptics;

/**
 * The Flyme 12 list (spec: list.md): a RecyclerView with its own row press and a rubber overscroll
 * at the edges instead of the Android glow.
 *
 * <p>Press: the list draws a highlight (the selector) under the pressed row. It shows 150 ms after
 * the finger lands, a quick tap shows it at once and clicks after the pressed-state duration, and it
 * vanishes without a fade once the finger starts scrolling. Rows get their pressed state from the
 * list only. In card-row mode the list draws no highlight: the row background does. A disabled row
 * ({@link RowAdapter#isEnabled}, or a disabled item view) is not pressed or clicked.
 *
 * <p>Overscroll: past an edge the whole list moves (translationY, or X for horizontal lists). The
 * finger's path P (dp) becomes an offset R·P/(P+R), R the list size in dp; on release a spring of
 * stiffness 228, damping 0.99 brings it back. A fling that reaches an edge hands half its remaining
 * velocity to the same spring, so the list bounces out and back.
 *
 * <p>Style: {@code ofdRecyclerViewStyle} → {@code Widget.Ofd.RecyclerView}; attributes
 * {@code ofdListSelector}, {@code ofdCardRows}, {@code ofdOverscrollStart}, {@code ofdOverscrollEnd}.
 */
public class OfdRecyclerView extends RecyclerView {
    static final int TAP_TIMEOUT = 150;
    static final float SPRING_STIFFNESS = 228f;
    static final float SPRING_DAMPING = 0.99f;
    static final float EDGE_VELOCITY_FACTOR = 0.5f;

    public interface OnItemClickListener {
        void onItemClick(OfdRecyclerView parent, View view, int position, long id);
    }

    public interface OnItemLongClickListener {
        /** @return true when handled: the press ends, the finger's lift does nothing more */
        boolean onItemLongClick(OfdRecyclerView parent, View view, int position, long id);
    }

    /** Optional, for the list's adapter: what it tells the list about its rows. */
    public interface RowAdapter {
        @Nullable default OfdCheckBox getSelectionIndicator(View row) { return null; }

        /** Stable selection identity, unique among selectable rows and preserved across adapter recreation. */
        default long getSelectionId(int position, long itemId) { return itemId; }

        /** A disabled row (a section title, say) takes no press, click or long press. */
        default boolean isEnabled(int position) {
            return true;
        }
    }

    private final OfdListSelection mSelection = new OfdListSelection(this);
    private final Rect mSelectorRect = new Rect();
    private final int mTouchSlop;
    private final Overscroll mOverscroll;
    private Drawable mSelector;
    private boolean mCardRows;
    private OnItemClickListener mOnItemClick;
    private OnItemLongClickListener mOnItemLongClick;

    // the tap being tracked
    private View mTouchView;
    private float mDownX;
    private float mDownY;
    private boolean mInTapRegion;
    private boolean mPressShown;
    private boolean mLongPressed;
    private final Runnable mShowPress = this::showPress;
    private final Runnable mLongPress = this::longPress;
    /** the row whose confirm key went down */
    private View mKeyRow;
    private boolean mKeyLongPressed;
    private final Runnable mKeyLongPress = this::keyLongPress;
    private int mInputGeneration;

    public OfdRecyclerView(@NonNull Context context) {
        this(context, null);
    }

    public OfdRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdRecyclerViewStyle);
    }

    public OfdRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mTouchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setOverScrollMode(OVER_SCROLL_NEVER);
        mOverscroll = new Overscroll(context);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdRecyclerView, defStyleAttr, R.style.Widget_Ofd_RecyclerView);
        Drawable selector = a.getDrawable(R.styleable.OfdRecyclerView_ofdListSelector);
        mCardRows = a.getBoolean(R.styleable.OfdRecyclerView_ofdCardRows, false);
        setOverscrollEnabled(a.getBoolean(R.styleable.OfdRecyclerView_ofdOverscrollStart, true),
                a.getBoolean(R.styleable.OfdRecyclerView_ofdOverscrollEnd, true));
        a.recycle();
        setSelector(selector != null ? selector : defaultSelector(context));
        setAccessibilityDelegateCompat(new RowsAccessibility());
    }

    /** A full-row press in ?ofdColorStatePressed; outside an OFD theme, in the token colour. */
    private static Drawable defaultSelector(Context c) {
        TypedArray a = c.obtainStyledAttributes(new int[]{R.attr.ofdColorStatePressed});
        int pressed = a.getColor(0, c.getColor(R.color.ofd_sys_color_state_pressed));
        a.recycle();
        return new OfdPressDrawable().setTint(pressed, 0f, 1f);
    }

    // ------------------------------------------------------------------ public API

    public OfdListSelection getSelection() { return mSelection; }

    @Override public void setAdapter(@Nullable Adapter adapter) {
        Adapter<?> old = getAdapter();
        cancelSelectionInput();
        super.setAdapter(adapter);
        if (mSelection != null) mSelection.adapterChanged(old);
    }

    @Override public void swapAdapter(@Nullable Adapter adapter, boolean recycle) {
        Adapter<?> old = getAdapter();
        cancelSelectionInput();
        super.swapAdapter(adapter, recycle);
        mSelection.adapterChanged(old);
    }

    @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        mSelection.bindChildren();
    }

    @Override public void onChildAttachedToWindow(@NonNull View child) {
        super.onChildAttachedToWindow(child);
        if (mSelection.isEnabled()) mSelection.bind(child);
    }

    @Override protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable("parent", super.onSaveInstanceState());
        state.putBundle("selection", mSelection.save());
        return state;
    }

    @Override protected void onRestoreInstanceState(Parcelable state) {
        if (!(state instanceof Bundle)) { super.onRestoreInstanceState(state); return; }
        Bundle bundle = (Bundle) state;
        super.onRestoreInstanceState(bundle.getParcelable("parent"));
        Bundle selection = bundle.getBundle("selection");
        if (selection != null) mSelection.restore(selection);
    }

    void cancelSelectionInput() {
        removeCallbacks(mKeyLongPress);
        unpress(mKeyRow);
        cancelTap();
        mKeyRow = null;
        mTouchView = null;
    }

    void cancelSelectionTouch(MotionEvent event) {
        MotionEvent cancel = MotionEvent.obtain(event);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
        cancelSelectionInput();
    }

    void beginFastScroll() {
        mSelection.drag.cancel();
        cancelSelectionInput();
        stopScroll();
        mOverscroll.reset();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (mSelection.drag.touch(event)) return true;
        return super.dispatchTouchEvent(event);
    }

    public void setOnItemClickListener(@Nullable OnItemClickListener l) {
        mOnItemClick = l;
    }

    public void setOnItemLongClickListener(@Nullable OnItemLongClickListener l) {
        mOnItemLongClick = l;
    }

    /** The highlight drawn under the pressed row; it takes the list's drawable state. */
    public void setSelector(@Nullable Drawable selector) {
        if (mSelector != null) mSelector.setCallback(null);
        mSelector = selector;
        if (selector != null) {
            selector.setCallback(this);
            selector.setState(getDrawableState());
        }
        invalidate();
    }

    @Nullable
    public Drawable getSelector() {
        return mSelector;
    }

    /** Card rows (OfdCardRowDrawable backgrounds): the rows show their press, the list draws none. */
    public void setCardRows(boolean cardRows) {
        mCardRows = cardRows;
        invalidate();
    }

    /**
     * Start is the top, end the bottom. For a horizontal list they follow the layout direction: start
     * is the left edge, or the right one in RTL.
     */
    public void setOverscrollEnabled(boolean start, boolean end) {
        mOverscroll.mStartEnabled = start;
        mOverscroll.mEndEnabled = end;
    }

    // ------------------------------------------------------------------ selector

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        if (!mCardRows && mSelector != null && !mSelectorRect.isEmpty()) {
            mSelector.setBounds(mSelectorRect);
            mSelector.draw(canvas);
        }
        super.dispatchDraw(canvas);
    }

    /** Rows get their pressed state from the tap handling only, not from the list's. */
    @Override
    protected void dispatchSetPressed(boolean pressed) {
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (mSelector != null) mSelector.setState(getDrawableState());
    }

    @Override
    protected boolean verifyDrawable(@NonNull Drawable who) {
        return who == mSelector || super.verifyDrawable(who);
    }

    @Override
    public void jumpDrawablesToCurrentState() {
        super.jumpDrawablesToCurrentState();
        if (mSelector != null) mSelector.jumpToCurrentState();
    }

    private void positionSelector(View row) {
        mSelectorRect.set(row.getLeft(), row.getTop(), row.getRight(), row.getBottom());
        invalidate();
    }

    // ------------------------------------------------------------------ touch

    @Override
    public boolean onInterceptTouchEvent(MotionEvent e) {
        mOverscroll.onIntercept(e);
        return super.onInterceptTouchEvent(e);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (isPressed() && mOverscroll.isMoving()) unpress();
        if (mOverscroll.onTouch(e)) {
            cancelTap();
            return true;
        }
        trackTap(e);
        return super.onTouchEvent(e);
    }

    private void trackTap(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                cancelTap();
                mDownX = e.getX();
                mDownY = e.getY();
                mTouchView = findChildViewUnder(mDownX, mDownY);
                mInTapRegion = true;
                mPressShown = false;
                mLongPressed = false;
                if (mTouchView != null) {
                    // counted from the event's down time, as Meizu does, not from its delivery
                    postDelayed(mShowPress, Math.max(0L, e.getDownTime() + TAP_TIMEOUT - SystemClock.uptimeMillis()));
                    if (mOnItemLongClick != null || mSelection.isEnabled()) postDelayed(mLongPress, TAP_TIMEOUT + ViewConfiguration.getLongPressTimeout());
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (mInTapRegion) {
                    float dx = e.getX() - mDownX, dy = e.getY() - mDownY;
                    if (dx * dx + dy * dy > mTouchSlop * mTouchSlop) startScroll();
                }
                break;
            case MotionEvent.ACTION_UP:
                removeCallbacks(mShowPress);
                removeCallbacks(mLongPress);
                if (mInTapRegion && !mLongPressed && mTouchView != null) {
                    tapUp();
                } else {
                    unpress();
                }
                mInTapRegion = false;
                break;
            case MotionEvent.ACTION_CANCEL:
                cancelTap();
                break;
            default:
                break;
        }
    }

    /** Meizu asks the adapter only; OFD also skips a disabled item view. */
    private boolean isRowEnabled(View row, int position) {
        if (position == NO_POSITION || !row.isEnabled()) return false;
        Adapter<?> adapter = getAdapter();
        return !(adapter instanceof RowAdapter) || ((RowAdapter) adapter).isEnabled(position);
    }

    private void showPress() {
        if (mTouchView == null || !mInTapRegion || mOverscroll.isMoving() || !isRowEnabled(mTouchView, getChildAdapterPosition(mTouchView))) return;
        press(mTouchView, mDownX, mDownY);
    }

    private void press(View row, float x, float y) {
        setPressed(true);
        row.setPressed(true);
        positionSelector(row);
        if (mSelector != null) mSelector.setHotspot(x, y);
        mPressShown = true;
    }

    /** The finger left within the tap region: a click, after the pressed-state duration if the press was not shown yet. */
    private void tapUp() {
        final View row = mTouchView;
        final int generation = mInputGeneration;
        if (mOverscroll.isMoving() || !isRowEnabled(row, getChildAdapterPosition(row))) {
            unpress();
            return;
        }
        int delay = 0;
        if (!mPressShown) {
            press(row, mDownX, mDownY);
            delay = ViewConfiguration.getPressedStateDuration();
        }
        postDelayed(() -> {
            if (generation != mInputGeneration) return;
            unpress(row);
            int position = getChildAdapterPosition(row);
            if (position != NO_POSITION && isAttachedToWindow()) performItemClick(row, position);
        }, delay);
    }

    /** Taken by the listener, a long press ends the press at once: the highlight goes without a fade. */
    private void longPress() {
        // a list still moving from an overscroll takes a long press only while it is moved within the touch slop
        if (mTouchView == null || !mInTapRegion || mOverscroll.isMoving() && Math.abs(mOverscroll.translation()) > mTouchSlop) return;
        int position = getChildAdapterPosition(mTouchView);
        if (!isRowEnabled(mTouchView, position)) return;
        if (performItemLongClick(mTouchView, position)) {
            mLongPressed = true;
            unpress();
            mSelectorRect.setEmpty();
            invalidate();
        }
    }

    /** The finger starts scrolling: the press ends and the highlight vanishes without a fade. */
    private void startScroll() {
        mInTapRegion = false;
        removeCallbacks(mShowPress);
        removeCallbacks(mLongPress);
        unpress();
        if (mSelector != null) mSelector.jumpToCurrentState();
    }

    private void cancelTap() {
        mInputGeneration++;
        removeCallbacks(mShowPress);
        removeCallbacks(mLongPress);
        mInTapRegion = false;
        unpress();
    }

    private void unpress() {
        unpress(mTouchView);
    }

    private void unpress(@Nullable View row) {
        setPressed(false);
        if (row != null) row.setPressed(false);
        if (!mSelectorRect.isEmpty() && !isPressed()) {
            // the selector keeps its rect while it fades out; a scroll empties it (startScroll)
            invalidate();
        }
    }

    @Override
    public boolean fling(int velocityX, int velocityY) {
        // a fling clears the highlight
        mSelectorRect.setEmpty();
        mOverscroll.fling(velocityX, velocityY);
        return super.fling(velocityX, velocityY);
    }

    @Override
    public void onScrollStateChanged(int state) {
        super.onScrollStateChanged(state);
        if (state == SCROLL_STATE_DRAGGING) mSelectorRect.setEmpty();
    }

    private void performItemClick(View row, int position) {
        if (!isRowEnabled(row, position)) return;
        if (mSelection.click(position)) return;
        if (mOnItemClick == null) return;
        playSoundEffect(SoundEffectConstants.CLICK);
        row.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED);
        Adapter<?> adapter = getAdapter();
        mOnItemClick.onItemClick(this, row, position, adapter != null ? adapter.getItemId(position) : NO_ID);
    }

    private boolean performItemLongClick(View row, int position) {
        Adapter<?> adapter = getAdapter();
        long id = adapter != null ? adapter.getItemId(position) : NO_ID;
        if (!mSelection.longClick(position) && (mOnItemLongClick == null
                || !mOnItemLongClick.onItemLongClick(this, row, position, id))) return false;
        FlymeHaptics.longPress(this);
        return true;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        mOverscroll.mRangeDp = 0;
    }

    /** A list taken off mid-gesture comes back at rest, without a press. */
    @Override
    protected void onDetachedFromWindow() {
        mSelection.drag.cancel();
        removeCallbacks(mKeyLongPress);
        cancelTap();
        mTouchView = null;
        mKeyRow = null;
        mSelectorRect.setEmpty();
        mOverscroll.reset();
        super.onDetachedFromWindow();
    }

    // ------------------------------------------------------------------ keys, accessibility

    /** Rows are not clickable: Enter or the d-pad centre on a focused row presses it and clicks on release. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        View row = getFocusedChild();
        if (row != null && row.isFocused() && !row.isClickable() && (mOnItemClick != null || mOnItemLongClick != null || mSelection.isEnabled()) && isConfirmKey(e.getKeyCode())) {
            int position = getChildAdapterPosition(row);
            if (isRowEnabled(row, position)) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) {
                    if (e.getRepeatCount() == 0) {
                        mKeyRow = row;
                        mKeyLongPressed = false;
                        removeCallbacks(mKeyLongPress);
                        if (mSelection.isEnabled() || mOnItemLongClick != null)
                            postDelayed(mKeyLongPress, ViewConfiguration.getLongPressTimeout());
                        press(row, (row.getLeft() + row.getRight()) / 2f, (row.getTop() + row.getBottom()) / 2f);
                    }
                } else if (e.getAction() == KeyEvent.ACTION_UP) {
                    removeCallbacks(mKeyLongPress);
                    unpress(row);
                    // a release whose key went down elsewhere (focus moved onto the row) clicks nothing
                    if (mKeyRow == row && !mKeyLongPressed && !e.isCanceled()) performItemClick(row, position);
                    mKeyRow = null;
                }
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    private void keyLongPress() {
        View row = mKeyRow;
        if (row == null || !row.isFocused() || !isAttachedToWindow()) return;
        int position = getChildAdapterPosition(row);
        if (!isRowEnabled(row, position)) return;
        if (performItemLongClick(row, position)) {
            mKeyLongPressed = true;
            unpress(row);
            mSelectorRect.setEmpty();
            invalidate();
        }
    }

    private static boolean isConfirmKey(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_SPACE:
                return true;
            default:
                return false;
        }
    }

    /** TalkBack's click and long click on a row reach the item listeners, as a tap does. */
    private final class RowsAccessibility extends RecyclerViewAccessibilityDelegate {
        private final ItemDelegate mRows = new ItemDelegate(this) {
            @Override
            public void onInitializeAccessibilityNodeInfo(@NonNull View host, @NonNull AccessibilityNodeInfoCompat info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                if (!isRowEnabled(host, getChildAdapterPosition(host))) return;
                if (mSelection.isActive()) {
                    info.setCheckable(true);
                    info.setChecked(mSelection.isItemSelected(getChildAdapterPosition(host)));
                }
                if ((mOnItemClick != null || mSelection.isActive()) && !host.isClickable()) {
                    info.addAction(AccessibilityActionCompat.ACTION_CLICK);
                    info.setClickable(true);
                }
                if ((mOnItemLongClick != null || mSelection.isEnabled()) && !host.isLongClickable()) {
                    info.addAction(AccessibilityActionCompat.ACTION_LONG_CLICK);
                    info.setLongClickable(true);
                }
            }

            @Override
            public boolean performAccessibilityAction(@NonNull View host, int action, @Nullable Bundle args) {
                int position = getChildAdapterPosition(host);
                if (isRowEnabled(host, position)) {
                    if (action == AccessibilityNodeInfoCompat.ACTION_CLICK && (mOnItemClick != null || mSelection.isActive()) && !host.isClickable()) {
                        performItemClick(host, position);
                        return true;
                    }
                    if (action == AccessibilityNodeInfoCompat.ACTION_LONG_CLICK && (mOnItemLongClick != null || mSelection.isEnabled()) && !host.isLongClickable()) {
                        return performItemLongClick(host, position);
                    }
                }
                return super.performAccessibilityAction(host, action, args);
            }
        };

        RowsAccessibility() {
            super(OfdRecyclerView.this);
        }

        @NonNull
        @Override
        public AccessibilityDelegateCompat getItemDelegate() {
            // null while the super constructor runs: it then makes its own, unused
            return mRows;
        }
    }

    // ------------------------------------------------------------------ overscroll

    /** The rubber: finger path P (dp) past the edge → offset R·P/(P+R) (dp), R the list size in dp. */
    static float offsetDp(float pathDp, float range) {
        if (pathDp < 0f || range <= 0f) return 0f;
        return (1f - 1f / (pathDp / range + 1f)) * range;
    }

    /** The inverse, for a finger that takes an already moved list: R·O/(R−O). */
    static float pathDp(float offsetDp, float range) {
        if (offsetDp < 0f || range <= 0f) return 0f;
        float o = Math.min(offsetDp, range - 1e-5f);
        return range * o / (range - o);
    }

    /** Vertical unless the layout manager scrolls horizontally only; none yet counts as vertical. */
    static boolean isVertical(@Nullable LayoutManager layout) {
        return layout == null || layout.canScrollVertically() || !layout.canScrollHorizontally();
    }

    private final class Overscroll {
        static final int IDLE = 0;
        static final int DRAGGING = 1;
        static final int SETTLING = 2;

        final float mDensity;
        final int mMinFlingVelocity;
        final OverScroller mFlingScroller;
        boolean mVertical = true;
        boolean mStartEnabled = true;
        boolean mEndEnabled = true;
        int mState = IDLE;
        /** finger path past the edge, dp, signed as the finger's delta */
        float mPull;
        /** offset, px, as the list's translation */
        float mOffset;
        float mLastTranslation;
        int mPointerId = -1;
        float mLastX;
        float mLastY;
        boolean mHasLast;
        int mRangeDp;
        int mFlingVelocity;
        SpringAnimation mSpring;
        final Runnable mFlingWatch = this::watchFling;

        Overscroll(Context c) {
            mDensity = c.getResources().getDisplayMetrics().density;
            mMinFlingVelocity = ViewConfiguration.get(c).getScaledMinimumFlingVelocity();
            mFlingScroller = new OverScroller(c);
        }

        boolean isMoving() {
            return mState == DRAGGING || mState == SETTLING;
        }

        float translation() {
            return mVertical ? getTranslationY() : getTranslationX();
        }

        int range() {
            if (mRangeDp == 0) mRangeDp = (int) ((mVertical ? getHeight() : getWidth()) / mDensity);
            return mRangeDp;
        }

        /**
         * The axis, read from the layout manager when a touch or a fling starts: a manager set from XML
         * comes before this object exists, and its orientation can change later.
         */
        void syncAxis() {
            boolean vertical = isVertical(getLayoutManager());
            if (vertical == mVertical) return;
            reset();
            mVertical = vertical;
            mRangeDp = 0;
        }

        /** Can the list still move its content towards its start (top) or end (bottom)? Not while moved. */
        boolean canScroll(boolean towardStart) {
            if (translation() != 0f) return false;
            int dir = towardStart ? -1 : 1;
            return mVertical ? canScrollVertically(dir) : canScrollHorizontally(dir);
        }

        /** towardStart is the top or left edge; in a horizontal RTL list the left edge is the end. */
        boolean edgeEnabled(boolean towardStart) {
            boolean rtl = !mVertical && getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            return towardStart != rtl ? mStartEnabled : mEndEnabled;
        }

        void onIntercept(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down(e, 0);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    up();
                    break;
                default:
                    break;
            }
        }

        /** @return true when the touch is spent on the overscroll (the list is moved) */
        boolean onTouch(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down(e, 0);
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                    down(e, e.getActionIndex());
                    break;
                case MotionEvent.ACTION_POINTER_UP: {
                    int index = e.getActionIndex();
                    if (e.getPointerId(index) == mPointerId) {
                        int other = index == 0 ? 1 : 0;
                        mPointerId = e.getPointerId(other);
                        remember(e, other);
                    }
                    break;
                }
                case MotionEvent.ACTION_MOVE:
                    if (!mHasLast) {
                        remember(e, Math.max(0, e.findPointerIndex(mPointerId)));
                        return false;
                    }
                    move(e);
                    return translation() != 0f;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    up();
                    break;
                default:
                    break;
            }
            return false;
        }

        void down(MotionEvent e, int index) {
            stopFlingWatch();
            if (mSpring != null && mSpring.isRunning()) mSpring.cancel();
            syncAxis();
            mPointerId = e.getPointerId(index);
            remember(e, index);
        }

        /** Screen coordinates: the view itself moves while the finger pulls it. */
        void remember(MotionEvent e, int index) {
            mLastX = rawX(e, index);
            mLastY = rawY(e, index);
            mHasLast = true;
        }

        float rawX(MotionEvent e, int index) {
            return Build.VERSION.SDK_INT >= 29 ? e.getRawX(index) : e.getX(index) + getTranslationX();
        }

        float rawY(MotionEvent e, int index) {
            return Build.VERSION.SDK_INT >= 29 ? e.getRawY(index) : e.getY(index) + getTranslationY();
        }

        void move(MotionEvent e) {
            int index = e.findPointerIndex(mPointerId);
            if (index < 0) {
                mPointerId = e.getPointerId(0);
                index = 0;
            }
            float delta = mVertical ? (int) mLastY - (int) rawY(e, index) : (int) mLastX - (int) rawX(e, index);
            remember(e, index);
            if (delta == 0f) return;
            boolean towardStart = delta < 0; // the finger pulls the start edge (top)
            float t = translation();
            boolean relaxing = towardStart ? t < 0f : t > 0f; // the finger takes the list back towards rest
            if (!relaxing && !edgeEnabled(towardStart)) return;
            // a parent that moves first (the large title's bar) takes the pull the nested scrolling
            // way: the list does not leave its rest while the parent can still move
            if (t == 0f && !relaxing && !canScroll(towardStart) && parentTakes(towardStart)) return;
            float offset = pull(delta, relaxing);
            boolean can = canScroll(towardStart);
            if (can && !relaxing) resetPull();
            if (can || relaxing) offset = towardStart ? Math.min(0f, offset) : Math.max(0f, offset);
            setTranslation(offset);
        }

        boolean parentTakes(boolean towardStart) {
            ViewParent p = getParent();
            return mVertical && p instanceof NestedPullParent && ((NestedPullParent) p).takesPull(OfdRecyclerView.this, towardStart);
        }

        float pull(float deltaPx, boolean relaxing) {
            int range = range();
            if (relaxing || mState != DRAGGING) {
                mPull = pathDp(Math.abs(mOffset / mDensity), range) * Math.signum(-mOffset);
            }
            mPull += deltaPx / mDensity;
            mOffset = -offsetDp(Math.abs(mPull), range) * Math.signum(mPull) * mDensity;
            return mOffset;
        }

        void resetPull() {
            mOffset = 0f;
            mPull = 0f;
        }

        void setTranslation(float value) {
            if (mVertical) setTranslationY(value);
            else setTranslationX(value);
            if (value != 0f && mLastTranslation == 0f) mState = DRAGGING;
            mLastTranslation = value;
        }

        void up() {
            mHasLast = false;
            if (translation() != 0f) {
                spring(0f).start();
            } else {
                mState = IDLE;
            }
        }

        /** No fling watch, no spring; a list this moved is put back at rest at once. */
        void reset() {
            stopFlingWatch();
            if (mSpring != null) mSpring.cancel();
            if (isMoving()) setTranslation(0f);
            resetPull();
            mLastTranslation = 0f;
            mHasLast = false;
            mState = IDLE;
        }

        SpringAnimation spring(float velocity) {
            mSpring = new SpringAnimation(OfdRecyclerView.this, mVertical ? DynamicAnimation.TRANSLATION_Y : DynamicAnimation.TRANSLATION_X)
                    .setSpring(new SpringForce(0f).setDampingRatio(SPRING_DAMPING).setStiffness(SPRING_STIFFNESS));
            mSpring.addUpdateListener((a, value, v) -> mOffset = translation());
            mSpring.addEndListener((a, canceled, value, v) -> {
                mLastTranslation = 0f;
                if (!canceled) mState = IDLE;
            });
            if (velocity != 0f) mSpring.setStartVelocity(velocity);
            mState = SETTLING;
            return mSpring;
        }

        /** A fling: a twin OverScroller runs alongside the list's own; at the edge its velocity starts the spring. */
        void fling(int vx, int vy) {
            syncAxis();
            int v = mVertical ? vy : vx;
            if (Math.abs(v) < mMinFlingVelocity) return;
            if (!edgeEnabled(v < 0)) return;
            if (mSpring != null && mSpring.isRunning()) return;
            mFlingVelocity = v;
            mFlingScroller.fling(0, 0, mVertical ? 0 : vx, mVertical ? vy : 0,
                    Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);
            postOnAnimation(mFlingWatch);
        }

        void watchFling() {
            if (!mFlingScroller.computeScrollOffset() || mFlingScroller.isFinished()) return;
            boolean towardStart = mFlingVelocity < 0;
            if (!canScroll(towardStart)) {
                float v = mFlingScroller.getCurrVelocity();
                // towards the start the list moves positive, towards the end negative
                if (!towardStart) v = -v;
                mFlingScroller.abortAnimation();
                if (Math.abs(v) >= mMinFlingVelocity) spring(v * EDGE_VELOCITY_FACTOR).start();
                return;
            }
            postOnAnimation(mFlingWatch);
        }

        void stopFlingWatch() {
            removeCallbacks(mFlingWatch);
            if (!mFlingScroller.isFinished()) mFlingScroller.abortAnimation();
        }
    }
}
