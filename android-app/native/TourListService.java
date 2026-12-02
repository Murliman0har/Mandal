package com.saints.tour;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.ArrayList;
import java.util.List;

public class TourListService extends RemoteViewsService {
  @Override public RemoteViewsFactory onGetViewFactory(Intent i) { return new Factory(getApplicationContext()); }

  static class Factory implements RemoteViewsService.RemoteViewsFactory {
    final Context c; List<TourSync.Ev> items = new ArrayList<TourSync.Ev>();
    Factory(Context c) { this.c = c; }
    public void onCreate() { }
    public void onDataSetChanged() { try { items = TourSync.cards(c); } catch (Exception e) { items = new ArrayList<TourSync.Ev>(); } }
    public void onDestroy() { }
    public int getCount() { return items.size(); }
    public RemoteViews getLoadingView() { return null; }
    public int getViewTypeCount() { return 1; }
    public long getItemId(int i) { return i; }
    public boolean hasStableIds() { return false; }

    static Intent fill(String act, String val) { Intent f = new Intent(); f.putExtra("act", act); if (val != null) f.putExtra("val", val); return f; }

    public RemoteViews getViewAt(int i) {
      RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.tour_item);
      try {
        TourSync.Ev e = items.get(i);
        long now = System.currentTimeMillis();
        int base = TourSync.typeColor(e.type);
        int col = 0xFF000000 | ((int) (((base >> 16) & 255) * 0.72) << 16) | ((int) (((base >> 8) & 255) * 0.72) << 8) | (int) ((base & 255) * 0.72);
        double lum = (0.299 * ((col >> 16) & 255) + 0.587 * ((col >> 8) & 255) + 0.114 * (col & 255)) / 255.0;
        int txt = lum > 0.45 ? 0xFF3A2E00 : 0xFFFFFFFF;
        rv.setInt(R.id.iroot, "setBackgroundResource", e.now ? R.drawable.ring_now : R.drawable.ring_next);
        rv.setInt(R.id.ihead, "setBackgroundColor", col);
        rv.setTextViewText(R.id.it1, e.st.isEmpty() ? "All day" : TourSync.clock(e.start));
        rv.setTextViewText(R.id.it2, e.en.isEmpty() ? "" : "– " + TourSync.clock(e.end));
        rv.setTextViewText(R.id.itype, TourSync.typeName(e.type));
        rv.setTextColor(R.id.it1, txt); rv.setTextColor(R.id.it2, txt); rv.setTextColor(R.id.itype, txt);
        rv.setTextViewText(R.id.istate, e.now ? "ON" : "UPCOMING");
        rv.setTextColor(R.id.istate, col);
        rv.setViewVisibility(R.id.itoday, i > 0 ? View.VISIBLE : View.GONE);
        rv.setOnClickFillInIntent(R.id.itoday, fill("today", null));
        int tile = c.getResources().getIdentifier(TourSync.tileName(e.type), "drawable", c.getPackageName());
        if (tile != 0) rv.setImageViewResource(R.id.ibg, tile);
        rv.setTextViewText(R.id.ititle, e.title.isEmpty() ? TourSync.typeName(e.type) : e.title);
        if (e.yajman.isEmpty()) rv.setViewVisibility(R.id.iy, View.GONE);
        else { rv.setViewVisibility(R.id.iy, View.VISIBLE); rv.setTextViewText(R.id.iy, "Yajman   " + e.yajman); }
        String place = e.place.isEmpty() ? "" : e.place + " · ";
        long target = e.now ? e.end : e.start, left = target - now;
        if (left > 0 && left < 48L * 3600000L) {
          rv.setTextViewText(R.id.isub, (e.now ? "" : TourSync.dayWord(e.start) + " · ") + place + (e.now ? "ends in" : "starts in"));
          rv.setViewVisibility(R.id.ichrono, View.VISIBLE);
          rv.setChronometerCountDown(R.id.ichrono, true);
          rv.setChronometer(R.id.ichrono, SystemClock.elapsedRealtime() + left, null, true);
        } else {
          rv.setTextViewText(R.id.isub, TourSync.dayWord(e.start) + " · " + place + "in " + TourSync.inWords(left));
          rv.setViewVisibility(R.id.ichrono, View.GONE);
        }
        if (e.now && e.end > e.start) {
          rv.setViewVisibility(R.id.iprog, View.VISIBLE);
          rv.setProgressBar(R.id.iprog, 100, (int) Math.min(100, Math.max(0, (now - e.start) * 100 / (e.end - e.start))), false);
        } else rv.setViewVisibility(R.id.iprog, View.GONE);
        boolean call = !e.phone.isEmpty(), wa = e.phone.replaceAll("\\D", "").length() >= 10;
        boolean pinType = "padramani".equals(e.type) || "vastu".equals(e.type) || "car".equals(e.type) || "outing".equals(e.type) || "rasotsav".equals(e.type) || "other".equals(e.type);
        boolean pin = pinType && !e.place.isEmpty();
        rv.setViewVisibility(R.id.ib1, call ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.ib2, wa ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.ib3, pin ? View.VISIBLE : View.GONE);
        if (call) rv.setOnClickFillInIntent(R.id.ib1, fill("tel", e.phone));
        if (wa) rv.setOnClickFillInIntent(R.id.ib2, fill("wa", e.phone.replaceAll("[^\\d]", "")));
        if (pin) rv.setOnClickFillInIntent(R.id.ib3, fill("map", e.place));
        rv.setOnClickFillInIntent(R.id.ibody, fill("open", e.id));
        rv.setOnClickFillInIntent(R.id.iroot, fill("open", e.id));
      } catch (Exception ex) { }
      return rv;
    }
  }
}
