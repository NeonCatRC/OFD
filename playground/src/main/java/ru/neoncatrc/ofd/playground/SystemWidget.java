package ru.neoncatrc.ofd.playground;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.text.format.DateFormat;
import android.widget.RemoteViews;

import java.util.Calendar;

/** Snapshot on placement or an explicit refresh. No scheduled jobs. */
public final class SystemWidget extends AppWidgetProvider {
    static RemoteViews card(Context context, Calendar now) {
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        int percent = minute * 100 / (24 * 60);
        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.pg_system_widget);
        card.setProgressBar(R.id.pg_system_widget_progress, 100, percent, false);
        card.setTextViewText(R.id.pg_system_widget_value, context.getString(R.string.pg_system_widget_value,
                percent, DateFormat.getTimeFormat(context).format(now.getTime())));
        return card;
    }

    static int refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) return 0;
        int[] widgets = manager.getAppWidgetIds(new ComponentName(context, SystemWidget.class));
        if (widgets.length > 0) new SystemWidget().onUpdate(context, manager, widgets);
        return widgets.length;
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews card = card(context, Calendar.getInstance());
        card.setOnClickPendingIntent(R.id.pg_system_widget_card, SystemPages.pending(context, "launcher"));
        manager.updateAppWidget(ids, card);
    }
}
