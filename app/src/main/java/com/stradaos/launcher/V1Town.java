package com.stradaos.launcher;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/** LAHLAHI’s Track: en qué pueblo está un punto, sin internet (7.000 pueblos y ciudades de España, de Overture Maps). */
final class V1Town {
    private V1Town() { }
    private static String[] n; private static float[] y, x; private static byte[] w;

    static synchronized String at(Context c, double la, double lo) {
        if (Double.isNaN(la) || Double.isNaN(lo)) return "";
        try {
            if (n == null) {
                String[] a = new String[7300]; float[] b = new float[7300], d = new float[7300]; byte[] e = new byte[7300]; int i = 0;
                BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("nx/pueblos.txt"), "UTF-8"), 1 << 15);
                try { String s; while ((s = r.readLine()) != null && i < a.length) { String[] q = s.split("\\|"); a[i] = q[0]; b[i] = Integer.parseInt(q[1]) / 1e5f; d[i] = Integer.parseInt(q[2]) / 1e5f; e[i++] = Byte.parseByte(q[3]); } } finally { r.close(); }
                y = b; x = d; w = e; n = a;
            }
            double k = Math.cos(Math.toRadians(la)) * 111.32, best = 14; String s = "";   // las ciudades grandes llegan más lejos
            for (int i = 0; i < n.length && n[i] != null; i++) { double dy = (y[i] - la) * 110.57; if (Math.abs(dy) > 40) continue; double dx = (x[i] - lo) * k, z = Math.sqrt(dx * dx + dy * dy) / (1 + 0.7 * w[i]); if (z < best) { best = z; s = n[i]; } }
            return s;
        } catch (Throwable e) { return ""; }
    }
}
