package com.saints.tour;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

public class NotifyReceiver extends BroadcastReceiver {
  @Override public void onReceive(final Context c, Intent i) {
    String ty0 = i.getStringExtra("ty");
    final String ty = ty0 == null ? "other" : ty0;
    final String ti = i.getStringExtra("ti"), bd = i.getStringExtra("bd"), sp = i.getStringExtra("sp"), ev = i.getStringExtra("ev");
    final int code = i.getIntExtra("c", 1);
    final boolean[] shown = { false };
    final Runnable show = new Runnable() { public void run() {
      if (shown[0]) return; shown[0] = true;
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      String ch = "t_" + ty;
      if (Build.VERSION.SDK_INT >= 26) {
        NotificationChannel nc = new NotificationChannel(ch, TourSync.typeName(c, ty), NotificationManager.IMPORTANCE_HIGH);
        nc.setSound(null, null);
        nm.createNotificationChannel(nc);
      }
      Intent oi = new Intent(c, ActionActivity.class);
      oi.putExtra("act", "open"); if (ev != null) oi.putExtra("val", ev);
      PendingIntent pi = PendingIntent.getActivity(c, code, oi, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, ch) : new Notification.Builder(c);
      b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(ti).setContentText(bd)
        .setStyle(new Notification.BigTextStyle().bigText(bd)).setContentIntent(pi).setAutoCancel(true);
      if (Build.VERSION.SDK_INT < 26) b.setSound(null);
      nm.notify(code, b.build());
    }};
    TourSync.sp(c).edit().putLong("fired", System.currentTimeMillis()).apply();
    show.run();
    if (sp != null && !sp.isEmpty()) {
      final PendingResult pr = goAsync();
      new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { try { pr.finish(); } catch (Exception e) { } } }, 25000);
      Speak.play(c, sp, new Runnable() { public void run() { try { pr.finish(); } catch (Exception e) { } } });
    }
    TourSync.syncAsync(c);
  }
}
