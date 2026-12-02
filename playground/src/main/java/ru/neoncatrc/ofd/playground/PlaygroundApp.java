package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import ru.neoncatrc.ofd.app.OfdApplication;
import ru.neoncatrc.ofd.app.OfdNight;

/**
 * Keeps the stand's own day / night (`--ei appNight -1|1|2`, as in Flyme Playground) across
 * launches. Android 12+ keeps it in the system; below, AppCompat holds it only in the process, so
 * it is saved here and set again when the process starts.
 */
public class PlaygroundApp extends OfdApplication {
    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT < 31) OfdNight.setMode(this, mode(prefs(this).getInt("appNight", -1)));
    }

    /** Saves and applies an `appNight` value: -1 follow the system, 1 day, 2 night. */
    static void setAppNight(Context c, int value) {
        prefs(c).edit().putInt("appNight", value).commit();
        OfdNight.setMode(c, mode(value));
    }

    private static int mode(int value) {
        return value == 1 ? OfdNight.DAY : value == 2 ? OfdNight.NIGHT : OfdNight.FOLLOW_SYSTEM;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("playground", MODE_PRIVATE);
    }
}
