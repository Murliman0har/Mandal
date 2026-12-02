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
    @JavascriptInterface public void setPrefs(String j) { TourSync.sp(c).edit().putString("prefs", j == null ? "{}" : j).apply(); TourSync.syncAsync(c); }
    @JavascriptInterface public void speak(String s) { if (s != null && !s.isEmpty()) Speak.say(c, s, null); }
    @JavascriptInterface public String takeOpen() {
      String v = TourSync.sp(c).getString("openEv", "");
      if (!v.isEmpty()) TourSync.sp(c).edit().remove("openEv").apply();
      return v;
    }
  }
  @Override public void onCreate(Bundle s) {
    super.onCreate(s);
    getBridge().getWebView().addJavascriptInterface(new Hook(this), "TourBridge");
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
  }
  @Override public void onResume() { super.onResume(); TourSync.syncAsync(this); }
}
