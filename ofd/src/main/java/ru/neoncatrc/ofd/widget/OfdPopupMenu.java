package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.PopupWindow;
import android.widget.CheckedTextView;
import android.widget.ListView;

import androidx.annotation.AttrRes;
import androidx.annotation.MenuRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.appcompat.view.SupportMenuInflater;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.widget.ListPopupWindow;

import java.util.ArrayList;
import java.util.List;

import ru.neoncatrc.ofd.R;

/** An anchored OFD action list. Checked state remains owned by the menu's consumer. */
@SuppressLint("RestrictedApi")
public class OfdPopupMenu {
    private final Context mContext;
    private final View mAnchor;
    private final MenuBuilder mMenu;
    private final int mStyleAttr;
    private int mGravity = Gravity.START;
    private boolean mSingleChoice;
    @Nullable private List<MenuItem> mItems;
    @Nullable private ListPopupWindow mPopup;
    @Nullable private OnMenuItemClickListener mListener;
    @Nullable private OnDismissListener mOnDismiss;

    public interface OnMenuItemClickListener {
        boolean onMenuItemClick(@NonNull MenuItem item);
    }

    public interface OnDismissListener {
        void onDismiss(@NonNull OfdPopupMenu menu);
    }

    public OfdPopupMenu(@NonNull Context context, @NonNull View anchor) {
        this(context, anchor, R.attr.ofdPopupMenuStyle);
    }

    @SuppressLint("RestrictedApi")
    OfdPopupMenu(@NonNull Context context, @NonNull View anchor, @AttrRes int styleAttr) {
        mContext = context;
        mAnchor = anchor;
        mStyleAttr = styleAttr;
        mMenu = new MenuBuilder(context);
    }

    /** The overflow menu of a bar: the items it passes, not a menu of its own. */
    OfdPopupMenu items(@NonNull List<MenuItem> items) {
        mItems = items;
        return this;
    }

    @NonNull
    public Menu getMenu() {
        return mMenu;
    }

    @NonNull
    @SuppressLint("RestrictedApi")
    public MenuInflater getMenuInflater() {
        return new SupportMenuInflater(mContext);
    }

    public void inflate(@MenuRes int menu) {
        getMenuInflater().inflate(menu, mMenu);
    }

    /** {@link Gravity#END}: the card's end at the anchor's end; by default its start at the anchor's start. */
    public void setGravity(int gravity) {
        mGravity = gravity;
    }

    /** Opt in to preference single-choice rows and an anchor-capped 232 dp content width. */
    public void setSingleChoice(boolean singleChoice) {
        mSingleChoice = singleChoice;
    }

    public void setOnMenuItemClickListener(@Nullable OnMenuItemClickListener listener) {
        mListener = listener;
    }

    public void setOnDismissListener(@Nullable OnDismissListener listener) {
        mOnDismiss = listener;
    }

    public boolean isShowing() {
        return mPopup != null && mPopup.isShowing();
    }

    public void dismiss() {
        if (mPopup != null) mPopup.dismiss();
    }

    public void show() {
        if (isShowing() || !canShow()) return;
        final List<MenuItem> items = visibleItems();
        if (items.isEmpty()) return;
        Adapter adapter = new Adapter(items);
        ListPopupWindow popup = new ListPopupWindow(mContext, null,
                adapter.singleChoice ? R.attr.ofdPopupMenuChoiceStyle : mStyleAttr);
        popup.setAdapter(adapter);
        popup.setAnchorView(mAnchor);
        popup.setDropDownGravity(Gravity.getAbsoluteGravity(mGravity, mAnchor.getLayoutDirection()));
        if (adapter.overflow && mAnchor.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) {
            popup.setHorizontalOffset(-popup.getHorizontalOffset());
        }
        popup.setModal(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        int preferred = adapter.singleChoice ? mContext.getResources().getDimensionPixelSize(
                R.dimen.ofd_preference_popup_width) : contentWidth(adapter);
        sizePopup(popup, preferred, adapter.singleChoice);
        popup.setOnItemClickListener((parent, view, position, id) -> {
            if (mPopup != popup || !popup.isShowing() || position < 0 || position >= items.size()) return;
            MenuItem item = items.get(position);
            if (!item.isEnabled() || !item.isVisible()) return;
            popup.dismiss();
            perform(item);
        });
        Runnable stopWatching = watchAnchor(popup, preferred, adapter.singleChoice);
        popup.setOnDismissListener(() -> {
            stopWatching.run();
            if (mPopup != popup) return;
            mPopup = null;
            if (mOnDismiss != null) mOnDismiss.onDismiss(this);
        });
        mPopup = popup;
        popup.show();
        if (popup.getListView() != null) {
            ListView list = popup.getListView();
            list.setLayoutDirection(mAnchor.getLayoutDirection());
            if (adapter.singleChoice) {
                list.setDivider(AppCompatResources.getDrawable(mContext, R.drawable.ofd_preference_popup_divider));
                list.setDividerHeight(mContext.getResources().getDimensionPixelSize(
                        R.dimen.ofd_preference_popup_divider_height));
                // ListPopupWindow creates its list on first show. Update the same window's
                // measured height before selection so the last separator fits.
                if (items.size() > 1) popup.show();
                list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
                for (int i = 0; i < items.size(); i++) {
                    if (items.get(i).isChecked()) popup.setSelection(i);
                }
            } else {
                list.setDivider(null);
            }
            list.setSelector(R.drawable.ofd_popup_item);
            list.setOverScrollMode(View.OVER_SCROLL_NEVER);
            castShadow(popup);
        }
    }

    private boolean canShow() {
        return mAnchor.isAttachedToWindow() && mAnchor.isShown()
                && mAnchor.getGlobalVisibleRect(new Rect());
    }

    private Runnable watchAnchor(ListPopupWindow popup, int preferred, boolean singleChoice) {
        View.OnAttachStateChangeListener attach = new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) {}
            @Override public void onViewDetachedFromWindow(View view) { popup.dismiss(); }
        };
        ViewTreeObserver observer = mAnchor.getViewTreeObserver();
        ViewTreeObserver.OnGlobalLayoutListener layout = () -> {
            if (!canShow()) popup.dismiss();
            else if (popup.isShowing()) {
                int width = popup.getWidth();
                sizePopup(popup, preferred, singleChoice);
                if (width != popup.getWidth()) popup.show();
            }
        };
        mAnchor.addOnAttachStateChangeListener(attach);
        observer.addOnGlobalLayoutListener(layout);
        return () -> {
            mAnchor.removeOnAttachStateChangeListener(attach);
            if (observer.isAlive()) observer.removeOnGlobalLayoutListener(layout);
        };
    }

    private void sizePopup(ListPopupWindow popup, int preferred, boolean singleChoice) {
        Rect frame = new Rect();
        mAnchor.getWindowVisibleDisplayFrame(frame);
        Rect padding = new Rect();
        if (popup.getBackground() != null) popup.getBackground().getPadding(padding);
        int desired = singleChoice ? Math.min(preferred,
                mAnchor.getWidth() - mAnchor.getPaddingLeft() - mAnchor.getPaddingRight()) : preferred;
        popup.setContentWidth(Math.max(1, Math.min(desired, frame.width() - padding.left - padding.right)));
    }

    private static void castShadow(ListPopupWindow popup) {
        View card = (View) popup.getListView().getParent();
        if (card == null) return;
        card.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                Drawable background = popup.getBackground();
                float radius = 0;
                if (background != null) {
                    Outline own = new Outline();
                    background.getOutline(own);
                    radius = Math.max(0f, own.getRadius());
                }
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        card.setClipToOutline(true);
    }

    @SuppressLint("RestrictedApi")
    private void perform(MenuItem item) {
        if (mListener != null && mListener.onMenuItemClick(item)) return;
        if (mItems == null) mMenu.performItemAction(item, 0);
    }

    private List<MenuItem> visibleItems() {
        List<MenuItem> out = new ArrayList<>();
        if (mItems != null) {
            for (MenuItem i : mItems) if (i.isVisible()) out.add(i);
            return out;
        }
        for (int i = 0; i < mMenu.size(); i++) {
            MenuItem item = mMenu.getItem(i);
            if (item.isVisible()) out.add(item);
        }
        return out;
    }

    /** The widest item, no wider than 280 dp. */
    private int contentWidth(Adapter adapter) {
        int max = mContext.getResources().getDimensionPixelSize(R.dimen.ofd_popup_max_width);
        FrameLayout parent = new FrameLayout(mContext);
        int spec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        int width = 0;
        View view = null;
        for (int i = 0; i < adapter.getCount(); i++) {
            view = adapter.getView(i, view, parent);
            view.measure(spec, spec);
            if (view.getMeasuredWidth() >= max) return max;
            width = Math.max(width, view.getMeasuredWidth());
        }
        return width;
    }

    private final class Adapter extends BaseAdapter {
        private final List<MenuItem> mList;
        private final int mExt;
        private final boolean singleChoice = mSingleChoice;
        private final boolean overflow = mItems != null;

        Adapter(List<MenuItem> list) {
            mList = list;
            mExt = mContext.getResources().getDimensionPixelSize(overflow
                    ? R.dimen.ofd_popup_overflow_padding_ext : R.dimen.ofd_popup_item_padding_ext);
        }

        @Override
        public int getCount() {
            return mList.size();
        }

        @Override
        public MenuItem getItem(int position) {
            return mList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean isEnabled(int position) {
            return mList.get(position).isEnabled();
        }

        @Override public boolean areAllItemsEnabled() { return false; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            int layout = singleChoice ? R.layout.ofd_preference_popup_item
                    : overflow ? R.layout.ofd_popup_overflow_item : R.layout.ofd_popup_item;
            View v = convertView != null ? convertView
                    : LayoutInflater.from(mContext).inflate(layout, parent, false);
            CheckedTextView title = singleChoice ? (CheckedTextView) v : v.findViewById(android.R.id.title);
            MenuItem item = mList.get(position);
            title.setText(item.getTitle());
            title.setEnabled(item.isEnabled());
            v.setEnabled(item.isEnabled());
            int mark = singleChoice ? R.drawable.ofd_dialog_check_static : R.drawable.ofd_popup_check;
            title.setCheckMarkDrawable(item.isCheckable() ? AppCompatResources.getDrawable(mContext, mark) : null);
            title.setChecked(item.isChecked());
            title.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setCheckable(item.isCheckable());
                    info.setChecked(item.isCheckable() && item.isChecked());
                }
            });
            if (singleChoice) {
                return v;
            }
            int n = getCount();
            v.setPadding(0, position == 0 ? mExt : 0, 0, position == n - 1 ? mExt : 0);
            return v;
        }
    }
}
