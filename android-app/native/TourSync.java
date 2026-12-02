package com.saints.tour;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

public class TourSync {
  static final String API = "https://ootwnvkrnidjhmnhuvfz.supabase.co/rest/v1/rpc/get_tour_state";
  static final String KEY = "sb_publishable_wxzr5HiOqgtTXPAp7oTgDw_qFtS7dur";

  static SharedPreferences sp(Context c) { return c.getSharedPreferences("tour", 0); }

  public static void setPass(Context c, String p) {
    SharedPreferences.Editor e = sp(c).edit().putString("pass", p == null ? "" : p);
    if (p == null || p.isEmpty()) { e.remove("data"); cancelAlarms(c); }
    e.apply();
    if (p == null || p.isEmpty()) updateWidgets(c); else syncAsync(c);
  }

  public static void syncAsync(final Context c) {
    final Context app = c.getApplicationContext();
    new Thread(new Runnable() { public void run() {
      try { sync(app); } catch (Exception ex) { }
      updateWidgets(app);
    }}).start();
  }

  static void sync(Context c) throws Exception {
    String pass = sp(c).getString("pass", "");
    if (pass.isEmpty()) return;
    HttpURLConnection h = (HttpURLConnection) new URL(API).openConnection();
    h.setRequestMethod("POST"); h.setDoOutput(true); h.setConnectTimeout(15000); h.setReadTimeout(20000);
    h.setRequestProperty("apikey", KEY); h.setRequestProperty("Authorization", "Bearer " + KEY);
    h.setRequestProperty("Content-Type", "application/json");
    OutputStream o = h.getOutputStream();
    o.write(new JSONObject().put("p_passcode", pass).toString().getBytes("UTF-8")); o.close();
    if (h.getResponseCode() != 200) return;
    BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
    StringBuilder sb = new StringBuilder(); String ln;
    while ((ln = r.readLine()) != null) sb.append(ln);
    r.close();
    sp(c).edit().putString("data", sb.toString()).putLong("synced", System.currentTimeMillis()).apply();
    scheduleAlarms(c);
  }

  static class Ev { long start, end; String label, place; }

  static List<Ev> upcoming(Context c) {
    List<Ev> out = new ArrayList<Ev>();
    try {
      String d = sp(c).getString("data", "");
      if (d.isEmpty()) return out;
      JSONObject resp = new JSONObject(d);
      String me = resp.isNull("saint_id") ? "" : resp.optString("saint_id", "");
      JSONArray evs = resp.getJSONObject("data").getJSONArray("events");
      SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
      long now = System.currentTimeMillis();
      for (int i = 0; i < evs.length(); i++) {
        JSONObject e = evs.getJSONObject(i);
        JSONArray sa = e.optJSONArray("saints");
        if (!me.isEmpty() && sa != null && sa.length() > 0) {
          boolean mine = false;
          for (int k = 0; k < sa.length(); k++) if (me.equals(sa.optString(k))) mine = true;
          if (!mine) continue;
        }
        String date = e.optString("date", ""); if (date.isEmpty()) continue;
        String st = e.optString("start", ""), en = e.optString("end", "");
        Ev v = new Ev();
        v.start = f.parse(date + " " + (st.isEmpty() ? "00:00" : st)).getTime();
        String endDate = e.optString("endDate", ""); if (endDate.isEmpty()) endDate = date;
        v.end = f.parse(endDate + " " + (en.isEmpty() ? "23:59" : en)).getTime();
        if (v.end < now) continue;
        String type = e.optString("type", ""), title = e.optString("title", "");
        if (title.isEmpty()) {
          String fr = e.optString("from", ""), to = e.optString("to", "");
          if (!fr.isEmpty() && !to.isEmpty()) title = fr + " → " + to;
          else if (!type.isEmpty()) title = Character.toUpperCase(type.charAt(0)) + type.substring(1);
        }
        v.label = title; v.place = e.optString("place", "");
        if (st.isEmpty()) v.start = Math.max(v.start, 0);
        v.label = (st.isEmpty() ? "" : st + "  ") + v.label;
        out.add(v);
      }
      Collections.sort(out, new Comparator<Ev>() { public int compare(Ev a, Ev b) { return Long.compare(a.start, b.start); } });
    } catch (Exception ex) { }
    return out;
  }

  static String dayWord(long t) {
    Calendar a = Calendar.getInstance(), b = Calendar.getInstance(); b.setTimeInMillis(t);
    if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)) return "Today";
    a.add(Calendar.DAY_OF_YEAR, 1);
    if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)) return "Tomorrow";
    return new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(new Date(t));
  }

  public static void updateWidgets(Context c) {
    try {
      AppWidgetManager m = AppWidgetManager.getInstance(c);
      int[] ids = m.getAppWidgetIds(new ComponentName(c, TourWidget.class));
      if (ids.length == 0) return;
      List<Ev> l = upcoming(c);
      boolean signed = !sp(c).getString("pass", "").isEmpty();
      RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.tour_widget);
      int[] lines = { R.id.w1, R.id.w2, R.id.w3 }, days = { R.id.d1, R.id.d2, R.id.d3 };
      rv.setTextViewText(R.id.wtitle, "Next up");
      for (int i = 0; i < 3; i++) {
        if (i < l.size()) {
          Ev e = l.get(i);
          rv.setTextViewText(days[i], dayWord(Math.max(e.start, System.currentTimeMillis() > e.start ? System.currentTimeMillis() : e.start)));
          rv.setTextViewText(lines[i], e.label + (e.place.isEmpty() ? "" : " · " + e.place));
        } else {
          rv.setTextViewText(days[i], "");
          rv.setTextViewText(lines[i], i == 0 ? (signed ? "Nothing coming up" : "Open the app and sign in once") : "");
        }
      }
      Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
      if (li != null) rv.setOnClickPendingIntent(R.id.wroot, PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
      for (int id : ids) m.updateAppWidget(id, rv);
    } catch (Exception ex) { }
  }

  static void cancelAlarms(Context c) {
    try {
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      Set<String> old = sp(c).getStringSet("codes", new HashSet<String>());
      for (String s : old) {
        Intent i = new Intent(c, NotifyReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, Integer.parseInt(s), i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_NO_CREATE);
        if (pi != null) { am.cancel(pi); pi.cancel(); }
      }
      sp(c).edit().remove("codes").apply();
    } catch (Exception ex) { }
  }

  static void scheduleAlarms(Context c) {
    try {
      cancelAlarms(c);
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      long now = System.currentTimeMillis();
      Set<String> codes = new HashSet<String>();
      int n = 0;
      for (Ev e : upcoming(c)) {
        long at = e.start - 30 * 60 * 1000L;
        if (at < now || e.start > now + 48L * 3600000L) continue;
        if (n++ >= 40) break;
        int code = (int) (e.start / 60000L % 1000000L) * 31 + n;
        Intent i = new Intent(c, NotifyReceiver.class);
        i.putExtra("t", "In 30 minutes"); i.putExtra("x", e.label + (e.place.isEmpty() ? "" : " · " + e.place)); i.putExtra("c", code);
        PendingIntent pi = PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        codes.add(String.valueOf(code));
      }
      sp(c).edit().putStringSet("codes", codes).apply();
    } catch (Exception ex) { }
  }
}
