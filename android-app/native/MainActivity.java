package com.saints.tour;

import android.Manifest;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  public static class Hook {
    Context c; Hook(Context c) { this.c = c.getApplicationContext(); }
    @JavascriptInterface public void setPass(String p) { TourSync.setPass(c, p); }
  }
  @Override public void onCreate(Bundle s) {
    super.onCreate(s);
    getBridge().getWebView().addJavascriptInterface(new Hook(this), "TourBridge");
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
  }
  @Override public void onResume() { super.onResume(); TourSync.syncAsync(this); }
}
