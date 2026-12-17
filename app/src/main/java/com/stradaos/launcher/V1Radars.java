package com.stradaos.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * StradaV1: radares de España sin internet (fijos, de tramo y zonas de radar móvil), de assets/v1/radares.csv.
 * La lista la baja la compilación del feed abierto «Radares Anunciados» (ODbL 1.0: DGT, SCT, Navarra, País Vasco,
 * ayuntamientos y OpenStreetMap). Cada línea: lat,lon,tipo(F/S/T/M),límite,rumbo(-1 si no se sabe).
 */
final class V1Radars {
    static volatile boolean ready;
    private static float[] la = new float[0], lo = new float[0];
    private static short[] sp = new short[0], brg = new short[0];
    private static char[] kind = new char[0];
    private static final HashMap<Long, int[]> grid = new HashMap<Long, int[]>();   // celdas de 0,05°
    private static boolean loading;

    private static long cell(double a, double o) { return ((long) Math.floor(a * 20) << 32) ^ ((long) Math.floor(o * 20) & 0xffffffffL); }

    static synchronized void load(final Context c) {
        if (ready || loading || c == null) return;
        loading = true;
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            ArrayList<String[]> rows = new ArrayList<String[]>();
            try {
                BufferedReader r = new BufferedReader(new InputStreamReader(app.getAssets().open("v1/radares.csv"), "UTF-8"));
                String line;
                while ((line = r.readLine()) != null) {
                    String[] f = line.split(",");
                    if (f.length >= 5) rows.add(f);
                }
                r.close();
            } catch (Throwable ignored) { }   // sin la lista (la compilación no pudo bajarla): nada
            int n = rows.size();
            float[] a = new float[n], o = new float[n];
            short[] s = new short[n], b = new short[n];
            char[] k = new char[n];
            HashMap<Long, ArrayList<Integer>> g = new HashMap<Long, ArrayList<Integer>>();
            for (int i = 0; i < n; i++) {
                String[] f = rows.get(i);
                try {
                    a[i] = Float.parseFloat(f[0]); o[i] = Float.parseFloat(f[1]);
                    k[i] = f[2].length() > 0 ? f[2].charAt(0) : 'F';
                    s[i] = (short) Integer.parseInt(f[3]); b[i] = (short) Integer.parseInt(f[4]);
                } catch (Throwable e) { a[i] = 0; o[i] = 0; b[i] = -1; continue; }
                long key = cell(a[i], o[i]);
                ArrayList<Integer> l = g.get(key);
                if (l == null) { l = new ArrayList<Integer>(); g.put(key, l); }
                l.add(i);
            }
            synchronized (V1Radars.class) {
                la = a; lo = o; sp = s; brg = b; kind = k;
                grid.clear();
                for (java.util.Map.Entry<Long, ArrayList<Integer>> e : g.entrySet()) {
                    int[] v = new int[e.getValue().size()];
                    for (int q = 0; q < v.length; q++) v[q] = e.getValue().get(q);
                    grid.put(e.getKey(), v);
                }
                ready = true;
            }
        }}).start();
    }

    static int count() { return la.length; }

    /** Índices de los radares a menos de ~5 km (las celdas de alrededor). */
    static synchronized int[] near(double a, double o) {
        if (!ready) return new int[0];
        ArrayList<Integer> out = new ArrayList<Integer>();
        long ca = (long) Math.floor(a * 20), co = (long) Math.floor(o * 20);
        for (long da = -1; da <= 1; da++) for (long dO = -1; dO <= 1; dO++) {
            int[] v = grid.get(((ca + da) << 32) ^ ((co + dO) & 0xffffffffL));
            if (v != null) for (int i : v) out.add(i);
        }
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static double lat(int i) { return la[i]; }
    static double lon(int i) { return lo[i]; }
    static int limit(int i) { return sp[i]; }
    static int bearing(int i) { return brg[i]; }
    static char kind(int i) { return kind[i]; }
}
