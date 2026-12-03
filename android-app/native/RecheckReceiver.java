package com.saints.tour;

import android.content.*;

public class RecheckReceiver extends BroadcastReceiver {
  @Override public void onReceive(Context c, Intent i) { TourSync.syncAsync(c); TourSync.armRecheck(c); }
}
