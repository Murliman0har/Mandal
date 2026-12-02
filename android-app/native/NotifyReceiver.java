package com.saints.tour;

import android.app.*;
import android.content.*;
import android.os.Build;

public class NotifyReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) {
    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("events", "Programme reminders", NotificationManager.IMPORTANCE_HIGH));
    Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
    PendingIntent pi = PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, "events") : new Notification.Builder(c);
    b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(i.getStringExtra("t")).setContentText(i.getStringExtra("x"))
      .setStyle(new Notification.BigTextStyle().bigText(i.getStringExtra("x"))).setContentIntent(pi).setAutoCancel(true);
    nm.notify(i.getIntExtra("c", 1), b.build());
    TourSync.syncAsync(c);
  }
}
