package ru.neoncatrc.ofd.widget;

import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Pins explicit section rows in a vertical list; the next header pushes the current one away. */
public final class OfdPinnedHeaderDecoration extends RecyclerView.ItemDecoration {
    public interface HeaderProvider {
        /** Return NO_POSITION outside sections, including list headers and footers. */
        int getHeaderPositionForItem(int position);
        boolean isHeader(int position);
        /** Return a detached view; it is measured to the list's padded width. */
        View getHeaderView(RecyclerView parent, int headerPosition);
    }

    private final HeaderProvider provider;
    private View cachedHeader;
    private int cachedPosition = RecyclerView.NO_POSITION;
    private RecyclerView.Adapter<?> cachedAdapter;
    private int cachedItemCount;

    public OfdPinnedHeaderDecoration(HeaderProvider provider) { this.provider = provider; }

    /** Call after changing header content, then invalidate the owning RecyclerView. */
    public void invalidateHeaders() {
        cachedHeader = null;
        cachedPosition = RecyclerView.NO_POSITION;
    }

    @Override public void onDrawOver(@NonNull Canvas canvas, @NonNull RecyclerView parent,
            @NonNull RecyclerView.State state) {
        if (state.isPreLayout() || parent.getChildCount() == 0) return;
        int top = parent.getPaddingTop();
        View first = null;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child.getBottom() + child.getTranslationY() > top
                    && (first == null || child.getY() < first.getY())) first = child;
        }
        if (first == null) return;
        int firstPosition = parent.getChildAdapterPosition(first);
        if (firstPosition == RecyclerView.NO_POSITION) return;
        int headerPosition = provider.getHeaderPositionForItem(firstPosition);
        if (headerPosition == RecyclerView.NO_POSITION) return;
        if (firstPosition == headerPosition && first.getY() >= top) return;
        if (cachedAdapter != parent.getAdapter() || cachedItemCount != state.getItemCount()) {
            invalidateHeaders();
            cachedAdapter = parent.getAdapter();
            cachedItemCount = state.getItemCount();
        }
        if (cachedHeader == null || cachedPosition != headerPosition) {
            cachedHeader = provider.getHeaderView(parent, headerPosition);
            cachedPosition = headerPosition;
        }
        View header = cachedHeader;
        if (header.getParent() != null) throw new IllegalArgumentException("Pinned header must be detached");
        int width = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
        ViewGroup.LayoutParams params = header.getLayoutParams();
        int heightSpec = params != null && params.height > 0
                ? View.MeasureSpec.makeMeasureSpec(params.height, View.MeasureSpec.EXACTLY)
                : View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        header.setLayoutDirection(parent.getLayoutDirection());
        header.measure(View.MeasureSpec.makeMeasureSpec(Math.max(0, width), View.MeasureSpec.EXACTLY), heightSpec);
        header.layout(0, 0, width, header.getMeasuredHeight());
        float y = top;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            int position = parent.getChildAdapterPosition(child);
            if (position > headerPosition && (provider.isHeader(position)
                    || provider.getHeaderPositionForItem(position) == RecyclerView.NO_POSITION)) {
                y = Math.min(y, child.getY() - header.getHeight());
            }
        }
        int save = canvas.save();
        canvas.clipRect(parent.getPaddingLeft(), top, parent.getWidth() - parent.getPaddingRight(),
                parent.getHeight() - parent.getPaddingBottom());
        canvas.translate(parent.getPaddingLeft(), y);
        header.draw(canvas);
        canvas.restoreToCount(save);
    }
}
