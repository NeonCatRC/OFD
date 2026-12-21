package ru.neoncatrc.ofd.playground;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.RequiresApi;

import java.util.function.IntConsumer;

import ru.neoncatrc.ofd.widget.OfdButton;

/** Separate IDs let the gallery update a single example without clearing other notifications. */
final class SystemNotifications {
    private static final String[] STYLES = {"Простое", "Длинный текст", "Список", "Картинка",
            "Переписка", "С кнопками", "Всплывающее"};
    private static final String[] TITLES = {"Новая заметка", "Маршрут выходного дня", "Три новых письма",
            "Рассвет в горах", "Лена", "Встреча в субботу", "Пора выходить"};
    private static final String[] MESSAGES = {"Список покупок сохранён", "Вдоль реки до смотровой площадки",
            "План поездки, билеты и карта", "Альбом «Путешествие»", "Увидимся у входа?",
            "Сбор у вокзала в 08:15", "До отправления осталось 15 минут"};
    private static final String STORY = "В субботу выезжаем первым поездом. От станции идём вдоль реки, "
            + "потом поднимаемся на смотровую площадку. Возьмите термос и удобную обувь.";
    private static final String[] MAIL = {"Лена · План поездки", "Касса · Билеты готовы", "Клуб · Карта троп"};
    private static final int FIRST = 6100;
    static final int INVITATION = FIRST + 5;
    static final int DOWNLOAD = FIRST + 7;
    private static final int WAIT = FIRST + 8;
    private static final int TRIP = FIRST + 9;
    private static final int LIVE = FIRST + 10;
    private static final int BADGE = FIRST + 11;

    private enum Channel {
        NORMAL("События", NotificationManager.IMPORTANCE_DEFAULT),
        ALERT("Напоминания", NotificationManager.IMPORTANCE_HIGH),
        QUIET("Загрузка", NotificationManager.IMPORTANCE_LOW),
        JOURNEY("Поездки", NotificationManager.IMPORTANCE_DEFAULT);

        final String label;
        final int importance;

        Channel(String label, int importance) {
            this.label = label;
            this.importance = importance;
        }
    }

    private final MainActivity host;
    private final CatalogPage page;
    private final SystemPages ui;
    private final NotificationManager manager;
    private final ActivityResultLauncher<String> permission;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView receipt;
    private int selected;
    private int percent;
    private boolean running;

    SystemNotifications(SystemPages ui) {
        this.ui = ui;
        host = ui.host;
        page = ui.page;
        manager = host.getSystemService(NotificationManager.class);
        permission = host.registerForActivityResult(new ActivityResultContracts.RequestPermission(), allowed ->
                ui.feedback(allowed ? "Показ разрешён. Нажмите команду ещё раз" : "Показ уведомлений запрещён"));
    }

    void styles() {
        Bundle saved = host.getSavedStateRegistry().consumeRestoredStateForKey("ofd.notification.style");
        if (saved != null) selected = saved.getInt("index");
        host.getSavedStateRegistry().registerSavedStateProvider("ofd.notification.style", () -> {
            Bundle state = new Bundle();
            state.putInt("index", selected);
            return state;
        });
        page.section("Стили Android");
        LinearLayout preview = ui.column();
        TextView title = ui.text(TITLES[0], true);
        TextView text = ui.text(MESSAGES[0], false);
        ImageView image = new ImageView(host);
        image.setImageBitmap(landscape());
        image.setAdjustViewBounds(true);
        image.setVisibility(View.GONE);
        IntConsumer display = index -> {
            selected = index;
            if (receipt != null) receipt.setVisibility(View.GONE);
            title.setText(TITLES[index]);
            String body = switch (index) {
                case 1 -> STORY;
                case 2 -> String.join("\n", MAIL);
                case 4 -> "Нашла билеты на утренний поезд.\n" + MESSAGES[index];
                case 5 -> MESSAGES[index] + "\nПодтвердить   ·   Отказаться";
                default -> MESSAGES[index];
            };
            text.setText(body);
            image.setVisibility(index == 3 ? View.VISIBLE : View.GONE);
        };
        display.accept(selected);
        OfdButton selector = ui.choice("Стиль уведомления", STYLES, selected, display);
        selector.setId(R.id.pg_system_style);
        preview.addView(selector, -1, -2);
        preview.addView(title);
        preview.addView(text);
        preview.addView(image, -1, -2);
        receipt = ui.text("", false);
        receipt.setId(R.id.pg_system_result);
        receipt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        receipt.setVisibility(View.GONE);
        preview.addView(receipt);
        page.sample("Выберите один из семи примеров", preview);
        ui.action("Отправить уведомление", "Откройте шторку и разверните карточку", () -> sendStyle(selected));
        page.note("Содержимое показано выше. Вид карточки и всплывание зависят от прошивки и настроек канала.");

        page.section("Ход работы");
        ui.action("Загрузка", "От 0 до 100 % за десять секунд, пока страница открыта", () -> {
            stopDownload();
            percent = 0;
            download.run();
        });
        page.onStop(this::stopDownload);
        ui.action("Без срока завершения", "Неопределённый прогресс в тихом канале", () ->
                post(WAIT, Channel.QUIET, "Ожидание сети", "Подключение", b ->
                        b.setProgress(0, 0, true).setOngoing(true)));
        if (Build.VERSION.SDK_INT >= 36) {
            ui.action("Live Update Android 16", "ProgressStyle с тремя участками маршрута", this::journey);
        } else {
            page.note("Стиль ProgressStyle доступен с Android 16. На этой версии можно проверить обычный прогресс.");
        }
        page.link("Живое уведомление Flyme", "Образец капсулы, события и таймера", "live");
        page.section("Управление");
        settings();
        ui.action("Убрать все примеры", "Включая счётчик значка и живое уведомление", () -> {
            stopDownload();
            for (int id = FIRST; id <= BADGE; id++) manager.cancel(id);
            receipt.setVisibility(View.GONE);
            ui.feedback("Примеры убраны");
        });
    }

    void settings() {
        ui.action("Настройки уведомлений", "Разрешение и каналы OFD Playground", () ->
                host.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, host.getPackageName())));
    }

    private interface Customize { void apply(Notification.Builder builder); }

    private boolean post(int id, Channel channel, String title, String text, Customize customize) {
        if (Build.VERSION.SDK_INT >= 33 && host.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            if (id != DOWNLOAD || percent == 0) permission.launch(Manifest.permission.POST_NOTIFICATIONS);
            return false;
        }
        if (!manager.areNotificationsEnabled()) {
            ui.feedback("Уведомления отключены в настройках приложения");
            return false;
        }
        String key = "ofd.demo." + channel.name();
        NotificationChannel current = manager.getNotificationChannel(key);
        if (current == null) {
            manager.createNotificationChannel(new NotificationChannel(key, channel.label, channel.importance));
            current = manager.getNotificationChannel(key);
        }
        if (current == null || current.getImportance() == NotificationManager.IMPORTANCE_NONE) {
            ui.feedback("Канал «" + channel.label + "» отключён");
            return false;
        }
        Notification.Builder builder = new Notification.Builder(host, key)
                .setSmallIcon(R.drawable.pg_system_icon).setContentTitle(title).setContentText(text)
                .setContentIntent(SystemPages.pending(host, page.id))
                .setOnlyAlertOnce(true).setAutoCancel(true);
        customize.apply(builder);
        manager.notify(id, builder.build());
        return true;
    }

    private void sendStyle(int index) {
        Channel channel = index == 6 ? Channel.ALERT : Channel.NORMAL;
        boolean posted = post(FIRST + index, channel, TITLES[index], MESSAGES[index], b -> {
            switch (index) {
                case 1: b.setStyle(new Notification.BigTextStyle().bigText(STORY)); break;
                case 2:
                    Notification.InboxStyle inbox = new Notification.InboxStyle();
                    for (String line : MAIL) inbox.addLine(line);
                    b.setStyle(inbox);
                    break;
                case 3: b.setStyle(new Notification.BigPictureStyle().bigPicture(landscape())); break;
                case 4:
                    long now = System.currentTimeMillis();
                    b.setStyle(new Notification.MessagingStyle("Я")
                            .addMessage("Нашла билеты на утренний поезд.", now - 60_000, TITLES[index])
                            .addMessage(MESSAGES[index], now, TITLES[index]));
                    break;
                case 5: b.addAction(reply(true)).addAction(reply(false)); break;
            }
        });
        receipt.setVisibility(posted ? View.VISIBLE : View.GONE);
        if (posted) receipt.setText(host.getString(R.string.pg_system_receipt, channel.label));
    }

    private Notification.Action reply(boolean accepted) {
        Intent target = new Intent(host, SystemNotificationReceiver.class).putExtra("accepted", accepted);
        PendingIntent pending = PendingIntent.getBroadcast(host, accepted ? 1 : 0, target,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(null, accepted ? "Подтвердить" : "Отказаться", pending).build();
    }

    private final Runnable download = new Runnable() {
        @Override public void run() {
            boolean more = percent < 100;
            try {
                boolean sent = post(DOWNLOAD, Channel.QUIET, more ? "Загрузка карты" : "Карта загружена",
                        percent + " %", b -> b.setProgress(100, percent, false).setOngoing(more));
                running = sent && more;
                if (running) {
                    percent += 10;
                    handler.postDelayed(this, 1000);
                }
            } catch (SecurityException unavailable) {
                stopDownload();
                ui.feedback("Показ уведомлений недоступен");
            }
        }
    };

    private void stopDownload() {
        handler.removeCallbacks(download);
        if (running) manager.cancel(DOWNLOAD);
        running = false;
    }

    @RequiresApi(36)
    private void journey() {
        boolean sent = post(TRIP, Channel.JOURNEY, "Поезд до озера", "До станции 12 минут", b ->
                b.setStyle(new Notification.ProgressStyle()
                        .addProgressSegment(new Notification.ProgressStyle.Segment(20))
                        .addProgressSegment(new Notification.ProgressStyle.Segment(50))
                        .addProgressSegment(new Notification.ProgressStyle.Segment(30)).setProgress(55))
                        .setShortCriticalText("12 мин").setOngoing(true));
        if (sent) ui.feedback("Стиль передан Android. Вид в строке состояния определяет система");
    }

    void live(String title, String text, int progress, long countdown) {
        post(LIVE, Channel.JOURNEY, title, text, b -> {
            b.setOngoing(true);
            if (progress >= 0) b.setProgress(100, progress, false);
            if (countdown > 0) b.setUsesChronometer(true).setChronometerCountDown(true)
                    .setWhen(System.currentTimeMillis() + countdown).setTimeoutAfter(countdown);
        });
    }

    void removeLive() { manager.cancel(LIVE); }

    void badge(int count) {
        post(BADGE, Channel.NORMAL, "Входящие", host.getString(R.string.pg_system_mail_count, count),
                b -> b.setNumber(count));
    }

    void removeBadge() { manager.cancel(BADGE); }

    private static Bitmap landscape() {
        Bitmap bitmap = Bitmap.createBitmap(576, 224, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, 180, 0xff859cd6, 0xffffce9e, Shader.TileMode.CLAMP));
        canvas.drawPaint(p);
        p.setShader(null);
        p.setColor(0xfffff2cb);
        canvas.drawCircle(392, 100, 43, p);
        Path hills = new Path();
        hills.moveTo(0, 60);
        hills.quadTo(220, 92, 370, 190);
        hills.lineTo(576, 100);
        hills.lineTo(576, 224);
        hills.lineTo(0, 224);
        p.setColor(0xff506ca4);
        canvas.drawPath(hills, p);
        hills.reset();
        hills.moveTo(0, 156);
        hills.cubicTo(260, 256, 350, 108, 576, 95);
        hills.lineTo(576, 224);
        hills.lineTo(0, 224);
        p.setColor(0xff253e6d);
        canvas.drawPath(hills, p);
        return bitmap;
    }
}
