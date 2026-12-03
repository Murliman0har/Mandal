package com.saints.tour;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

public class Speak {
  public static void say(final Context c, final String text, final Runnable started, final Runnable done) {
    final Context app = c.getApplicationContext();
    final boolean[] fin = { false };
    final Handler hd = new Handler(Looper.getMainLooper());
    final TextToSpeech[] t = new TextToSpeech[1];
    final Runnable end = new Runnable() { public void run() {
      if (fin[0]) return; fin[0] = true;
      try { if (t[0] != null) t[0].shutdown(); } catch (Exception e) { }
      if (started != null) started.run();
      if (done != null) done.run();
    }};
    hd.post(new Runnable() { public void run() {
      try {
        t[0] = new TextToSpeech(app, new TextToSpeech.OnInitListener() { public void onInit(int st) {
          if (st != TextToSpeech.SUCCESS) { end.run(); return; }
          try {
            boolean gu = false;
            for (int i = 0; i < text.length(); i++) { char ch = text.charAt(i); if (ch >= 0x0A80 && ch <= 0x0AFF) { gu = true; break; } }
            int r = t[0].setLanguage(gu ? new Locale("gu", "IN") : Locale.getDefault());
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) t[0].setLanguage(Locale.ENGLISH);
            t[0].setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            t[0].setOnUtteranceProgressListener(new UtteranceProgressListener() {
              public void onStart(String id) { if (started != null) hd.post(started); }
              public void onDone(String id) { hd.post(end); }
              public void onError(String id) { hd.post(end); }
            });
            t[0].speak(text, TextToSpeech.QUEUE_FLUSH, null, "tour");
          } catch (Exception e) { end.run(); }
        }});
      } catch (Exception e) { end.run(); }
      hd.postDelayed(end, 25000);
    }});
  }

  static java.io.File vfile(Context c, String text) {
    java.io.File d = new java.io.File(c.getFilesDir(), "voice"); d.mkdirs();
    return new java.io.File(d, Integer.toHexString(text.hashCode()) + "_" + text.length() + ".wav");
  }
  public static int ready(Context c) {
    java.io.File[] f = new java.io.File(c.getFilesDir(), "voice").listFiles(); return f == null ? 0 : f.length;
  }
  // Make the voice files ahead of time so every phone plays at the very same moment.
  public static void prepare(final Context c, final java.util.List<String> texts) {
    final Context app = c.getApplicationContext();
    final java.util.ArrayList<String> todo = new java.util.ArrayList<String>();
    java.util.HashSet<String> keep = new java.util.HashSet<String>();
    for (String t : texts) { if (t == null || t.isEmpty()) continue; java.io.File f = vfile(app, t); keep.add(f.getName()); if (!f.exists() && !todo.contains(t)) todo.add(t); }
    java.io.File[] all = new java.io.File(app.getFilesDir(), "voice").listFiles();
    if (all != null) for (java.io.File f : all) if (!keep.contains(f.getName())) f.delete();
    if (todo.isEmpty()) return;
    final Handler hd = new Handler(Looper.getMainLooper());
    hd.post(new Runnable() { public void run() {
      final TextToSpeech[] t = new TextToSpeech[1];
      final int[] idx = { 0 };
      final Runnable[] next = new Runnable[1];
      next[0] = new Runnable() { public void run() {
        if (idx[0] >= todo.size()) { try { t[0].shutdown(); } catch (Exception e) { } return; }
        String text = todo.get(idx[0]++);
        try {
          boolean gu = false;
          for (int i = 0; i < text.length(); i++) { char ch = text.charAt(i); if (ch >= 0x0A80 && ch <= 0x0AFF) { gu = true; break; } }
          int r = t[0].setLanguage(gu ? new Locale("gu", "IN") : Locale.getDefault());
          if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) t[0].setLanguage(Locale.ENGLISH);
          java.io.File f = vfile(app, text), tmp = new java.io.File(f.getPath() + ".tmp");
          final java.io.File ff = f, ftmp = tmp;
          t[0].setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) { }
            public void onDone(String id) { if (ftmp.length() > 0) ftmp.renameTo(ff); else ftmp.delete(); hd.post(next[0]); }
            public void onError(String id) { ftmp.delete(); hd.post(next[0]); }
          });
          t[0].synthesizeToFile(text, null, tmp, "p" + idx[0]);
        } catch (Exception e) { hd.post(next[0]); }
      }};
      try {
        t[0] = new TextToSpeech(app, new TextToSpeech.OnInitListener() { public void onInit(int st) {
          if (st == TextToSpeech.SUCCESS) next[0].run(); else { try { t[0].shutdown(); } catch (Exception e) { } }
        }});
      } catch (Exception e) { }
    }});
  }
  // Play the ready-made voice at once; fall back to speaking live.
  public static void play(final Context c, final String text, final Runnable done) {
    java.io.File f = vfile(c, text);
    if (f.exists() && f.length() > 0) {
      try {
        final android.media.MediaPlayer mp = new android.media.MediaPlayer();
        mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
        mp.setDataSource(f.getPath());
        mp.setOnCompletionListener(new android.media.MediaPlayer.OnCompletionListener() { public void onCompletion(android.media.MediaPlayer m) { try { m.release(); } catch (Exception e) { } if (done != null) done.run(); } });
        mp.setOnErrorListener(new android.media.MediaPlayer.OnErrorListener() { public boolean onError(android.media.MediaPlayer m, int a, int b) { try { m.release(); } catch (Exception e) { } if (done != null) done.run(); return true; } });
        mp.prepare(); mp.start();
        return;
      } catch (Exception e) { }
    }
    say(c, text, null, done);
  }
}
