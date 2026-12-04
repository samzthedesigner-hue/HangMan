package com.aegis.hangman;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.bluetooth.*;
import android.content.Intent;
import android.os.Build;
import android.view.WindowManager;
import android.widget.*;
import org.json.*;
import java.util.*;

@SuppressLint("MissingPermission")
public class Nearby implements Mp.Events {
  static final int M = -1, W = -2;
  final MainActivity a; Mp mp; Wifi wifi; Bt bt; boolean useBt, dead;
  String hostInfo = ""; int lastCur = -1, lastW = 0, lastGuessN = 0, gen = 0;

  public Nearby(MainActivity a) { this.a = a; }

  // ---------- menus ----------
  void modes() {
    LinearLayout c = a.page("Multiplayer");
    c.addView(Ui.text(a, "Play with friends nearby. No internet needed.", 14, Ui.DIM, false));
    a.addBtn(c, "📶  Wi-Fi / Hotspot", Ui.CARD, Ui.TEXT, v -> role(false));
    a.addBtn(c, "🔵  Bluetooth", Ui.CARD, Ui.TEXT, v -> role(true));
    a.addBtn(c, "📱  Pass and play (one phone)", Ui.CARD, Ui.TEXT, v -> a.showMpSetup());
  }

  void role(boolean b) {
    useBt = b;
    LinearLayout c = a.page(b ? "Bluetooth" : "Wi-Fi / Hotspot");
    a.backAction = () -> { stop(); modes(); };
    c.addView(Ui.text(a, b ? "Up to 4 players. Bluetooth must be on for everyone."
        : "Up to 4 players on the same Wi-Fi, or all joined to one player's hotspot.", 14, Ui.DIM, false));
    a.addBtn(c, "Host a game", Ui.ACCENT, Ui.BG, v -> host());
    a.addBtn(c, "Join a game", Ui.CARD, Ui.TEXT, v -> join());
  }

  /** Leave whatever session or search is running and go back to the Wi-Fi / Bluetooth screen. */
  void leave() { stop(); role(useBt); }

  String[] perms() {
    if (!useBt) return new String[0];
    return Build.VERSION.SDK_INT >= 31
        ? new String[]{"android.permission.BLUETOOTH_CONNECT", "android.permission.BLUETOOTH_SCAN"}
        : new String[]{"android.permission.ACCESS_FINE_LOCATION"};
  }

  boolean btReady() {
    if (!useBt) return true;
    if (bt == null) bt = new Bt(a);
    if (!bt.available()) { a.toast("This device has no Bluetooth"); return false; }
    if (!bt.enabled()) {
      a.toast("Turn Bluetooth on, then try again");
      a.startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
      return false;
    }
    return true;
  }

  // ---------- host ----------
  void host() {
    a.ask(perms(), () -> {
      if (!btReady()) return;
      a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
      mp = new Mp(true, a.st.name(), this);
      try {
        if (useBt) {
          bt.host(conn -> mp.accept(conn));
          hostInfo = "Friends tap Join, then pick your phone. If they can't see you, tap 'Make my phone visible'.";
        } else {
          wifi = new Wifi(a);
          wifi.host(a.st.name(), conn -> mp.accept(conn));
          String ip = Wifi.localIp();
          hostInfo = "Friends on this network will see your game automatically.\nIf not, they can type IP: "
              + (ip == null ? "(connect to Wi-Fi or start a hotspot first)" : ip);
        }
      } catch (Exception e) {
        a.toast("Could not start hosting"); stop(); return;
      }
      lobbyScreen();
    });
  }

  void lobbyScreen() {
    if (mp == null) return;
    final Mp m = mp;
    LinearLayout c = a.page("Lobby");
    a.backAction = this::leave;
    c.addView(Ui.text(a, "Players " + m.names.size() + "/" + Mp.MAXP, 18, Ui.ACCENT, true));
    for (String n : m.names) c.addView(a.row("👤 " + n, n.equals(m.me) ? "you" : ""), a.lp(M, W, 0, 3));
    if (!m.host) {
      TextView t = Ui.text(a, "Waiting for the host to choose a category…", 15, Ui.DIM, false);
      t.setPadding(0, a.dp(12), 0, 0); c.addView(t); return;
    }
    TextView info = Ui.text(a, hostInfo, 13, Ui.DIM, false);
    info.setPadding(0, a.dp(8), 0, a.dp(8)); c.addView(info);
    if (useBt) a.addBtn(c, "Make my phone visible", Ui.CARD, Ui.TEXT, v -> {
      Intent i = new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE);
      i.putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300);
      a.startActivity(i);
    });
    c.addView(Ui.text(a, m.names.size() < 2 ? "Waiting for players to join…" : "Choose a category to start",
        16, Ui.ACCENT, true));
    for (final String cat : Content.categories())
      a.addBtn(c, cat, Ui.CARD, Ui.TEXT, v -> {
        if (m.names.size() < 2) a.toast("Need at least 2 players"); else m.startMatch(cat);
      });
  }

  // ---------- join ----------
  void join() {
    a.ask(perms(), () -> {
      if (!btReady()) return;
      LinearLayout c = a.page("Join a game");
      a.backAction = this::leave;
      LinearLayout list = a.col();
      if (useBt) joinBt(c, list); else joinWifi(c, list);
    });
  }

  void joinWifi(LinearLayout c, LinearLayout list) {
    c.addView(Ui.text(a, "Looking for games on this network…", 14, Ui.DIM, false));
    c.addView(list);
    final HashSet<String> seen = new HashSet<>();
    wifi = new Wifi(a);
    wifi.discover((label, ip, port) -> {
      if (!seen.add(ip + ":" + port)) return;
      a.addBtn(list, "🎮  " + label + "   (" + ip + ")", Ui.CARD, Ui.TEXT, v -> connectWifi(ip, port));
    });
    TextView t = Ui.text(a, "Not showing up? Type the host's IP:", 14, Ui.DIM, false);
    t.setPadding(0, a.dp(14), 0, 0); c.addView(t);
    final EditText e = new EditText(a); e.setSingleLine(true); e.setHint("192.168.x.x");
    e.setHintTextColor(Ui.DIM); e.setTextColor(Ui.TEXT);
    e.setBackground(Ui.box(Ui.CARD, 12, a)); e.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
    c.addView(e, a.lp(M, W, 0, 4));
    a.addBtn(c, "Connect", Ui.ACCENT, Ui.BG, v -> {
      String s = e.getText().toString().trim();
      if (!s.isEmpty()) connectWifi(s, Wifi.PORT);
    });
  }

  void connectWifi(String ip, int port) {
    a.toast("Connecting…");
    final int g0 = gen;
    Wifi.connect(ip, port, (conn, err) -> {
      if (g0 != gen) { if (conn != null) conn.dispose(); return; }
      connected(conn, err);
    });
  }

  void joinBt(LinearLayout c, LinearLayout list) {
    c.addView(Ui.text(a, "Pick the host's phone. Not listed? Tap Scan (the host taps 'Make my phone visible').", 14, Ui.DIM, false));
    c.addView(list);
    final HashSet<String> seen = new HashSet<>();
    final Bt.Found add = d -> {
      if (!seen.add(d.getAddress())) return;
      String n = d.getName();
      a.addBtn(list, "🔵  " + (n == null ? d.getAddress() : n), Ui.CARD, Ui.TEXT, v -> {
        bt.stopScan(); a.toast("Connecting…");
        final int g0 = gen;
        bt.connect(d, (conn, err) -> {
          if (g0 != gen) { if (conn != null) conn.dispose(); return; }
          connected(conn, err);
        });
      });
    };
    for (BluetoothDevice d : bt.paired()) add.onDevice(d);
    a.addBtn(c, "Scan for nearby phones", Ui.ACCENT, Ui.BG, v -> { a.toast("Scanning…"); bt.scan(add); });
  }

  void connected(Conn conn, String err) {
    if (conn == null) { if (!dead) a.toast(err); return; }
    if (dead) { conn.dispose(); return; }
    if (wifi != null) wifi.stopDiscover();
    if (bt != null) bt.stopScan();
    a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    mp = new Mp(false, a.st.name(), this);
    mp.connectedTo(conn);
    LinearLayout c = a.page("Lobby");
    a.backAction = this::leave;
    c.addView(Ui.text(a, "Connected. Waiting for the host…", 16, Ui.TEXT, false));
  }

  // ---------- game ----------
  public void key(char c) { if (mp != null) mp.key(c); }

  @Override public void lobby() { if (!dead) lobbyScreen(); }

  @Override public void started() {
    if (dead) return;
    a.mp = true; lastCur = -1; lastW = 0; lastGuessN = 0;
    a.buildGame();
    a.backAction = this::leave;
    update();
  }

  @Override public void update() {
    if (dead || mp == null || a.gv == null || mp.wrong.length == 0) return;
    Mp m = mp; int cur = m.cur, w = m.wrong[cur], me = m.myIdx;
    boolean myTurn = me >= 0 && me == cur && m.alive[me] && !m.over;
    boolean anim = cur == lastCur && w > lastW;
    lastCur = cur; lastW = w;
    a.gv.set(w, false, !m.alive[cur] && w >= Mp.MAXW, anim);
    a.wv.set(m.mask, m.guessed, false);
    a.tvCat.setText(m.cat);
    a.tvCoins.setText("🪙 " + a.st.coins());
    StringBuilder hearts = new StringBuilder();
    for (int i = 0; i < Mp.MAXW; i++) hearts.append(i < Mp.MAXW - w ? "♥ " : "♡ ");
    a.tvLives.setText(hearts.toString().trim());
    StringBuilder sb = new StringBuilder(myTurn ? "🎯 Your turn" : "⏳ " + m.names.get(cur) + "'s turn").append("\n");
    for (int i = 0; i < m.names.size(); i++)
      sb.append(m.names.get(i)).append(m.alive[i] ? " ♥" + (Mp.MAXW - m.wrong[i]) : " ✖").append("   ");
    a.tvInfo.setText(sb.toString().trim());
    for (Map.Entry<Character, Button> e : a.keys.entrySet()) {
      char ch = e.getKey(); Button b = e.getValue(); boolean used = m.guessed.contains(ch);
      b.setEnabled(myTurn && !used);
      b.setAlpha(myTurn || used ? 1f : 0.45f);
      b.setBackground(Ui.box(!used ? Ui.KEY : (m.mask.indexOf(ch) >= 0 ? Ui.GOOD : Ui.BAD), 10, a));
      b.setTextColor(used ? Ui.BG : Ui.TEXT);
    }
    int n = m.guessed.size();
    if (n > lastGuessN) { char last = 0; for (char ch : m.guessed) last = ch; a.fx(m.mask.indexOf(last) >= 0 ? 0 : 1); }
    lastGuessN = n;
    if (!m.note.isEmpty()) { a.toast(m.note); m.note = ""; }
  }

  @Override public void ended(String w, String word, String why) {
    if (dead || mp == null) return;
    final Mp m = mp;
    boolean won = w.equals(m.me);
    if (a.wv != null) a.wv.set(word, m.guessed, true);
    a.st.inc("mpPlayed", 1); if (won) a.st.inc("mpWon", 1);
    a.st.addXp(won ? 25 : 10);
    try {
      JSONObject o = new JSONObject();
      o.put("t", "local"); o.put("p", new JSONArray(m.names)); o.put("w", w);
      o.put("word", word); o.put("cat", m.cat); o.put("d", System.currentTimeMillis());
      a.st.addHistory(o);
    } catch (JSONException e) { }
    a.fx(won ? 2 : 3);
    AlertDialog.Builder b = new AlertDialog.Builder(a).setCancelable(false)
        .setTitle(w.equals("Nobody") ? "Match over" : "🏆 " + w + " wins")
        .setMessage(w + " " + why + "\nThe word was " + word);
    b.setPositiveButton("Back to lobby", (d, x) -> m.requestBackToLobby());
    b.setNegativeButton("Leave", (d, x) -> leave());
    b.show();
  }

  @Override public void closed(String msg) {
    if (dead) return;
    a.toast(msg); leave();
  }

  /** Stops any hosting, searching or connection. The Nearby object stays usable. */
  void stop() {
    gen++;
    if (mp != null) { mp.close(); mp = null; }
    if (wifi != null) { wifi.stopHost(); wifi.stopDiscover(); wifi = null; }
    if (bt != null) { bt.stopHost(); bt.stopScan(); }
    a.mp = false;
    a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  }

  /** Called when the whole multiplayer area is closed (back to the main menu). */
  void close() { dead = true; stop(); }
}
