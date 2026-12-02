package com.saints.tour;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

public class TourWidget extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    TourSync.updateWidgets(c);
    TourSync.syncAsync(c);
  }
}
