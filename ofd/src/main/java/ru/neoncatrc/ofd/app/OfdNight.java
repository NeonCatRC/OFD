package ru.neoncatrc.ofd.app;

import android.app.UiModeManager;
import android.content.Context;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;

/** The app's own day / night, independent of the system one. */
public final class OfdNight {
    public static final int FOLLOW_SYSTEM = 0;
    public static final int DAY = 1;
    public static final int NIGHT = 2;

    private OfdNight() {}

    /**
     * Android 12+: the system keeps the mode per app and relaunches the activities, so the
     * configuration is right from the first frame. Older: AppCompat overrides the configuration
     * before the window is created.
     *
     * <p>Call it on a user's choice, not on every activity creation: below Android 12 AppCompat
     * recreates every live activity on a change, and activities that each set their own mode again
     * when recreated keep switching one another.
     */
    public static void setMode(Context context, int mode) {
        if (Build.VERSION.SDK_INT >= 31) {
            int ui = mode == DAY ? UiModeManager.MODE_NIGHT_NO
                    : mode == NIGHT ? UiModeManager.MODE_NIGHT_YES : UiModeManager.MODE_NIGHT_AUTO;
            context.getSystemService(UiModeManager.class).setApplicationNightMode(ui);
            return;
        }
        AppCompatDelegate.setDefaultNightMode(mode == DAY ? AppCompatDelegate.MODE_NIGHT_NO
                : mode == NIGHT ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }
}
