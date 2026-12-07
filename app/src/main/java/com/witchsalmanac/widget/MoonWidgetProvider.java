package com.witchsalmanac.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** The home-screen widget. Redraws every 30 minutes, just after midnight, and when the clock or time zone changes. */
public class MoonWidgetProvider extends AppWidgetProvider {

    static final String ACTION_REFRESH = "com.witchsalmanac.widget.REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) draw(context, mgr, id);
        scheduleMidnight(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager mgr, int id, Bundle newOptions) {
        draw(context, mgr, id); // resized
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String a = intent.getAction();
        if (ACTION_REFRESH.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a)
                || Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            updateAll(context);
        }
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am != null) am.cancel(refreshIntent(context));
    }

    /** Redraw every placed widget (also called from the settings screen). */
    public static void updateAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(context, MoonWidgetProvider.class));
        for (int id : ids) draw(context, mgr, id);
        if (ids.length > 0) scheduleMidnight(context);
    }

    static void draw(Context context, AppWidgetManager mgr, int id) {
        Prefs prefs = new Prefs(context);
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        MoonRenderer.Reading reading = MoonRenderer.read(today, zone, prefs.south());

        // Widget size in dp: on a portrait phone the width is the min width and the height the max height.
        Bundle o = mgr.getAppWidgetOptions(id);
        boolean landscape = context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int wDp = o.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int hDp = o.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (wDp <= 0 || hDp <= 0) { wDp = 250; hDp = 120; }

        float density = context.getResources().getDisplayMetrics().density;
        // Keep the bitmap well under the RemoteViews memory limit.
        float scale = Math.min(density, 1100f / Math.max(wDp, hDp));
        Bitmap bmp = MoonRenderer.render(context, reading, Math.round(wDp * scale), Math.round(hDp * scale), scale, prefs.south(), prefs.translucent());

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_moon);
        views.setImageViewBitmap(R.id.widget_image, bmp);
        views.setContentDescription(R.id.widget_image, reading.description);
        views.setOnClickPendingIntent(R.id.widget_root, tapIntent(context, prefs));
        mgr.updateAppWidget(id, views);
    }

    /** Tapping opens the Almanac app on its Tonight screen. */
    static PendingIntent tapIntent(Context context, Prefs prefs) {
        Intent i = new Intent(context, MainActivity.class).putExtra("view", "tonight");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent refreshIntent(Context context) {
        Intent i = new Intent(context, MoonWidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** A new day can change the phase name and countdown, so redraw a minute after local midnight. */
    static void scheduleMidnight(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        if (am == null) return;
        ZonedDateTime next = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).plusMinutes(1);
        am.set(AlarmManager.RTC, next.toInstant().toEpochMilli(), refreshIntent(context));
    }
}
