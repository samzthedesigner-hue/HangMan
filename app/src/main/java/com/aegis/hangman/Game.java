package com.aegis.hangman;

import org.json.*;
import java.util.*;

public class Game {
  public static final int MAX_WRONG = 6, HINT_COST = 20, REVIVE_COST = 40;
  public static final String[] DN = {"Easy", "Medium", "Hard", "Expert"};
  public static final String[] KIND = {"everyday words", "a mix of words", "tougher words", "rare and long words"};
  public static final int[] LIVES = {6, 6, 5, 4}, FREE = {3, 2, 1, 0};
  public static final float[] MULT = {1f, 1.5f, 2f, 3f};

  public String cat = "", sub = "", word = "";
  public LinkedHashSet<Character> guessed = new LinkedHashSet<>();
  public int wrong, hintsUsed, score, solved, diff = 1, maxWrong = MAX_WRONG, freeLeft = FREE[1];

  public static Game fresh(int diff) { Game g = new Game(); g.setDiff(diff); g.next(null); return g; }

  public void setDiff(int d) {
    diff = Math.max(0, Math.min(3, d)); maxWrong = LIVES[diff]; freeLeft = FREE[diff];
  }

  public static String describe(int d) {
    String m = MULT[d] == (int) MULT[d] ? "" + (int) MULT[d] : "" + MULT[d];
    return DN[d] + ": " + KIND[d] + "\n" + LIVES[d] + " lives · " + FREE[d] + " free hints · rewards x" + m;
  }

  public void next(String forcedCat) {
    String prev = word;
    String[] w = Content.pick(forcedCat, diff);
    for (int i = 0; i < 5 && w[2].equals(prev); i++) w = Content.pick(forcedCat, diff);
    cat = w[0]; sub = w[1]; word = w[2];
    guessed.clear(); wrong = 0; hintsUsed = 0;
  }

  int letters() { int n = 0; for (char c : word.toCharArray()) if (Character.isLetter(c)) n++; return n; }
  public boolean flawless() { return wrong == 0 && hintsUsed == 0; }

  public int roundScore() {
    int base = Math.max(10, letters() * 10 + (maxWrong - wrong) * 5 - hintsUsed * 5);
    return Math.round(base * MULT[diff]);
  }
  public int roundCoins() { return Math.round((5 + letters() / 3 + (flawless() ? 5 : 0)) * MULT[diff]); }

  /** Gallows drawing stage (0..6), scaled when a difficulty has fewer lives. */
  public int stage() {
    return maxWrong == MAX_WRONG ? wrong : (int) Math.ceil(wrong * (double) MAX_WRONG / maxWrong);
  }

  public boolean won() {
    for (char c : word.toCharArray()) if (Character.isLetter(c) && !guessed.contains(c)) return false;
    return true;
  }
  public boolean lost() { return wrong >= maxWrong; }

  /** 0 = already guessed, 1 = correct, 2 = wrong */
  public int guess(char c) {
    c = Character.toUpperCase(c);
    if (guessed.contains(c)) return 0;
    guessed.add(c);
    if (word.indexOf(c) >= 0) return 1;
    wrong++;
    return 2;
  }

  /** Reveals one random unguessed letter. Returns 0 if none left. Never costs a life. */
  public char hint() {
    ArrayList<Character> r = new ArrayList<>();
    for (char c : word.toCharArray()) if (Character.isLetter(c) && !guessed.contains(c) && !r.contains(c)) r.add(c);
    if (r.isEmpty()) return 0;
    char h = r.get(Content.R.nextInt(r.size()));
    guessed.add(h); hintsUsed++;
    if (freeLeft > 0) freeLeft--;
    return h;
  }

  public void revive() { wrong = Math.max(0, maxWrong - 3); }

  public String toJson() {
    try {
      JSONObject o = new JSONObject();
      o.put("v", Content.VERSION); o.put("cat", cat); o.put("sub", sub); o.put("word", word);
      StringBuilder sb = new StringBuilder(); for (char c : guessed) sb.append(c);
      o.put("g", sb.toString()); o.put("wrong", wrong); o.put("hu", hintsUsed);
      o.put("free", freeLeft); o.put("score", score); o.put("solved", solved);
      o.put("diff", diff); o.put("max", maxWrong);
      return o.toString();
    } catch (JSONException e) { return null; }
  }

  public static Game fromJson(String s) {
    try {
      JSONObject o = new JSONObject(s);
      if (o.getInt("v") != Content.VERSION) return null;
      Game g = new Game();
      g.cat = o.getString("cat"); g.sub = o.getString("sub"); g.word = o.getString("word");
      for (char c : o.getString("g").toCharArray()) g.guessed.add(c);
      g.wrong = o.getInt("wrong"); g.hintsUsed = o.getInt("hu"); g.freeLeft = o.getInt("free");
      g.score = o.getInt("score"); g.solved = o.getInt("solved");
      g.diff = o.optInt("diff", 1); g.maxWrong = o.optInt("max", MAX_WRONG);
      return g;
    } catch (Exception e) { return null; }
  }
}
