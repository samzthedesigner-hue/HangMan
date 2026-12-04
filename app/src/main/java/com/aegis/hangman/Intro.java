package com.aegis.hangman;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/** Draws the logo figure piece by piece the first time the menu opens after launch. */
public class Intro {
  static boolean played;

  public static GallowsView logo(Context c) {
    final GallowsView v = new GallowsView(c);
    if (played) { v.set(6, false, false, false); return v; }
    played = true;
    v.set(0, false, false, false);
    final Handler h = new Handler(Looper.getMainLooper());
    for (int i = 1; i <= 6; i++) {
      final int step = i;
      h.postDelayed(() -> v.set(step, false, false, true), 350 + i * 280L);
    }
    return v;
  }
}
