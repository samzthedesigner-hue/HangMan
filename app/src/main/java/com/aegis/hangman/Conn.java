package com.aegis.hangman;

import android.os.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

/** One live link to another phone. Newline-delimited JSON over any stream. */
public class Conn {
  public interface Listener { void onMsg(Conn c, JSONObject m); void onClosed(Conn c); }
  public interface Accept { void onConn(Conn c); }
  public interface Result { void done(Conn c, String err); }
  static final Handler MAIN = new Handler(Looper.getMainLooper());

  public String name = "?";
  final InputStream in; final OutputStream out; final Closeable sock;
  final ExecutorService w = Executors.newSingleThreadExecutor();
  volatile boolean closed; volatile Listener l;

  public Conn(InputStream in, OutputStream out, Closeable sock) { this.in = in; this.out = out; this.sock = sock; }

  public static JSONObject J(Object... kv) {
    JSONObject o = new JSONObject();
    try { for (int i = 0; i + 1 < kv.length; i += 2) o.put((String) kv[i], kv[i + 1]); } catch (JSONException e) { }
    return o;
  }

  public void start(Listener listener) {
    this.l = listener;
    new Thread(() -> {
      try {
        BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String s;
        while ((s = r.readLine()) != null) {
          JSONObject m0 = null;
          try { m0 = new JSONObject(s); } catch (JSONException e) { continue; }
          final JSONObject m = m0;
          MAIN.post(() -> { Listener x = l; if (!closed && x != null) x.onMsg(this, m); });
        }
      } catch (Exception e) { }
      close();
    }).start();
  }

  public void send(JSONObject m) {
    if (closed) return;
    final byte[] b = (m.toString() + "\n").getBytes(StandardCharsets.UTF_8);
    try {
      w.execute(() -> { try { out.write(b); out.flush(); } catch (Exception e) { close(); } });
    } catch (RejectedExecutionException e) { }
  }

  /** Closes and notifies the listener (used when the link drops). */
  public void close() {
    if (closed) return;
    closed = true;
    w.shutdown();
    try { sock.close(); } catch (Exception e) { }
    MAIN.post(() -> { Listener x = l; if (x != null) x.onClosed(this); });
  }

  /** Closes silently (we chose to leave). */
  public void dispose() { l = null; close(); }
}
