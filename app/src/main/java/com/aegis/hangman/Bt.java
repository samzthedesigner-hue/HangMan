package com.aegis.hangman;

import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.content.*;
import java.io.IOException;
import java.util.*;

@SuppressLint("MissingPermission")
public class Bt {
  public static final UUID ID = UUID.fromString("7d6a1c52-3f0e-4b8a-9c11-4a6e2b5d9f10");
  public interface Found { void onDevice(BluetoothDevice d); }

  final Context ctx; final BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
  BluetoothServerSocket ss; volatile boolean hosting; BroadcastReceiver rcv;

  public Bt(Context c) { ctx = c.getApplicationContext(); }
  public boolean available() { return ad != null; }
  public boolean enabled() { return ad != null && ad.isEnabled(); }

  public List<BluetoothDevice> paired() {
    List<BluetoothDevice> r = new ArrayList<>();
    Set<BluetoothDevice> s = ad.getBondedDevices();
    if (s != null) r.addAll(s);
    return r;
  }

  public void host(final Conn.Accept cb) throws IOException {
    stopHost();
    final BluetoothServerSocket s = ad.listenUsingInsecureRfcommWithServiceRecord("Hangman", ID);
    ss = s; hosting = true;
    new Thread(() -> {
      while (hosting) {
        try {
          BluetoothSocket k = s.accept();
          final Conn c = new Conn(k.getInputStream(), k.getOutputStream(), k);
          Conn.MAIN.post(() -> cb.onConn(c));
        } catch (IOException e) { break; }
      }
    }).start();
  }

  public void stopHost() {
    hosting = false;
    try { if (ss != null) ss.close(); } catch (IOException e) { }
    ss = null;
  }

  public void scan(final Found cb) {
    stopScan();
    rcv = new BroadcastReceiver() {
      @Override public void onReceive(Context c, Intent i) {
        if (BluetoothDevice.ACTION_FOUND.equals(i.getAction())) {
          BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
          if (d != null) cb.onDevice(d);
        }
      }
    };
    ctx.registerReceiver(rcv, new IntentFilter(BluetoothDevice.ACTION_FOUND));
    ad.startDiscovery();
  }

  public void stopScan() {
    try { if (ad != null) ad.cancelDiscovery(); } catch (Exception e) { }
    if (rcv != null) { try { ctx.unregisterReceiver(rcv); } catch (Exception e) { } rcv = null; }
  }

  public void connect(final BluetoothDevice d, final Conn.Result r) {
    new Thread(() -> {
      BluetoothSocket k = null;
      try {
        ad.cancelDiscovery();
        k = d.createInsecureRfcommSocketToServiceRecord(ID);
        k.connect();
        final Conn c = new Conn(k.getInputStream(), k.getOutputStream(), k);
        Conn.MAIN.post(() -> r.done(c, null));
      } catch (Exception e) {
        try { if (k != null) k.close(); } catch (Exception x) { }
        Conn.MAIN.post(() -> r.done(null, "Could not connect. Is the host's lobby open?"));
      }
    }).start();
  }
}
