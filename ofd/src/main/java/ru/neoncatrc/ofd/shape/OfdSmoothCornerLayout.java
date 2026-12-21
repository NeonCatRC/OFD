package ru.neoncatrc.ofd.shape;

import android.content.Context;
import android.content.res.TypedArray;
import android.database.ContentObserver;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import ru.neoncatrc.ofd.R;
import ru.neoncatrc.ofd.system.LauncherIconShape;

/**
 * Container that cuts its content to smooth corners ({@link SmoothCorners}). Android 13+ without a
 * stroke: the view outline is the curve and clips the content. Older, or with a stroke: the content
 * is drawn whole and the pixels outside the curve are cleared. The stroke runs along the curve,
 * inset by half its width, and is not anti-aliased — Flyme draws it so. The view is always on a
 * hardware layer, as in Flyme.
 *
 * <p>With {@code ofdCornerFitLauncher} the radius is ratio × the shorter side, the ratio following
 * the Flyme launcher's icon shape ({@link LauncherIconShape}), as list icons in Flyme do.
 */
public class OfdSmoothCornerLayout extends FrameLayout {
    private static final Paint CLEAR = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        CLEAR.setColor(Color.TRANSPARENT);
        CLEAR.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }

    private final Paint mStroke = new Paint();
    private final ViewOutlineProvider mOutline = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            mRect.set(0, 0, view.getWidth(), view.getHeight());
            Path path = SmoothCorners.path(mRect, radius(), mSmoothness, mFitLauncher);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) outline.setPath(path);
            else if (path.isConvex()) outline.setConvexPath(path);
            else outline.setEmpty();
        }
    };
    private final ViewOutlineProvider mDefaultOutline;
    private final boolean mDefaultClip;
    private final RectF mRect = new RectF();
    private float mRadius;
    private float mSmoothness = SmoothCorners.DEFAULT_SMOOTHNESS;
    private boolean mFitLauncher;
    private float mLauncherRatio = LauncherIconShape.DEFAULT_RATIO;
    private ContentObserver mObserver;

    public OfdSmoothCornerLayout(@NonNull Context context) {
        this(context, null);
    }

    public OfdSmoothCornerLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, R.attr.ofdSmoothCornerLayoutStyle);
    }

    public OfdSmoothCornerLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.OfdSmoothCornerLayout, defStyleAttr, 0);
        mRadius = a.getDimension(R.styleable.OfdSmoothCornerLayout_ofdCornerRadius, 0);
        mSmoothness = a.getFloat(R.styleable.OfdSmoothCornerLayout_ofdCornerSmoothness, mSmoothness);
        mStroke.setStrokeWidth(a.getDimension(R.styleable.OfdSmoothCornerLayout_ofdCornerStrokeWidth, 0));
        mStroke.setColor(a.getColor(R.styleable.OfdSmoothCornerLayout_ofdCornerStrokeColor,
                context.getColor(R.color.ofd_sys_color_outline_variant)));
        mFitLauncher = a.getBoolean(R.styleable.OfdSmoothCornerLayout_ofdCornerFitLauncher, false);
        a.recycle();
        mStroke.setStyle(Paint.Style.STROKE);
        mStroke.setStrokeCap(Paint.Cap.BUTT);
        setWillNotDraw(false);
        if (mFitLauncher) mLauncherRatio = LauncherIconShape.ratio(context);
        mDefaultOutline = getOutlineProvider();
        mDefaultClip = getClipToOutline();
        setLayerType(LAYER_TYPE_HARDWARE, null);
        applyMode();
    }

    /** Clearing pixels outside the curve, instead of clipping to the outline. */
    private boolean clears() {
        // Arbitrary paths are valid outlines before API 33 but cannot clip child content.
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || mStroke.getStrokeWidth() > 0;
    }

    private void applyMode() {
        boolean clip = !clears();
        setOutlineProvider(clip ? mOutline : mDefaultOutline);
        setClipToOutline(clip || mDefaultClip);
    }

    /** The radius in use: the set one, or ratio × the shorter side when fitting the launcher. */
    public float radius() {
        return mFitLauncher ? mLauncherRatio * Math.min(getWidth(), getHeight()) : mRadius;
    }

    public void setCornerRadius(float px) {
        mRadius = px;
        refresh();
    }

    public void setSmoothness(float s) {
        mSmoothness = s;
        refresh();
    }

    /** Radius = the launcher icon ratio × the shorter side, updated when the launcher setting changes. */
    public void setFitLauncher(boolean fit) {
        if (fit == mFitLauncher) return;
        mFitLauncher = fit;
        if (isAttachedToWindow()) {
            stopWatchingLauncher();
            if (fit) watchLauncher();
        }
        if (fit) mLauncherRatio = LauncherIconShape.ratio(getContext());
        refresh();
    }

    public void setStroke(float widthPx, int color) {
        mStroke.setStrokeWidth(widthPx);
        mStroke.setColor(color);
        applyMode();
        refresh();
    }

    private void refresh() {
        invalidateOutline();
        invalidate();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        super.draw(canvas);
        float w = getWidth(), h = getHeight();
        if (clears()) {
            mRect.set(0, 0, w, h);
            Path p = SmoothCorners.path(mRect, radius(), mSmoothness, mFitLauncher);
            p.setFillType(Path.FillType.INVERSE_WINDING);
            canvas.drawPath(p, CLEAR);
        }
        float sw = mStroke.getStrokeWidth();
        if (sw > 0) {
            mRect.set(sw / 2, sw / 2, w - sw / 2, h - sw / 2);
            canvas.drawPath(SmoothCorners.path(mRect, radius() - sw / 2, mSmoothness, mFitLauncher), mStroke);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (mFitLauncher) watchLauncher();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopWatchingLauncher();
    }

    private void watchLauncher() {
        mObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                mLauncherRatio = LauncherIconShape.ratio(getContext());
                refresh();
            }
        };
        getContext().getContentResolver().registerContentObserver(LauncherIconShape.uri(), false, mObserver);
        mLauncherRatio = LauncherIconShape.ratio(getContext());
    }

    private void stopWatchingLauncher() {
        if (mObserver != null) {
            getContext().getContentResolver().unregisterContentObserver(mObserver);
            mObserver = null;
        }
    }
}
