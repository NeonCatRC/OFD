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
    static final String[] ACCENTS = {"Синий", "Красный", "Оранжевый", "Жёлтый", "Зелёный",
            "Бирюзовый", "Фиолетовый", "Полярная звезда", "Мандарин", "Монохром"};
    static final String[] NIGHT = {"Как в системе", "Всегда день", "Всегда ночь"};
    static final String[] WINDOWS = {"0 — приложение само", "1 — красит Flyme", "2 — выключено", "3 — инверсия"};
    static final int[] THEMES = {
            ru.neoncatrc.ofd.R.style.Theme_Ofd_Blue, ru.neoncatrc.ofd.R.style.Theme_Ofd_Red,
            ru.neoncatrc.ofd.R.style.Theme_Ofd_Orange, ru.neoncatrc.ofd.R.style.Theme_Ofd_Yellow,
            ru.neoncatrc.ofd.R.style.Theme_Ofd_Green, ru.neoncatrc.ofd.R.style.Theme_Ofd_Cyan,
            ru.neoncatrc.ofd.R.style.Theme_Ofd_Purple, R.style.PgPolar,
            ru.neoncatrc.ofd.R.style.Theme_Ofd_Tangerine, ru.neoncatrc.ofd.R.style.Theme_Ofd_Mono};

    @Override
    public void onCreate() {
        super.onCreate();
        PlaygroundLog.install(this);
        if (Build.VERSION.SDK_INT < 31) OfdNight.setMode(this, mode(prefs(this).getInt("appNight", -1)));
    }

    /** Saves and applies an `appNight` value: -1 follow the system, 1 day, 2 night. */
    static void setAppNight(Context c, int value) {
        if (value != -1 && value != 1 && value != 2) return;
        prefs(c).edit().putInt("appNight", value).apply();
        OfdNight.setMode(c, mode(value));
    }

    private static int mode(int value) {
        return value == 1 ? OfdNight.DAY : value == 2 ? OfdNight.NIGHT : OfdNight.FOLLOW_SYSTEM;
    }

    static int accent(Context c) {
        int i = prefs(c).getInt("accent", 0);
        return i >= 0 && i < THEMES.length ? i : 0;
    }

    static boolean large(Context c) { return prefs(c).getBoolean("largeTitle", true); }
    static boolean guarded(Context c) { return prefs(c).getBoolean("guard", true); }
    static int windowMode(Context c) {
        if (c.getApplicationContext() == null) return 0;
        int mode = prefs(c).getInt("nightUseOf", 0);
        return mode >= 0 && mode < WINDOWS.length ? mode : 0;
    }

    @Override public int mzNightModeUseOf() {
        return getBaseContext() == null ? 0 : windowMode(this);
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("playground", MODE_PRIVATE);
    }
}
