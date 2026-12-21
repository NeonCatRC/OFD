package ru.neoncatrc.ofd.playground;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** Private destination of the two immutable notification actions. */
public final class SystemNotificationReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        boolean accepted = intent.getBooleanExtra("accepted", false);
        context.getSystemService(NotificationManager.class).cancel(SystemNotifications.INVITATION);
        Toast.makeText(context, accepted ? "Встреча подтверждена" : "Приглашение отклонено",
                Toast.LENGTH_SHORT).show();
    }
}
