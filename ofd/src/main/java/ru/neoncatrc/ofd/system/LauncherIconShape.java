package ru.neoncatrc.ofd.system;

import android.content.Context;
import android.net.Uri;
import android.provider.Settings;

/**
 * Shape of the home screen icons chosen in the Flyme launcher, as a corner ratio
 * (radius = ratio × the shorter side). The launcher keeps it in Settings.System, which any app can
 * read; on other firmwares the key is absent and the ratio is 0.2.
 */
public final class LauncherIconShape {
    public static final String KEY = "current_launcher_icon_corner_size";
    public static final float DEFAULT_RATIO = 0.2f;

    private LauncherIconShape() {}

    public static float ratio(Context context) {
        String v;
        try {
            v = Settings.System.getString(context.getContentResolver(), KEY);
        } catch (RuntimeException e) {
            return DEFAULT_RATIO;
        }
        if (v == null) return DEFAULT_RATIO;
        switch (v) {
            case "corner_size_2": return 0.26f;
            case "corner_size_3": return 0.33f;
            case "corner_size_4": return 0.4f;
            case "corner_size_5": return 0.5f;
            default: return DEFAULT_RATIO;
        }
    }

    public static Uri uri() {
        return Settings.System.getUriFor(KEY);
    }
}
