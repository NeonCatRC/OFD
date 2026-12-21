package ru.neoncatrc.ofd.playground;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.widget.Toast;

import java.util.Arrays;

/** The comparison target is optional. Only public route names cross the app boundary. */
final class ReferenceApp {
    static final String PACKAGE = "ru.neoncatrc.flymeplayground";
    static final String NOVEMBER_5 = "0.10[20261105-1241]";
    static final String NOVEMBER_29 = "0.10[20261129-1438]";
    final String version;

    ReferenceApp(Context context) {
        String found = null;
        try {
            found = context.getPackageManager().getPackageInfo(PACKAGE, 0).versionName;
            if (found == null) found = "";
        } catch (PackageManager.NameNotFoundException ignored) {
            // The catalogue is usable on stock Android without the companion app.
        }
        version = found;
    }

    static boolean ofdOnly(String id) {
        return switch (id) {
            case "cmp_popup", "cmp_flymece_plan", "cmp_fast_scroll", "cmp_fast_scroll_handle",
                    "cmp_slider", "cmp_slider_prefs" -> true;
            default -> false;
        };
    }

    String unavailable(String route) {
        if (ofdOnly(route)) return "Только OFD";
        if (version == null) return "Flyme Playground не установлен";
        if (NOVEMBER_5.equals(version) && Arrays.asList(ComparisonIndex.SHORTCUTS).contains(route))
            return "В этой версии Flyme нет экрана";
        return null;
    }

    static Intent intent(String id) {
        // The reference launcher forwards the request to a private activity.
        // Leave that launcher out of history so Back returns directly to OFD.
        return new Intent().setClassName(PACKAGE, PACKAGE + ".MainActivity")
                .putExtra("open", id).addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
    }

    static void open(Context context, String route) {
        String issue = new ReferenceApp(context).unavailable(route);
        if (issue == null) {
            try {
                context.startActivity(intent(route));
                return;
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                issue = "Не удалось открыть Flyme Playground";
            }
        }
        Toast.makeText(context, issue, Toast.LENGTH_LONG).show();
    }
}
