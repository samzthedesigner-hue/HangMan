package com.aegis.hangman;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.TextView;

public class Ui {
  public static final int BG = 0xFF12122A, CARD = 0xFF1E1E44, KEY = 0xFF2C2C5E, ACCENT = 0xFFFFC857,
      GOOD = 0xFF3DDC97, BAD = 0xFFFF5A5F, TEXT = 0xFFF2F2F7, DIM = 0xFF9A9AC0;

  public static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

  public static GradientDrawable box(int color, float r, Context c) {
    GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(c, r)); return g;
  }

  public static TextView text(Context c, String s, float sp, int color, boolean bold) {
    TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
    if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
    return t;
  }

  public static Button button(Context c, String s, int bg, int fg) {
    Button b = new Button(c); b.setText(s); b.setAllCaps(false); b.setTextColor(fg); b.setTextSize(16);
    b.setTypeface(Typeface.DEFAULT_BOLD); b.setBackground(box(bg, 14, c)); b.setStateListAnimator(null);
    b.setMinWidth(0); b.setMinHeight(0); b.setMinimumWidth(0); b.setMinimumHeight(0);
    return b;
  }
}
