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
}
