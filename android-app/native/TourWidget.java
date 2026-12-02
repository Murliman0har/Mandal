package com.saints.tour;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public class TourWidget extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    TourSync.updateWidgets(c);
    TourSync.syncAsync(c);
  }
  @Override public void onReceive(Context c, Intent i) {
    if ("com.saints.tour.TICK".equals(i.getAction())) {
      TourSync.refreshWidgets(c);
      long last = TourSync.sp(c).getLong("synced", 0);
      if (System.currentTimeMillis() - last > 20 * 60000L) TourSync.syncAsync(c);
    } else super.onReceive(c, i);
  }
}
