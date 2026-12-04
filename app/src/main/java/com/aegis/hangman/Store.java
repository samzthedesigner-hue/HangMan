package com.aegis.hangman;

import android.content.*;
import org.json.*;
import java.util.*;

public class Store {
  final SharedPreferences p;
  public Store(Context c) { p = c.getSharedPreferences("hangman", Context.MODE_PRIVATE); }

  public int geti(String k, int d) { return p.getInt(k, d); }
  public void puti(String k, int v) { p.edit().putInt(k, v).apply(); }
  public void inc(String k, int n) { puti(k, geti(k, 0) + n); }
  public void best(String k, int v) { if (v > geti(k, 0)) puti(k, v); }
  public boolean getb(String k, boolean d) { return p.getBoolean(k, d); }
  public void putb(String k, boolean v) { p.edit().putBoolean(k, v).apply(); }
  public String name() { return p.getString("name", "Player"); }
  public void setName(String n) { p.edit().putString("name", n).apply(); }
  public void reset() { p.edit().clear().apply(); }

  // Economy (local only until the server ledger exists)
  public int coins() { return geti("coins", 50); }
  public void addCoins(int n) { puti("coins", Math.max(0, coins() + n)); }
  public int xp() { return geti("xp", 0); }
  public void addXp(int n) { inc("xp", n); }
  public int level() { int l = 1, x = xp(); while (x >= 50 * l * (l + 1)) l++; return l; }
  public int levelFloor() { int l = level(); return 50 * (l - 1) * l; }
  public int levelSize() { return 100 * level(); }

  // Session
  public String session() { return p.getString("session", null); }
  public void saveSession(String s) { p.edit().putString("session", s).apply(); }
  public void clearSession() { p.edit().remove("session").apply(); }

  // History (newest first, max 100)
  public void addHistory(JSONObject o) {
    try {
      JSONArray old = new JSONArray(p.getString("history", "[]")), n = new JSONArray();
      n.put(o);
      for (int i = 0; i < old.length() && i < 99; i++) n.put(old.get(i));
      p.edit().putString("history", n.toString()).apply();
    } catch (JSONException e) { }
  }
  public JSONArray history() {
    try { return new JSONArray(p.getString("history", "[]")); } catch (JSONException e) { return new JSONArray(); }
  }

  // Daily streak: missing a day resets to 0, opening today makes it 1.
  public static long today() {
    long n = System.currentTimeMillis();
    return (n + TimeZone.getDefault().getOffset(n)) / 86400000L;
  }
  /** Returns reward text for a new day, or null if already claimed. */
  public String dailyCheck() {
    long t = today(), last = p.getLong("lastDay", -1);
    if (last >= t) return null;
    int s = (last == t - 1) ? geti("streak", 0) + 1 : 1;
    puti("streak", s); best("bestStreak", s);
    p.edit().putLong("lastDay", t).apply();
    puti("m_solved", 0); puti("m_flawless", 0); puti("m_run", 0); puti("m_done", 0);
    int c = 10 + 2 * Math.min(s, 10);
    int[] ms = {7, 14, 30, 60, 100}, mc = {50, 100, 250, 500, 1000};
    for (int i = 0; i < ms.length; i++) if (s == ms[i]) c += mc[i];
    addCoins(c);
    return "🔥 " + s + "-day streak!\n+" + c + " coins";
  }

  // Daily missions
  public static final String[] MN = {"Solve 5 words", "Win a word with no mistakes or hints", "Solve 3 words in a row"};
  public static final int[] MG = {5, 1, 3}, MR = {20, 15, 25};
  public int mval(int i) { return geti(i == 0 ? "m_solved" : i == 1 ? "m_flawless" : "m_run", 0); }

  // Achievements
  public static final String[] AK = {"first", "ten", "fifty", "flaw", "run5", "str7", "lvl5", "rich"};
  public static final String[] AN = {"First Word", "10 Words", "50 Words", "Flawless Word", "5 in a Row", "7-Day Streak", "Level 5", "Saver (500 coins)"};
  public boolean has(int i) { return p.getString("ach", "").contains(AK[i] + ","); }
  boolean aok(int i) {
    switch (i) {
      case 0: return geti("solved", 0) >= 1;
      case 1: return geti("solved", 0) >= 10;
      case 2: return geti("solved", 0) >= 50;
      case 3: return geti("flawlessTotal", 0) >= 1;
      case 4: return geti("bestRun", 0) >= 5;
      case 5: return geti("bestStreak", 0) >= 7;
      case 6: return level() >= 5;
      default: return coins() >= 500;
    }
  }

  /** Awards newly completed missions/achievements and returns messages to show. */
  public List<String> checkRewards() {
    List<String> out = new ArrayList<>();
    int done = geti("m_done", 0);
    for (int i = 0; i < 3; i++)
      if ((done & (1 << i)) == 0 && mval(i) >= MG[i]) {
        done |= 1 << i; addCoins(MR[i]); out.add("Mission done: " + MN[i] + "  +" + MR[i] + " 🪙");
      }
    puti("m_done", done);
    String have = p.getString("ach", "");
    for (int i = 0; i < AK.length; i++)
      if (!have.contains(AK[i] + ",") && aok(i)) {
        have += AK[i] + ","; addCoins(25); out.add("🏆 " + AN[i] + "  +25 🪙");
      }
    p.edit().putString("ach", have).apply();
    return out;
  }
}
