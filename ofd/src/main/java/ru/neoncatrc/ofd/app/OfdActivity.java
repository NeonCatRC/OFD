package ru.neoncatrc.ofd.app;

import androidx.appcompat.app.AppCompatActivity;

/** Base activity of OFD apps. */
public class OfdActivity extends AppCompatActivity {
    /**
     * Flyme asks every window's context who paints its night: 0 means the app does it itself (with
     * the night token resources). 1 and 3 make Flyme recolour the app on top of its own night
     * colours. Other firmwares never call this method.
     */
    public int mzNightModeUseOf() {
        return 0;
    }
}
