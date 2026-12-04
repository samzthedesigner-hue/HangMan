package com.aegis.hangman;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import java.io.IOException;
import java.net.*;
import java.util.*;

public class Wifi {
  public static final int PORT = 48123;
  static final String TYPE = "_hangman._tcp.";
  public interface Found { void onHost(String label, String ip, int port); }

  final Context ctx; final NsdManager nsd;
  ServerSocket ss; volatile boolean hosting;
  NsdManager.RegistrationListener reg; NsdManager.DiscoveryListener disc;
  WifiManager.MulticastLock lock;
  final ArrayDeque<NsdServiceInfo> q = new ArrayDeque<>(); boolean resolving;

  public Wifi(Context c) {
    ctx = c.getApplicationContext();
    nsd = (NsdManager) ctx.getSystemService(Context.NSD_SERVICE);
  }

  public static String localIp() {
    try {
      for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
        if (n.isUp() && !n.isLoopback())
          for (InetAddress a : Collections.list(n.getInetAddresses()))
            if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
    } catch (Exception e) { }
    return null;
  }

  public void host(String name, Conn.Accept cb) throws IOException {
    stopHost();
    ServerSocket s = new ServerSocket();
    s.setReuseAddress(true);
    try { s.bind(new InetSocketAddress(PORT)); } catch (IOException e) { s.close(); s = new ServerSocket(0); }
    ss = s; hosting = true;
    final ServerSocket srv = s;
    new Thread(() -> {
      while (hosting && !srv.isClosed()) {
        try {
          Socket k = srv.accept(); k.setTcpNoDelay(true);
          final Conn c = new Conn(k.getInputStream(), k.getOutputStream(), k);
          Conn.MAIN.post(() -> cb.onConn(c));
        } catch (IOException e) { break; }
      }
    }).start();
    NsdServiceInfo info = new NsdServiceInfo();
    info.setServiceName("Hangman-" + name); info.setServiceType(TYPE); info.setPort(srv.getLocalPort());
    reg = new NsdManager.RegistrationListener() {
      public void onRegistrationFailed(NsdServiceInfo i, int e) { }
      public void onUnregistrationFailed(NsdServiceInfo i, int e) { }
      public void onServiceRegistered(NsdServiceInfo i) { }
      public void onServiceUnregistered(NsdServiceInfo i) { }
    };
    try { nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, reg); } catch (Exception e) { reg = null; }
  }

  public void stopHost() {
    hosting = false;
    try { if (ss != null) ss.close(); } catch (IOException e) { }
    ss = null;
    if (reg != null) { try { nsd.unregisterService(reg); } catch (Exception e) { } reg = null; }
  }

  public void discover(final Found cb) {
    stopDiscover();
    WifiManager wm = (WifiManager) ctx.getSystemService(Context.WIFI_SERVICE);
    if (wm != null) { lock = wm.createMulticastLock("hangman"); lock.setReferenceCounted(false); lock.acquire(); }
    disc = new NsdManager.DiscoveryListener() {
      public void onStartDiscoveryFailed(String t, int e) { }
      public void onStopDiscoveryFailed(String t, int e) { }
      public void onDiscoveryStarted(String t) { }
      public void onDiscoveryStopped(String t) { }
      public void onServiceLost(NsdServiceInfo s) { }
      public void onServiceFound(NsdServiceInfo s) {
        if (s.getServiceType() == null || !s.getServiceType().contains("_hangman")) return;
        synchronized (q) { q.add(s); }
        next(cb);
      }
    };
    try { nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, disc); } catch (Exception e) { disc = null; }
  }

  void next(final Found cb) {
    final NsdServiceInfo s;
    synchronized (q) { if (resolving || q.isEmpty()) return; s = q.poll(); resolving = true; }
    try {
      nsd.resolveService(s, new NsdManager.ResolveListener() {
        public void onResolveFailed(NsdServiceInfo i, int e) { done(cb); }
        public void onServiceResolved(NsdServiceInfo i) {
          InetAddress ad = i.getHost();
          if (ad instanceof Inet4Address) {
            final String ip = ad.getHostAddress(); final int port = i.getPort();
            String n = i.getServiceName();
            final String label = n.startsWith("Hangman-") ? n.substring(8) : n;
            Conn.MAIN.post(() -> cb.onHost(label, ip, port));
          }
          done(cb);
        }
      });
    } catch (Exception e) { done(cb); }
  }

  void done(Found cb) { synchronized (q) { resolving = false; } next(cb); }

  public void stopDiscover() {
    if (disc != null) { try { nsd.stopServiceDiscovery(disc); } catch (Exception e) { } disc = null; }
    if (lock != null && lock.isHeld()) lock.release();
    synchronized (q) { q.clear(); resolving = false; }
  }

  public static void connect(final String ip, final int port, final Conn.Result r) {
    new Thread(() -> {
      Socket k = new Socket();
      try {
        k.connect(new InetSocketAddress(ip, port), 6000); k.setTcpNoDelay(true);
        final Conn c = new Conn(k.getInputStream(), k.getOutputStream(), k);
        Conn.MAIN.post(() -> r.done(c, null));
      } catch (Exception e) {
        try { k.close(); } catch (IOException x) { }
        Conn.MAIN.post(() -> r.done(null, "Could not connect to " + ip));
      }
    }).start();
  }
}
