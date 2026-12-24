package com.stradaos.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** LAHLAHI’s Track: por dónde pasó cada viaje, para dibujar su recorrido. Se guarda solo en la pantalla (un archivo por viaje). */
final class V1Track {
    private V1Track() { }
    private static final int MAX = 400;   // puntos por viaje ya terminado
    private static long now0; private static double la0 = Double.NaN, lo0;

    private static File dir(Context c) { File d = new File(c.getFilesDir(), "recorridos"); d.mkdirs(); return d; }
    private static File live(Context c) { return new File(dir(c), "ahora.txt"); }

    /** Un punto del viaje que empezó en t0 (como mucho, uno cada 40 m). */
    static synchronized void add(Context c, long t0, double la, double lo) {
        try {
            if (t0 != now0) {
                List<double[]> l = read(live(c)); boolean same = !l.isEmpty() && (long) l.get(0)[0] == t0;
                if (!same) write(live(c), t0 + ",0\n", false);
                now0 = t0; la0 = Double.NaN;
            }
            if (!Double.isNaN(la0) && OfflineMap.distM(la, lo, la0, lo0) < 40) return;
            la0 = la; lo0 = lo;
            write(live(c), line(la, lo), true);
        } catch (Throwable ignored) { }
    }

    /** Termina el viaje t0 y lo guarda como t (el mismo, o el viaje al que se suma). */
    static synchronized void end(Context c, long t0, long t) {
        try {
            List<double[]> l = read(live(c)); live(c).delete(); now0 = 0; la0 = Double.NaN;
            if (l.size() < 3 || (long) l.get(0)[0] != t0) return;
            l.remove(0);
            File f = new File(dir(c), t + ".txt"); List<double[]> a = read(f); a.addAll(l);
            StringBuilder s = new StringBuilder(); float step = Math.max(1, a.size() / (float) MAX);
            for (float i = 0; i < a.size() - 1; i += step) s.append(line(a.get((int) i)[0], a.get((int) i)[1]));
            s.append(line(a.get(a.size() - 1)[0], a.get(a.size() - 1)[1]));
            write(f, s.toString(), false);
            File[] all = dir(c).listFiles();
            if (all != null && all.length > 130) { Arrays.sort(all); for (int i = 0; i < all.length - 120; i++) all[i].delete(); }
        } catch (Throwable ignored) { }
    }

    /** El recorrido de un viaje: lat, lon, lat, lon… (null si no se guardó). */
    static synchronized double[] load(Context c, long t, boolean isLive) {
        try {
            List<double[]> l = read(isLive ? live(c) : new File(dir(c), t + ".txt"));
            if (isLive) { if (l.isEmpty() || (long) l.get(0)[0] != t) return null; l.remove(0); }
            if (l.size() < 2) return null;
            double[] r = new double[l.size() * 2]; for (int i = 0; i < l.size(); i++) { r[2 * i] = l.get(i)[0]; r[2 * i + 1] = l.get(i)[1]; }
            return r;
        } catch (Throwable e) { return null; }
    }

    private static String line(double la, double lo) { return Math.round(la * 1e5) / 1e5 + "," + Math.round(lo * 1e5) / 1e5 + "\n"; }
    private static void write(File f, String s, boolean add) throws Exception { FileOutputStream o = new FileOutputStream(f, add); try { o.write(s.getBytes("UTF-8")); } finally { o.close(); } }
    private static List<double[]> read(File f) throws Exception {
        List<double[]> l = new ArrayList<double[]>(); if (!f.exists()) return l;
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
        try { String s; while ((s = r.readLine()) != null) { int i = s.indexOf(','); if (i > 0) try { l.add(new double[]{Double.parseDouble(s.substring(0, i)), Double.parseDouble(s.substring(i + 1))}); } catch (NumberFormatException ignored) { } } } finally { r.close(); }
        return l;
    }
}
