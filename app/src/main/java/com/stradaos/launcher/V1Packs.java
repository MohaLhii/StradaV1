package com.stradaos.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * LAHLAHI’s Track: paquetes de datos aparte de la app, en Download/StradaOS (siguen ahí al reinstalar): la voz natural con el
 * dictado, y los destinos de España. Se bajan solos de la Release «datos» o se copian a Download o a un USB sin descomprimir.
 */
final class V1Packs {
    private V1Packs() { }
    static final String[] ID = {"voz", "destinos"}, NAME = {"Voz natural y dictado", "Destinos de España"};
    private static final String[] MB = {"unos 180 MB", "unos 300 MB"};
    private static final String URL = "https://github.com/MohaLhii/StradaV1/releases/download/datos/LHs-Track-";
    static volatile int busy = -1;                 // el que se está instalando
    static volatile String status = "", error = "";
    static volatile float part;
    static Runnable onChange;
    private static volatile boolean stop;
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static void tell() { ui.post(new Runnable() { public void run() { if (onChange != null) onChange.run(); } }); }

    static boolean has(Context c, int i) { return i == 0 ? V1Voz.has(c) : V1Dest.has(c); }
    static String line(Context c, int i) {
        if (busy == i) return status;
        if (has(c, i)) { if (i == 1) { V1Dest.open(c); return "Instalado · datos del " + V1Dest.date; } return "Instalado"; }
        return (error.length() > 0 ? error + " · " : "") + "Sin instalar · " + MB[i] + ". Toca para descargar";
    }

    /** ¿Está el zip ya copiado a mano (Download, memoria o un USB)? */
    static File local(Context c, int i) {
        java.util.ArrayList<File> dirs = new java.util.ArrayList<File>();
        File dl = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS);
        dirs.add(dl); dirs.add(MapDownload.folder(c)); dirs.add(android.os.Environment.getExternalStorageDirectory());
        for (String r : new String[]{"/storage", "/mnt/media_rw", "/mnt/usb_storage"}) { File[] f = new File(r).listFiles(); if (f != null) for (File x : f) { dirs.add(x); dirs.add(new File(x, "Download")); } }
        for (File d : dirs) { File[] f = d.listFiles(); if (f != null) for (File x : f) { String n = x.getName().toLowerCase(java.util.Locale.ROOT); if (n.startsWith("lhs-track-" + ID[i]) && n.endsWith(".zip") && x.length() > 1000000) return x; } }
        return null;
    }

    static void cancel() { stop = true; }

    static void install(final Context ctx, final int i) {
        if (busy >= 0) return;
        final Context c = ctx.getApplicationContext();
        busy = i; stop = false; error = ""; part = 0; status = "Preparando…"; tell();
        new Thread(new Runnable() { public void run() {
            String err = "";
            try {
                File f = local(c, i); boolean mine = false;
                if (f == null) { f = download(c, i); mine = true; }
                if (f != null) { unzip(c, i, f); if (mine) f.delete(); }
            } catch (Throwable e) { err = e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException ? "Sin internet" : e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName(); }
            error = err; busy = -1; status = ""; tell();
        } }, "v1packs").start();
    }

    private static File download(Context c, int i) throws Exception {
        File dir = MapDownload.folder(c), p = new File(dir, "LHs-Track-" + ID[i] + ".zip.part"); dir.mkdirs();
        int fails = 0;
        while (true) {
            if (stop) return null;
            HttpURLConnection h = null;
            try {
                long from = p.length();
                h = (HttpURLConnection) new java.net.URL(URL + ID[i] + ".zip").openConnection();
                h.setConnectTimeout(20000); h.setReadTimeout(20000); if (from > 0) h.setRequestProperty("Range", "bytes=" + from + "-");
                int code = h.getResponseCode();
                if (code == 416) { File done = new File(dir, "LHs-Track-" + ID[i] + ".zip"); if (p.renameTo(done)) return done; }
                if (code != 200 && code != 206) throw new java.io.IOException("El servidor responde " + code);
                if (code == 200) from = 0;
                long total = from + h.getContentLength(), free = MapDownload.free(dir);
                if (free >= 0 && free < (total - from) + total * 2) throw new IllegalStateException("No hay espacio: hacen falta " + MapDownload.mb(total * 3));
                RandomAccessFile o = new RandomAccessFile(p, "rw");
                try {
                    o.setLength(from); o.seek(from); InputStream in = h.getInputStream(); byte[] b = new byte[65536]; int n; long done = from, t = 0;
                    while ((n = in.read(b)) > 0) {
                        if (stop) return null;
                        o.write(b, 0, n); done += n; fails = 0; long now = System.currentTimeMillis();
                        if (now - t > 700) { t = now; part = done / (float) total; status = "Descargando " + Math.round(part * 100) + " % de " + MapDownload.mb(total); tell(); }
                    }
                    if (done < total) throw new java.io.IOException("se cortó");
                } finally { o.close(); }
                File done = new File(dir, "LHs-Track-" + ID[i] + ".zip"); done.delete();
                if (!p.renameTo(done)) throw new IllegalStateException("No se pudo guardar"); return done;
            } catch (java.io.IOException e) { if (++fails > 6) throw e; status = "Sin conexión, reintentando…"; tell(); Thread.sleep(3000L * fails); }
            finally { if (h != null) h.disconnect(); }
        }
    }

    private static void unzip(Context c, int i, File f) throws Exception {
        File dir = MapDownload.folder(c), tmp = new File(dir, "." + ID[i] + "-nuevo"); wipe(tmp); tmp.mkdirs();
        String root = tmp.getCanonicalPath() + File.separator; long all = Math.max(1, f.length()), t = 0;
        final long[] read = {0};
        ZipInputStream z = new ZipInputStream(new java.io.FilterInputStream(new BufferedInputStream(new java.io.FileInputStream(f), 1 << 16)) {
            @Override public int read(byte[] b, int o, int l) throws java.io.IOException { int n = super.read(b, o, l); if (n > 0) read[0] += n; return n; } });
        try {
            ZipEntry e; byte[] b = new byte[65536];
            while ((e = z.getNextEntry()) != null) {
                File o = new File(tmp, e.getName());
                if (!o.getCanonicalPath().startsWith(root)) throw new java.io.IOException("zip no válido");
                if (e.isDirectory()) { o.mkdirs(); continue; }
                o.getParentFile().mkdirs(); FileOutputStream w = new FileOutputStream(o);
                try { int n; while ((n = z.read(b)) > 0) { if (stop) return; w.write(b, 0, n); long now = System.currentTimeMillis(); if (now - t > 700) { t = now; part = read[0] / (float) all; status = "Instalando " + Math.round(part * 100) + " %"; tell(); } } } finally { w.close(); }
            }
        } finally { z.close(); }
        if (i == 1) V1Dest.close(); else V1Voz.release();
        String what = i == 1 ? V1Dest.FILE : "voz"; File from = new File(tmp, what), to = new File(dir, what);
        if (!from.exists()) throw new java.io.IOException("Ese archivo no es el paquete");
        wipe(to); if (!from.renameTo(to)) throw new java.io.IOException("No se pudo guardar"); wipe(tmp);
    }
    private static void wipe(File f) { File[] l = f.listFiles(); if (l != null) for (File x : l) wipe(x); f.delete(); }
}
