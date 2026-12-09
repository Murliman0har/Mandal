package com.saints.tour;

import android.Manifest;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  static android.webkit.WebView web;
  public static class Hook {
    Context c; Hook(Context c) { this.c = c.getApplicationContext(); }
    @JavascriptInterface public void setPass(String p) { TourSync.setPass(c, p); }
    @JavascriptInterface public void setPrefs(String j) { TourSync.sp(c).edit().putString("prefs", j == null ? "{}" : j).apply(); TourSync.syncAsync(c); }
    @JavascriptInterface public void speak(String s) { if (s != null && !s.isEmpty()) Speak.say(c, s, null, null); }
    @JavascriptInterface public void test() { TourSync.test(c); }
    @JavascriptInterface public void openExact() { try { android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + c.getPackageName())).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); } catch (Exception e) { } }
    @JavascriptInterface public void setLang(String json) {
      try {
        org.json.JSONObject o = new org.json.JSONObject(json);
        TourSync.sp(c).edit().putString("lang", o.optString("lang", "en")).putString("labels", json).apply();
        TourSync.refreshWidgets(c); TourSync.updateWidgets(c); TourSync.syncAsync(c);
      } catch (Exception e) { }
    }
    @JavascriptInterface public String deviceId() { try { String a = android.provider.Settings.Secure.getString(c.getContentResolver(), android.provider.Settings.Secure.ANDROID_ID); return a == null ? "" : a; } catch (Exception e) { return ""; } }
    @JavascriptInterface public String deviceName() {
      try { String n = android.provider.Settings.Global.getString(c.getContentResolver(), "device_name"); if (n != null && !n.trim().isEmpty()) return n.trim(); } catch (Exception e) { }
      return "";
    }
    @JavascriptInterface public void resync() { TourSync.syncAsync(c); }
    @JavascriptInterface public String diag() { return TourSync.diag(c); }
    @JavascriptInterface public void openSettings() { try { android.content.Intent i = new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, c.getPackageName()).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); } catch (Exception e) { } }
    @JavascriptInterface public String version() {
      try { return String.valueOf(c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode); } catch (Exception e) { return "0"; }
    }
    @JavascriptInterface public void openUrl(String u) {
      try { android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)); i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); } catch (Exception e) { }
    }
    @JavascriptInterface public void installApk(final String u) {
      new Thread(new Runnable() { public void run() {
        try {
          java.io.File dir = new java.io.File(c.getCacheDir(), "update"); dir.mkdirs();
          java.io.File f = new java.io.File(dir, "tour-app.apk");
          java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
          h.setInstanceFollowRedirects(true); h.setConnectTimeout(20000); h.setReadTimeout(30000);
          int total = h.getContentLength();
          java.io.InputStream in = h.getInputStream(); java.io.FileOutputStream out = new java.io.FileOutputStream(f);
          byte[] b = new byte[16384]; int n; long got = 0; int last = -1;
          while ((n = in.read(b)) > 0) { out.write(b, 0, n); got += n;
            int p = total > 0 ? (int) (got * 100 / total) : 0;
            if (p != last && p < 100) { last = p; js("window.appDl&&appDl(" + p + ",'" + (got / 1048576) + " MB',false)"); } }
          out.close(); in.close();
          boolean can = Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
          js("window.appDl&&appDl(100,'',false)");
          if (!can) {
            js("window.appDl&&appDl(100,'',true)");
            android.content.Intent s = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + c.getPackageName())).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(s); return;
          }
          android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", f);
          android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW);
          i.setDataAndType(uri, "application/vnd.android.package-archive");
          i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
          c.startActivity(i);
        } catch (Exception e) { js("window.appDl&&appDl(-1,'',false)"); }
      } }).start();
    }
    static void js(final String code) {
      final android.webkit.WebView w = web; if (w == null) return;
      w.post(new Runnable() { public void run() { w.evaluateJavascript(code, null); } });
    }
    @JavascriptInterface public void shareImage(String b64, String title) {
      try {
        byte[] d = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
        java.io.File f = new java.io.File(c.getCacheDir(), "share-" + System.currentTimeMillis() + ".jpg");
        java.io.FileOutputStream o = new java.io.FileOutputStream(f); o.write(d); o.close();
        android.net.Uri u = androidx.core.content.FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", f);
        android.content.Intent s = new android.content.Intent(android.content.Intent.ACTION_SEND);
        s.setType("image/jpeg"); s.putExtra(android.content.Intent.EXTRA_STREAM, u);
        s.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        android.content.Intent ch = android.content.Intent.createChooser(s, title == null ? "Share" : title);
        ch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        c.startActivity(ch);
      } catch (Exception e) { }
    }
    @JavascriptInterface public String takeOpen() {
      String v = TourSync.sp(c).getString("openEv", "");
      if (!v.isEmpty()) TourSync.sp(c).edit().remove("openEv").apply();
      return v;
    }
  }
  @Override public void onCreate(Bundle s) {
    super.onCreate(s);
    web = getBridge().getWebView();
    getBridge().getWebView().addJavascriptInterface(new Hook(this), "TourBridge");
    final androidx.activity.OnBackPressedCallback cb = new androidx.activity.OnBackPressedCallback(true) {
      @Override public void handleOnBackPressed() {
        final androidx.activity.OnBackPressedCallback self = this;
        getBridge().getWebView().evaluateJavascript("(function(){try{return window.appBack?window.appBack():false}catch(e){return false}})()", new android.webkit.ValueCallback<String>() {
          public void onReceiveValue(String v) {
            if ("true".equals(v)) return;
            self.setEnabled(false);
            getOnBackPressedDispatcher().onBackPressed();
            self.setEnabled(true);
          }
        });
      }
    };
    getOnBackPressedDispatcher().addCallback(this, cb);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
  }
  @Override public void onResume() { super.onResume(); TourSync.syncAsync(this); }
}
