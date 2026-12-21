package ru.neoncatrc.ofd.playground;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ShortcutManager;
import android.os.Build;
import android.os.Looper;
import android.service.notification.StatusBarNotification;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;
import java.util.Calendar;

import ru.neoncatrc.ofd.app.OfdAlertDialog;
import ru.neoncatrc.ofd.widget.OfdSlider;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ru-rRU-w320dp-h600dp-night-mdpi")
public class SystemPagesTest {
    @Test @Config(sdk = {26, 34, 36})
    public void browsingNeverPublishesRequestsPermissionOrChangesShortcuts() {
        for (String id : new String[]{"notifs", "live", "launcher", "window"}) {
            try (ActivityController<MainActivity> host = open(id)) {
                MainActivity screen = host.get();
                assertNull(shadowOf(screen).getLastRequestedPermission());
                assertEquals(0, notifications(screen).getActiveNotifications().length);
                assertTrue(screen.getSystemService(ShortcutManager.class).getDynamicShortcuts().isEmpty());
                if (id.equals("launcher")) assertNotNull(screen.findViewById(R.id.pg_system_widget_progress));
            }
        }
    }

    @Test public void permissionResultDoesNotPostWithoutAnotherTap() {
        try (ActivityController<MainActivity> host = open("notifs")) {
            MainActivity screen = host.get();
            shadowOf(screen.getApplication()).denyPermissions(Manifest.permission.POST_NOTIFICATIONS);
            click(screen, "Отправить уведомление");
            ShadowActivity.PermissionsRequest request = shadowOf(screen).getLastRequestedPermission();
            assertNotNull(request);
            assertArrayEquals(new String[]{Manifest.permission.POST_NOTIFICATIONS}, request.requestedPermissions);
            allow(screen);
            screen.getActivityResultRegistry().dispatchResult(request.requestCode, true);
            assertEquals(0, notifications(screen).getActiveNotifications().length);
            click(screen, "Отправить уведомление");
            assertEquals(1, notifications(screen).getActiveNotifications().length);
        }
    }

    @Test @Config(sdk = {26, 36})
    public void explicitStyleSelectionAndCancellationUseAndroidNotifications() throws Exception {
        try (ActivityController<MainActivity> host = open("notifs")) {
            MainActivity screen = host.get();
            NotificationManager manager = allow(screen);
            for (int i = 0; i < 7; i++) {
                screen.findViewById(R.id.pg_system_style).performClick();
                ListView choices = ((OfdAlertDialog) ShadowDialog.getLatestDialog()).getListView();
                choices.performItemClick(null, i, i);
                assertEquals(i, manager.getActiveNotifications().length);
                click(screen, "Отправить уведомление");
            }
            assertEquals(7, manager.getActiveNotifications().length);
            Notification invitation = shadowOf(manager).getNotification(SystemNotifications.INVITATION);
            assertEquals(2, invitation.actions.length);
            // Robolectric does not dispatch a manifest receiver without an intent filter.
            // Verify the exact explicit target, then deliver that intent to the real receiver.
            Intent accept = shadowOf(invitation.actions[0].actionIntent).getSavedIntent();
            Intent decline = shadowOf(invitation.actions[1].actionIntent).getSavedIntent();
            assertEquals(new ComponentName(screen, SystemNotificationReceiver.class), accept.getComponent());
            assertEquals(accept.getComponent(), decline.getComponent());
            assertFalse(screen.getPackageManager().getReceiverInfo(accept.getComponent(), 0).exported);
            assertTrue(accept.getBooleanExtra("accepted", false));
            assertFalse(decline.getBooleanExtra("accepted", true));
            new SystemNotificationReceiver().onReceive(screen, accept);
            assertNull(shadowOf(manager).getNotification(SystemNotifications.INVITATION));
            if (Build.VERSION.SDK_INT >= 36) {
                click(screen, "Live Update Android 16");
                assertEquals(7, manager.getActiveNotifications().length);
            }
            manager.notify(81, invitation);
            click(screen, "Убрать все примеры");
            assertEquals(1, manager.getActiveNotifications().length);
            assertEquals(81, manager.getActiveNotifications()[0].getId());
        }
    }

    @Test public void closingDownloadPageCancelsFutureUpdates() {
        try (ActivityController<MainActivity> host = open("notifs")) {
            NotificationManager manager = allow(host.get());
            click(host.get(), "Загрузка");
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1200));
            assertEquals(10, shadowOf(manager).getNotification(SystemNotifications.DOWNLOAD)
                    .extras.getInt(Notification.EXTRA_PROGRESS));
            host.pause().stop();
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(11));
            assertEquals(0, manager.getActiveNotifications().length);
        }
    }

    @Test public void livePreviewRestoresAndPostsOnlyWhenRequested() {
        try (ActivityController<MainActivity> host = open("live")) {
            MainActivity screen = host.get();
            allow(screen);
            click(screen, "Таймер на пять минут");
            assertEquals(View.GONE, screen.findViewById(R.id.pg_system_capsule).getVisibility());
            click(screen, "Доставка");
            screen.<OfdSlider>findViewById(R.id.pg_system_progress).setValue(65);
            host.recreate();
            screen = host.get();
            assertEquals(65, screen.<OfdSlider>findViewById(R.id.pg_system_progress).getValue(), 0);
            assertEquals(0, notifications(screen).getActiveNotifications().length);
            click(screen, "Показать или обновить");
            screen.<OfdSlider>findViewById(R.id.pg_system_progress).setValue(85);
            click(screen, "Показать или обновить");
            StatusBarNotification[] all = notifications(screen).getActiveNotifications();
            assertEquals(1, all.length);
            assertEquals(85, all[0].getNotification().extras.getInt(Notification.EXTRA_PROGRESS));
            click(screen, "Убрать уведомление");
            assertEquals(0, notifications(screen).getActiveNotifications().length);
        }
    }

    @Test public void launcherBadgeIsAnExplicitNumberAndShortcutCleanupIsReversible() {
        try (ActivityController<MainActivity> host = open("launcher")) {
            MainActivity screen = host.get();
            NotificationManager manager = allow(screen);
            Calendar noon = Calendar.getInstance();
            noon.set(Calendar.HOUR_OF_DAY, 12);
            noon.set(Calendar.MINUTE, 0);
            View card = SystemWidget.card(screen, noon).apply(screen, screen.findViewById(android.R.id.content));
            assertEquals(50, card.<ProgressBar>findViewById(R.id.pg_system_widget_progress).getProgress());
            click(screen, "Показать число");
            assertEquals(5, manager.getActiveNotifications()[0].getNotification().number);
            click(screen, "Убрать счётчик");
            assertEquals(0, manager.getActiveNotifications().length);
            ShortcutManager shortcuts = screen.getSystemService(ShortcutManager.class);
            click(screen, "Добавить быстрые действия");
            assertEquals(3, shortcuts.getDynamicShortcuts().size());
            click(screen, "Снять быстрые действия");
            assertTrue(shortcuts.getDynamicShortcuts().isEmpty());
        }
    }

    @Test public void liveTimerExportsRemainingTimeOnlyOnSend() {
        try (ActivityController<MainActivity> host = open("live")) {
            MainActivity screen = host.get();
            NotificationManager manager = allow(screen);
            click(screen, "Таймер на пять минут");
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
            assertEquals(0, manager.getActiveNotifications().length);
            click(screen, "Показать или обновить");
            Notification timer = manager.getActiveNotifications()[0].getNotification();
            assertTrue(timer.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER));
            assertTrue(timer.getTimeoutAfter() > 0 && timer.getTimeoutAfter() < 300_000);
        }
    }

    @Test public void customWindowColorsAreRestoredOnStop() {
        try (ActivityController<MainActivity> host = open("window")) {
            int before = host.get().getWindow().getNavigationBarColor();
            click(host.get(), "Акцентная панель навигации");
            assertNotEquals(before, host.get().getWindow().getNavigationBarColor());
            host.pause().stop();
            assertEquals(before, host.get().getWindow().getNavigationBarColor());
        }
    }

    private static ActivityController<MainActivity> open(String id) {
        return Robolectric.buildActivity(MainActivity.class, new Intent().putExtra("open", id)).setup();
    }

    private static NotificationManager allow(MainActivity screen) {
        shadowOf(screen.getApplication()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        NotificationManager manager = notifications(screen);
        shadowOf(manager).setNotificationsEnabled(true);
        return manager;
    }

    private static NotificationManager notifications(MainActivity screen) {
        return screen.getSystemService(NotificationManager.class);
    }

    private static void click(MainActivity screen, String label) {
        View row = find(screen.findViewById(android.R.id.content), label);
        assertNotNull(label, row);
        while (!row.isClickable() && row.getParent() instanceof View parent) row = parent;
        assertTrue(label, row.performClick());
    }

    private static View find(View view, String label) {
        if (view instanceof TextView text && label.contentEquals(text.getText())) return view;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = find(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }
}
