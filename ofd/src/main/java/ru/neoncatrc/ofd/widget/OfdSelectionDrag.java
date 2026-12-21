package ru.neoncatrc.ofd.widget;

import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import androidx.recyclerview.widget.RecyclerView;

final class OfdSelectionDrag {
    private static final float EDGE_REGION_DP = 63f;
    private final OfdRecyclerView list;
    private final OfdListSelection selection;
    private final Rect bounds = new Rect();
    private int pointer = -1;
    private int anchor;
    private boolean dragging;
    private boolean outside;
    private float downX;
    private float downY;
    private float x;
    private float y;
    private int edge;
    private OfdSelectionDragState state;
    private final Runnable scroll = this::scroll;

    OfdSelectionDrag(OfdRecyclerView list, OfdListSelection selection) {
        this.list = list;
        this.selection = selection;
    }

    boolean touch(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancel();
            if (!selection.isActive() || list.getScrollState() != RecyclerView.SCROLL_STATE_IDLE) return false;
            View row = list.findChildViewUnder(event.getX(), event.getY());
            if (row == null || !row.isEnabled()) return false;
            int position = list.getChildAdapterPosition(row);
            if (!selection.eligible(position)) return false;
            OfdCheckBox box = selection.indicator(row);
            if (box == null || box.getVisibility() != View.VISIBLE) return false;
            bounds.set(0, 0, box.getWidth(), box.getHeight());
            list.offsetDescendantRectToMyCoords(box, bounds);
            int slop = ViewConfiguration.get(list.getContext()).getScaledTouchSlop();
            bounds.inset(-slop, -slop);
            if (!bounds.contains((int) event.getX(), (int) event.getY())) return false;
            pointer = event.getPointerId(0);
            anchor = position;
            downX = event.getX();
            downY = event.getY();
            edge = Math.round(EDGE_REGION_DP * list.getResources().getDisplayMetrics().density);
            return false;
        }
        if (pointer < 0) return false;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
                || action == MotionEvent.ACTION_POINTER_UP && event.getPointerId(event.getActionIndex()) == pointer) {
            boolean consumed = dragging;
            cancel();
            return consumed;
        }
        int index = event.findPointerIndex(pointer);
        if (index < 0) { boolean consumed = dragging; cancel(); return consumed; }
        x = event.getX(index);
        y = event.getY(index);
        if (!dragging) {
            int slop = ViewConfiguration.get(list.getContext()).getScaledTouchSlop();
            float dx = x - downX, dy = y - downY;
            if (action != MotionEvent.ACTION_MOVE || dx * dx + dy * dy <= slop * slop) return false;
            dragging = true;
            state = new OfdSelectionDragState(anchor, selection::eligible, selection::isItemSelected);
            list.cancelSelectionTouch(event);
            list.stopScroll();
            if (list.getParent() != null) list.getParent().requestDisallowInterceptTouchEvent(true);
        }
        if (x < list.getPaddingLeft() || x > list.getWidth() - list.getPaddingRight()) outside = true;
        list.removeCallbacks(scroll);
        if (!outside) {
            visit();
            if (dragging) list.postDelayed(scroll, 5L);
        }
        return true;
    }

    private void visit() {
        View row = list.findChildViewUnder(Math.max(0, Math.min(list.getWidth() - 1, x)),
                Math.max(0, Math.min(list.getHeight() - 1, y)));
        if (row == null) return;
        int position = list.getChildAdapterPosition(row);
        if (position != RecyclerView.NO_POSITION) selection.applyDrag(state.moveTo(position));
    }

    private void scroll() {
        if (!dragging || outside || !selection.isActive()) return;
        boolean vertical = OfdRecyclerView.isVertical(list.getLayoutManager());
        float coordinate = vertical ? y : x;
        int start = vertical ? list.getPaddingTop() : list.getPaddingLeft();
        int end = vertical ? list.getHeight() - list.getPaddingBottom() : list.getWidth() - list.getPaddingRight();
        int direction = coordinate < start + edge ? -1 : coordinate > end - edge ? 1 : 0;
        boolean canScroll = vertical ? list.canScrollVertically(direction) : list.canScrollHorizontally(direction);
        if (direction == 0 || !canScroll) return;
        list.scrollBy(vertical ? 0 : direction * 10, vertical ? direction * 10 : 0);
        // A scroll listener may synchronously change the data and cancel this gesture.
        if (dragging) visit();
        if (dragging) list.postDelayed(scroll, 5L);
    }

    void cancel() {
        list.removeCallbacks(scroll);
        if (dragging && list.getParent() != null) list.getParent().requestDisallowInterceptTouchEvent(false);
        pointer = -1;
        dragging = false;
        outside = false;
        state = null;
    }
}
