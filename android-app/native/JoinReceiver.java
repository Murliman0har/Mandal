package com.saints.tour;

import android.content.*;

// Wakes up every few minutes on the admin's phone and checks whether a new phone is waiting to join.
public class JoinReceiver extends BroadcastReceiver {
  @Override public void onReceive(final Context c, Intent i) {
    final PendingResult pr = goAsync();
    final Context app = c.getApplicationContext();
    new Thread(new Runnable() { public void run() {
      try { TourSync.checkRequests(app); } catch (Exception ex) { }
      TourSync.armJoin(app);
      try { pr.finish(); } catch (Exception ex) { }
    }}).start();
  }
}
