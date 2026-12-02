package ru.neoncatrc.ofd.shape;

import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.LruCache;

/**
 * The Flyme "smooth corner": a corner that enters the straight side more gently than an arc.
 *
 * <p>Radius r, smoothness s (0.2 by default). For the top-left corner, with x along the top side
 * and y down the left one: the curve starts on the left side at (0, r(1+s)), passes the 45° point
 * of the arc of radius r, (r(1−cos45°), r(1−cos45°)), and ends on the top side at (r(1+s), 0). Each
 * half is a cubic Bézier; the first one has the handles (0, r(1−tan15°)) and
 * (r(1−cos45°(1+tan14°)), r(1−cos45°(1−tan14°))), the second mirrors it about x = y. The handles do
 * not depend on s: smoothness only moves the ends. The other corners are mirror images.
 */
public final class SmoothCorners {
    public static final float DEFAULT_SMOOTHNESS = 0.2f;

    private static final double COS45 = Math.cos(Math.toRadians(45));
    private static final double TAN15 = Math.tan(Math.toRadians(15));
    private static final double TAN14 = Math.tan(Math.toRadians(14));

    private SmoothCorners() {}

    /**
     * The seven points of the top-left corner as x0, y0, … x6, y6: start, two handles, the 45°
     * point, two handles, end.
     */
    public static float[] corner(float r, float s) {
        float p2x = (float) (r * (1 - COS45 * (1 + TAN14)));
        float p2y = (float) (r * (1 - COS45 * (1 - TAN14)));
        float mid = (float) (r * (1 - COS45));
        float handle = (float) (r * (1 - TAN15));
        float end = r * (1 + s);
        return new float[]{
                0, end,
                0, handle,
                p2x, p2y,
                mid, mid,
                p2y, p2x,
                handle, 0,
                end, 0,
        };
    }

    /** The largest radius whose corners do not run into each other on a w × h shape. */
    public static float radiusLimit(float w, float h, float s) {
        float size = Math.min(w, h);
        return Math.min(size, size / 2f / (1f + s));
    }

    /**
     * Closed outline of the rectangle with smooth corners. A radius above {@link #radiusLimit} is
     * cut down to the limit, or, with {@code arcIfTooLarge}, the shape becomes a plain rounded
     * rectangle of that radius. Empty bounds give the bare rectangle. The result is a new path.
     */
    public static Path path(RectF b, float radius, float s, boolean arcIfTooLarge) {
        Key key = new Key(b.left, b.top, b.right, b.bottom, radius, s, arcIfTooLarge);
        Path cached = Cache.PATHS.get(key);
        if (cached != null) return new Path(cached);
        Path p = new Path();
        float w = b.width(), h = b.height();
        float limit = radiusLimit(w, h, s);
        if (w <= 0 || h <= 0) {
            p.addRect(b, Path.Direction.CW);
        } else if (radius > limit && arcIfTooLarge) {
            p.addRoundRect(b, radius, radius, Path.Direction.CW);
        } else {
            build(p, b, Math.min(radius, limit), s);
        }
        Cache.PATHS.put(key, p);
        return new Path(p);
    }

    private static void build(Path p, RectF b, float r, float s) {
        float[] c = corner(r, s);
        float[] pts = new float[14];
        Matrix m = new Matrix();
        float cx = b.centerX(), cy = b.centerY();
        // top-left, top-right, bottom-right, bottom-left; mirrors of the top-left corner
        float[][] flips = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        for (int i = 0; i < 4; i++) {
            System.arraycopy(c, 0, pts, 0, 14);
            m.reset();
            m.postTranslate(b.left, b.top);
            m.postScale(flips[i][0], flips[i][1], cx, cy);
            m.mapPoints(pts);
            boolean reverse = flips[i][0] * flips[i][1] < 0; // a mirrored corner runs the other way
            if (reverse) reverse(pts);
            if (i == 0) p.moveTo(pts[0], pts[1]);
            else p.lineTo(pts[0], pts[1]);
            p.cubicTo(pts[2], pts[3], pts[4], pts[5], pts[6], pts[7]);
            p.cubicTo(pts[8], pts[9], pts[10], pts[11], pts[12], pts[13]);
        }
        p.close();
    }

    private static void reverse(float[] pts) {
        for (int i = 0, j = 12; i < j; i += 2, j -= 2) {
            float x = pts[i], y = pts[i + 1];
            pts[i] = pts[j];
            pts[i + 1] = pts[j + 1];
            pts[j] = x;
            pts[j + 1] = y;
        }
    }

    /** Paths of up to 100 recent sizes; a holder, so the geometry above loads without Android. */
    private static final class Cache {
        static final LruCache<Key, Path> PATHS = new LruCache<>(100);
    }

    private static final class Key {
        final float l, t, r, b, radius, s;
        final boolean arc;

        Key(float l, float t, float r, float b, float radius, float s, boolean arc) {
            this.l = l;
            this.t = t;
            this.r = r;
            this.b = b;
            this.radius = radius;
            this.s = s;
            this.arc = arc;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Key)) return false;
            Key k = (Key) o;
            return l == k.l && t == k.t && r == k.r && b == k.b && radius == k.radius && s == k.s && arc == k.arc;
        }

        @Override
        public int hashCode() {
            int h = Float.floatToIntBits(l);
            h = 31 * h + Float.floatToIntBits(t);
            h = 31 * h + Float.floatToIntBits(r);
            h = 31 * h + Float.floatToIntBits(b);
            h = 31 * h + Float.floatToIntBits(radius);
            h = 31 * h + Float.floatToIntBits(s);
            return 31 * h + (arc ? 1 : 0);
        }
    }
}
