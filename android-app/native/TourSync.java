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

  static class Ev { long start, end; String label, place, type, title, st, en; }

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
        v.multi = !endDate.equals(date);
        v.label = title; v.title = title; v.type = type; v.st = st; v.en = en; v.place = e.optString("place", "");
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

  static int typeColor(String t) {
    String[][] m = {{"parayan","C62828"},{"katha","A21C5B"},{"patotsav","92600A"},{"pothiyatra","D4A017"},{"padramani","E8780E"},{"vastu","FFDC3C"},{"sabha","E8589A"},{"flight","2BA3DF"},{"car","3F67D6"},{"other","2F6F6B"}};
    for (String[] x : m) if (x[0].equals(t)) return 0xFF000000 | Integer.parseInt(x[1], 16);
    return 0xFF2F6F6B;
  }
  static String typeName(String t) {
    String[][] m = {{"parayan","Parayan"},{"katha","Katha"},{"pothiyatra","Aarti Niyam"},{"padramani","Padramani"},{"vastu","Vastu"},{"sabha","Utsav"},{"rasotsav","Rasotsav"},{"pravachan","Pravachan"},{"lunch","Meal"},{"rest","Rest"},{"outing","Outing"},{"flight","Flight"},{"car","Mandir shift"},{"other","Other"}};
    for (String[] x : m) if (x[0].equals(t)) return x[1];
    return t == null || t.isEmpty() ? "Programme" : Character.toUpperCase(t.charAt(0)) + t.substring(1);
  }
  static String inWords(long ms) {
    long m = ms / 60000L;
    if (m < 60) return Math.max(m, 1) + " min";
    if (m < 48 * 60) return (m / 60) + " h" + (m % 60 > 0 && m < 10 * 60 ? " " + (m % 60) + " min" : "");
    return (m / 1440) + " days";
  }

  public static void updateWidgets(Context c) {
    try {
      AppWidgetManager m = AppWidgetManager.getInstance(c);
      int[] ids = m.getAppWidgetIds(new ComponentName(c, TourWidget.class));
      if (ids.length == 0) return;
      boolean signed = !sp(c).getString("pass", "").isEmpty();
      long now = System.currentTimeMillis();
      Ev run = null, next = null;
      for (Ev e : upcoming(c)) {
        if (!e.multi && !e.st.isEmpty() && e.start <= now && e.end >= now) { if (run == null) run = e; }
        else if (e.start > now) { if (next == null) next = e; }
        if (run != null && next != null) break;
      }
      Ev shown = run != null ? run : next;
      RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.tour_widget);
      if (shown == null) {
        rv.setViewVisibility(R.id.wcard, android.view.View.GONE);
        rv.setViewVisibility(R.id.wempty, android.view.View.VISIBLE);
        rv.setTextViewText(R.id.wempty, signed ? "No upcoming programmes" : "Open the app and sign in once");
        rv.setInt(R.id.wroot, "setBackgroundResource", R.drawable.widget_bg);
      } else {
        boolean isNow = shown == run;
        int col = typeColor(shown.type);
        double lum = (0.299 * ((col >> 16) & 255) + 0.587 * ((col >> 8) & 255) + 0.114 * (col & 255)) / 255.0;
        int rt = lum > 0.6 ? 0xFF3A2E00 : 0xFFFFFFFF;
        rv.setViewVisibility(R.id.wcard, android.view.View.VISIBLE);
        rv.setViewVisibility(R.id.wempty, android.view.View.GONE);
        rv.setInt(R.id.wroot, "setBackgroundResource", isNow ? R.drawable.widget_bg_now : R.drawable.widget_bg);
        rv.setInt(R.id.wrail, "setBackgroundColor", col);
        rv.setTextColor(R.id.r1, rt); rv.setTextColor(R.id.r2, rt);
        rv.setTextViewText(R.id.r1, shown.st.isEmpty() ? "All day" : shown.st);
        rv.setTextViewText(R.id.r2, isNow ? (shown.en.isEmpty() ? "" : shown.en) : dayWord(shown.start));
        rv.setTextViewText(R.id.wtag, typeName(shown.type));
        rv.setTextViewText(R.id.wpill, isNow ? "NOW" : "NEXT");
        rv.setInt(R.id.wpill, "setBackgroundResource", isNow ? R.drawable.pill_now : R.drawable.pill_next);
        rv.setTextColor(R.id.wpill, isNow ? 0xFFFFFFFF : 0xFF16202E);
        rv.setTextViewText(R.id.wtitle, shown.title.isEmpty() ? typeName(shown.type) : shown.title);
        String sub = (shown.place.isEmpty() ? "" : shown.place + " · ") + (isNow ? "ends in " + inWords(shown.end - now) : "in " + inWords(shown.start - now));
        rv.setTextViewText(R.id.wsub, sub);
        if (isNow && shown.end > shown.start) {
          rv.setViewVisibility(R.id.wprog, android.view.View.VISIBLE);
          rv.setProgressBar(R.id.wprog, 100, (int) Math.min(100, Math.max(0, (now - shown.start) * 100 / (shown.end - shown.start))), false);
        } else rv.setViewVisibility(R.id.wprog, android.view.View.GONE);
      }
      Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
      if (li != null) rv.setOnClickPendingIntent(R.id.wroot, PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
      for (int id : ids) m.updateAppWidget(id, rv);
      Intent ti = new Intent(c, TourWidget.class); ti.setAction("com.saints.tour.TICK");
      ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.RTC, now + 3 * 60000L,
        PendingIntent.getBroadcast(c, 77, ti, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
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
