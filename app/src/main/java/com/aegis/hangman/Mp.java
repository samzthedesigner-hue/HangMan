package com.aegis.hangman;

import android.os.*;
import org.json.*;
import java.util.*;

/** Host-authoritative networked match. Host decides everything; clients only send guesses. */
public class Mp implements Conn.Listener {
  public interface Events {
    void lobby(); void started(); void update();
    void ended(String winner, String word, String why); void closed(String msg);
  }
  public static final int MAXP = 4, MAXW = Game.MAX_WRONG, TURN_MS = 30000;

  public final boolean host; public String me; final Events ev;
  public final ArrayList<String> names = new ArrayList<>();
  public int[] wrong = new int[0]; public boolean[] alive = new boolean[0];
  public int cur, myIdx = -1; public String cat = "", mask = "", note = "";
  public final LinkedHashSet<Character> guessed = new LinkedHashSet<>();
  public boolean started, over;
  String word = ""; boolean dead;
  final ArrayList<Conn> conns = new ArrayList<>(), pending = new ArrayList<>();
  Conn srv;
  final Handler h = new Handler(Looper.getMainLooper());

  public Mp(boolean host, String me, Events ev) {
    this.host = host; this.me = me; this.ev = ev;
    if (host) { names.add(me); conns.add(null); myIdx = 0; }
  }

  // ----- host side -----
  public void accept(Conn c) {
    if (dead) { c.dispose(); return; }
    pending.add(c); c.start(this);
  }

  public void startMatch(String category) {
    if (!host || names.size() < 2 || started) return;
    String[] w = Content.pick(category);
    cat = w[0]; word = w[2];
    guessed.clear(); started = true; over = false; note = "";
    int n = names.size(); wrong = new int[n]; alive = new boolean[n]; Arrays.fill(alive, true);
    cur = Content.R.nextInt(n); buildMask();
    bc(state("start")); ev.started(); armTimer();
  }

  public void backToLobby() {
    if (!host || !over) return;
    started = false; over = false; h.removeCallbacks(tt);
    for (int i = conns.size() - 1; i > 0; i--) {
      Conn c = conns.get(i);
      if (c == null || c.closed) { conns.remove(i); names.remove(i); }
    }
    sendLobby(); ev.lobby();
  }

  public void requestBackToLobby() {
    if (host) { backToLobby(); return; }
    if (srv != null && !dead) srv.send(Conn.J("t", "back_to_lobby"));
  }

  void buildMask() {
    StringBuilder sb = new StringBuilder();
    for (char c : word.toCharArray()) sb.append(Character.isLetter(c) && !guessed.contains(c) ? '_' : c);
    mask = sb.toString();
  }

  void hostGuess(int idx, char c) {
    if (!started || over || idx != cur || !alive[idx]) return;
    c = Character.toUpperCase(c);
    if (!Character.isLetter(c) || guessed.contains(c)) return;
    guessed.add(c); buildMask();
    if (word.indexOf(c) >= 0) {
      if (mask.indexOf('_') < 0) { pushState(); finish(idx, "solved the word!"); return; }
    } else {
      wrong[idx]++;
      if (wrong[idx] >= MAXW) {
        alive[idx] = false;
        if (aliveCount() == 1) { pushState(); finish(firstAlive(), "is the last one standing!"); return; }
      }
      cur = nextAlive(idx);
    }
    pushState();
  }

  void finish(int w, String why) {
    over = true; h.removeCallbacks(tt);
    String wn = w < 0 ? "Nobody" : names.get(w);
    bc(Conn.J("t", "end", "w", wn, "word", word, "why", why));
    ev.ended(wn, word, why);
  }

  final Runnable tt = () -> {
    if (!started || over || dead || aliveCount() < 2) return;
    note = names.get(cur) + " ran out of time";
    cur = nextAlive(cur);
    pushState();
  };
  void armTimer() { h.removeCallbacks(tt); if (started && !over) h.postDelayed(tt, TURN_MS); }

  void pushState() { bc(state("state")); ev.update(); note = ""; armTimer(); }

  JSONObject state(String t) {
    JSONArray n = new JSONArray(), w = new JSONArray(), a = new JSONArray();
    for (int i = 0; i < names.size(); i++) { n.put(names.get(i)); w.put(wrong[i]); a.put(alive[i]); }
    StringBuilder g = new StringBuilder(); for (char c : guessed) g.append(c);
    return Conn.J("t", t, "names", n, "wrong", w, "alive", a, "cur", cur, "mask", mask,
        "g", g.toString(), "cat", cat, "note", note);
  }

  void sendLobby() { bc(Conn.J("t", "lobby", "names", new JSONArray(names))); }
  void bc(JSONObject m) { for (Conn c : conns) if (c != null) c.send(m); }

  int aliveCount() { int n = 0; for (boolean a : alive) if (a) n++; return n; }
  int firstAlive() { for (int i = 0; i < alive.length; i++) if (alive[i]) return i; return -1; }
  int nextAlive(int i) {
    int n = alive.length;
    for (int k = 1; k <= n; k++) { int j = (i + k) % n; if (alive[j]) return j; }
    return i;
  }

  // ----- shared -----
  public void key(char c) {
    if (!started || over) return;
    if (host) hostGuess(0, c);
    else if (srv != null) srv.send(Conn.J("t", "guess", "c", String.valueOf(c)));
  }

  @Override public void onMsg(Conn c, JSONObject m) {
    if (dead) return;
    String t = m.optString("t");
    if (host) hostMsg(c, t, m); else clientMsg(t, m);
  }

  void hostMsg(final Conn c, String t, JSONObject m) {
    if (t.equals("hello") && pending.remove(c)) {
      if (started || names.size() >= MAXP) {
        c.send(Conn.J("t", "full"));
        h.postDelayed(c::dispose, 600);
        return;
      }
      String n = m.optString("name", "Player").trim();
      if (n.isEmpty()) n = "Player";
      if (n.length() > 16) n = n.substring(0, 16);
      String base = n; int k = 2;
      while (names.contains(n)) n = base + k++;
      c.name = n; names.add(n); conns.add(c);
      c.send(Conn.J("t", "welcome", "name", n));
      sendLobby(); ev.lobby();
    } else if (t.equals("back_to_lobby")) {
      int i = conns.indexOf(c);
      if (over && i > 0) backToLobby();
    } else if (t.equals("guess")) {
      int i = conns.indexOf(c); String s = m.optString("c");
      if (i > 0 && s.length() == 1) hostGuess(i, s.charAt(0));
    }
  }

  // ----- client side -----
  public void connectedTo(Conn c) {
    srv = c; c.start(this);
    c.send(Conn.J("t", "hello", "name", me));
  }

  void clientMsg(String t, JSONObject m) {
    switch (t) {
      case "welcome": me = m.optString("name", me); break;
      case "lobby": {
        names.clear(); JSONArray n = m.optJSONArray("names");
        for (int i = 0; n != null && i < n.length(); i++) names.add(n.optString(i));
        myIdx = names.indexOf(me); started = false; over = false; ev.lobby(); break;
      }
      case "start": apply(m); started = true; over = false; ev.started(); break;
      case "state": apply(m); ev.update(); note = ""; break;
      case "end": over = true; ev.ended(m.optString("w"), m.optString("word"), m.optString("why")); break;
      case "full": dead = true; ev.closed("Lobby is full or the game already started"); break;
    }
  }

  void apply(JSONObject m) {
    JSONArray n = m.optJSONArray("names"), w = m.optJSONArray("wrong"), a = m.optJSONArray("alive");
    if (n == null || w == null || a == null) return;
    names.clear(); wrong = new int[n.length()]; alive = new boolean[n.length()];
    for (int i = 0; i < n.length(); i++) { names.add(n.optString(i)); wrong[i] = w.optInt(i); alive[i] = a.optBoolean(i); }
    cur = Math.min(Math.max(m.optInt("cur"), 0), n.length() - 1);
    mask = m.optString("mask"); cat = m.optString("cat"); note = m.optString("note");
    guessed.clear(); for (char c : m.optString("g").toCharArray()) guessed.add(c);
    myIdx = names.indexOf(me);
  }

  @Override public void onClosed(Conn c) {
    if (dead) return;
    if (!host) { dead = true; ev.closed(started && !over ? "The host left the game" : "Disconnected from the host"); return; }
    pending.remove(c);
    int i = conns.indexOf(c);
    if (i <= 0) return;
    String n = names.get(i);
    if (!started) { conns.remove(i); names.remove(i); sendLobby(); ev.lobby(); return; }
    conns.set(i, null);
    if (over) return;
    alive[i] = false; note = n + " left";
    int al = aliveCount();
    if (al == 0) { pushState(); finish(-1, "Everyone left"); }
    else if (al == 1) { pushState(); finish(firstAlive(), "is the last one standing!"); }
    else { if (cur == i) cur = nextAlive(i); pushState(); }
  }

  public void close() {
    dead = true; h.removeCallbacks(tt);
    for (Conn c : conns) if (c != null) c.dispose();
    for (Conn c : pending) c.dispose();
    if (srv != null) srv.dispose();
  }
}
