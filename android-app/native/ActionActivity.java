package com.saints.tour;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;

public class ActionActivity extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    try {
      Intent in = getIntent();
      TourSync.sp(this).edit().putLong("touch", System.currentTimeMillis()).apply();
      String act = in.getStringExtra("act"), v = in.getStringExtra("val");
      if ("tel".equals(act)) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + v)));
      else if ("wa".equals(act)) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + v)));
      else if ("map".equals(act)) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(v))));
      else if ("today".equals(act)) {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        for (int id : m.getAppWidgetIds(new ComponentName(this, TourWidget.class))) {
          RemoteViews rv = new RemoteViews(getPackageName(), R.layout.tour_widget);
          rv.setDisplayedChild(R.id.wstack, 0);
          m.partiallyUpdateAppWidget(id, rv);
        }
      } else {
        if (v != null && !v.isEmpty()) TourSync.sp(this).edit().putString("openEv", v).apply();
        Intent li = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (li != null) startActivity(li);
      }
    } catch (Exception e) { }
    finish();
  }
}
