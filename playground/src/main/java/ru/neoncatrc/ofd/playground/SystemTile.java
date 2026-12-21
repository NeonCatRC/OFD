package ru.neoncatrc.ofd.playground;

import android.app.PendingIntent;
import android.service.quicksettings.TileService;

import androidx.core.service.quicksettings.PendingIntentActivityWrapper;
import androidx.core.service.quicksettings.TileServiceCompat;

/** A user-placed shortcut to the system gallery. */
public final class SystemTile extends TileService {
    @Override public void onClick() {
        super.onClick();
        if (isLocked()) unlockAndRun(this::openGallery);
        else openGallery();
    }

    private void openGallery() {
        TileServiceCompat.startActivityAndCollapse(this, new PendingIntentActivityWrapper(this,
                7010, SystemPages.route(this, "launcher"), PendingIntent.FLAG_UPDATE_CURRENT, false));
    }
}
