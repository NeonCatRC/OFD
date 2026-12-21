package ru.neoncatrc.ofd.app;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.MovementMethod;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Pair;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.Checkable;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.ArrayRes;
import androidx.annotation.AttrRes;
import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;
import androidx.annotation.StringRes;
import androidx.annotation.StyleRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.core.widget.TextViewCompat;

import java.util.Arrays;
import java.util.List;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.press.OfdPress;
import ru.neoncatrc.ofd.widget.OfdButton;

/**
 * Flyme 12's alert dialog (spec: dialog.md): a card 18 dp above the bottom of the screen with a centred
 * title, the message, plate buttons in a row or a column, or a list with «Cancel» under it. Built with
 * {@link Builder}, as Flyme's {@code flyme.support.v7.app.AlertDialog}; {@link BottomBuilder} gives the
 * menu at the bottom ({@code ShowAtBottomAlertDialog}). The window comes from {@code ?ofdAlertDialogTheme}
 * ({@code ThemeOverlay.Ofd.AlertDialog}), laid over the activity's theme, so the accent, the brand and
 * the night are the activity's.
 *
 * <p>The spaces between the parts follow Flyme's tables by what the card holds; the buttons go in a
 * column when a text does not fit its share of the row, and always under a list. Unlike Flyme's, the
 * neutral button keeps its own icon, the checks of a two-line multiple choice are set rather than
 * toggled on rebinding, and an app's own negative button stays under a two-line choice.
 */
public class OfdAlertDialog extends Dialog {
    /** {@link #setHighLightButton}: a plain plate, the brand-tinted one, the red one. */
    public static final int COLOR_NORMAL = 0;
    public static final int COLOR_BLUE = 1;
    public static final int COLOR_RED = 2;

    private static final int TITLE = 1;
    private static final int CONTENT = 2;
    private static final int BUTTONS = 4;
    private static final int POSITIVE = 1;
    private static final int NEGATIVE = 2;
    private static final int NEUTRAL = 4;
    /** Button index (positive, negative, neutral) to its bit and to DialogInterface's id. */
    private static final int[] BITS = {POSITIVE, NEGATIVE, NEUTRAL};
    private static final int[] WHICH = {BUTTON_POSITIVE, BUTTON_NEGATIVE, BUTTON_NEUTRAL};

    static final int LIST_NONE = -1;
    static final int LIST_PLAIN = 0;
    static final int LIST_CENTER = 1;
    static final int LIST_SINGLE = 2;
    static final int LIST_MULTI = 3;

    // spaces 1-4 in dp, indexed by TITLE | CONTENT | BUTTONS (spec: dialog.md, «Отступы»)
    private static final int[][] TEXT = table(38, 24, 38, 24, 38, 22, 0, 24, 38, 0, 38, 24, 38, 0, 0, 24,
            0, 26, 38, 24, 0, 0, 0, 0, 0, 0, 10, 24, 10, 0, 0, 24);
    private static final int[][] ONE_LINE = table(38, 22, 38, 24, 38, 6, 0, 24, 38, 0, 38, 24, 38, 0, 0, 24,
            0, 26, 38, 24, 0, 0, 0, 0, 0, 0, 10, 24, 10, 0, 0, 24);
    private static final int[][] INPUT = table(38, 38, 38, 24, 38, 22, 0, 24, 38, 0, 38, 24, 38, 0, 0, 24,
            0, 0, 38, 24, 0, 0, 0, 0, 0, 0, 10, 24, 10, 0, 0, 24);
    private static final int[][] LIST = table(38, 22, 12, 0, 38, 26, 0, 0, 38, 0, 12, 0, 38, 24, 0, 0,
            0, 26, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 10, 0, 0, 24);
    private static final int[][] MENU = table(24, 12, 12, 0, 38, 26, 0, 0, 38, 0, 12, 0, 38, 24, 0, 0,
            0, 26, 12, 0, 0, 0, 0, 0, 0, 0, 0, 0, 10, 0, 0, 24);
    private static final int[][] MENU_ONE = table(24, 12, 0, 0, 24, 12, 0, 0, 24, 0, 0, 0, 24, 0, 0, 24,
            0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 10, 0, 0, 24);

    /** Rules in Flyme's order of the masks 7, 3, 5, 1, 6, 2, 4, 0, four spaces each. */
    private static int[][] table(int... v) {
        int[] masks = {7, 3, 5, 1, 6, 2, 4, 0};
        int[][] t = new int[8][];
        for (int i = 0; i < masks.length; i++) t[masks[i]] = Arrays.copyOfRange(v, i * 4, i * 4 + 4);
        return t;
    }

    /** What the dialog shows; the builder fills one and hands a copy to each dialog it creates. */
    static final class Params implements Cloneable {
        CharSequence title;
        Drawable icon;
        View customTitle;
        CharSequence message;
        MovementMethod movement;
        View view;
        int viewRes;
        int[] viewSpacing;
        CharSequence[] buttonText = new CharSequence[3];
        Drawable[] buttonIcon = new Drawable[3];
        OnClickListener[] buttonListener = new OnClickListener[3];
        ColorStateList[] buttonColor = new ColorStateList[3];
        int highlight;
        int highlightColor = COLOR_BLUE;
        int listMode = LIST_NONE;
        CharSequence[] items;
        ListAdapter adapter;
        OnClickListener itemListener;
        OnMultiChoiceClickListener multiListener;
        int checkedItem = -1;
        boolean[] checkedItems;
        ColorStateList itemColor;
        ColorStateList[] itemColors;
        List<? extends Pair<? extends CharSequence, ? extends CharSequence>> lines;
        boolean linesMulti;
        AdapterView.OnItemSelectedListener itemSelected;
        int gravity;
        int maxHeight;
        int[] spaces;
        boolean autoShowSoftInput = true;

        @Override
        protected Params clone() {
            try {
                Params p = (Params) super.clone();
                p.buttonText = buttonText.clone();
                p.buttonIcon = buttonIcon.clone();
                p.buttonListener = buttonListener.clone();
                p.buttonColor = buttonColor.clone();
                return p;
            } catch (CloneNotSupportedException e) {
                throw new AssertionError(e);
            }
        }
    }

    Params P = new Params();
    private final boolean mMenu;
    private int mWidth;
    private boolean mHasCustom;
    private EditText mCustomEditor;
    private boolean mVertical;
    private ListView mListView;
    private ListAdapter mListAdapter;
    private TextView mTitleView;
    private ImageView mIconView;
    private TextView mMessageView;
    private NestedScrollView mScroll;
    private final Button[] mButtons = new Button[3];

    public OfdAlertDialog(@NonNull Context context) {
        this(context, 0);
    }

    /** @param theme the window's theme; 0: {@code ?ofdAlertDialogTheme} */
    public OfdAlertDialog(@NonNull Context context, @StyleRes int theme) {
        this(context, theme, false);
    }

    OfdAlertDialog(@NonNull Context context, @StyleRes int theme, boolean menu) {
        super(context, theme != 0 ? theme : defaultTheme(context));
        mMenu = menu;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
    }

    private static int defaultTheme(Context context) {
        TypedValue v = new TypedValue();
        return context.getTheme().resolveAttribute(R.attr.ofdAlertDialogTheme, v, true) && v.resourceId != 0
                ? v.resourceId : R.style.ThemeOverlay_Ofd_AlertDialog;
    }

    // ------------------------------------------------------------------ the dialog's own setters

    @Override
    public void setTitle(@Nullable CharSequence title) {
        super.setTitle(title);
        P.title = title;
        if (mTitleView != null) mTitleView.setText(title);
    }

    public void setMessage(@Nullable CharSequence message) {
        P.message = message;
        if (mMessageView != null) {
            mMessageView.setText(message);
            mMessageView.setVisibility(View.VISIBLE);
        }
    }

    public void setMessageMovementMethod(@Nullable MovementMethod movement) {
        P.movement = movement;
        if (mMessageView != null) mMessageView.setMovementMethod(movement);
    }

    public void setIcon(@Nullable Drawable icon) {
        P.icon = icon;
        if (mIconView != null) {
            mIconView.setImageDrawable(icon);
            mIconView.setVisibility(icon != null ? View.VISIBLE : View.GONE);
        }
    }

    public void setIcon(@DrawableRes int icon) {
        setIcon(icon != 0 ? ContextCompat.getDrawable(getContext(), icon) : null);
    }

    public void setCustomTitle(@Nullable View title) {
        P.customTitle = title;
    }

    public void setView(@Nullable View view) {
        P.view = view;
        P.viewRes = 0;
        P.viewSpacing = null;
    }

    /** The view with its own spacing, in px, in place of the dialog's. */
    public void setView(@Nullable View view, @Px int left, @Px int top, @Px int right, @Px int bottom) {
        P.view = view;
        P.viewRes = 0;
        P.viewSpacing = new int[]{left, top, right, bottom};
    }

    public void setButton(int which, @Nullable CharSequence text, @Nullable OnClickListener listener) {
        setButton(which, text, null, listener);
    }

    public void setButton(int which, @Nullable CharSequence text, @Nullable Drawable icon, @Nullable OnClickListener listener) {
        int i = index(which);
        P.buttonText[i] = text;
        P.buttonIcon[i] = icon;
        P.buttonListener[i] = listener;
    }

    /** The button's text colour; disabled, the same at a quarter. */
    public void setButtonTextColor(int which, @ColorInt int color) {
        int i = index(which);
        P.buttonColor[i] = new ColorStateList(new int[][]{{android.R.attr.state_enabled}, {}},
                new int[]{color, (color & 0xffffff) | (Math.round(Color.alpha(color) * 0.25f) << 24)});
        if (mButtons[i] != null) mButtons[i].setTextColor(P.buttonColor[i]);
    }

    /** @param which the button to tint; @param color {@link #COLOR_BLUE} (the brand), {@link #COLOR_RED} or {@link #COLOR_NORMAL} */
    public void setHighLightButton(int which, int color) {
        P.highlight = which;
        P.highlightColor = color;
    }

    /** The highest the card gets, px; 0: the screen without the status bar and 18 dp. */
    public void setMaxHeight(@Px int px) {
        P.maxHeight = px;
        OfdAlertDialogLayout parent = findViewById(R.id.ofd_alert_parent);
        if (parent != null && px > 0) parent.setMaxHeight(px);
    }

    /** With a text field in the own view, the keyboard opens with the dialog; false: it does not. */
    public void setAutoShowSoftInput(boolean show) {
        P.autoShowSoftInput = show;
    }

    /** Spaces 1-4 in dp in place of the tables (spec: dialog.md, «Отступы»). */
    public void setCustomPaddingRule(int space1, int space2, int space3, int space4) {
        P.spaces = new int[]{space1, space2, space3, space4};
    }

    @Nullable
    public Button getButton(int which) {
        return mButtons[index(which)];
    }

    @Nullable
    public ListView getListView() {
        return mListView;
    }

    private static int index(int which) {
        switch (which) {
            case BUTTON_POSITIVE: return 0;
            case BUTTON_NEGATIVE: return 1;
            case BUTTON_NEUTRAL: return 2;
            default: throw new IllegalArgumentException("Button does not exist");
        }
    }

    // ------------------------------------------------------------------ building the card

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ofd_alert_dialog);
        Window window = getWindow();
        mWidth = dialogWidth();
        if (P.listMode != LIST_NONE) createList();
        if (P.lines != null) createLines();
        ViewGroup top = findViewById(R.id.ofd_alert_top);
        ViewGroup content = findViewById(R.id.ofd_alert_content);
        ViewGroup customPanel = findViewById(R.id.ofd_alert_custom_panel);
        ViewGroup buttons = findViewById(R.id.ofd_alert_buttons);
        setupCustom(customPanel, window);
        content = setupContent(content);
        setupButtons(buttons);
        setupTitle(top);
        boolean titleShown = top.getVisibility() != View.GONE;
        boolean buttonsShown = buttons.getVisibility() != View.GONE;
        if (titleShown) mScroll.setClipToPadding(true);
        if (customPanel.getVisibility() == View.GONE && !mMenu && mListView == null) {
            setupIndicators(content, titleShown, buttonsShown);
        }
        if (mListView != null) {
            mListView.setAdapter(mListAdapter);
            if (P.checkedItem > -1 && P.listMode == LIST_SINGLE) {
                mListView.setItemChecked(P.checkedItem, true);
                mListView.setSelection(P.checkedItem);
            }
        }
        setupSpaces(top, content, customPanel, buttons);
        setupLook(customPanel, window);
    }

    @Override
    protected void onStart() {
        super.onStart();
        double ratio = heightRatio();
        boolean input = mCustomEditor != null;
        int style;
        if (ratio < 0.33) {
            style = input ? R.style.Animation_Ofd_Dialog_Alert_Input_Short : R.style.Animation_Ofd_Dialog_Alert_Short;
        } else if (ratio < 0.65) {
            style = input ? R.style.Animation_Ofd_Dialog_Alert_Input_Medium : R.style.Animation_Ofd_Dialog_Alert_Medium;
        } else {
            style = R.style.Animation_Ofd_Dialog_Alert_Tall;
        }
        getWindow().setWindowAnimations(style);
    }

    /** The shorter side of the screen, 18 dp off each side. */
    @SuppressWarnings("deprecation")
    private int dialogWidth() {
        WindowManager wm = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        DisplayMetrics app = new DisplayMetrics();
        DisplayMetrics real = new DisplayMetrics();
        wm.getDefaultDisplay().getMetrics(app);
        wm.getDefaultDisplay().getRealMetrics(real);
        return Math.min(app.widthPixels, real.heightPixels) - 2 * px(R.dimen.ofd_dialog_margin);
    }

    @SuppressWarnings("deprecation")
    private int screenHeight() {
        WindowManager wm = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        DisplayMetrics real = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(real);
        return real.heightPixels;
    }

    // the platform's own dimension, as Flyme reads it: the card's highest is the screen less the status bar
    @SuppressLint({"InternalInsetResource", "DiscouragedApi"})
    private int statusBarHeight() {
        Resources r = getContext().getResources();
        int id = r.getIdentifier("status_bar_height", "dimen", "android");
        return id != 0 ? r.getDimensionPixelSize(id) : 0;
    }

    private int px(int dimen) {
        return getContext().getResources().getDimensionPixelOffset(dimen);
    }

    /** The spaces are cut to whole pixels, as Flyme's: 38 dp at 3.25x is 123 px. */
    private int dp(int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getContext().getResources().getDisplayMetrics());
    }

    private void setupCustom(ViewGroup panel, Window window) {
        FrameLayout frame = findViewById(R.id.ofd_alert_custom);
        View view = P.view;
        if (view == null && P.viewRes != 0) view = LayoutInflater.from(getContext()).inflate(P.viewRes, frame, false);
        mHasCustom = view != null;
        // without a text field the window takes no input, so the keyboard stays shut
        if (!mHasCustom || !canTextInput(view)) {
            window.setFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM, WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        } else {
            int state = P.autoShowSoftInput ? WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                    : WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
            window.setSoftInputMode(state | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        if (!mHasCustom) {
            panel.setVisibility(View.GONE);
            return;
        }
        if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).removeView(view);
        frame.addView(view, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        mCustomEditor = findEditText(view);
        if (P.viewSpacing != null) frame.setPadding(P.viewSpacing[0], P.viewSpacing[1], P.viewSpacing[2], P.viewSpacing[3]);
    }

    private static boolean canTextInput(View v) {
        if (v.onCheckIsTextEditor()) return true;
        if (!(v instanceof ViewGroup)) return false;
        ViewGroup g = (ViewGroup) v;
        for (int i = g.getChildCount() - 1; i >= 0; i--) {
            if (canTextInput(g.getChildAt(i))) return true;
        }
        return false;
    }

    private ViewGroup setupContent(ViewGroup content) {
        mScroll = findViewById(R.id.ofd_alert_scroll);
        mScroll.setFocusable(false);
        mScroll.setNestedScrollingEnabled(false);
        TextView message = findViewById(R.id.ofd_alert_message);
        noFallbackSpacing(message);
        if (P.message != null && (mListView == null || P.message.length() > 0)) {
            mMessageView = message;
            message.setText(P.message);
            if (P.movement != null) message.setMovementMethod(P.movement);
            if (mListView != null) {
                // A separate scroller preserves the public item indices and checked positions.
                ViewGroup parent = (ViewGroup) content.getParent();
                int index = parent.indexOfChild(content);
                parent.removeViewAt(index);
                content.removeView(mScroll);
                ListWithMessage both = new ListWithMessage(mScroll, mListView);
                both.setId(content.getId());
                parent.addView(both, index, content.getLayoutParams());
                return both;
            }
            return content;
        }
        mScroll.removeView(message);
        if (mListView == null) {
            content.setVisibility(View.GONE);
            return content;
        }
        // the list takes the scroller's place
        int index = content.indexOfChild(mScroll);
        content.removeViewAt(index);
        content.addView(mListView, index, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        return content;
    }

    private static final class ListWithMessage extends LinearLayout {
        private final View message;

        ListWithMessage(View message, ListView list) {
            super(message.getContext());
            this.message = message;
            setOrientation(VERTICAL);
            addView(message, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            addView(list, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            // A long hint must leave room for the choices even in a short window.
            if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED) {
                message.measure(widthSpec, MeasureSpec.makeMeasureSpec(
                        MeasureSpec.getSize(heightSpec) / 2, MeasureSpec.AT_MOST));
                message.getLayoutParams().height = message.getMeasuredHeight();
            } else {
                message.getLayoutParams().height = LayoutParams.WRAP_CONTENT;
            }
            super.onMeasure(widthSpec, heightSpec);
        }
    }

    private static void noFallbackSpacing(TextView t) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) t.setFallbackLineSpacing(false);
    }

    private void setupTitle(ViewGroup top) {
        View template = findViewById(R.id.ofd_alert_title_template);
        mIconView = findViewById(R.id.ofd_alert_icon);
        if (P.customTitle != null) {
            if (P.customTitle.getParent() instanceof ViewGroup) ((ViewGroup) P.customTitle.getParent()).removeView(P.customTitle);
            top.addView(P.customTitle, 0, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            template.setVisibility(View.GONE);
            return;
        }
        if (TextUtils.isEmpty(P.title)) {
            template.setVisibility(View.GONE);
            mIconView.setVisibility(View.GONE);
            top.setVisibility(View.GONE);
            return;
        }
        mTitleView = findViewById(R.id.ofd_alert_title);
        mTitleView.setText(P.title);
        noFallbackSpacing(mTitleView);
        if (P.icon != null) {
            mIconView.setImageDrawable(P.icon);
            mIconView.setVisibility(View.VISIBLE);
        } else {
            mIconView.setVisibility(View.GONE);
        }
    }

    /** The scroll edge lines: on top with a title, at the bottom with buttons, while the message can scroll there. */
    private void setupIndicators(ViewGroup content, boolean title, boolean buttons) {
        View up = findViewById(R.id.ofd_alert_indicator_up);
        View down = findViewById(R.id.ofd_alert_indicator_down);
        if (!title) {
            content.removeView(up);
            up = null;
        }
        if (!buttons) {
            content.removeView(down);
            down = null;
        }
        if (up == null && down == null) return;
        if (P.message == null) {
            if (up != null) content.removeView(up);
            if (down != null) content.removeView(down);
            return;
        }
        final View u = up;
        final View d = down;
        mScroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, ox, oy) -> edges(v, u, d));
        mScroll.postDelayed(() -> edges(mScroll, u, d), 100);
    }

    private static void edges(View v, @Nullable View up, @Nullable View down) {
        if (up != null) up.setVisibility(v.canScrollVertically(-1) ? View.VISIBLE : View.INVISIBLE);
        if (down != null) down.setVisibility(v.canScrollVertically(1) ? View.VISIBLE : View.INVISIBLE);
    }

    // ------------------------------------------------------------------ buttons

    private boolean listLike() {
        return mMenu || mListView != null || P.lines != null;
    }

    private void setupButtons(ViewGroup panel) {
        LinearLayout bar = findViewById(R.id.ofd_alert_button_bar);
        mButtons[0] = findViewById(android.R.id.button1);
        mButtons[1] = findViewById(android.R.id.button2);
        mButtons[2] = findViewById(android.R.id.button3);
        int mask = 0;
        int iconSize = px(R.dimen.ofd_dialog_button_icon);
        for (int i = 0; i < 3; i++) {
            Button b = mButtons[i];
            final int which = WHICH[i];
            final OnClickListener listener = P.buttonListener[i];
            b.setOnClickListener(v -> {
                if (listener != null) listener.onClick(this, which);
                dismiss();
            });
            if (TextUtils.isEmpty(P.buttonText[i]) && P.buttonIcon[i] == null) {
                b.setVisibility(View.GONE);
                continue;
            }
            b.setText(P.buttonText[i]);
            if (P.buttonIcon[i] != null) {
                P.buttonIcon[i].setBounds(0, 0, iconSize, iconSize);
                b.setCompoundDrawablesRelative(P.buttonIcon[i], null, null, null);
            }
            if (P.buttonColor[i] != null) b.setTextColor(P.buttonColor[i]);
            b.setVisibility(View.VISIBLE);
            mask |= BITS[i];
        }
        if (mask == 0) {
            panel.setVisibility(View.GONE);
            return;
        }
        int highlighted = highlighted(mask);
        mVertical = vertical(mask);
        if (!mVertical) {
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_HORIZONTAL);
            for (int i = 0; i < 3; i++) rowStyle(mButtons[i], BITS[i], mask, BITS[i] == highlighted);
            return;
        }
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setGravity(Gravity.CENTER_HORIZONTAL);
        bar.removeAllViews();
        if (listLike()) {
            View line = new View(getContext());
            line.setBackgroundColor(themeColor(R.attr.ofdColorOutlineVariant));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, px(R.dimen.ofd_dialog_divider));
            lp.setMarginStart(px(R.dimen.ofd_dialog_padding));
            lp.setMarginEnd(px(R.dimen.ofd_dialog_padding));
            bar.addView(line, lp);
        }
        bar.addView(mButtons[0]);
        bar.addView(mButtons[2]);
        bar.addView(mButtons[1]);
        for (int i = 0; i < 3; i++) columnStyle(mButtons[i], BITS[i], mask, BITS[i] == highlighted);
    }

    private int themeColor(int attr) {
        TypedValue v = new TypedValue();
        getContext().getTheme().resolveAttribute(attr, v, true);
        return v.data;
    }

    /** The asked one if shown; otherwise positive, then neutral, then negative. */
    private int highlighted(int mask) {
        int asked = P.highlight == BUTTON_POSITIVE ? POSITIVE : P.highlight == BUTTON_NEGATIVE ? NEGATIVE
                : P.highlight == BUTTON_NEUTRAL ? NEUTRAL : 0;
        if ((mask & asked) != 0) return asked;
        if ((mask & POSITIVE) != 0) return POSITIVE;
        if ((mask & NEUTRAL) != 0) return NEUTRAL;
        return (mask & NEGATIVE) != 0 ? NEGATIVE : 0;
    }

    private static int count(int mask) {
        return Integer.bitCount(mask & (POSITIVE | NEGATIVE | NEUTRAL));
    }

    /** One share of the row: the card's width less its sides and the gaps, split evenly. */
    private int buttonWidth(int mask) {
        int n = count(mask);
        int inner = mWidth - 2 * px(R.dimen.ofd_dialog_padding);
        return n == 0 ? inner : (inner - px(R.dimen.ofd_dialog_button_gap) * (n - 1)) / n;
    }

    /** A column when any text is wider than its share of the row, and always under a list. */
    private boolean vertical(int mask) {
        if (count(mask) < 1) return false;
        int room = buttonWidth(mask) - 2 * px(R.dimen.ofd_dialog_button_padding);
        for (int i = 0; i < 3; i++) {
            Button b = mButtons[i];
            if (b.getVisibility() == View.VISIBLE && textWidth(b, P.buttonText[i]) > room) return true;
        }
        return listLike();
    }

    private static int textWidth(TextView t, @Nullable CharSequence text) {
        if (text == null) return 0;
        if (t.getTransformationMethod() != null) text = t.getTransformationMethod().getTransformation(text, t);
        int max = 0;
        for (String line : text.toString().split("\n")) max = Math.max(max, (int) t.getPaint().measureText(line));
        return max;
    }

    private void rowStyle(Button b, int bit, int mask, boolean highlighted) {
        if (b.getVisibility() != View.VISIBLE) return;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
        lp.width = buttonWidth(mask);
        lp.height = px(R.dimen.ofd_dialog_button_height);
        b.setGravity(Gravity.CENTER);
        int pad = px(R.dimen.ofd_dialog_button_padding);
        b.setPadding(pad, 0, pad, 0);
        boolean gap = bit == NEUTRAL ? (mask & NEGATIVE) != 0 : bit == POSITIVE && (mask & (NEGATIVE | NEUTRAL)) != 0;
        lp.setMarginStart(gap ? px(R.dimen.ofd_dialog_button_gap) : 0);
        b.setLayoutParams(lp);
        plate(b, highlighted);
    }

    private void columnStyle(Button b, int bit, int mask, boolean highlighted) {
        if (b.getVisibility() != View.VISIBLE) return;
        int pad = px(R.dimen.ofd_dialog_button_padding);
        b.setPadding(pad, 0, pad, 0);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
        if (listLike()) {
            // a list's buttons: the card's colour across the whole width, pressed with the mask alone
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = px(R.dimen.ofd_dialog_action_button_height);
            b.setLayoutParams(lp);
            b.setBackgroundResource(R.drawable.ofd_dialog_button_action);
            b.setTextColor(P.buttonColor[indexOf(bit)] != null ? P.buttonColor[indexOf(bit)]
                    : ContextCompat.getColorStateList(getContext(), R.color.ofd_dialog_center_text));
            if (b instanceof OfdButton) ((OfdButton) b).setPressAnimationEnabled(false);
            OfdPress.attach(b, OfdPress.MASK);
            return;
        }
        lp.width = mWidth - 2 * px(R.dimen.ofd_dialog_padding);
        lp.height = px(R.dimen.ofd_dialog_button_height);
        boolean gap = bit == NEUTRAL ? (mask & POSITIVE) != 0 : bit == NEGATIVE && (mask & (NEUTRAL | POSITIVE)) != 0;
        lp.topMargin = gap ? px(R.dimen.ofd_dialog_button_gap) : 0;
        b.setLayoutParams(lp);
        plate(b, highlighted);
    }

    private static int indexOf(int bit) {
        return bit == POSITIVE ? 0 : bit == NEGATIVE ? 1 : 2;
    }

    private void plate(Button b, boolean highlighted) {
        if (!highlighted || P.highlightColor == COLOR_NORMAL) {
            b.setBackgroundResource(R.drawable.ofd_dialog_button);
        } else if (P.highlightColor == COLOR_RED) {
            b.setTextColor(ContextCompat.getColor(getContext(), R.color.ofd_dialog_red));
            b.setBackgroundResource(R.drawable.ofd_dialog_button_red);
        } else {
            b.setBackgroundResource(R.drawable.ofd_dialog_button_highlight);
        }
    }

    // ------------------------------------------------------------------ spaces and the last touches

    private void setupSpaces(View top, View content, View custom, View buttons) {
        boolean contentShown = content.getVisibility() != View.GONE || custom.getVisibility() != View.GONE;
        int mask = (top.getVisibility() != View.GONE ? TITLE : 0) | (contentShown ? CONTENT : 0)
                | (buttons.getVisibility() != View.GONE ? BUTTONS : 0);
        int[] dp;
        if (P.spaces != null && P.lines == null) {
            dp = P.spaces;
        } else if (mListView != null) {
            int n = mListView.getAdapter() != null ? mListView.getAdapter().getCount() : 0;
            dp = (mMenu ? (n == 1 ? MENU_ONE : MENU) : LIST)[mask];
        } else if (P.lines != null) {
            dp = LIST[mask];
        } else if (custom.getVisibility() != View.GONE) {
            dp = (mCustomEditor != null && customChildren() <= 1 ? INPUT : TEXT)[mask];
        } else {
            dp = (messageOneLine() ? ONE_LINE : TEXT)[mask];
        }
        int[] ids = {R.id.ofd_alert_space1, R.id.ofd_alert_space2, R.id.ofd_alert_space3, R.id.ofd_alert_space4};
        for (int i = 0; i < 4; i++) {
            View s = findViewById(ids[i]);
            s.getLayoutParams().height = dp(dp[i]);
        }
    }

    private int customChildren() {
        ViewGroup frame = findViewById(R.id.ofd_alert_custom);
        View first = frame.getChildAt(0);
        return first instanceof ViewGroup ? ((ViewGroup) first).getChildCount() : 0;
    }

    @Nullable
    private static EditText findEditText(@Nullable View v) {
        if (v instanceof EditText) return (EditText) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                EditText e = findEditText(g.getChildAt(i));
                if (e != null) return e;
            }
        }
        return null;
    }

    private boolean messageOneLine() {
        if (mMessageView == null || TextUtils.isEmpty(P.message)) return true;
        return P.message.toString().split("\n").length <= 1 && textWidth(mMessageView, P.message)
                + mMessageView.getPaddingLeft() + mMessageView.getPaddingRight() <= mWidth;
    }

    private int titleWidth() {
        if (TextUtils.isEmpty(P.title) || mTitleView == null) return mWidth;
        View template = findViewById(R.id.ofd_alert_title_template);
        int used = template.getPaddingLeft() + template.getPaddingRight() + mTitleView.getPaddingLeft() + mTitleView.getPaddingRight();
        if (mIconView.getVisibility() == View.VISIBLE) {
            used += px(R.dimen.ofd_dialog_icon_size) + px(R.dimen.ofd_dialog_icon_margin);
        }
        return mWidth - used;
    }

    private void setupLook(ViewGroup customPanel, Window window) {
        boolean title = mTitleView != null && mTitleView.getVisibility() == View.VISIBLE;
        boolean icon = mIconView != null && mIconView.getVisibility() == View.VISIBLE;
        if (mListView != null && mMenu && title) {
            TextViewCompat.setTextAppearance(mTitleView, R.style.TextAppearance_Ofd_Dialog_Message);
        }
        if (title && !icon && P.title.toString().split("\n").length <= 1 && textWidth(mTitleView, P.title) <= titleWidth()) {
            mTitleView.setGravity(Gravity.CENTER);
        }
        if (mTitleView != null) fitTitle(mTitleView, titleWidth());
        if (mMessageView != null && !TextUtils.isEmpty(mMessageView.getText())) {
            final TextView m = mMessageView;
            // one line in the middle, more from the start of the line
            m.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    m.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    m.setGravity(m.getLineCount() > 1 ? Gravity.START : Gravity.CENTER);
                }
            });
            if (!title) TextViewCompat.setTextAppearance(m, R.style.TextAppearance_Ofd_Dialog_Title);
        }
        if (customPanel.getVisibility() != View.GONE && P.viewSpacing == null) {
            EditText edit = mCustomEditor;
            if (edit != null) {
                edit.requestFocus();
                if (!spacingOwn(edit)) {
                    FrameLayout frame = findViewById(R.id.ofd_alert_custom);
                    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) frame.getLayoutParams();
                    lp.leftMargin = px(R.dimen.ofd_dialog_padding);
                    lp.rightMargin = px(R.dimen.ofd_dialog_padding);
                    frame.setLayoutParams(lp);
                }
            }
        }
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.width = mWidth;
        int max = P.maxHeight > 0 ? P.maxHeight : screenHeight() - statusBarHeight() - px(R.dimen.ofd_dialog_margin);
        ((OfdAlertDialogLayout) findViewById(R.id.ofd_alert_parent)).setMaxHeight(max);
        attrs.gravity = P.gravity != 0 ? P.gravity : Gravity.BOTTOM;
        if (attrs.gravity == Gravity.BOTTOM) {
            attrs.y = px(R.dimen.ofd_dialog_margin);
        } else if (attrs.gravity == Gravity.CENTER
                && getContext().getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            attrs.y = -statusBarHeight() / 2;
        }
        window.setAttributes(attrs);
        window.setElevation(0);
    }

    /** A field with its own side padding or margin, or inside such a view, keeps its spacing. */
    private boolean spacingOwn(View v) {
        if (!(v instanceof EditText) && v.getPaddingLeft() != 0) return true;
        if (v.getLayoutParams() instanceof ViewGroup.MarginLayoutParams
                && ((ViewGroup.MarginLayoutParams) v.getLayoutParams()).leftMargin != 0) return true;
        if (!(v.getParent() instanceof ViewGroup)) return false;
        ViewGroup parent = (ViewGroup) v.getParent();
        return parent.getId() != R.id.ofd_alert_custom_panel && spacingOwn(parent);
    }

    /** A title over its lines shrinks a pixel at a time until it fits. */
    private static void fitTitle(TextView t, int width) {
        float size = t.getTextSize();
        int lines = t.getMaxLines();
        if (lines <= 0 || width <= 0) return;
        t.setMaxLines(Integer.MAX_VALUE);
        for (float s = size; s > 1f; s -= 1f) {
            t.setTextSize(TypedValue.COMPLEX_UNIT_PX, s);
            t.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            if (t.getLayout() != null && t.getLayout().getLineCount() <= lines) {
                t.setMaxLines(lines);
                return;
            }
        }
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        t.setMaxLines(lines);
    }

    /** The share of the screen Flyme guesses the dialog takes, to pick its animation. */
    private double heightRatio() {
        double r = 0.106;
        if (P.title != null) r += Math.ceil(P.title.length() / 15.0) * 0.03;
        if (P.message != null) r += Math.ceil(P.message.length() / 19.0) * 0.023;
        if (mHasCustom) r += 0.3;
        if (P.customTitle != null) r += 0.1;
        if (mListView != null && mListView.getAdapter() != null) r += mListView.getAdapter().getCount() * 0.063;
        if (P.lines != null && !P.lines.isEmpty()) r += P.lines.size() * 0.11 - 0.3;
        // Flyme counts the buttons less one when the positive is there
        int shown = 0;
        for (Button b : mButtons) {
            if (b != null && b.getVisibility() == View.VISIBLE) shown++;
        }
        boolean positive = mButtons[0] != null && mButtons[0].getVisibility() == View.VISIBLE;
        int n = positive ? shown - 1 : Math.max(0, shown - 1);
        if (mVertical && n > 0) r += n * 0.063;
        return r;
    }

    // ------------------------------------------------------------------ lists

    private void createList() {
        Context c = getContext();
        final ListView list = new ListView(c);
        list.setDivider(null);
        list.setSelector(R.drawable.ofd_dialog_item_press);
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setClipToPadding(false);
        list.setVerticalScrollBarEnabled(true);
        list.setVerticalFadingEdgeEnabled(false);
        list.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        ListAdapter adapter = P.adapter;
        int layout = 0;
        switch (P.listMode) {
            case LIST_MULTI:
                layout = R.layout.ofd_dialog_item_multi;
                adapter = new ArrayAdapter<CharSequence>(c, layout, android.R.id.text1, P.items) {
                    @NonNull
                    @Override
                    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                        View v = super.getView(position, convertView, parent);
                        if (P.checkedItems != null && position < P.checkedItems.length) {
                            list.setItemChecked(position, P.checkedItems[position]);
                        }
                        return v;
                    }
                };
                break;
            case LIST_CENTER:
                if (adapter == null) {
                    layout = R.layout.ofd_dialog_item_center;
                    adapter = new ItemAdapter(c, layout, P.items, P.itemColor, P.itemColors);
                }
                break;
            default:
                if (adapter == null) {
                    layout = P.listMode == LIST_SINGLE ? R.layout.ofd_dialog_item_single : R.layout.ofd_dialog_item;
                    adapter = new ItemAdapter(c, layout, P.items, null, null);
                }
        }
        if (P.itemListener != null) {
            list.setOnItemClickListener((parent, view, position, id) -> {
                P.itemListener.onClick(this, position);
                if (P.listMode != LIST_SINGLE) dismiss();
            });
        } else if (P.multiListener != null || P.listMode == LIST_MULTI) {
            list.setOnItemClickListener((parent, view, position, id) -> {
                boolean on = list.isItemChecked(position);
                if (P.checkedItems != null && position < P.checkedItems.length) P.checkedItems[position] = on;
                if (P.multiListener != null) P.multiListener.onClick(this, position, on);
            });
        } else if (P.listMode != LIST_SINGLE) {
            list.setOnItemClickListener((parent, view, position, id) -> dismiss());
        }
        if (P.itemSelected != null) list.setOnItemSelectedListener(P.itemSelected);
        if (layout == R.layout.ofd_dialog_item_single || layout == R.layout.ofd_dialog_item_multi) {
            int pad = px(R.dimen.ofd_dialog_choice_padding);
            list.setPadding(pad, 0, pad, 0);
            list.setSelector(android.R.color.transparent);
        }
        if (P.listMode == LIST_SINGLE) {
            list.setChoiceMode(AbsListView.CHOICE_MODE_SINGLE);
            list.setDividerHeight(px(R.dimen.ofd_dialog_choice_gap));
        } else if (P.listMode == LIST_MULTI) {
            list.setChoiceMode(AbsListView.CHOICE_MODE_MULTIPLE);
            list.setDividerHeight(px(R.dimen.ofd_dialog_choice_gap));
        }
        mListView = list;
        mListAdapter = adapter;
        cancelIfNoButtons();
    }

    private void cancelIfNoButtons() {
        for (int i = 0; i < 3; i++) {
            if (P.buttonText[i] != null || P.buttonIcon[i] != null) return;
        }
        P.buttonText[1] = getContext().getText(R.string.ofd_dialog_cancel);
    }

    /** A two-line choice: a list of its own in the own view's place, as Flyme's. */
    private void createLines() {
        Context c = getContext();
        final ListView list = new ListView(c);
        // rounded as a layout's paddings are: 2 dp at 3.25x is 7 px
        int side = getContext().getResources().getDimensionPixelSize(R.dimen.ofd_dialog_choice_padding);
        int edge = getContext().getResources().getDimensionPixelSize(R.dimen.ofd_dialog_lines_list_padding_vertical);
        list.setPadding(side, edge, side, edge);
        list.setClipToPadding(false);
        list.setDivider(null);
        list.setDividerHeight(px(R.dimen.ofd_dialog_choice_gap));
        list.setSelector(android.R.color.transparent);
        list.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list.setChoiceMode(P.linesMulti ? AbsListView.CHOICE_MODE_MULTIPLE : AbsListView.CHOICE_MODE_SINGLE);
        list.setAdapter(new LinesAdapter(c, P.lines, P.linesMulti ? R.layout.ofd_dialog_lines_multi : R.layout.ofd_dialog_lines_single));
        if (P.linesMulti) {
            for (int i = 0; P.checkedItems != null && i < Math.min(P.checkedItems.length, P.lines.size()); i++) {
                list.setItemChecked(i, P.checkedItems[i]);
            }
            list.setOnItemClickListener((parent, view, position, id) -> {
                boolean on = list.isItemChecked(position);
                if (P.checkedItems != null && position < P.checkedItems.length) P.checkedItems[position] = on;
                if (P.multiListener != null) P.multiListener.onClick(this, position, on);
            });
        } else {
            if (P.checkedItem >= 0 && P.checkedItem < P.lines.size()) list.setItemChecked(P.checkedItem, true);
            list.setOnItemClickListener((parent, view, position, id) -> {
                if (P.itemListener != null) P.itemListener.onClick(this, position);
            });
        }
        P.view = list;
        P.viewRes = 0;
        if (P.buttonText[1] == null && P.buttonIcon[1] == null) P.buttonText[1] = c.getText(R.string.ofd_dialog_cancel);
    }

    private static final class ItemAdapter extends ArrayAdapter<CharSequence> {
        private final ColorStateList mColor;
        private final ColorStateList[] mColors;

        ItemAdapter(Context c, int layout, CharSequence[] items, @Nullable ColorStateList color, @Nullable ColorStateList[] colors) {
            super(c, layout, android.R.id.text1, items);
            mColor = color;
            mColors = colors;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View v = super.getView(position, convertView, parent);
            TextView t = v.findViewById(android.R.id.text1);
            if (mColors != null && position < mColors.length && mColors[position] != null) {
                t.setTextColor(mColors[position]);
            } else if (mColor != null) {
                t.setTextColor(mColor);
            }
            return v;
        }
    }

    private static final class LinesAdapter extends BaseAdapter {
        private final LayoutInflater mInflater;
        private final List<? extends Pair<? extends CharSequence, ? extends CharSequence>> mItems;
        private final int mLayout;

        LinesAdapter(Context c, List<? extends Pair<? extends CharSequence, ? extends CharSequence>> items, int layout) {
            mInflater = LayoutInflater.from(c);
            mItems = items;
            mLayout = layout;
        }

        @Override
        public int getCount() {
            return mItems.size();
        }

        @Override
        public Object getItem(int position) {
            return mItems.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView != null ? convertView : mInflater.inflate(mLayout, parent, false);
            Pair<? extends CharSequence, ? extends CharSequence> item = mItems.get(position);
            ((TextView) v.findViewById(android.R.id.text1)).setText(item.first);
            ((TextView) v.findViewById(android.R.id.text2)).setText(item.second);
            return v;
        }
    }

    /** A two-line choice item: checked by the list, its texts and mark following through duplicateParentState. */
    public static class CheckableRow extends LinearLayout implements Checkable {
        private static final int[] CHECKED = {android.R.attr.state_checked};
        private boolean mChecked;

        public CheckableRow(@NonNull Context context, @Nullable AttributeSet attrs) {
            super(context, attrs);
        }

        @Override
        public void setChecked(boolean checked) {
            if (checked == mChecked) return;
            mChecked = checked;
            refreshDrawableState();
        }

        @Override
        public boolean isChecked() {
            return mChecked;
        }

        @Override
        public void toggle() {
            setChecked(!mChecked);
        }

        @Override
        protected int[] onCreateDrawableState(int extraSpace) {
            int[] state = super.onCreateDrawableState(extraSpace + 1);
            if (mChecked) mergeDrawableStates(state, CHECKED);
            return state;
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setCheckable(true);
            info.setChecked(mChecked);
        }
    }

    // ------------------------------------------------------------------ builders

    /** Builds an {@link OfdAlertDialog}, as Flyme's {@code AlertDialog.Builder}. */
    public static class Builder {
        final Context mContext;
        final int mTheme;
        final Params P = new Params();
        boolean mCancelable = true;
        OnCancelListener mOnCancel;
        OnDismissListener mOnDismiss;
        OnKeyListener mOnKey;

        public Builder(@NonNull Context context) {
            this(context, 0);
        }

        public Builder(@NonNull Context context, @StyleRes int theme) {
            mContext = context;
            mTheme = theme;
        }

        @NonNull
        public Context getContext() {
            return mContext;
        }

        public Builder setTitle(@Nullable CharSequence title) {
            P.title = title;
            return this;
        }

        public Builder setTitle(@StringRes int title) {
            return setTitle(mContext.getText(title));
        }

        public Builder setCustomTitle(@Nullable View title) {
            P.customTitle = title;
            return this;
        }

        public Builder setIcon(@Nullable Drawable icon) {
            P.icon = icon;
            return this;
        }

        public Builder setIcon(@DrawableRes int icon) {
            return setIcon(icon != 0 ? ContextCompat.getDrawable(mContext, icon) : null);
        }

        /** The icon a theme attribute points at. */
        public Builder setIconAttribute(@AttrRes int attr) {
            TypedValue v = new TypedValue();
            mContext.getTheme().resolveAttribute(attr, v, true);
            return setIcon(v.resourceId);
        }

        public Builder setMessage(@Nullable CharSequence message) {
            P.message = message;
            return this;
        }

        public Builder setMessage(@StringRes int message) {
            return setMessage(mContext.getText(message));
        }

        public Builder setView(@Nullable View view) {
            P.view = view;
            P.viewRes = 0;
            P.viewSpacing = null;
            return this;
        }

        public Builder setView(@LayoutRes int layout) {
            P.view = null;
            P.viewRes = layout;
            P.viewSpacing = null;
            return this;
        }

        /** The view with its own spacing, in px, in place of the dialog's. */
        public Builder setView(@Nullable View view, @Px int left, @Px int top, @Px int right, @Px int bottom) {
            P.view = view;
            P.viewRes = 0;
            P.viewSpacing = new int[]{left, top, right, bottom};
            return this;
        }

        private Builder button(int i, @Nullable CharSequence text, @Nullable OnClickListener listener) {
            P.buttonText[i] = text;
            P.buttonListener[i] = listener;
            return this;
        }

        public Builder setPositiveButton(@Nullable CharSequence text, @Nullable OnClickListener listener) {
            return button(0, text, listener);
        }

        public Builder setPositiveButton(@StringRes int text, @Nullable OnClickListener listener) {
            return button(0, mContext.getText(text), listener);
        }

        public Builder setNegativeButton(@Nullable CharSequence text, @Nullable OnClickListener listener) {
            return button(1, text, listener);
        }

        public Builder setNegativeButton(@StringRes int text, @Nullable OnClickListener listener) {
            return button(1, mContext.getText(text), listener);
        }

        public Builder setNeutralButton(@Nullable CharSequence text, @Nullable OnClickListener listener) {
            return button(2, text, listener);
        }

        public Builder setNeutralButton(@StringRes int text, @Nullable OnClickListener listener) {
            return button(2, mContext.getText(text), listener);
        }

        public Builder setPositiveButtonIcon(@Nullable Drawable icon) {
            P.buttonIcon[0] = icon;
            return this;
        }

        public Builder setNegativeButtonIcon(@Nullable Drawable icon) {
            P.buttonIcon[1] = icon;
            return this;
        }

        public Builder setNeutralButtonIcon(@Nullable Drawable icon) {
            P.buttonIcon[2] = icon;
            return this;
        }

        /** @param which the button to tint; @param color {@link #COLOR_BLUE} (the brand), {@link #COLOR_RED} or {@link #COLOR_NORMAL} */
        public Builder setHighLightButton(int which, int color) {
            P.highlight = which;
            P.highlightColor = color;
            return this;
        }

        public Builder setItems(@Nullable CharSequence[] items, @Nullable OnClickListener listener) {
            return setItems(items, listener, false);
        }

        public Builder setItems(@ArrayRes int items, @Nullable OnClickListener listener) {
            return setItems(mContext.getResources().getTextArray(items), listener, false);
        }

        /** @param center the items in the middle, in the brand colour */
        public Builder setItems(@Nullable CharSequence[] items, @Nullable OnClickListener listener, boolean center) {
            P.items = items;
            P.itemListener = listener;
            P.listMode = center ? LIST_CENTER : LIST_PLAIN;
            return this;
        }

        public Builder setItems(@ArrayRes int items, @Nullable OnClickListener listener, boolean center) {
            return setItems(mContext.getResources().getTextArray(items), listener, center);
        }

        /** Centred items in a colour of one's own. */
        public Builder setItems(@Nullable CharSequence[] items, @Nullable OnClickListener listener, boolean center,
                @Nullable ColorStateList color) {
            setItems(items, listener, center);
            P.itemColor = color;
            return this;
        }

        /** Centred items, each in its own colour. */
        public Builder setItems(@Nullable CharSequence[] items, @Nullable OnClickListener listener, boolean center,
                @Nullable ColorStateList[] colors) {
            setItems(items, listener, center);
            P.itemColors = colors;
            return this;
        }

        public Builder setItems(@ArrayRes int items, @Nullable OnClickListener listener, boolean center, @Nullable ColorStateList color) {
            return setItems(mContext.getResources().getTextArray(items), listener, center, color);
        }

        public Builder setItems(@ArrayRes int items, @Nullable OnClickListener listener, boolean center, @Nullable ColorStateList[] colors) {
            return setItems(mContext.getResources().getTextArray(items), listener, center, colors);
        }

        public Builder setAdapter(@Nullable ListAdapter adapter, @Nullable OnClickListener listener) {
            P.adapter = adapter;
            P.itemListener = listener;
            P.listMode = LIST_PLAIN;
            return this;
        }

        public Builder setSingleChoiceItems(@Nullable CharSequence[] items, int checked, @Nullable OnClickListener listener) {
            P.items = items;
            P.checkedItem = checked;
            P.itemListener = listener;
            P.listMode = LIST_SINGLE;
            return this;
        }

        public Builder setSingleChoiceItems(@ArrayRes int items, int checked, @Nullable OnClickListener listener) {
            return setSingleChoiceItems(mContext.getResources().getTextArray(items), checked, listener);
        }

        public Builder setSingleChoiceItems(@Nullable ListAdapter adapter, int checked, @Nullable OnClickListener listener) {
            P.adapter = adapter;
            P.checkedItem = checked;
            P.itemListener = listener;
            P.listMode = LIST_SINGLE;
            return this;
        }

        public Builder setMultiChoiceItems(@Nullable CharSequence[] items, @Nullable boolean[] checked,
                @Nullable OnMultiChoiceClickListener listener) {
            P.items = items;
            P.checkedItems = checked;
            P.multiListener = listener;
            P.listMode = LIST_MULTI;
            return this;
        }

        public Builder setMultiChoiceItems(@ArrayRes int items, @Nullable boolean[] checked, @Nullable OnMultiChoiceClickListener listener) {
            return setMultiChoiceItems(mContext.getResources().getTextArray(items), checked, listener);
        }

        /** A choice of one among pairs of a title and a summary. */
        public Builder setSingleMultipleLineChoiceItems(@NonNull List<? extends Pair<? extends CharSequence, ? extends CharSequence>> items,
                int checked, @Nullable OnClickListener listener) {
            P.lines = items;
            P.linesMulti = false;
            P.checkedItem = checked;
            P.itemListener = listener;
            return this;
        }

        /** A choice of several among pairs of a title and a summary. */
        public Builder setMultipleLineChoiceItems(@NonNull List<? extends Pair<? extends CharSequence, ? extends CharSequence>> items,
                @Nullable boolean[] checked, @Nullable OnMultiChoiceClickListener listener) {
            P.lines = items;
            P.linesMulti = true;
            P.checkedItems = checked;
            P.multiListener = listener;
            return this;
        }

        public Builder setOnItemSelectedListener(@Nullable AdapterView.OnItemSelectedListener listener) {
            P.itemSelected = listener;
            return this;
        }

        public Builder setCancelable(boolean cancelable) {
            mCancelable = cancelable;
            return this;
        }

        public Builder setOnCancelListener(@Nullable OnCancelListener listener) {
            mOnCancel = listener;
            return this;
        }

        public Builder setOnDismissListener(@Nullable OnDismissListener listener) {
            mOnDismiss = listener;
            return this;
        }

        public Builder setOnKeyListener(@Nullable OnKeyListener listener) {
            mOnKey = listener;
            return this;
        }

        /** Where the window stands; by default at the bottom, 18 dp above it. */
        public Builder setGravity(int gravity) {
            P.gravity = gravity;
            return this;
        }

        /** The highest the card gets, px. */
        public Builder setMaxHeight(@Px int px) {
            P.maxHeight = px;
            return this;
        }

        @NonNull
        OfdAlertDialog newDialog() {
            return new OfdAlertDialog(mContext, mTheme, false);
        }

        @NonNull
        public OfdAlertDialog create() {
            OfdAlertDialog d = newDialog();
            d.P = P.clone();
            d.setCancelable(mCancelable);
            if (mCancelable) d.setCanceledOnTouchOutside(true);
            d.setOnCancelListener(mOnCancel);
            d.setOnDismissListener(mOnDismiss);
            if (mOnKey != null) d.setOnKeyListener(mOnKey);
            return d;
        }

        @NonNull
        public OfdAlertDialog show() {
            OfdAlertDialog d = create();
            d.show();
            return d;
        }
    }

    /**
     * The menu at the bottom (Flyme's {@code ShowAtBottomAlertDialog}): the buttons in a column across
     * the card, the title set as a message, and always a «Cancel» that closes it — an own negative
     * button changes its text and is told of the tap.
     */
    public static class BottomBuilder extends Builder {
        public BottomBuilder(@NonNull Context context) {
            super(context);
        }

        public BottomBuilder(@NonNull Context context, @StyleRes int theme) {
            super(context, theme);
        }

        @NonNull
        @Override
        OfdAlertDialog newDialog() {
            return new OfdAlertDialog(mContext, mTheme, true);
        }

        @NonNull
        @Override
        public OfdAlertDialog create() {
            if (P.buttonText[1] == null) P.buttonText[1] = mContext.getText(R.string.ofd_dialog_cancel);
            return super.create();
        }
    }
}
