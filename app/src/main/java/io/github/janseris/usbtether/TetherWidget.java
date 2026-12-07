// TetherWidget.java - the home-screen widget: shows whether USB tethering is on; a tap switches it
// (through ToggleActivity). GPL v2 or later.
package io.github.janseris.usbtether;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public final class TetherWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        render(c, m, ids, Tether.isOn(c), null);
    }

    /** Redraws every widget; busy = "Switching on..." / "Switching off..." or null. */
    static void updateAll(Context c, String busy) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, TetherWidget.class));
        render(c, m, ids, Tether.isOn(c), busy);
    }

    private static void render(Context c, AppWidgetManager m, int[] ids, boolean on, String busy) {
        PendingIntent tap = PendingIntent.getActivity(c, 0,
                new Intent(c, ToggleActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            v.setInt(R.id.widget_root, "setBackgroundResource", on ? R.drawable.widget_bg_on : R.drawable.widget_bg_off);
            v.setTextViewText(R.id.widget_state, busy != null ? busy : on ? "ON" : "OFF");
            v.setOnClickPendingIntent(R.id.widget_root, tap);
            m.updateAppWidget(id, v);
        }
    }
}
