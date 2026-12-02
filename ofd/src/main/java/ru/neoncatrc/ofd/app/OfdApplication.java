package ru.neoncatrc.ofd.app;

import android.app.Application;

/** Application base of OFD apps: answers Flyme's night question for the process (see OfdActivity). */
public class OfdApplication extends Application {
    public int mzNightModeUseOf() {
        return 0;
    }
}
