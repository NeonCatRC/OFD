package ru.neoncatrc.ofd.widget;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.util.Linkify;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ru.neoncatrc.ofd.R;

/**
 * What a screen shows when it has nothing to show (spec: empty.md): a picture, a title, a summary,
 * tips and a button. Two looks:
 * <ul>
 *   <li>{@code Widget.Ofd.EmptyView}, the default: Flyme 12's empty lists. A 120 dp picture, the
 *   content standing where Files puts it (the free height split 57 : 100), and the texts fading in
 *   over 500 ms when the view is shown, the picture's animation starting with them;</li>
 *   <li>{@code Widget.Ofd.EmptyView.Classic}: Flyme's older empty view, for errors. The picture at its
 *   own size, the content centred, without a picture its top at 48 % of the height; tips with dots
 *   under a divider; no fade.</li>
 * </ul>
 * The view is shown when it is attached to a window visible, or made visible after being hidden; the
 * fade then plays by itself, and {@link #start()}, {@link #startDelay(long)} or {@link #stop()} called
 * in the same frame take its place. Unlike Flyme's, the fade survives detaching, the title's spacing
 * follows every change, links are found in every summary, and the tips stay readable at night.
 */
public class OfdEmptyView extends FrameLayout {
    /** Files puts its empty screen between two blanks weighing 57 and 100. */
    static final float FILES_BIAS = 57f / 157f;
    private static final int LINKS = Linkify.WEB_URLS | Linkify.EMAIL_ADDRESSES | Linkify.PHONE_NUMBERS;

    private final View mContent;
    @Nullable private final ImageView mImage;
    @Nullable private final TextPanel mText;
    @Nullable private final TextView mTitle;
    @Nullable private final TextView mSummary;
    @Nullable private final View mDivider;
    @Nullable private final LinearLayout mTips;
    @Nullable private final TextView mButton;
    private final List<CharSequence> mTipTexts = new ArrayList<>();
    private final List<View> mFaded = new ArrayList<>();
    private final ValueAnimator mFade;
    /** Shown, and the fade has not started yet: the texts are clear and the picture hidden. */
    private boolean mEntrancePending = true;
    /** startDelay() is waiting. */
    private boolean mDelayed;
    private final Runnable mStart = this::start;
    private final Runnable mAutoStart = () -> {
        if (mEntrancePending) start();
    };
    private final int mKeyboardSpace;
    private final int mTitleAlonePadding;
    private final int mTitleTipsMargin;
    private boolean mTipDots;
    private float mBias;
    private float mTopWithoutImage;
    private int mMarginTop = -1;
    private int mMarginBottom;
    private boolean mIgnoreSoftInput;
    private boolean mEntrance;
    private boolean mWrapHeight;

    public OfdEmptyView(@NonNull Context context) {
        this(context, null);
    }

    public OfdEmptyView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdEmptyViewStyle);
    }

    public OfdEmptyView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, R.style.Widget_Ofd_EmptyView);
    }

    public OfdEmptyView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdEmptyView, defStyleAttr, defStyleRes);
        int layout = a.getResourceId(R.styleable.OfdEmptyView_ofdEmptyLayout, R.layout.ofd_empty_view);
        mContent = LayoutInflater.from(context).inflate(layout, this, false);
        addView(mContent);
        mImage = mContent.findViewById(R.id.ofd_empty_image);
        mText = mContent.findViewById(R.id.ofd_empty_text);
        mTitle = mContent.findViewById(R.id.ofd_empty_title);
        mSummary = mContent.findViewById(R.id.ofd_empty_summary);
        mDivider = mContent.findViewById(R.id.ofd_empty_divider);
        mTips = mContent.findViewById(R.id.ofd_empty_tips);
        mButton = mContent.findViewById(R.id.ofd_empty_button);

        if (mTitle != null) {
            TextViewCompat.setTextAppearance(mTitle, a.getResourceId(R.styleable.OfdEmptyView_ofdTitleTextAppearance,
                    R.style.TextAppearance_Ofd_EmptyView_Title));
        }
        if (mSummary != null) {
            TextViewCompat.setTextAppearance(mSummary, a.getResourceId(R.styleable.OfdEmptyView_ofdSummaryTextAppearance,
                    R.style.TextAppearance_Ofd_EmptyView_Summary));
            mSummary.setAutoLinkMask(LINKS);
        }
        if (mImage != null && a.hasValue(R.styleable.OfdEmptyView_ofdImageMarginTop)) {
            topMargin(mImage, a.getDimensionPixelSize(R.styleable.OfdEmptyView_ofdImageMarginTop, 0));
        }
        if (mText != null) {
            if (a.hasValue(R.styleable.OfdEmptyView_ofdTextMarginTop)) {
                topMargin(mText, a.getDimensionPixelSize(R.styleable.OfdEmptyView_ofdTextMarginTop, 0));
            }
            mText.setMaxWidth(a.getDimensionPixelSize(R.styleable.OfdEmptyView_ofdContentMaxWidth, 0));
        }
        mBias = a.getFloat(R.styleable.OfdEmptyView_ofdContentBias, FILES_BIAS);
        mTopWithoutImage = a.getFloat(R.styleable.OfdEmptyView_ofdTopWithoutImage, -1f);
        mIgnoreSoftInput = a.getBoolean(R.styleable.OfdEmptyView_ofdIgnoreSoftInput, true);
        mTitleAlonePadding = a.getDimensionPixelSize(R.styleable.OfdEmptyView_ofdTitleAlonePadding, 0);
        mTitleTipsMargin = a.getDimensionPixelSize(R.styleable.OfdEmptyView_ofdTitleTipsMargin, 0);
        mTipDots = a.getBoolean(R.styleable.OfdEmptyView_ofdTipDots, true);
        mEntrance = a.getBoolean(R.styleable.OfdEmptyView_ofdEntrance, true);
        long duration = a.getInt(R.styleable.OfdEmptyView_ofdEntranceDuration, 500);
        Drawable image = a.getDrawable(R.styleable.OfdEmptyView_ofdImage);
        CharSequence title = a.getText(R.styleable.OfdEmptyView_ofdTitle);
        CharSequence summary = a.getText(R.styleable.OfdEmptyView_ofdSummary);
        CharSequence tip = a.getText(R.styleable.OfdEmptyView_ofdTip);
        int tips = a.getResourceId(R.styleable.OfdEmptyView_ofdTips, 0);
        CharSequence button = a.getText(R.styleable.OfdEmptyView_ofdButtonText);
        boolean showButton = a.getBoolean(R.styleable.OfdEmptyView_ofdShowButton, false);
        a.recycle();
        mKeyboardSpace = getResources().getDimensionPixelSize(R.dimen.ofd_empty_keyboard_space);

        mFade = ValueAnimator.ofFloat(0f, 1f);
        mFade.setDuration(duration);
        mFade.setInterpolator(new PathInterpolator(0.33f, 0f, 0.67f, 1f));
        mFade.addUpdateListener(anim -> setTextAlpha((float) anim.getAnimatedValue()));

        setTitle(title);
        setSummary(summary);
        if (tips != 0) {
            setTips(Arrays.asList(getResources().getTextArray(tips)));
        } else {
            setTip(tip);
        }
        setButtonText(button);
        setButtonVisible(showButton);
        setImageDrawable(image);
        if (waiting()) setTextAlpha(0f);
    }

    // ------------------------------------------------------------------ picture

    public void setImageDrawable(@Nullable Drawable drawable) {
        if (mImage == null) return;
        if (mImage.getDrawable() != drawable) stopPicture();
        mImage.setImageDrawable(drawable);
        mImage.setVisibility(drawable == null ? GONE : waiting() ? INVISIBLE : VISIBLE);
    }

    private void stopPicture() {
        Drawable picture = mImage != null ? mImage.getDrawable() : null;
        if (picture instanceof Animatable) ((Animatable) picture).stop();
    }

    public void setImageResource(@DrawableRes int res) {
        setImageDrawable(res == 0 ? null : ContextCompat.getDrawable(getContext(), res));
    }

    @Nullable
    public ImageView getImageView() {
        return mImage;
    }

    // ------------------------------------------------------------------ texts

    /** An empty title hides its line. */
    public void setTitle(@Nullable CharSequence title) {
        if (mTitle == null) return;
        mTitle.setText(title);
        mTitle.setVisibility(TextUtils.isEmpty(title) ? GONE : VISIBLE);
        updateSpacing();
    }

    public void setTitle(@StringRes int title) {
        setTitle(getResources().getText(title));
    }

    @Nullable
    public CharSequence getTitle() {
        return mTitle != null && mTitle.getVisibility() != GONE ? mTitle.getText() : null;
    }

    public void setTitleColor(@ColorInt int color) {
        if (mTitle != null) mTitle.setTextColor(color);
    }

    /** @param sp the size in sp, as {@link TextView#setTextSize(float)} */
    public void setTitleTextSize(float sp) {
        if (mTitle != null) mTitle.setTextSize(sp);
    }

    @Nullable
    public TextView getTitleView() {
        return mTitle;
    }

    /** Web addresses, mail and phone numbers in the summary become links in the accent. An empty summary hides its line. */
    public void setSummary(@Nullable CharSequence summary) {
        if (mSummary == null) return;
        mSummary.setText(summary);
        mSummary.setVisibility(TextUtils.isEmpty(summary) ? GONE : VISIBLE);
        // a summary without links stays a plain text: no focus, no clicks
        CharSequence text = mSummary.getText();
        boolean links = text instanceof Spanned && ((Spanned) text).getSpans(0, text.length(), ClickableSpan.class).length > 0;
        mSummary.setMovementMethod(links ? LinkMovementMethod.getInstance() : null);
        updateSpacing();
    }

    public void setSummary(@StringRes int summary) {
        setSummary(getResources().getText(summary));
    }

    @Nullable
    public CharSequence getSummary() {
        return mSummary != null && mSummary.getVisibility() != GONE ? mSummary.getText() : null;
    }

    public void setSummaryColor(@ColorInt int color) {
        if (mSummary != null) mSummary.setTextColor(color);
    }

    @Nullable
    public TextView getSummaryView() {
        return mSummary;
    }

    // ------------------------------------------------------------------ tips

    /** Tips under the texts, each on its own line with a dot before it; empty ones are left out. */
    public void setTips(@Nullable List<? extends CharSequence> tips) {
        mTipTexts.clear();
        if (tips != null) {
            for (CharSequence tip : tips) {
                if (!TextUtils.isEmpty(tip)) mTipTexts.add(tip);
            }
        }
        rebuildTips();
    }

    /** One tip; null or empty: none. */
    public void setTip(@Nullable CharSequence tip) {
        setTips(tip == null ? null : Collections.singletonList(tip));
    }

    @NonNull
    public List<CharSequence> getTips() {
        return Collections.unmodifiableList(new ArrayList<>(mTipTexts));
    }

    public void setTipDotsShown(boolean shown) {
        if (shown == mTipDots) return;
        mTipDots = shown;
        rebuildTips();
    }

    public boolean isTipDotsShown() {
        return mTipDots;
    }

    private void rebuildTips() {
        if (mTips != null) {
            mTips.removeAllViews();
            Context c = getContext();
            Resources r = getResources();
            int gap = r.getDimensionPixelSize(R.dimen.ofd_empty_tip_margin_bottom);
            int dotMargin = r.getDimensionPixelSize(R.dimen.ofd_empty_dot_margin);
            int lineSpace = r.getDimensionPixelSize(R.dimen.ofd_empty_line_space);
            for (CharSequence tip : mTipTexts) {
                LinearLayout row = new LinearLayout(c);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.TOP);
                if (mTipDots) {
                    ImageView dot = new ImageView(c);
                    dot.setImageResource(R.drawable.ofd_empty_tip_dot);
                    dot.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                    lp.topMargin = dotMargin;
                    lp.setMarginEnd(dotMargin);
                    row.addView(dot, lp);
                }
                TextView text = new TextView(c);
                TextViewCompat.setTextAppearance(text, R.style.TextAppearance_Ofd_EmptyView_Tip);
                text.setLineSpacing(lineSpace, 1f);
                text.setText(tip);
                row.addView(text, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = gap;
                mTips.addView(row, lp);
            }
            mTips.setVisibility(mTipTexts.isEmpty() ? GONE : VISIBLE);
        }
        updateSpacing();
    }

    /** The divider stands between the texts and the tips; the older look spaces a lone title and a title over tips. */
    private void updateSpacing() {
        boolean title = mTitle != null && mTitle.getVisibility() == VISIBLE;
        boolean summary = mSummary != null && mSummary.getVisibility() == VISIBLE;
        boolean tips = !mTipTexts.isEmpty();
        if (mDivider != null) mDivider.setVisibility(tips && (title || summary) ? VISIBLE : GONE);
        if (mTitle != null && (mTitleAlonePadding > 0 || mTitleTipsMargin > 0)) {
            mTitle.setPaddingRelative(mTitle.getPaddingStart(), title && !summary && !tips ? mTitleAlonePadding : 0,
                    mTitle.getPaddingEnd(), mTitle.getPaddingBottom());
            topMargin(mTitle, title && tips ? mTitleTipsMargin : 0);
        }
    }

    private static void topMargin(View v, int px) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        if (lp.topMargin == px) return;
        lp.topMargin = px;
        v.setLayoutParams(lp);
    }

    // ------------------------------------------------------------------ button

    /** The tonal button under the texts; hidden until {@link #setButtonVisible(boolean)}. */
    @Nullable
    public TextView getButton() {
        return mButton;
    }

    public void setButtonText(@Nullable CharSequence text) {
        if (mButton != null) mButton.setText(text);
    }

    public void setButtonText(@StringRes int text) {
        setButtonText(getResources().getText(text));
    }

    public void setButtonVisible(boolean visible) {
        if (mButton != null) mButton.setVisibility(visible ? VISIBLE : GONE);
    }

    public void setOnButtonClickListener(@Nullable OnClickListener listener) {
        if (mButton != null) mButton.setOnClickListener(listener);
    }

    // ------------------------------------------------------------------ where the content stands

    /** Where the content stands in the free height: 0 at the top, 1 at the bottom. */
    public void setContentBias(float bias) {
        mBias = bias;
        requestLayout();
    }

    public float getContentBias() {
        return mBias;
    }

    /** The content's top this far below the top, picture or not; below 0: by the bias. */
    public void setContentMarginTop(@Px int px) {
        mMarginTop = px;
        requestLayout();
    }

    /** Room kept under the content. */
    public void setContentMarginBottom(@Px int px) {
        mMarginBottom = Math.max(0, px);
        requestLayout();
    }

    /** The widest the texts get; 0: as wide as the view. */
    public void setContentMaxWidth(@Px int px) {
        if (mText != null) mText.setMaxWidth(px);
    }

    /** false: room for the keyboard (250 dp) is kept under the content, as Flyme's {@code setIgnoreSoftInput(false)}. */
    public void setIgnoreSoftInput(boolean ignore) {
        if (ignore == mIgnoreSoftInput) return;
        mIgnoreSoftInput = ignore;
        requestLayout();
    }

    public boolean isIgnoringSoftInput() {
        return mIgnoreSoftInput;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        mWrapHeight = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.EXACTLY;
        int extra = Math.max(0, mMarginTop) + mMarginBottom + (mIgnoreSoftInput ? 0 : mKeyboardSpace);
        if (mWrapHeight && extra > 0) {
            setMeasuredDimension(getMeasuredWidth(), resolveSize(getMeasuredHeight() + extra, heightMeasureSpec));
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int w = mContent.getMeasuredWidth();
        int h = mContent.getMeasuredHeight();
        int x = getPaddingLeft() + (right - left - getPaddingLeft() - getPaddingRight() - w) / 2;
        int y = contentTop(bottom - top, h);
        mContent.layout(x, y, x + w, y + h);
    }

    private int contentTop(int height, int content) {
        int top = getPaddingTop();
        if (mMarginTop >= 0) return top + mMarginTop;
        // a view as tall as its content has no free height; 48 % of it would push the content out
        if (mWrapHeight) return top;
        int inner = height - getPaddingTop() - getPaddingBottom();
        int free = inner - mMarginBottom - (mIgnoreSoftInput ? 0 : mKeyboardSpace) - content;
        if (mTopWithoutImage >= 0 && (mImage == null || mImage.getVisibility() == GONE)) {
            return top + Math.max(0, Math.min(free, (int) (inner * mTopWithoutImage)));
        }
        return top + Math.max(0, (int) (free * mBias));
    }

    // ------------------------------------------------------------------ the fade

    /**
     * Shows the picture and starts its animation from the start ({@link Animatable}); the texts fade in
     * (the default look) or just show.
     */
    public void start() {
        if (!ValueAnimator.areAnimatorsEnabled()) {
            stop();
            return;
        }
        removeCallbacks(mAutoStart);
        removeCallbacks(mStart);
        mEntrancePending = false;
        mDelayed = false;
        Drawable d = mImage != null ? mImage.getDrawable() : null;
        if (d != null) {
            mImage.setVisibility(VISIBLE);
            if (d instanceof Animatable) {
                ((Animatable) d).stop();
                ((Animatable) d).start();
            }
        }
        mFade.cancel();
        if (mEntrance) {
            setTextAlpha(0f);
            mFade.start();
        } else {
            setTextAlpha(1f);
        }
    }

    /** {@link #start()} after a delay, in place of the fade the view would play by itself. */
    public void startDelay(long ms) {
        removeCallbacks(mAutoStart);
        removeCallbacks(mStart);
        mEntrancePending = false;
        mDelayed = true;
        postDelayed(mStart, ms);
    }

    /** Cancels a pending start, stops the picture's animation and shows the texts whole. */
    public void stop() {
        removeCallbacks(mAutoStart);
        removeCallbacks(mStart);
        mEntrancePending = false;
        mDelayed = false;
        mFade.cancel();
        setTextAlpha(1f);
        if (mImage != null && mImage.getDrawable() != null) mImage.setVisibility(VISIBLE);
        stopPicture();
    }

    /** The fade on showing; off, the view shows at once. */
    public void setEntranceEnabled(boolean enabled) {
        if (enabled == mEntrance) return;
        mEntrance = enabled;
        if (!enabled) stop();
    }

    public boolean isEntranceEnabled() {
        return mEntrance;
    }

    public void setEntranceDuration(long ms) {
        mFade.setDuration(ms);
    }

    /** A view of one's own that fades in with the texts. */
    public void registerAnimationView(@NonNull View view) {
        if (mFaded.contains(view)) return;
        mFaded.add(view);
        if (waiting()) view.setAlpha(0f);
    }

    public void registerAnimationView(@IdRes int id) {
        View view = findViewById(id);
        if (view != null) registerAnimationView(view);
    }

    public void unregisterAnimationView(@NonNull View view) {
        if (mFaded.remove(view)) view.setAlpha(1f);
    }

    private boolean waiting() {
        return mEntrance && mEntrancePending;
    }

    private void setTextAlpha(float alpha) {
        View[] own = {mTitle, mSummary, mDivider, mTips, mButton};
        for (View v : own) {
            if (v != null) v.setAlpha(alpha);
        }
        for (View v : mFaded) v.setAlpha(alpha);
    }

    @Override
    public void setVisibility(int visibility) {
        int was = getVisibility();
        super.setVisibility(visibility);
        // FrameLayout's constructor may come here before the fields are set
        if (mFade == null || visibility == was) return;
        if (visibility == VISIBLE) {
            if (!mEntrance) return;
            mEntrancePending = true;
            setTextAlpha(0f);
            if (mImage != null && mImage.getDrawable() != null) mImage.setVisibility(INVISIBLE);
            if (isAttachedToWindow()) post(mAutoStart);
        } else {
            removeCallbacks(mAutoStart);
            removeCallbacks(mStart);
            mDelayed = false;
            mFade.cancel();
            stopPicture();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // posted: a start(), startDelay() or stop() in the same frame takes the fade's place
        if (waiting() && getVisibility() == VISIBLE) post(mAutoStart);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(mAutoStart);
        if (mDelayed) {
            // a delayed start that did not come: the view fades in when attached again
            removeCallbacks(mStart);
            mDelayed = false;
            mEntrancePending = true;
        }
        if (mFade.isRunning()) mFade.end();
        stopPicture();
        super.onDetachedFromWindow();
    }

    /**
     * The texts' column, no wider than its maximum, as Flyme's {@code LimitedWHLinearLayout}: measured
     * wider, it is measured again at the maximum.
     */
    public static class TextPanel extends LinearLayout {
        private int mMaxWidth;

        public TextPanel(@NonNull Context context) {
            super(context);
        }

        public TextPanel(@NonNull Context context, @Nullable AttributeSet attrs) {
            super(context, attrs);
        }

        /** @param px 0: no maximum */
        public void setMaxWidth(@Px int px) {
            if (px == mMaxWidth) return;
            mMaxWidth = px;
            requestLayout();
        }

        @Px
        public int getMaxWidth() {
            return mMaxWidth;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            if (mMaxWidth > 0 && getMeasuredWidth() > mMaxWidth) {
                super.onMeasure(MeasureSpec.makeMeasureSpec(mMaxWidth, MeasureSpec.EXACTLY), heightMeasureSpec);
            }
        }
    }
}
