package ru.neoncatrc.ofd.widget;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.MenuRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.view.SupportMenuInflater;
import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.view.menu.MenuItemImpl;
import androidx.appcompat.view.menu.MenuPresenter;
import androidx.appcompat.view.menu.MenuView;
import androidx.appcompat.view.menu.SubMenuBuilder;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import java.util.ArrayList;
import java.util.List;

import ru.neoncatrc.ofd.R;

/**
 * Flyme 12's title bar (spec: toolbar.md): 64 dp (60 on low screens) in the window's colour, «back» on
 * the left, the title, action buttons and ⋮ on the right. The parts stand as in AppCompat's Toolbar
 * with Flyme's values: the title 20 dp from the edge, or 6 dp after «back»; 6 dp after each button,
 * 14 dp after the last one or ⋮. Items marked always (or if room, while there is room) become buttons,
 * an icon or their title; the rest open in an {@link OfdPopupMenu} under ⋮.
 *
 * <p>The menu is {@link #inflateMenu}'d or filled through {@link #getMenu()}; changes to its items show
 * at once.
 *
 * <p>Large title ({@link #setLargeTitle}, {@code ofdLargeTitle}): the bar is 128 dp (120 on low
 * screens), its row stays at the top and the title, 32 sp, stands under it at the start. The bar
 * collapses to its row as {@link OfdLargeTitleLayout} scrolls, the title moving into the row; the
 * subtitle is not shown.
 */
// the menu model is androidx's own MenuBuilder, as Toolbar and PopupMenu use it
@SuppressLint("RestrictedApi")
public class OfdToolbar extends ViewGroup {
    private final int mHeight;
    private final int mInset;
    private final int mNavMinWidth;
    private final int mTitleAfterNav;
    private final int mTitleMarginEnd;
    private final int mActionMinWidth;
    private final int mActionPadding;
    private final int mGap;
    private final int mLastGap;
    private final int mExpandedHeight;
    private final int mExpandedMarginStart;
    private final int mExpandedMarginBottom;
    private final CollapsingTitle mLargeTitle;
    private boolean mLarge;
    private int mCollapseOffset;
    @Nullable private OfdTabLayout mTabs;
    @Nullable private ImageButton mNav;
    private final TextView mTitle;
    private final TextView mSubtitle;
    private final List<View> mButtons = new ArrayList<>();
    private final List<MenuItem> mOverflowItems = new ArrayList<>();
    @Nullable private ImageButton mOverflow;
    @Nullable private MenuBuilder mMenu;
    // MenuBuilder only keeps weak references to its presenters.
    private final Watcher mMenuWatcher = new Watcher();
    @Nullable private OnMenuItemClickListener mListener;
    @Nullable private OfdPopupMenu mPopup;

    public interface OnMenuItemClickListener {
        boolean onMenuItemClick(@NonNull MenuItem item);
    }

    public OfdToolbar(@NonNull Context context) {
        this(context, null);
    }

    public OfdToolbar(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdToolbarStyle);
    }

    public OfdToolbar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_Toolbar);
    }

    public OfdToolbar(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        Resources r = getResources();
        mHeight = r.getDimensionPixelSize(R.dimen.ofd_toolbar_height);
        mInset = r.getDimensionPixelSize(R.dimen.ofd_toolbar_inset);
        mNavMinWidth = r.getDimensionPixelSize(R.dimen.ofd_toolbar_nav_min_width);
        mTitleAfterNav = r.getDimensionPixelSize(R.dimen.ofd_toolbar_title_after_nav);
        mTitleMarginEnd = r.getDimensionPixelSize(R.dimen.ofd_toolbar_title_margin_end);
        mActionMinWidth = r.getDimensionPixelSize(R.dimen.ofd_toolbar_action_min_width);
        mActionPadding = r.getDimensionPixelSize(R.dimen.ofd_toolbar_action_padding);
        mGap = r.getDimensionPixelSize(R.dimen.ofd_toolbar_action_gap);
        mLastGap = r.getDimensionPixelSize(R.dimen.ofd_toolbar_action_last_gap);
        mExpandedHeight = r.getDimensionPixelSize(R.dimen.ofd_toolbar_expanded_height);
        mExpandedMarginStart = r.getDimensionPixelSize(R.dimen.ofd_toolbar_expanded_title_margin_start);
        mExpandedMarginBottom = r.getDimensionPixelSize(R.dimen.ofd_toolbar_expanded_title_margin_bottom);
        mLargeTitle = new CollapsingTitle(this);
        mLargeTitle.setTextAppearances(R.style.TextAppearance_Ofd_Toolbar_Title, R.style.TextAppearance_Ofd_Toolbar_Title_Expanded);

        mTitle = new TextView(context);
        TextViewCompat.setTextAppearance(mTitle, R.style.TextAppearance_Ofd_Toolbar_Title);
        mTitle.setSingleLine(true);
        mTitle.setEllipsize(TextUtils.TruncateAt.END);
        mTitle.setVisibility(GONE);
        addView(mTitle);
        mSubtitle = new TextView(context);
        TextViewCompat.setTextAppearance(mSubtitle, R.style.TextAppearance_Ofd_Toolbar_Subtitle);
        mSubtitle.setSingleLine(true);
        mSubtitle.setEllipsize(TextUtils.TruncateAt.END);
        mSubtitle.setVisibility(GONE);
        addView(mSubtitle);

        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdToolbar, defStyleAttr, defStyleRes);
        CharSequence title = a.getText(R.styleable.OfdToolbar_ofdTitle);
        CharSequence subtitle = a.getText(R.styleable.OfdToolbar_ofdSubtitle);
        boolean back = a.getBoolean(R.styleable.OfdToolbar_ofdNavigationBack, false);
        int menu = a.getResourceId(R.styleable.OfdToolbar_ofdMenu, 0);
        boolean large = a.getBoolean(R.styleable.OfdToolbar_ofdLargeTitle, false);
        a.recycle();
        setLargeTitle(large);
        setTitle(title);
        setSubtitle(subtitle);
        if (back) setNavigationIcon(ContextCompat.getDrawable(context, R.drawable.ofd_toolbar_back));
        if (menu != 0) inflateMenu(menu);
    }

    // ------------------------------------------------------------------ navigation and titles

    /** The button on the left; null removes it. {@link #setNavigationBack()} gives Flyme's «back». */
    public void setNavigationIcon(@Nullable Drawable icon) {
        if (icon == null) {
            if (mNav != null) {
                removeView(mNav);
                mNav = null;
            }
            return;
        }
        if (mNav == null) {
            mNav = new ImageButton(getContext());
            mNav.setBackground(null);
            mNav.setScaleType(android.widget.ImageView.ScaleType.CENTER);
            mNav.setMinimumWidth(mNavMinWidth);
            mNav.setPaddingRelative(getResources().getDimensionPixelSize(R.dimen.ofd_toolbar_nav_padding_start), 0,
                    getResources().getDimensionPixelSize(R.dimen.ofd_toolbar_nav_padding_end), 0);
            mNav.setContentDescription(getContext().getText(R.string.ofd_toolbar_back));
            addView(mNav);
        }
        mNav.setImageDrawable(icon);
    }

    public void setNavigationBack() {
        setNavigationIcon(ContextCompat.getDrawable(getContext(), R.drawable.ofd_toolbar_back));
    }

    public void setNavigationOnClickListener(@Nullable OnClickListener listener) {
        if (mNav == null) setNavigationBack();
        mNav.setOnClickListener(listener);
    }

    @Nullable
    public ImageButton getNavigationView() {
        return mNav;
    }

    public void setTitle(@Nullable CharSequence title) {
        mTitle.setText(title);
        mTitle.setVisibility(TextUtils.isEmpty(title) ? GONE : VISIBLE);
        mLargeTitle.setText(TextUtils.isEmpty(title) ? null : title);
    }

    public void setTitle(@StringRes int title) {
        setTitle(getContext().getText(title));
    }

    @Nullable
    public CharSequence getTitle() {
        return mTitle.getVisibility() == VISIBLE ? mTitle.getText() : null;
    }

    public void setSubtitle(@Nullable CharSequence subtitle) {
        mSubtitle.setText(subtitle);
        mSubtitle.setVisibility(TextUtils.isEmpty(subtitle) ? GONE : VISIBLE);
    }

    public void setSubtitle(@StringRes int subtitle) {
        setSubtitle(getContext().getText(subtitle));
    }

    @NonNull
    public TextView getTitleView() {
        return mTitle;
    }

    @NonNull
    public TextView getSubtitleView() {
        return mSubtitle;
    }

    // ------------------------------------------------------------------ the large title

    /** The large title: the bar grows to 128 dp and draws its title under the row. */
    public void setLargeTitle(boolean large) {
        if (mLarge == large) return;
        mLarge = large;
        mCollapseOffset = 0;
        setClipBounds(null);
        requestLayout();
        invalidate();
    }

    public boolean isLargeTitle() {
        return mLarge;
    }

    /** Tabs occupy a persistent row below either title size; null removes the row. */
    public void setTabs(@Nullable OfdTabLayout tabs) {
        if (tabs == mTabs) return;
        if (tabs != null && tabs.getParent() != null) throw new IllegalArgumentException("Tabs already have a parent");
        if (mTabs != null) removeView(mTabs);
        mTabs = tabs;
        if (tabs != null) addView(tabs);
        requestLayout();
    }

    @Nullable public OfdTabLayout getTabs() { return mTabs; }

    private int tabsHeight() {
        return mTabs != null && mTabs.getVisibility() != GONE ? mTabs.getMeasuredHeight() : 0;
    }

    private int tabsInset() {
        return getResources().getDimensionPixelSize(R.dimen.ofd_tab_large_title_inset);
    }

    /** How far the large bar collapses: its expanded height less the row. 0 without the large title. */
    public int getCollapseRange() {
        return mLarge ? Math.max(0, mExpandedHeight - mHeight) : 0;
    }

    public int getCollapseOffset() {
        return mCollapseOffset;
    }

    /**
     * How far the large bar is collapsed, 0 to {@link #getCollapseRange()}: its bottom part is cut off
     * and the title moves toward the row. {@link OfdLargeTitleLayout} sets it as its content scrolls.
     */
    public void setCollapseOffset(int offset) {
        int clamped = Math.max(0, Math.min(getCollapseRange(), offset));
        if (clamped == mCollapseOffset) return;
        mCollapseOffset = clamped;
        if (mTabs != null) mTabs.setTranslationY(-clamped);
        updateClip();
        int range = getCollapseRange();
        mLargeTitle.setFraction(range > 0 ? clamped / (float) range : 0f);
        invalidate();
    }

    private void updateClip() {
        if (!mLarge || getWidth() == 0) return;
        Rect clip = getClipBounds();
        if (clip == null) clip = new Rect();
        clip.set(0, 0, getWidth(), getHeight() - mCollapseOffset);
        setClipBounds(clip);
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (!mLarge) return;
        // the title's places are counted in the expanded bar; the collapsed part has gone up
        int save = canvas.save();
        canvas.translate(0, -mCollapseOffset);
        mLargeTitle.draw(canvas);
        canvas.restoreToCount(save);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        if (mLargeTitle != null && mLargeTitle.setState(getDrawableState())) invalidate();
    }

    /**
     * Where the large title stands. Collapsed: the title's place in the row as the bar would be when
     * collapsed - after «back» or 20 dp in, to the buttons, 4 dp further - its height the row's.
     * Expanded: from 20 dp in to the far edge, its baseline 15 dp above the bottom.
     */
    private void largeTitleBounds(int width) {
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        int range = getCollapseRange();
        int start = getPaddingStart() + (mNav != null ? Math.max(mInset, mNav.getMeasuredWidth()) : mInset);
        int menu = menuWidth();
        int end = width - getPaddingEnd() - (menu > 0 ? Math.max(mInset, menu) : mInset);
        int marginStart = mNav != null ? mTitleAfterNav : 0;
        int top = getPaddingTop() + range;
        int cl = rtl ? width - end + mTitleMarginEnd : start + marginStart;
        int cr = rtl ? width - start + marginStart : end + mTitleMarginEnd;
        int el = rtl ? getPaddingLeft() : getPaddingLeft() + mExpandedMarginStart;
        int er = rtl ? width - getPaddingRight() - mExpandedMarginStart : width - getPaddingRight();
        int eb = getPaddingTop() + mExpandedHeight - mExpandedMarginBottom;
        mLargeTitle.setBounds(cl, top, cr, top + mHeight, el, getPaddingTop(), er, eb);
    }

    // ------------------------------------------------------------------ the menu

    @NonNull
    @SuppressLint("RestrictedApi")
    public Menu getMenu() {
        if (mMenu == null) {
            mMenu = new MenuBuilder(getContext());
            mMenu.setCallback(new MenuBuilder.Callback() {
                @Override
                public boolean onMenuItemSelected(@NonNull MenuBuilder menu, @NonNull MenuItem item) {
                    return mListener != null && mListener.onMenuItemClick(item);
                }

                @Override
                public void onMenuModeChange(@NonNull MenuBuilder menu) {}
            });
            mMenu.addMenuPresenter(mMenuWatcher, getContext());
        }
        return mMenu;
    }

    @NonNull
    @SuppressLint("RestrictedApi")
    public MenuInflater getMenuInflater() {
        return new SupportMenuInflater(getContext());
    }

    public void inflateMenu(@MenuRes int menu) {
        getMenuInflater().inflate(menu, getMenu());
        rebuildMenu();
    }

    public void setOnMenuItemClickListener(@Nullable OnMenuItemClickListener listener) {
        mListener = listener;
    }

    /** Shows the items again, after changes the menu does not report. */
    public void invalidateMenu() {
        rebuildMenu();
    }

    public boolean showOverflowMenu() {
        if (mOverflow == null) return false;
        if (mPopup != null && mPopup.isShowing()) return true;
        mPopup = new OfdPopupMenu(getContext(), mOverflow, R.attr.ofdPopupMenuOverflowStyle).items(mOverflowItems);
        mPopup.setGravity(Gravity.END);
        mPopup.setOnMenuItemClickListener(this::perform);
        View anchor = mOverflow;
        mPopup.setOnDismissListener(menu -> {
            anchor.setAlpha(1f);
        });
        mPopup.show();
        if (mPopup.isShowing()) mOverflow.setAlpha(0.2f);
        return mPopup.isShowing();
    }

    public boolean hideOverflowMenu() {
        if (mPopup == null || !mPopup.isShowing()) return false;
        mPopup.dismiss();
        return true;
    }

    public boolean isOverflowMenuShowing() {
        return mPopup != null && mPopup.isShowing();
    }

    @SuppressLint("RestrictedApi")
    private boolean perform(MenuItem item) {
        return mMenu != null && mMenu.performItemAction(item, 0);
    }

    /**
     * Items marked always become buttons, those marked if room too while there is room (as AppCompat:
     * up to 2 on narrow screens, 3 from 360 dp, 4 from 500 dp, 5 from 600 dp); the rest go under ⋮.
     */
    @SuppressLint("RestrictedApi")
    private void rebuildMenu() {
        for (View b : mButtons) removeView(b);
        mButtons.clear();
        mOverflowItems.clear();
        if (mOverflow != null) {
            removeView(mOverflow);
            mOverflow = null;
        }
        if (mMenu == null) {
            requestLayout();
            return;
        }
        List<MenuItemImpl> visible = new ArrayList<>(mMenu.getVisibleItems());
        int max = maxButtons();
        int always = 0;
        int ifRoom = 0;
        for (MenuItemImpl i : visible) {
            if (i.requiresActionButton()) always++;
            else if (i.requestsActionButton()) ifRoom++;
        }
        boolean overflow = visible.size() > always + ifRoom || always + ifRoom > max;
        int room = Math.max(0, max - always - (overflow ? 1 : 0));
        List<MenuItem> buttons = new ArrayList<>();
        for (MenuItemImpl i : visible) {
            if (i.requiresActionButton()) {
                buttons.add(i);
            } else if (i.requestsActionButton() && room > 0) {
                buttons.add(i);
                room--;
            } else {
                mOverflowItems.add(i);
            }
        }
        for (MenuItem item : buttons) {
            View b = button(item);
            mButtons.add(b);
            addView(b);
        }
        if (!mOverflowItems.isEmpty()) {
            mOverflow = iconButton(ContextCompat.getDrawable(getContext(), R.drawable.ofd_toolbar_more), null);
            mOverflow.setContentDescription(getContext().getText(R.string.ofd_toolbar_more));
            mOverflow.setOnClickListener(v -> showOverflowMenu());
            addView(mOverflow);
        }
        requestLayout();
    }

    private int maxButtons() {
        float dp = getResources().getDisplayMetrics().density;
        int w = (int) (getResources().getDisplayMetrics().widthPixels / dp);
        if (w >= 600) return 5;
        if (w >= 500) return 4;
        if (w >= 360) return 3;
        return 2;
    }

    private View button(MenuItem item) {
        View b;
        if (item.getIcon() != null) {
            ImageButton ib = iconButton(item.getIcon(), ((MenuItemImpl) item).getIconTintList());
            ib.setContentDescription(item.getContentDescription() != null ? item.getContentDescription() : item.getTitle());
            b = ib;
        } else {
            TextView t = new TextView(getContext());
            TextViewCompat.setTextAppearance(t, R.style.TextAppearance_Ofd_Toolbar_Menu);
            t.setText(item.getTitle());
            t.setGravity(Gravity.CENTER);
            // without the font's padding, as Flyme's action buttons: the text stands a little higher
            t.setIncludeFontPadding(false);
            // one line cut at the end, as Flyme's: setSingleLine would scroll the text to centre it,
            // a pixel off
            t.setMaxLines(1);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setMinWidth(mActionMinWidth);
            t.setPadding(mActionPadding, mActionPadding, mActionPadding, mActionPadding);
            t.setClickable(true);
            b = t;
        }
        b.setEnabled(item.isEnabled());
        b.setOnClickListener(v -> perform(item));
        return b;
    }

    /** An icon in the bar's colour (on_surface, half pressed, a fifth disabled), or in the item's own tint. */
    private ImageButton iconButton(Drawable icon, @Nullable ColorStateList tint) {
        ImageButton b = new ImageButton(getContext());
        b.setBackground(null);
        b.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        Drawable d = icon.mutate();
        d.setTintList(tint != null ? tint : ContextCompat.getColorStateList(getContext(), R.color.ofd_toolbar_icon));
        b.setImageDrawable(d);
        b.setMinimumWidth(mActionMinWidth);
        b.setPadding(mActionPadding, mActionPadding, mActionPadding, mActionPadding);
        return b;
    }

    /** Hears the menu's changes and shows them. */
    @SuppressLint("RestrictedApi")
    private final class Watcher implements MenuPresenter {
        @Override
        public void initForMenu(@NonNull Context context, @Nullable MenuBuilder menu) {}

        @Override
        public MenuView getMenuView(ViewGroup root) {
            return null;
        }

        @Override
        public void updateMenuView(boolean cleared) {
            post(OfdToolbar.this::rebuildMenu);
        }

        @Override
        public void setCallback(Callback cb) {}

        @Override
        public boolean onSubMenuSelected(SubMenuBuilder subMenu) {
            return false;
        }

        @Override
        public void onCloseMenu(MenuBuilder menu, boolean allMenusAreClosing) {}

        @Override
        public boolean flagActionItems() {
            return false;
        }

        @Override
        public boolean expandItemActionView(MenuBuilder menu, MenuItemImpl item) {
            return false;
        }

        @Override
        public boolean collapseItemActionView(MenuBuilder menu, MenuItemImpl item) {
            return false;
        }

        @Override
        public int getId() {
            return 0;
        }

        @Override
        public Parcelable onSaveInstanceState() {
            return null;
        }

        @Override
        public void onRestoreInstanceState(Parcelable state) {}
    }

    // ------------------------------------------------------------------ measure and layout

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (mTabs != null && mTabs.getVisibility() != GONE) {
            mTabs.measure(MeasureSpec.makeMeasureSpec(Math.max(0, width - getPaddingLeft() - getPaddingRight() - tabsInset() * 2), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        }
        int height = mLarge
                ? resolveSize(getPaddingTop() + mExpandedHeight + getPaddingBottom() + tabsHeight(), heightMeasureSpec)
                : resolveSize(Math.max(getSuggestedMinimumHeight(), mHeight) + tabsHeight(), heightMeasureSpec);
        // the large bar's row is the plain bar's height at its top
        int rowHeight = Math.max(0, height - getPaddingTop() - getPaddingBottom() - tabsHeight());
        int barHeight = MeasureSpec.makeMeasureSpec(mLarge ? mHeight : rowHeight, MeasureSpec.EXACTLY);
        int free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        if (mNav != null) mNav.measure(free, barHeight);
        // the buttons and ⋮ are as tall as their icon or text and padding, not the bar, as Flyme's:
        // ⋮'s menu hangs from its bottom, and the icon lands on the same pixel row
        int button = MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(barHeight), MeasureSpec.AT_MOST);
        for (View b : mButtons) b.measure(free, button);
        if (mOverflow != null) mOverflow.measure(free, button);
        int titleWidth = Math.max(0, titleRight(width) - titleLeft());
        int at = MeasureSpec.makeMeasureSpec(titleWidth, MeasureSpec.AT_MOST);
        mTitle.measure(at, free);
        mSubtitle.measure(at, free);
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), height);
    }

    /** Where the title starts: 20 dp in, or 6 dp past «back» when it is wider than that. */
    private int titleLeft() {
        int nav = mNav != null ? mNav.getMeasuredWidth() : 0;
        return getPaddingStart() + (mNav != null ? Math.max(mInset, nav) + mTitleAfterNav : mInset);
    }

    /** Where the title ends: 4 dp before the buttons, or 20 dp in without them. */
    private int titleRight(int width) {
        int menu = menuWidth();
        return width - getPaddingEnd() - (menu > 0 ? Math.max(mInset, menu) + mTitleMarginEnd : mInset);
    }

    private int menuWidth() {
        int w = 0;
        for (View b : mButtons) w += b.getMeasuredWidth() + mGap;
        if (mOverflow != null) w += mOverflow.getMeasuredWidth() + mLastGap;
        else if (!mButtons.isEmpty()) w += mLastGap - mGap;
        return w;
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l;
        int top = getPaddingTop();
        int bottom = mLarge ? top + mHeight : Math.max(top, b - t - getPaddingBottom() - tabsHeight());
        if (mTabs != null && mTabs.getVisibility() != GONE) {
            int tabTop = mLarge ? top + mExpandedHeight : bottom;
            int tabLeft = getPaddingLeft() + tabsInset();
            mTabs.layout(tabLeft, tabTop, tabLeft + mTabs.getMeasuredWidth(), tabTop + tabsHeight());
            mTabs.setTranslationY(-mCollapseOffset);
        }
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        if (mNav != null) place(mNav, getPaddingStart(), top, rtl, width);
        // the menu from the end: the last control 14 dp in, 6 dp between the others
        int end = width - getPaddingEnd();
        if (mOverflow != null) {
            end -= mLastGap;
            place(mOverflow, end - mOverflow.getMeasuredWidth(), middle(mOverflow, top, bottom), rtl, width);
            end -= mOverflow.getMeasuredWidth();
        }
        for (int i = mButtons.size() - 1; i >= 0; i--) {
            View v = mButtons.get(i);
            end -= (mOverflow == null && i == mButtons.size() - 1) ? mLastGap : mGap;
            place(v, end - v.getMeasuredWidth(), middle(v, top, bottom), rtl, width);
            end -= v.getMeasuredWidth();
        }
        if (mLarge) {
            // the title is drawn, not laid out
            mTitle.layout(0, 0, 0, 0);
            mSubtitle.layout(0, 0, 0, 0);
            largeTitleBounds(width);
            updateClip();
            return;
        }
        int left = titleLeft();
        boolean sub = mSubtitle.getVisibility() == VISIBLE;
        int block = mTitle.getMeasuredHeight() + (sub ? mSubtitle.getMeasuredHeight() : 0);
        int y = top + (bottom - top - block) / 2;
        place(mTitle, left, y, rtl, width);
        if (sub) place(mSubtitle, left, y + mTitle.getMeasuredHeight(), rtl, width);
    }

    /** The top of a control centred in the bar, the half pixel dropped. */
    private static int middle(View v, int top, int bottom) {
        return top + (bottom - top - v.getMeasuredHeight()) / 2;
    }

    /** Lays a child out from its start, mirrored in a right-to-left bar. */
    private static void place(View v, int start, int top, boolean rtl, int width) {
        int w = v.getMeasuredWidth();
        int x = rtl ? width - start - w : start;
        v.layout(x, top, x + w, top + v.getMeasuredHeight());
    }
}
