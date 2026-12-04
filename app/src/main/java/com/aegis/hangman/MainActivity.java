package com.aegis.hangman;

import android.app.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.media.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
  static final int M = -1, W = -2;
  Store st; FrameLayout root; Game g; Handler h = new Handler(Looper.getMainLooper());
  GallowsView gv; WordView wv; TextView tvCat, tvInfo, tvCoins, tvLives; Button btnHint;
  HashMap<Character, Button> keys = new HashMap<>();
  boolean busy, mp, inMenu = true; ToneGenerator tg;
  Nearby nb; Runnable permCb;
  Runnable backAction; // where Back goes from the current screen; null = main menu (Back exits)
  String[] mpNames; int[] mpWrong; boolean[] mpAlive; int mpCur; String mpCat;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    st = new Store(this);
    try { tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 70); } catch (Exception e) { }
    root = new FrameLayout(this); root.setBackgroundColor(Ui.BG);
    root.setOnApplyWindowInsetsListener((v, i) -> {
      v.setPadding(0, i.getSystemWindowInsetTop(), 0, i.getSystemWindowInsetBottom()); return i;
    });
    setContentView(root);
    getWindow().setStatusBarColor(Ui.BG); getWindow().setNavigationBarColor(Ui.BG);
    if (Build.VERSION.SDK_INT >= 33) {
      getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
          android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, () -> goBack());
    }
    showMenu();
  }

  @Override protected void onResume() {
    super.onResume();
    String d = st.dailyCheck();
    if (d != null) { if (inMenu) showMenu(); dialog("Daily reward", d); }
  }

  @Override protected void onDestroy() {
    super.onDestroy();
    if (nb != null) { nb.close(); nb = null; }
    if (tg != null) tg.release();
  }

  void goBack() { if (backAction == null) finish(); else backAction.run(); }

  @Override public void onBackPressed() { goBack(); }

  // ---------- helpers ----------
  int dp(int v) { return Ui.dp(this, v); }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
  void dialog(String t, String m) { new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK", null).show(); }
  void setScreen(View v) { root.removeAllViews(); root.addView(v, new FrameLayout.LayoutParams(M, M)); }
  LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
  LinearLayout.LayoutParams lp(int w, int hh, float wt, int m) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, hh, wt); p.setMargins(dp(m), dp(m), dp(m), dp(m)); return p;
  }
  Button addBtn(LinearLayout c, String s, int bg, int fg, View.OnClickListener l) {
    Button b = Ui.button(this, s, bg, fg); b.setOnClickListener(l); c.addView(b, lp(M, dp(54), 0, 5)); return b;
  }
  LinearLayout row(String a, String b) {
    LinearLayout r = new LinearLayout(this); r.setBackground(Ui.box(Ui.CARD, 12, this)); r.setPadding(dp(14), dp(10), dp(14), dp(10));
    TextView l = Ui.text(this, a, 15, Ui.TEXT, false), v = Ui.text(this, b, 15, Ui.ACCENT, true);
    r.addView(l, new LinearLayout.LayoutParams(0, W, 1f)); r.addView(v); return r;
  }
  /** A sub-screen. Back goes to the main menu unless the caller sets backAction afterwards. */
  LinearLayout page(String title) {
    inMenu = false; backAction = this::showMenu;
    LinearLayout c = col(); c.setPadding(dp(16), dp(8), dp(16), dp(24));
    TextView back = Ui.text(this, "‹  " + title, 22, Ui.ACCENT, true);
    back.setPadding(0, dp(12), 0, dp(12)); back.setOnClickListener(v -> goBack());
    c.addView(back);
    ScrollView s = new ScrollView(this); s.addView(c); setScreen(s);
    return c;
  }
  void fx(int t) { // 0 right, 1 wrong, 2 win, 3 lose, 4 hint
    if (st.getb("sound", true) && tg != null) {
      int[] tone = {ToneGenerator.TONE_PROP_BEEP, ToneGenerator.TONE_PROP_NACK, ToneGenerator.TONE_PROP_ACK,
          ToneGenerator.TONE_SUP_ERROR, ToneGenerator.TONE_PROP_PROMPT};
      tg.startTone(tone[t], 120);
    }
    if ((t == 1 || t == 3) && st.getb("vib", true)) {
      Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
      if (v != null) v.vibrate(t == 3 ? 250 : 40);
    }
  }

  // ---------- permissions ----------
  void ask(String[] ps, Runnable ok) {
    if (Build.VERSION.SDK_INT < 23) { ok.run(); return; }
    ArrayList<String> need = new ArrayList<>();
    for (String p : ps) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
    if (need.isEmpty()) { ok.run(); return; }
    permCb = ok; requestPermissions(need.toArray(new String[0]), 77);
  }

  @Override public void onRequestPermissionsResult(int rc, String[] ps, int[] rs) {
    if (rc != 77) return;
    boolean all = rs.length > 0;
    for (int r : rs) if (r != PackageManager.PERMISSION_GRANTED) all = false;
    Runnable cb = permCb; permCb = null;
    if (all && cb != null) cb.run(); else toast("Permission needed for Bluetooth multiplayer");
  }

  // ---------- menu ----------
  Game loadSaved() { String s = st.session(); return s == null ? null : Game.fromJson(s); }

  void showMenu() {
    if (nb != null) { nb.close(); nb = null; }
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    inMenu = true; busy = false; mp = false; backAction = null;
    LinearLayout c = col(); c.setPadding(dp(24), dp(4), dp(24), dp(20)); c.setGravity(Gravity.CENTER_HORIZONTAL);
    GallowsView logo = Intro.logo(this);
    c.addView(logo, new LinearLayout.LayoutParams(M, dp(190)));
    TextView t = Ui.text(this, "HANGMAN", 36, Ui.ACCENT, true); t.setLetterSpacing(0.15f); c.addView(t);
    TextView info = Ui.text(this, "Lv " + st.level() + "    🪙 " + st.coins() + "    🔥 " + st.geti("streak", 0), 16, Ui.TEXT, true);
    info.setPadding(0, dp(8), 0, dp(4)); c.addView(info);
    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    pb.setMax(st.levelSize()); pb.setProgress(st.xp() - st.levelFloor());
    pb.setProgressTintList(ColorStateList.valueOf(Ui.ACCENT));
    c.addView(pb, lp(M, dp(10), 0, 6));
    Game saved = loadSaved();
    if (saved != null)
      addBtn(c, "▶  Continue  (" + saved.solved + " solved · " + saved.score + " pts)", Ui.ACCENT, Ui.BG, v -> startGame(true));
    addBtn(c, "New Game", saved == null ? Ui.ACCENT : Ui.CARD, saved == null ? Ui.BG : Ui.TEXT, v -> newGame());
    addBtn(c, "👥  Multiplayer", Ui.CARD, Ui.TEXT, v -> { nb = new Nearby(this); nb.modes(); });
    addBtn(c, "📊  Stats & History", Ui.CARD, Ui.TEXT, v -> showStats());
    addBtn(c, "🎯  Missions & Achievements", Ui.CARD, Ui.TEXT, v -> showAch());
    addBtn(c, "📖  How to Play", Ui.CARD, Ui.TEXT, v -> new Guide(this));
    addBtn(c, "⚙  Settings", Ui.CARD, Ui.TEXT, v -> showSettings());
    ScrollView s = new ScrollView(this); s.addView(c); setScreen(s);
  }

  // ---------- solo ----------
  void newGame() {
    if (loadSaved() != null)
      new AlertDialog.Builder(this).setTitle("Start a new game?").setMessage("Your unfinished game will be discarded.")
          .setPositiveButton("Discard", (d, w) -> { st.clearSession(); startGame(false); })
          .setNegativeButton("Cancel", null).show();
    else startGame(false);
  }

  void startGame(boolean cont) {
    Game s = loadSaved();
    g = (cont && s != null) ? s : Game.fresh(st.geti("diff", 1));
    if (g.won()) g.next(null);
    st.saveSession(g.toJson());
    mp = false; buildGame(); refresh(false);
    if (g.lost()) onLose();
  }

  void buildGame() {
    inMenu = false; busy = false; keys.clear(); backAction = this::showMenu;
    LinearLayout c = col(); c.setPadding(dp(10), dp(6), dp(10), dp(10));
    LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
    TextView back = Ui.text(this, "‹", 30, Ui.ACCENT, true); back.setPadding(dp(8), 0, dp(16), 0);
    back.setOnClickListener(v -> goBack());
    tvCat = Ui.text(this, "", 16, Ui.TEXT, true); tvCat.setGravity(Gravity.CENTER);
    tvCat.setBackground(Ui.box(Ui.CARD, 16, this)); tvCat.setPadding(dp(14), dp(6), dp(14), dp(6));
    tvCoins = Ui.text(this, "", 16, Ui.ACCENT, true); tvCoins.setPadding(dp(12), 0, dp(4), 0);
    top.addView(back); top.addView(tvCat, new LinearLayout.LayoutParams(0, W, 1f)); top.addView(tvCoins);
    c.addView(top, new LinearLayout.LayoutParams(M, W));
    tvInfo = Ui.text(this, "", 14, Ui.DIM, true); tvInfo.setGravity(Gravity.CENTER); c.addView(tvInfo, lp(M, W, 0, 4));
    tvLives = Ui.text(this, "", 22, Ui.BAD, false); tvLives.setGravity(Gravity.CENTER); c.addView(tvLives, new LinearLayout.LayoutParams(M, W));
    gv = new GallowsView(this); c.addView(gv, new LinearLayout.LayoutParams(M, 0, 1f));
    wv = new WordView(this); c.addView(wv, new LinearLayout.LayoutParams(M, dp(110)));
    btnHint = Ui.button(this, "", Ui.CARD, Ui.ACCENT); btnHint.setOnClickListener(v -> onHint());
    c.addView(btnHint, lp(M, dp(44), 0, 4));
    if (mp) btnHint.setVisibility(View.GONE);
    String[] rows = {"QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};
    for (String r : rows) {
      LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER);
      float pad = (10 - r.length()) / 2f;
      if (pad > 0) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, pad));
      for (char ch : r.toCharArray()) {
        final char k = ch;
        Button b = Ui.button(this, "" + ch, Ui.KEY, Ui.TEXT); b.setTextSize(17); b.setPadding(0, 0, 0, 0);
        b.setOnClickListener(v -> {
          if (nb != null && nb.mp != null) nb.key(k);
          else if (mp) mpKey(k);
          else onKey(k);
        });
        keys.put(ch, b); row.addView(b, lp(0, dp(48), 1f, 2));
      }
      if (pad > 0) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, pad));
      c.addView(row, new LinearLayout.LayoutParams(M, W));
    }
    setScreen(c);
  }

  void refresh(boolean anim) {
    boolean won = g.won(), lost = g.lost();
    gv.set(g.stage(), won, lost, anim);
    wv.set(g.word, g.guessed, lost);
    tvCat.setText(g.cat);
    tvCoins.setText("🪙 " + st.coins());
    StringBuilder hearts = new StringBuilder();
    for (int i = 0; i < g.maxWrong; i++) hearts.append(i < g.maxWrong - g.wrong ? "♥ " : "♡ ");
    tvLives.setText(hearts.toString().trim());
    if (mp) {
      StringBuilder sb = new StringBuilder("🎯 " + mpNames[mpCur] + "'s turn\n");
      for (int i = 0; i < mpNames.length; i++)
        sb.append(mpNames[i]).append(mpAlive[i] ? " ♥" + (Game.MAX_WRONG - mpWrong[i]) : " ✖").append(i < mpNames.length - 1 ? "   " : "");
      tvInfo.setText(sb);
    } else {
      tvInfo.setText("Score " + g.score + "  ·  Words " + g.solved + "  ·  " + Game.DN[g.diff]);
      btnHint.setText(g.freeLeft > 0 ? "💡 Hint  (" + g.freeLeft + " free)" : "💡 Hint  ·  " + Game.HINT_COST + " 🪙");
    }
    for (Map.Entry<Character, Button> e : keys.entrySet()) {
      char ch = e.getKey(); Button b = e.getValue(); boolean used = g.guessed.contains(ch);
      b.setEnabled(!used);
      b.setBackground(Ui.box(!used ? Ui.KEY : (g.word.indexOf(ch) >= 0 ? Ui.GOOD : Ui.BAD), 10, this));
      b.setTextColor(used ? Ui.BG : Ui.TEXT);
    }
  }

  void onKey(char c) {
    if (busy) return;
    int r = g.guess(c);
    if (r == 0) return;
    fx(r == 1 ? 0 : 1);
    afterAction();
  }

  void afterAction() {
    st.saveSession(g.toJson());
    refresh(true);
    if (g.won()) onWin(); else if (g.lost()) onLose();
  }

  void onHint() {
    if (busy || g.won() || g.lost()) return;
    if (g.freeLeft > 0) useHint(false);
    else if (st.coins() < Game.HINT_COST) toast("Not enough coins. Solve words to earn more.");
    else new AlertDialog.Builder(this).setTitle("Buy a hint?")
        .setMessage("Costs " + Game.HINT_COST + " coins. You have " + st.coins() + ".")
        .setPositiveButton("Buy", (d, w) -> useHint(true)).setNegativeButton("Cancel", null).show();
  }

  void useHint(boolean paid) {
    if (g.hint() == 0) return;
    if (paid) st.addCoins(-Game.HINT_COST);
    fx(4); afterAction();
  }

  void onWin() {
    busy = true;
    int pts = g.roundScore(), co = g.roundCoins(); boolean fl = g.flawless();
    g.score += pts; g.solved++;
    st.addCoins(co); st.addXp(pts / 2);
    st.inc("solved", 1); st.inc("totalScore", pts); st.inc("m_solved", 1);
    if (fl) { st.inc("flawlessTotal", 1); st.inc("m_flawless", 1); }
    st.best("bestRun", g.solved); st.best("m_run", g.solved); st.best("bestScore", g.score);
    st.saveSession(g.toJson());
    fx(2); toast("+" + pts + " pts   +" + co + " 🪙");
    for (String s : st.checkRewards()) toast(s);
    tvCoins.setText("🪙 " + st.coins());
    final Game gg = g;
    h.postDelayed(() -> {
      if (gg != g || inMenu || mp) return;
      g.next(null); st.saveSession(g.toJson()); busy = false; refresh(false);
    }, 1700);
  }

  void onLose() {
    busy = true; fx(3);
    AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle("Game over").setCancelable(false)
        .setMessage("The word was " + g.word + "\nScore: " + g.score + "  ·  Words solved: " + g.solved);
    if (st.coins() >= Game.REVIVE_COST)
      b.setPositiveButton("Revive · " + Game.REVIVE_COST + " 🪙", (d, w) -> {
        st.addCoins(-Game.REVIVE_COST); g.revive(); st.saveSession(g.toJson()); busy = false; refresh(false);
      });
    b.setNeutralButton("New Game", (d, w) -> { endRun(); startGame(false); });
    b.setNegativeButton("Menu", (d, w) -> { endRun(); showMenu(); });
    b.show();
  }

  void endRun() {
    st.inc("runs", 1);
    try {
      JSONObject o = new JSONObject();
      o.put("t", "solo"); o.put("score", g.score); o.put("solved", g.solved); o.put("word", g.word); o.put("d", System.currentTimeMillis());
      st.addHistory(o);
    } catch (JSONException e) { }
    st.clearSession();
  }

  // ---------- pass and play (one phone) ----------
  void showMpSetup() {
    LinearLayout c = page("Pass and Play");
    backAction = () -> { if (nb == null) nb = new Nearby(this); nb.modes(); };
    TextView d = Ui.text(this, "One phone, passed around. Everyone gets the same word. Each player has 6 lives: solve the word to win, or be the last one standing. The host picks only the category; the game picks the rest.", 14, Ui.DIM, false);
    c.addView(d);
    final EditText[] et = new EditText[4];
    for (int i = 0; i < 4; i++) {
      et[i] = new EditText(this); et[i].setSingleLine(true);
      et[i].setHint("Player " + (i + 1) + (i > 1 ? " (optional)" : "")); et[i].setHintTextColor(Ui.DIM); et[i].setTextColor(Ui.TEXT);
      et[i].setBackground(Ui.box(Ui.CARD, 12, this)); et[i].setPadding(dp(14), dp(10), dp(14), dp(10));
      if (i == 0) et[i].setText(st.name());
      c.addView(et[i], lp(M, W, 0, 4));
    }
    c.addView(Ui.text(this, "Host: choose a category", 16, Ui.ACCENT, true));
    for (String cat : Content.categories())
      addBtn(c, cat, Ui.CARD, Ui.TEXT, v -> {
        ArrayList<String> n = new ArrayList<>();
        for (EditText e : et) { String s = e.getText().toString().trim(); if (!s.isEmpty()) n.add(s); }
        if (n.size() < 2) { toast("Enter at least 2 players"); return; }
        startMp(cat, n);
      });
  }

  void startMp(String cat, List<String> names) {
    mp = true; mpCat = cat; mpNames = names.toArray(new String[0]);
    int n = mpNames.length; mpWrong = new int[n]; mpAlive = new boolean[n]; Arrays.fill(mpAlive, true); mpCur = 0;
    g = new Game(); g.next(cat); g.wrong = 0;
    buildGame(); refresh(false);
    backAction = this::showMpSetup;
  }

  int aliveCount() { int n = 0; for (boolean a : mpAlive) if (a) n++; return n; }
  int firstAlive() { for (int i = 0; i < mpAlive.length; i++) if (mpAlive[i]) return i; return 0; }
  int nextAlive(int i) { int n = mpAlive.length; do { i = (i + 1) % n; } while (!mpAlive[i]); return i; }

  void mpKey(char c) {
    if (busy) return;
    g.wrong = mpWrong[mpCur];
    int r = g.guess(c);
    if (r == 0) return;
    mpWrong[mpCur] = g.wrong;
    fx(r == 1 ? 0 : 1);
    refresh(true);
    if (g.won()) { mpEnd(mpCur, "solved the word!"); return; }
    if (r == 1) return; // a right letter keeps the turn
    if (mpWrong[mpCur] >= Game.MAX_WRONG) {
      mpAlive[mpCur] = false;
      if (aliveCount() == 1) { busy = true; h.postDelayed(() -> mpEnd(firstAlive(), "is the last one standing!"), 800); return; }
    }
    busy = true;
    final Game gg = g;
    h.postDelayed(() -> {
      if (g != gg || !mp) return;
      mpCur = nextAlive(mpCur); g.wrong = mpWrong[mpCur]; busy = false; refresh(false);
      toast(mpNames[mpCur] + "'s turn");
    }, 800);
  }

  void mpEnd(int w, String why) {
    busy = true; fx(2);
    wv.set(g.word, g.guessed, true);
    st.inc("mpPlayed", 1); if (w == 0) st.inc("mpWon", 1);
    try {
      JSONObject o = new JSONObject();
      o.put("t", "local"); o.put("p", new JSONArray(Arrays.asList(mpNames))); o.put("w", mpNames[w]);
      o.put("word", g.word); o.put("cat", g.cat); o.put("d", System.currentTimeMillis());
      st.addHistory(o);
    } catch (JSONException e) { }
    new AlertDialog.Builder(this).setTitle("🏆 " + mpNames[w] + " wins").setCancelable(false)
        .setMessage(mpNames[w] + " " + why + "\nThe word was " + g.word)
        .setPositiveButton("Rematch", (d, x) -> startMp(mpCat, Arrays.asList(mpNames)))
        .setNegativeButton("Menu", (d, x) -> showMenu()).show();
  }

  // ---------- stats, missions, settings ----------
  void showStats() {
    LinearLayout c = page("Stats");
    String[][] rows = {
        {"Level", "" + st.level()}, {"Coins", "" + st.coins()}, {"Words solved", "" + st.geti("solved", 0)},
        {"Runs played", "" + st.geti("runs", 0)}, {"Best run score", "" + st.geti("bestScore", 0)},
        {"Best run (words)", "" + st.geti("bestRun", 0)}, {"Flawless words", "" + st.geti("flawlessTotal", 0)},
        {"Total score", "" + st.geti("totalScore", 0)}, {"Streak / best", st.geti("streak", 0) + " / " + st.geti("bestStreak", 0)},
        {"Multiplayer matches (won)", st.geti("mpPlayed", 0) + " (" + st.geti("mpWon", 0) + ")"}};
    for (String[] r : rows) c.addView(row(r[0], r[1]), lp(M, W, 0, 3));
    TextView hh = Ui.text(this, "History", 18, Ui.ACCENT, true); hh.setPadding(0, dp(14), 0, dp(4)); c.addView(hh);
    JSONArray a = st.history(); SimpleDateFormat f = new SimpleDateFormat("d MMM, HH:mm", Locale.getDefault());
    if (a.length() == 0) c.addView(Ui.text(this, "No games yet.", 14, Ui.DIM, false));
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.optJSONObject(i); if (o == null) continue;
      String when = f.format(new Date(o.optLong("d")));
      String txt;
      if ("solo".equals(o.optString("t"))) txt = "Solo run · " + o.optInt("solved") + " words";
      else {
        JSONArray p = o.optJSONArray("p"); StringBuilder sb = new StringBuilder();
        for (int j = 0; p != null && j < p.length(); j++) sb.append(j > 0 ? " vs " : "").append(p.optString(j));
        txt = sb + "\n🏆 " + o.optString("w") + " · " + o.optString("word");
      }
      String val = "solo".equals(o.optString("t")) ? o.optInt("score") + " pts" : "";
      LinearLayout r = row(txt, val);
      TextView dt = Ui.text(this, when, 12, Ui.DIM, false); dt.setPadding(dp(4), 0, 0, 0);
      c.addView(r, lp(M, W, 0, 3)); c.addView(dt);
    }
    TextView n = Ui.text(this, "Saved on this device only. Cloud backup needs an account.", 12, Ui.DIM, false);
    n.setPadding(0, dp(12), 0, 0); c.addView(n);
  }

  void showAch() {
    LinearLayout c = page("Missions");
    c.addView(Ui.text(this, "Daily missions", 18, Ui.ACCENT, true));
    for (int i = 0; i < 3; i++) {
      boolean done = (st.geti("m_done", 0) & (1 << i)) != 0;
      c.addView(row((done ? "✅ " : "") + Store.MN[i] + "  (+" + Store.MR[i] + " 🪙)",
          Math.min(st.mval(i), Store.MG[i]) + "/" + Store.MG[i]), lp(M, W, 0, 3));
    }
    TextView t = Ui.text(this, "Achievements", 18, Ui.ACCENT, true); t.setPadding(0, dp(14), 0, dp(4)); c.addView(t);
    for (int i = 0; i < Store.AK.length; i++)
      c.addView(row((st.has(i) ? "🏆 " : "🔒 ") + Store.AN[i], "+25 🪙"), lp(M, W, 0, 3));
  }

  Switch sw(String label, String key) {
    Switch s = new Switch(this); s.setText(label); s.setTextColor(Ui.TEXT); s.setTextSize(17);
    s.setChecked(st.getb(key, true)); s.setPadding(0, dp(10), 0, dp(10));
    s.setOnCheckedChangeListener((b, on) -> st.putb(key, on));
    return s;
  }

  void showSettings() {
    LinearLayout c = page("Settings");
    c.addView(sw("Sound effects", "sound")); c.addView(sw("Vibration", "vib"));

    TextView dt = Ui.text(this, "Difficulty", 16, Ui.TEXT, true);
    dt.setPadding(0, dp(12), 0, dp(4)); c.addView(dt);
    final Button[] db = new Button[4];
    final TextView desc = Ui.text(this, "", 13, Ui.DIM, false);
    final Runnable paint = () -> {
      int d = st.geti("diff", 1);
      for (int i = 0; i < 4; i++) {
        db[i].setBackground(Ui.box(i == d ? Ui.ACCENT : Ui.CARD, 12, this));
        db[i].setTextColor(i == d ? Ui.BG : Ui.TEXT);
      }
      desc.setText(Game.describe(d));
    };
    LinearLayout dr = new LinearLayout(this);
    for (int i = 0; i < 4; i++) {
      final int k = i;
      db[i] = Ui.button(this, Game.DN[i], Ui.CARD, Ui.TEXT); db[i].setTextSize(13);
      db[i].setOnClickListener(v -> { st.puti("diff", k); paint.run(); });
      dr.addView(db[i], lp(0, dp(44), 1f, 2));
    }
    c.addView(dr, new LinearLayout.LayoutParams(M, W));
    desc.setPadding(dp(4), dp(6), 0, dp(2)); c.addView(desc);
    c.addView(Ui.text(this, "Applies to new games. Multiplayer is always Medium.", 12, Ui.DIM, false));
    paint.run();

    TextView t = Ui.text(this, "Player name", 16, Ui.TEXT, true); t.setPadding(0, dp(12), 0, dp(4)); c.addView(t);
    final EditText n = new EditText(this); n.setSingleLine(true); n.setText(st.name()); n.setTextColor(Ui.TEXT);
    n.setBackground(Ui.box(Ui.CARD, 12, this)); n.setPadding(dp(14), dp(10), dp(14), dp(10));
    c.addView(n, lp(M, W, 0, 4));
    addBtn(c, "Save name", Ui.CARD, Ui.TEXT, v -> {
      String s = n.getText().toString().trim();
      if (!s.isEmpty()) { st.setName(s); toast("Saved"); }
    });
    addBtn(c, "Reset all progress", Ui.BAD, Ui.TEXT, v ->
        new AlertDialog.Builder(this).setTitle("Reset everything?").setMessage("Coins, stats, history and saved game will be erased.")
            .setPositiveButton("Reset", (d, w) -> { st.reset(); showMenu(); })
            .setNegativeButton("Cancel", null).show());
  }
}


################################################################################
  END OF FILE - 21 files
################################################################################
