package com.stradaos.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.TreeMap;

/**
 * LAHLAHI’s Track: lo que suena en CarPlay (Spotify, Podcasts, Música…), contado por la app ZLink de la pantalla.
 * ZLink reparte los datos que manda el iPhone en un puerto local (127.0.0.1:1555) sin pedir nada a cambio: aquí solo se
 * escucha, no se envía ningún byte. Tramas: tipo y longitud (u32 little-endian) y dentro parámetros iAP2 (u16 longitud,
 * u16 número, valor). El formato lo descifró Fred Oranje en myalpdroid-zlink-bridge (GPL-3.0).
 */
final class V1Zlink {
    private static final int MEDIA = 10, MAX = 1 << 20;
    static volatile String state = "sin conectar";
    static final TreeMap<Integer, Integer> seen = new TreeMap<Integer, Integer>();
    static volatile long lastAt;

    private final Context ctx;
    private final NowPlaying.Listener out;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile boolean stop;
    private volatile Socket socket;
    private volatile long retryAt;
    private Thread thread;
    private boolean reg;

    V1Zlink(Context c, NowPlaying.Listener l) { ctx = c.getApplicationContext(); out = l; }

    static boolean maybe(Context c) {
        if (V1Ts.detect(c)) return true;
        try { for (PackageInfo p : c.getPackageManager().getInstalledPackages(0)) if (p.packageName.toLowerCase(java.util.Locale.ROOT).contains("zlink")) return true; } catch (Throwable ignored) { }
        return false;
    }

    private final BroadcastReceiver rx = new BroadcastReceiver() { public void onReceive(Context c, Intent i) {
        String s = i.getStringExtra("status");
        if ("CONNECTED".equals(s)) retryAt = 0;
        else if ("DISCONNECT".equals(s)) clear();
    } };

    void start() {
        if (thread != null) return;
        try { ctx.registerReceiver(rx, new IntentFilter("com.zjinnova.zlink")); reg = true; } catch (Throwable ignored) { }
        thread = new Thread(new Runnable() { public void run() { loop(); } }, "v1zlink");
        thread.setDaemon(true);
        thread.start();
    }
    void stop() {
        stop = true;
        Socket s = socket; if (s != null) try { s.close(); } catch (Throwable ignored) { }
        if (reg) try { ctx.unregisterReceiver(rx); } catch (Throwable ignored) { }
        reg = false;
    }

    private void loop() {
        while (!stop) {
            Socket s = new Socket(); socket = s;
            try {
                s.connect(new InetSocketAddress("127.0.0.1", 1555), 3000);
                s.setSoTimeout(5000);
                state = "conectado, esperando datos";
                read(s.getInputStream());
                state = "ZLink cerró la conexión";
            } catch (Throwable e) { state = e instanceof java.net.ConnectException ? "ZLink no reparte datos ahora" : String.valueOf(e.getMessage()); }
            finally { try { s.close(); } catch (Throwable ignored) { } }
            if (stop) return;
            retryAt = System.currentTimeMillis() + 10000;
            while (!stop && System.currentTimeMillis() < retryAt) try { Thread.sleep(500); } catch (InterruptedException e) { return; }
        }
    }

    private boolean fill(InputStream in, byte[] b) throws IOException {
        int n = 0;
        while (n < b.length) {
            int r;
            try { r = in.read(b, n, b.length - n); } catch (SocketTimeoutException e) { if (stop) return false; continue; }
            if (r < 0) return false;
            n += r;
        }
        return true;
    }
    private static long le(byte[] b, int o) { return (b[o] & 255L) | (b[o + 1] & 255L) << 8 | (b[o + 2] & 255L) << 16 | (b[o + 3] & 255L) << 24; }

    private void read(InputStream in) throws IOException {
        byte[] h = new byte[8];
        while (!stop && fill(in, h)) {
            long type = le(h, 0), size = le(h, 4);
            if (size > MAX) throw new IOException("formato desconocido");
            byte[] p = new byte[(int) size];
            if (!fill(in, p)) return;
            lastAt = System.currentTimeMillis();
            synchronized (seen) { if (seen.size() < 24 || seen.containsKey((int) type)) { Integer k = seen.get((int) type); seen.put((int) type, k == null ? 1 : k + 1); } }
            state = "recibiendo";
            try { if (type == MEDIA) media(p); else image(p); } catch (Throwable ignored) { }   // una trama rara no corta la escucha
        }
    }

    /** Valor del parámetro id (el último, si viene repetido), o null. */
    private static byte[] get(byte[] d, int id) throws IOException {
        byte[] r = null;
        for (int o = 0; o < d.length; ) {
            if (d.length - o < 4) throw new IOException("corta");
            int n = (d[o] & 255) << 8 | d[o + 1] & 255, k = (d[o + 2] & 255) << 8 | d[o + 3] & 255;
            if (n < 4 || n > d.length - o) throw new IOException("longitud");
            if (k == id) { r = new byte[n - 4]; System.arraycopy(d, o + 4, r, 0, n - 4); }
            o += n;
        }
        return r;
    }
    private static long num(byte[] b) { long v = 0; for (byte x : b) v = v << 8 | x & 255; return v; }
    private static String str(byte[] b) throws IOException { int n = 0; while (n < b.length && b[n] != 0) n++; return new String(b, 0, Math.min(n, 1024), "UTF-8").trim(); }

    private String title = "", artist = "", album = "", id = "";
    private long dur = -1;
    private Boolean playing;

    private void media(byte[] p) throws IOException {
        byte[] item = get(p, 0), play = get(p, 1), v;
        boolean fresh = false; long pos = -1;
        if (item != null) {
            if ((v = get(item, 0)) != null && !id.equals(String.valueOf(num(v)))) { id = String.valueOf(num(v)); title = artist = album = ""; dur = -1; fresh = true; }
            if ((v = get(item, 1)) != null) { String t = str(v); if (!t.equals(title)) { dur = -1; fresh = true; } title = t; if (t.length() == 0) { artist = album = ""; } }
            if ((v = get(item, 12)) != null) artist = str(v); else if (artist.length() == 0 && (v = get(item, 14)) != null) artist = str(v);
            if ((v = get(item, 6)) != null) album = str(v);
            if ((v = get(item, 4)) != null) dur = num(v);
        }
        if (play != null) {
            if ((v = get(play, 0)) != null) { long k = num(v); playing = k == 1 ? Boolean.TRUE : k == 0 || k == 2 ? Boolean.FALSE : playing; }
            if ((v = get(play, 1)) != null) pos = num(v);
        }
        if (title.length() == 0) return;   // aún no ha llegado el nombre
        NowPlaying.Track t = new NowPlaying.Track();
        t.origin = "cp"; t.source = "CarPlay"; t.title = title; t.album = album;
        t.artist = artist.length() > 0 ? artist : album; t.playing = playing; t.durationMs = dur; t.positionMs = pos;
        if (fresh) { t.artSet = true; t.art = null; }
        emit(t);
    }

    /** Por si la carátula viene en otra trama: se reconoce por su cabecera de JPEG o PNG. */
    private void image(byte[] p) {
        if (p.length < 800) return;
        for (int i = 0; i < 128; i++) {
            boolean jpg = (p[i] & 255) == 0xFF && (p[i + 1] & 255) == 0xD8 && (p[i + 2] & 255) == 0xFF, png = (p[i] & 255) == 0x89 && p[i + 1] == 'P' && p[i + 2] == 'N' && p[i + 3] == 'G';
            if (!jpg && !png) continue;
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(p, i, p.length - i, o);
            if (o.outWidth <= 0 || o.outWidth > 4096 || o.outHeight > 4096) return;
            o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / 400); o.inJustDecodeBounds = false;
            Bitmap b = BitmapFactory.decodeByteArray(p, i, p.length - i, o);
            if (b == null || title.length() == 0) return;
            NowPlaying.Track t = new NowPlaying.Track(); t.origin = "cp"; t.source = "CarPlay"; t.title = title; t.artist = artist.length() > 0 ? artist : album; t.artSet = true; t.art = b;
            emit(t); return;
        }
    }

    private void clear() {
        title = artist = album = id = ""; playing = null; dur = -1;
        NowPlaying.Track t = new NowPlaying.Track(); t.origin = "cp"; t.clear = true; emit(t);
    }
    private void emit(final NowPlaying.Track t) { ui.post(new Runnable() { public void run() { if (!stop) out.onTrack(t); } }); }

    static String report() {
        StringBuilder sb = new StringBuilder("CarPlay (ZLink): ").append(state);
        synchronized (seen) { if (!seen.isEmpty()) sb.append(" · tramas ").append(seen); }
        return sb.toString();
    }
}
