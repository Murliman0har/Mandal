package com.saints.tour;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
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
    SharedPreferences.Editor e = sp(c).edit().putString("pass", p == null ? "" : p).remove("reqtry").remove("isadmin").remove("reqfail");
    if (p == null || p.isEmpty()) { e.remove("data"); cancelAlarms(c); }
    e.apply();
    if (p == null || p.isEmpty()) updateWidgets(c); else syncAsync(c);
  }

  public static void syncAsync(final Context c) {
    final Context app = c.getApplicationContext();
    new Thread(new Runnable() { public void run() {
      try { sync(app); } catch (Exception ex) { try { scheduleAlarms(app); } catch (Exception e2) { } }
      refreshWidgets(app);
    }}).start();
  }

  static String get(String u) throws Exception {
    HttpURLConnection h = (HttpURLConnection) new URL(u).openConnection();
    h.setConnectTimeout(15000); h.setReadTimeout(20000);
    if (h.getResponseCode() != 200) return null;
    BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
    StringBuilder sb = new StringBuilder(); String ln;
    while ((ln = r.readLine()) != null) sb.append(ln);
    r.close();
    return sb.toString();
  }

  static String post(String fn, JSONObject body) throws Exception {
    HttpURLConnection h = (HttpURLConnection) new URL("https://ootwnvkrnidjhmnhuvfz.supabase.co/rest/v1/rpc/" + fn).openConnection();
    h.setRequestMethod("POST"); h.setDoOutput(true); h.setConnectTimeout(15000); h.setReadTimeout(20000);
    h.setRequestProperty("apikey", KEY); h.setRequestProperty("Authorization", "Bearer " + KEY);
    h.setRequestProperty("Content-Type", "application/json");
    OutputStream o = h.getOutputStream();
    o.write(body.toString().getBytes("UTF-8")); o.close();
    if (h.getResponseCode() != 200) return null;
    BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
    StringBuilder sb = new StringBuilder(); String ln;
    while ((ln = r.readLine()) != null) sb.append(ln);
    r.close();
    return sb.toString();
  }

  static void sync(Context c) throws Exception {
    String pass = sp(c).getString("pass", "");
    if (pass.isEmpty()) return;
    JSONObject body = new JSONObject().put("p_passcode", pass);
    String st = post("get_tour_state", body);
    if (st != null) sp(c).edit().putString("data", st).putLong("synced", System.currentTimeMillis()).apply();
    try { String ti = get("https://murliman0har.github.io/Mandal/bhuj-tithi.json"); if (ti != null && ti.startsWith("{")) sp(c).edit().putString("tithi", ti).apply(); } catch (Exception ex) { }
    try { String nf = post("get_notif", body); if (nf != null) sp(c).edit().putString("cfg", nf).apply(); } catch (Exception ex) { }
    scheduleAlarms(c);
    try { checkRequests(c); } catch (Exception ex) { }
  }

  static final Map<String, String> GUW = new HashMap<String, String>();
  static final Map<String, String[]> MON = new HashMap<String, String[]>();
  static {
    GUW.put("ON", "\u0a9a\u0abe\u0ab2\u0ac1");
    GUW.put("UPCOMING", "\u0a86\u0a97\u0abe\u0aae\u0ac0");
    GUW.put("All day", "\u0a86\u0a96\u0acb \u0aa6\u0abf\u0ab5\u0ab8");
    GUW.put("Today", "\u0a86\u0a9c\u0ac7");
    GUW.put("Tomorrow", "\u0a86\u0ab5\u0aa4\u0ac0\u0a95\u0abe\u0ab2\u0ac7");
    GUW.put("starts in", "\u0ab6\u0ab0\u0ac2 \u0aa5\u0ab5\u0abe\u0aae\u0abe\u0a82");
    GUW.put("ends in", "\u0aaa\u0ac2\u0ab0\u0ac1\u0a82 \u0aa5\u0ab5\u0abe\u0aae\u0abe\u0a82");
    GUW.put("Yajman", "\u0aaf\u0a9c\u0aae\u0abe\u0aa8");
    GUW.put("Vakta", "\u0ab5\u0a95\u0acd\u0aa4\u0abe");
    GUW.put("Pravakta", "\u0aaa\u0acd\u0ab0\u0ab5\u0a95\u0acd\u0aa4\u0abe");
    GUW.put("You are Vakta", "\u0aa4\u0aae\u0ac7 \u0ab5\u0a95\u0acd\u0aa4\u0abe \u0a9b\u0acb");
    GUW.put("You are Pravakta", "\u0aa4\u0aae\u0ac7 \u0aaa\u0acd\u0ab0\u0ab5\u0a95\u0acd\u0aa4\u0abe \u0a9b\u0acb");
    GUW.put("Day", "\u0aa6\u0abf\u0ab5\u0ab8");
    GUW.put("min", "\u0aae\u0abf\u0aa8\u0abf\u0a9f");
    GUW.put("h", "\u0a95\u0ab2\u0abe\u0a95");
    GUW.put("days", "\u0aa6\u0abf\u0ab5\u0ab8");
    GUW.put("Programme", "\u0a95\u0abe\u0ab0\u0acd\u0aaf\u0a95\u0acd\u0ab0\u0aae");
    GUW.put("is starting now", "\u0ab9\u0aae\u0aa3\u0abe\u0a82 \u0ab6\u0ab0\u0ac2 \u0aa5\u0abe\u0aaf \u0a9b\u0ac7");
    GUW.put("has ended", "\u0aaa\u0ac2\u0ab0\u0ac1\u0a82 \u0aa5\u0aaf\u0ac1\u0a82");
    GUW.put("Sud", "\u0ab8\u0ac1\u0aa6");
    GUW.put("Vad", "\u0ab5\u0aa6");
    MON.put("KA", new String[]{"\u0a95\u0abe\u0ab0\u0aa4\u0a95", "Kartik"});
    MON.put("MG", new String[]{"\u0aae\u0abe\u0a97\u0ab6\u0ab0", "Magshar"});
    MON.put("PO", new String[]{"\u0aaa\u0acb\u0ab7", "Posh"});
    MON.put("MA", new String[]{"\u0aae\u0ab9\u0abe", "Maha"});
    MON.put("FA", new String[]{"\u0aab\u0abe\u0a97\u0aa3", "Fagan"});
    MON.put("CH", new String[]{"\u0a9a\u0ac8\u0aa4\u0acd\u0ab0", "Chaitra"});
    MON.put("VA", new String[]{"\u0ab5\u0ac8\u0ab6\u0abe\u0a96", "Vaishakh"});
    MON.put("JE", new String[]{"\u0a9c\u0ac7\u0aa0", "Jeth"});
    MON.put("AS", new String[]{"\u0a85\u0ab7\u0abe\u0aa2", "Ashadh"});
  }
  static String lang(Context c) { return sp(c).getString("lang", "en"); }
  static boolean gu(Context c) { return "gu".equals(lang(c)); }
  static String w(Context c, String en) { if (!gu(c)) return en; String g = GUW.get(en); return g == null ? en : g; }
  static String dg(Context c, String s) {
    if (!gu(c)) return s;
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); b.append(ch >= '0' && ch <= '9' ? (char) (0x0AE6 + (ch - '0')) : ch); }
    return b.toString();
  }
  static JSONObject labels(Context c) { try { return new JSONObject(sp(c).getString("labels", "{}")); } catch (Exception e) { return new JSONObject(); } }
  static String typeName(Context c, String t) {
    String v = labels(c).optJSONObject("types") == null ? "" : labels(c).optJSONObject("types").optString(t, "");
    return v.isEmpty() ? typeName(t) : v;
  }
  static String saintName(Context c, String id) {
    if (id == null || id.isEmpty()) return "";
    if (id.charAt(0) == '~') return id.substring(1);
    JSONObject s = labels(c).optJSONObject("saints");
    String v = s == null ? "" : s.optString(id, "");
    if (!v.isEmpty()) return v;
    try {
      JSONArray a = new JSONObject(sp(c).getString("data", "{}")).getJSONObject("data").optJSONArray("saints");
      if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); if (id.equals(o.optString("id"))) return o.optString("name", ""); }
    } catch (Exception e) { }
    return "";
  }
  static String me(Context c) {
    try { JSONObject r = new JSONObject(sp(c).getString("data", "{}")); return r.isNull("saint_id") ? "" : r.optString("saint_id", ""); } catch (Exception e) { return ""; }
  }
  static JSONObject tithiCache; static String tithiRaw = "";
  static String tithi(Context c, String date) {
    try {
      String raw = sp(c).getString("tithi", "");
      if (raw.isEmpty()) return "";
      if (tithiCache == null || !raw.equals(tithiRaw)) { tithiCache = new JSONObject(raw); tithiRaw = raw; }
      JSONArray x = tithiCache.optJSONArray(date);
      if (x == null || x.length() < 3) return "";
      String[] m = MON.get(x.optString(0));
      if (m == null) return "";
      boolean g = gu(c);
      String p = "s".equals(x.optString(1)) ? (g ? GUW.get("Sud") : "Sud") : (g ? GUW.get("Vad") : "Vad");
      return dg(c, (g ? m[0] : m[1]) + " " + p + " " + x.optString(2));
    } catch (Exception e) { return ""; }
  }
  static String clock(Context c, long t) { return dg(c, clock(t)); }
  static String dayWord(Context c, long t) {
    String d = dayWord(t);
    if ("Today".equals(d) || "Tomorrow".equals(d)) return w(c, d);
    if (!gu(c)) return d;
    return dg(c, new SimpleDateFormat("EEE d MMM", new Locale("gu", "IN")).format(new Date(t)));
  }
  static String inWords(Context c, long ms) {
    long m = ms / 60000L; String r;
    if (!gu(c)) return inWords(ms);
    if (m < 60) r = Math.max(m, 1) + " " + w(c, "min");
    else if (m < 48 * 60) r = (m / 60) + " " + w(c, "h") + (m % 60 > 0 && m < 10 * 60 ? " " + (m % 60) + " " + w(c, "min") : "");
    else r = (m / 1440) + " " + w(c, "days");
    return dg(c, r) + "\u0aae\u0abe\u0a82";
  }

  static class Ev { long start, end; String label, place, type, title, st, en, phone, yajman, date, id, vakta, pravakta; int day; boolean multi, now; }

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
      Map<String, TreeSet<String>> ser = new HashMap<String, TreeSet<String>>();
      for (int i = 0; i < evs.length(); i++) {
        JSONObject e = evs.getJSONObject(i);
        if ("parayan".equals(e.optString("type")) && !e.optString("date").isEmpty()) {
          String k = e.optString("title", "") + "|" + e.optString("place", "");
          if (!ser.containsKey(k)) ser.put(k, new TreeSet<String>());
          ser.get(k).add(e.optString("date"));
        }
      }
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
        v.id = e.optString("id", ""); v.vakta = e.optString("vakta", ""); v.pravakta = pravaktaFor(evs, e);
        if ("parayan".equals(type)) {
          TreeSet<String> ds = ser.get(title0(e));
          if (ds != null && ds.size() > 1) { int n = 0; for (String x : ds) { n++; if (x.equals(date)) break; } v.day = n; }
        }
        v.phone = e.optString("phone", "").replaceAll("[^+\\d]", ""); v.yajman = e.optString("yajman", ""); v.date = date;
        v.label = title; v.title = title; v.type = type; v.st = st; v.en = en; v.place = e.optString("place", "");
        if (st.isEmpty()) v.start = Math.max(v.start, 0);
        v.label = (st.isEmpty() ? "" : st + "  ") + v.label;
        out.add(v);
      }
      Collections.sort(out, new Comparator<Ev>() { public int compare(Ev a, Ev b) { return Long.compare(a.start, b.start); } });
    } catch (Exception ex) { }
    return out;
  }

  // {pravakta}: the Pravakta of the Pravachan on the same day (and place), the one closest in time; a Pravachan is its own.
  static String pravaktaFor(JSONArray evs, JSONObject e) {
    if ("pravachan".equals(e.optString("type"))) return e.optString("vakta", "");
    String date = e.optString("date"), place = e.optString("place"), best = "";
    int at = minutes(e.optString("start")), gap = Integer.MAX_VALUE;
    for (int i = 0; i < evs.length(); i++) {
      JSONObject p = evs.optJSONObject(i);
      if (p == null || !"pravachan".equals(p.optString("type")) || !date.equals(p.optString("date")) || p.optString("vakta").isEmpty()) continue;
      String pp = p.optString("place");
      if (!place.isEmpty() && !pp.isEmpty() && !place.equalsIgnoreCase(pp)) continue;
      int g = Math.abs(minutes(p.optString("start")) - at);
      if (g < gap) { gap = g; best = p.optString("vakta"); }
    }
    return best;
  }
  static int minutes(String hm) {
    try { String[] x = hm.split(":"); return Integer.parseInt(x[0]) * 60 + Integer.parseInt(x[1]); } catch (Exception ex) { return 0; }
  }

  static String title0(JSONObject e) { return e.optString("title", "") + "|" + e.optString("place", ""); }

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
  static String tileName(String t) {
    String[][] m = {{"vastu","vastu_tile"},{"katha","katha_tile"},{"parayan","parayan_tile"},{"pravachan","pravachan_tile"},{"padramani","padramani_tile"},{"sabha","utsav_tile"},{"rasotsav","ras_tile"},{"outing","outing_tile"},{"flight","flight_tile"},{"car","shift_bg"},{"rest","rest_bg"},{"pothiyatra","aarti_bg"}};
    for (String[] x : m) if (x[0].equals(t)) return x[1];
    return "other_bg";
  }
  static String inWords(long ms) {
    long m = ms / 60000L;
    if (m < 60) return Math.max(m, 1) + " min";
    if (m < 48 * 60) return (m / 60) + " h" + (m % 60 > 0 && m < 10 * 60 ? " " + (m % 60) + " min" : "");
    return (m / 1440) + " days";
  }
  static String clock(long t) { return new SimpleDateFormat("h:mm a", Locale.ENGLISH).format(new Date(t)); }

  // Cards for the swipe widget: the running programme first (if any), then the next ones.
  static List<Ev> cards(Context c) {
    long now = System.currentTimeMillis();
    List<Ev> all = upcoming(c), out = new ArrayList<Ev>();
    Ev run = null;
    for (Ev e : all) {
      if (!e.multi && !e.st.isEmpty() && e.start <= now && e.end >= now) { run = e; e.now = true; break; }
    }
    if (run != null) out.add(run);
    for (Ev e : all) {
      if (e == run || e.start <= now) continue;
      out.add(e);
      if (out.size() >= 8) break;
    }
    return out;
  }

  static boolean anyRunning(Context c) {
    try { for (Ev e : cards(c)) if (e.now) return true; } catch (Exception ex) { }
    return false;
  }

  static void scheduleTick(Context c) {
    try {
      Intent ti = new Intent(c, TourWidget.class); ti.setAction("com.saints.tour.TICK");
      ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.RTC, System.currentTimeMillis() + 60000L,
        PendingIntent.getBroadcast(c, 77, ti, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    } catch (Exception ex) { }
  }

  // Quick refresh: keeps the swipe position, just reloads the cards.
  public static void refreshWidgets(Context c) {
    try {
      AppWidgetManager m = AppWidgetManager.getInstance(c);
      int[] ids = m.getAppWidgetIds(new ComponentName(c, TourWidget.class));
      if (ids.length == 0) return;
      m.notifyAppWidgetViewDataChanged(ids, R.id.wstack);
      scheduleTick(c);
    } catch (Exception ex) { }
  }

  // Full set-up of the widget (adapter, tap actions, empty message).
  public static void updateWidgets(Context c) {
    try {
      AppWidgetManager m = AppWidgetManager.getInstance(c);
      int[] ids = m.getAppWidgetIds(new ComponentName(c, TourWidget.class));
      if (ids.length == 0) return;
      boolean signed = !sp(c).getString("pass", "").isEmpty();
      for (int id : ids) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.tour_widget);
        Intent si = new Intent(c, TourListService.class);
        si.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        si.setData(Uri.parse(si.toUri(Intent.URI_INTENT_SCHEME)));
        rv.setRemoteAdapter(R.id.wstack, si);
        rv.setEmptyView(R.id.wstack, R.id.wempty);
        rv.setTextViewText(R.id.wempty, signed ? "No upcoming programmes" : "Open the app and sign in once");
        Intent ai = new Intent(c, ActionActivity.class);
        rv.setPendingIntentTemplate(R.id.wstack, PendingIntent.getActivity(c, 5, ai, PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (li != null) rv.setOnClickPendingIntent(R.id.wempty, PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        m.updateAppWidget(id, rv);
      }
      m.notifyAppWidgetViewDataChanged(ids, R.id.wstack);
      scheduleTick(c);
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

  static void setAlarm(AlarmManager am, long at, PendingIntent pi) {
    try {
      if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
      else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    } catch (Exception ex) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi); }
  }

  // ===== Join requests: tell the admin when a new phone is waiting to be let in =====
  static final long JOIN_EVERY = 3L * 60000L;

  // Asks the server who is waiting. Only the admin's passcode gets an answer, so other phones just stop asking.
  static void checkRequests(Context c) {
    SharedPreferences p = sp(c);
    String pass = p.getString("pass", "");
    if (pass.isEmpty()) return;
    boolean admin = p.getBoolean("isadmin", false);
    long t0 = System.currentTimeMillis();
    if (!admin && t0 - p.getLong("reqtry", 0) < 6L * 3600000L) return;
    String r;
    try { r = post("admin_list_requests", new JSONObject().put("p_passcode", pass)); }
    catch (Exception ex) { return; }
    if (r == null) {
      int f = p.getInt("reqfail", 0) + 1;
      SharedPreferences.Editor e = p.edit().putInt("reqfail", f).putLong("reqtry", t0);
      if (!admin || f >= 5) e.putBoolean("isadmin", false);
      e.apply();
      return;
    }
    p.edit().putBoolean("isadmin", true).putInt("reqfail", 0).apply();
    try {
      JSONArray a = new JSONArray(r);
      Set<String> seen = new HashSet<String>(p.getStringSet("reqseen", new HashSet<String>()));
      Set<String> waiting = new HashSet<String>();
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      for (int i = 0; i < a.length(); i++) {
        JSONObject q = a.getJSONObject(i);
        String id = q.optString("id", "");
        if (id.isEmpty()) continue;
        waiting.add(id);
        if (seen.contains(id)) continue;
        String nm0 = q.isNull("name") ? "" : q.optString("name", "");
        String md = q.isNull("model") ? "" : q.optString("model", "");
        showJoin(c, nm, id, !nm0.isEmpty() ? nm0 : (!md.isEmpty() ? md : "A new phone"), q.optString("code", ""));
      }
      for (String old : seen) if (!waiting.contains(old)) nm.cancel(old.hashCode());
      p.edit().putStringSet("reqseen", waiting).apply();
    } catch (Exception ex) { }
    armJoin(c);
  }

  static void showJoin(Context c, NotificationManager nm, String id, String who, String code) {
    if (android.os.Build.VERSION.SDK_INT >= 26) {
      nm.createNotificationChannel(new android.app.NotificationChannel("join", "New phone requests", NotificationManager.IMPORTANCE_HIGH));
    }
    Intent oi = new Intent(c, ActionActivity.class);
    oi.putExtra("act", "open"); oi.putExtra("val", "join");
    PendingIntent pi = PendingIntent.getActivity(c, id.hashCode(), oi, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    String line = who + " \u00b7 code " + code;
    android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26 ? new android.app.Notification.Builder(c, "join") : new android.app.Notification.Builder(c);
    b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("New phone wants to join").setContentText(line)
      .setStyle(new android.app.Notification.BigTextStyle().bigText(line + "\nTap to accept or reject."))
      .setContentIntent(pi).setAutoCancel(true);
    nm.notify(id.hashCode(), b.build());
  }

  // On the admin's phone only: look again in a few minutes.
  static void armJoin(Context c) {
    try {
      if (!sp(c).getBoolean("isadmin", false) || sp(c).getString("pass", "").isEmpty()) return;
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      PendingIntent pi = PendingIntent.getBroadcast(c, 99991, new Intent(c, JoinReceiver.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + JOIN_EVERY, pi);
    } catch (Exception ex) { }
  }

  static void armRecheck(Context c) {
    try {
      if (sp(c).getString("pass", "").isEmpty()) return;
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      PendingIntent pi = PendingIntent.getBroadcast(c, 99990, new Intent(c, RecheckReceiver.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 20L * 60000L, pi);
    } catch (Exception ex) { }
  }

  public static String diag(Context c) {
    try {
      JSONObject o = new JSONObject();
      NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
      o.put("notif", android.os.Build.VERSION.SDK_INT < 24 || nm.areNotificationsEnabled());
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      o.put("exact", android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms());
      android.os.PowerManager pm = (android.os.PowerManager) c.getSystemService(Context.POWER_SERVICE);
      o.put("battery", pm.isIgnoringBatteryOptimizations(c.getPackageName()));
      o.put("alerts", sp(c).getStringSet("codes", new HashSet<String>()).size());
      o.put("voices", Speak.ready(c));
      o.put("synced", sp(c).getLong("synced", 0));
      o.put("fired", sp(c).getLong("fired", 0));
      o.put("now", System.currentTimeMillis());
      return o.toString();
    } catch (Exception ex) { return "{}"; }
  }

  public static void test(Context c) {
    try {
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      Intent i = new Intent(c, NotifyReceiver.class);
      i.putExtra("ty", "other"); i.putExtra("ti", "Test notification"); i.putExtra("bd", "If you can read and hear this, alerts work on this phone.");
      i.putExtra("sp", "Test. Alerts are working on this phone."); i.putExtra("ev", ""); i.putExtra("c", 99991);
      setAlarm(am, System.currentTimeMillis() + 10000L, PendingIntent.getBroadcast(c, 99991, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    } catch (Exception ex) { }
  }

  static String resolveText(Context c, String t, Ev e) {
    return t.replace("{title}", e.title.isEmpty() ? typeName(e.type) : e.title).replace("{place}", e.place)
      .replace("{time}", clock(e.start)).replace("{yajman}", e.yajman).replace("{type}", typeName(e.type))
      .replace("{vakta}", saintName(c, e.vakta)).replace("{pravakta}", saintName(c, e.pravakta));
  }

  static void scheduleAlarms(Context c) {
    try {
      cancelAlarms(c);
      AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      long now = System.currentTimeMillis();
      JSONObject types = null;
      try { types = new JSONObject(sp(c).getString("cfg", "{}")).optJSONObject("types"); } catch (Exception x) { }
      JSONObject prefs = new JSONObject();
      try { prefs = new JSONObject(sp(c).getString("prefs", "{}")); } catch (Exception x) { }
      Set<String> codes = new HashSet<String>();
      List<String> voices = new ArrayList<String>();
      int n = 0;
      for (Ev e : upcoming(c)) {
        if (e.start > now + 48L * 3600000L) break;
        JSONObject p = prefs.optJSONObject(e.type);
        boolean notify = p == null || p.optBoolean("n", true);
        boolean sound = notify && (p == null || p.optBoolean("s", true));
        if (!notify) continue;
        List<JSONObject> list = new ArrayList<JSONObject>();
        if (types != null && types.has(e.type)) {
          JSONArray al = types.optJSONArray(e.type);
          if (al != null) for (int i = 0; i < al.length(); i++) { JSONObject a = al.optJSONObject(i); if (a != null) list.add(a); }
        } else {
          list.add(new JSONObject().put("a", "s").put("m", 30).put("text", "").put("id", "d"));
        }
        for (JSONObject a : list) {
          boolean endA = "e".equals(a.optString("a", "s"));
          if (endA ? e.en.isEmpty() : e.st.isEmpty()) continue;
          int m = a.optInt("m", 0);
          long at = (endA ? e.end : e.start) - m * 60000L;
          if (at <= now || at > now + 48L * 3600000L) continue;
          if (n++ >= 80) break;
          int code = (e.id + "|" + a.optString("id", "") + "|" + (endA ? "e" : "s") + m).hashCode();
          String phrase = endA ? (m > 0 ? "ends in " + m + " min" : "has ended")
            : (m > 0 ? "starts in " + (m >= 60 && m % 60 == 0 ? (m / 60) + (m == 60 ? " hour" : " hours") : m + " min") : "is starting now");
          Intent i = new Intent(c, NotifyReceiver.class);
          i.putExtra("ty", e.type);
          i.putExtra("ti", e.title.isEmpty() ? typeName(c, e.type) : e.title);
          if (gu(c)) phrase = endA ? (m > 0 ? dg(c, m + " " + w(c, "min")) + "\u0aae\u0abe\u0a82 " + "\u0aaa\u0ac2\u0ab0\u0ac1\u0a82" : w(c, "has ended"))
            : (m > 0 ? dg(c, m + " " + w(c, "min")) + "\u0aae\u0abe\u0a82 " + "\u0ab6\u0ab0\u0ac2" : w(c, "is starting now"));
          i.putExtra("bd", typeName(c, e.type) + " · " + phrase + (e.place.isEmpty() ? "" : " · " + e.place));
          String spk = sound ? resolveText(c, a.optString("text", ""), e) : "";
          if (!spk.isEmpty()) voices.add(spk);
          i.putExtra("sp", spk);
          i.putExtra("ev", e.id); i.putExtra("c", code);
          PendingIntent pi = PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
          setAlarm(am, at, pi);
          codes.add(String.valueOf(code));
        }
      }
      sp(c).edit().putStringSet("codes", codes).apply();
      armRecheck(c);
      if (!voices.isEmpty()) Speak.prepare(c, voices); else Speak.prepare(c, new ArrayList<String>());
    } catch (Exception ex) { }
  }
}
