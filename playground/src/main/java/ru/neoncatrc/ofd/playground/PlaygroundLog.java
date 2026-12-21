package ru.neoncatrc.ofd.playground;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.util.DisplayMetrics;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import ru.neoncatrc.ofd.app.OfdAlertDialog;

/** Local diagnostic history. Never include the contents of editors or exception messages. */
final class PlaygroundLog {
    private static final ArrayDeque<String> errors = new ArrayDeque<>();
    private PlaygroundLog() {}

    static void install(PlaygroundApp app) {
        // Keep the platform handler in charge of uncaught exceptions, including fatal errors.
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        if (previous == null || previous instanceof CrashRecorder) return;
        Thread.setDefaultUncaughtExceptionHandler(new CrashRecorder(app, previous));
    }

    private record CrashRecorder(PlaygroundApp app, Thread.UncaughtExceptionHandler previous)
            implements Thread.UncaughtExceptionHandler {
        @Override public void uncaughtException(Thread thread, Throwable error) {
            try {
                PlaygroundApp.prefs(app).edit().putString("crash", describe(error)).commit();
            } finally {
                previous.uncaughtException(thread, error);
            }
        }
    }

    static void run(Context context, String label, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException failure) {
            if (!PlaygroundApp.guarded(context)) throw failure;
            record(label, failure);
            Toast.makeText(context, "Ошибка в примере «" + label + "». Подробности в диагностике",
                    Toast.LENGTH_LONG).show();
        }
    }

    private static String describe(Throwable error) {
        StringBuilder text = new StringBuilder(error.getClass().getName());
        StackTraceElement[] frames = error.getStackTrace();
        for (int i = 0; i < Math.min(12, frames.length); i++) text.append('\n').append(frames[i]);
        return text.toString();
    }

    static void record(String label, Throwable error) {
        if (errors.size() == 32) errors.removeLast();
        errors.addFirst(label + "\n" + describe(error));
    }

    static List<String> entries() { return new ArrayList<>(errors); }

    static void build(CatalogPage page) {
        if (page.id.equals("all")) {
            ViewCatalogue.build(page);
            return;
        }
        MainActivity host = page.activity;
        DisplayMetrics display = host.getResources().getDisplayMetrics();
        String device = Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE
                + " · API " + Build.VERSION.SDK_INT + "\n" + display.widthPixels + " × " + display.heightPixels
                + " px · " + display.densityDpi + " dpi";
        ReferenceApp reference = new ReferenceApp(host);
        String stand = host.getPackageName() + " · target " + host.getApplicationInfo().targetSdkVersion
                + "\nFlyme Playground " + (reference.version == null ? "не установлен" : reference.version);
        boolean night = (host.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        String config = PlaygroundApp.ACCENTS[PlaygroundApp.accent(host)] + " · "
                + (night ? "Ночь" : "День")
                + "\nmzNightModeUseOf() = " + host.mzNightModeUseOf();
        String crash = PlaygroundApp.prefs(host).getString("crash", null);
        List<String> events = entries();
        String report = "OFD Playground\n" + stand + "\n" + device + "\n" + config
                + "\nПрошлый сбой\n" + (crash == null ? "Нет" : crash) + "\nЖурнал\n" + String.join("\n\n", events);
        page.section("Отчёт");
        page.action("Скопировать всё", "Сборка, устройство и журнал ошибок", () -> page.copy(report));
        page.value("Сборка", stand, null, 0, null);
        page.value("Устройство", device, null, 0, null);
        page.value("Оформление", config, null, 0, null);
        page.section("Прошлый сбой");
        if (crash == null) page.note("Нет сохранённого сбоя");
        else detail(page, "Прошлый сбой", crash);
        page.section("Журнал · " + events.size());
        for (String event : events) detail(page, event.substring(0, event.indexOf('\n')), event);
        if (events.isEmpty()) page.note("Ошибок в этом процессе пока нет");
        if (crash != null || !events.isEmpty()) {
            page.action("Очистить журнал", "Удалить отчёт о сбое и ошибки этого запуска", () -> {
                errors.clear();
                PlaygroundApp.prefs(host).edit().remove("crash").apply();
                host.recreate();
            });
        }
    }

    private static void detail(CatalogPage page, String title, String detail) {
        String[] parts = detail.split("\n", 3);
        String summary = parts.length > 1 && parts[0].equals(title) ? parts[1] : parts[0];
        page.action(title, summary, () -> new OfdAlertDialog.Builder(page.activity)
                .setTitle(title).setMessage(detail).setPositiveButton("Копировать", (d, w) -> page.copy(detail))
                .setNegativeButton("Закрыть", null).show());
    }
}
