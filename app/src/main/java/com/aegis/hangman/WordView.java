package com.aegis.hangman;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

public class WordView extends View {
  String word = ""; Set<Character> guessed = new HashSet<>(); boolean reveal;
  final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), tx = new Paint(Paint.ANTI_ALIAS_FLAG);
  final RectF rf = new RectF();

  public WordView(Context c) {
    super(c); tx.setTextAlign(Paint.Align.CENTER); tx.setTypeface(Typeface.DEFAULT_BOLD);
  }

  /** In a masked word (network games) '_' marks a hidden letter. */
  public void set(String w, Set<Character> g, boolean reveal) {
    word = w == null ? "" : w; guessed = g; this.reveal = reveal; invalidate();
  }

  ArrayList<String> wrap(String[] tk, float s, float g, float W) {
    ArrayList<String> rows = new ArrayList<>(); String cur = "";
    for (String t : tk) {
      if (t.length() * (s + g) - g > W) return null;
      String cand = cur.isEmpty() ? t : cur + " " + t;
      if (cand.length() * (s + g) - g > W) { rows.add(cur); cur = t; } else cur = cand;
    }
    rows.add(cur);
    return rows;
  }

  @Override protected void onDraw(Canvas c) {
    float W = getWidth(), H = getHeight(), g = Ui.dp(getContext(), 4), min = Ui.dp(getContext(), 16);
    float s = Ui.dp(getContext(), 44);
    String[] tk = word.split(" ");
    ArrayList<String> rows = null;
    for (; s >= min; s -= Ui.dp(getContext(), 2)) {
      rows = wrap(tk, s, g, W);
      if (rows != null && rows.size() * (s + g) - g <= H) break;
    }
    if (s < min) { s = min; rows = wrap(tk, s, g, W); }
    if (rows == null) return;
    float y0 = (H - (rows.size() * (s + g) - g)) / 2f;
    tx.setTextSize(s * 0.65f);
    for (int r = 0; r < rows.size(); r++) {
      String row = rows.get(r);
      float x0 = (W - (row.length() * (s + g) - g)) / 2f, y = y0 + r * (s + g);
      for (int i = 0; i < row.length(); i++) {
        char ch = row.charAt(i);
        if (ch == ' ') continue;
        float x = x0 + i * (s + g);
        boolean got = ch != '_' && (!Character.isLetter(ch) || guessed.contains(ch)), shown = got || reveal;
        bg.setColor(shown ? 0xFF2F3A7A : Ui.KEY);
        rf.set(x, y, x + s, y + s);
        c.drawRoundRect(rf, s * 0.2f, s * 0.2f, bg);
        if (shown) {
          tx.setColor(got ? Ui.ACCENT : Ui.BAD);
          c.drawText("" + ch, x + s / 2, y + s / 2 - (tx.ascent() + tx.descent()) / 2, tx);
        }
      }
    }
  }
}
