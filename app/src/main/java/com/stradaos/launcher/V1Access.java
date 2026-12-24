package com.stradaos.launcher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.provider.Settings;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Locale;

/**
 * LAHLAHI’s Track: encender la lectura de «Driving data» ({@link V1Read}) en pantallas que esconden el menú de Accesibilidad.
 * Primero se prueban las entradas que suele tener la app de Ajustes. Si no hay ninguna y el usuario lo pide con su botón,
 * se activa ese permiso (solo el de esta app) con la depuración que la propia pantalla traiga abierta.
 */
final class V1Access {
    private V1Access() { }
    static final int MENU = 1, LIST = 2, NONE = 0;
    static volatile String log = "";

    /** Abre el menú de Accesibilidad. MENU = abierto; LIST = solo se pudo abrir Ajustes; NONE = nada. */
    static int open(Activity a) {
        String st = "com.android.settings", frag = "com.android.settings.accessibility.AccessibilitySettings";
        Intent[] t = {
            new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            new Intent().setComponent(new ComponentName(st, st + ".Settings$AccessibilitySettingsActivity")),
            new Intent().setComponent(new ComponentName(st, st + ".Settings")).putExtra(":settings:show_fragment", frag),
            new Intent(Settings.ACTION_SETTINGS).putExtra(":settings:show_fragment", frag),
            new Intent().setComponent(new ComponentName(st, st + ".SubSettings")).putExtra(":settings:show_fragment", frag),
            new Intent(Settings.ACTION_SETTINGS)};
        for (int i = 0; i < t.length; i++) try {
            t[i].addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            a.startActivity(t[i]);
            log = "ajustes: vía " + (i + 1);
            return i < 2 ? MENU : LIST;   // las demás pueden acabar en la lista general
        } catch (Throwable ignored) { }
        log = "ajustes: ninguna vía";
        return NONE;
    }

    private static String me(Context c) { return c.getPackageName() + "/" + V1Read.class.getName(); }

    /** Añade SOLO el servicio de esta app a los que ya estuvieran activados. Fuera del hilo principal. */
    static boolean grant(Context c) {
        String cur = "";
        try { cur = Settings.Secure.getString(c.getContentResolver(), "enabled_accessibility_services"); } catch (Throwable ignored) { }
        if (cur == null || !cur.matches("[A-Za-z0-9_./:$]*")) cur = "";
        String all = cur.contains(me(c)) ? cur : cur.length() > 0 ? cur + ":" + me(c) : me(c);
        String cmd = "settings put secure enabled_accessibility_services '" + all + "'; settings put secure accessibility_enabled 1";
        String r1 = adb(cmd);
        if (wait(c)) { log = "activado (depuración)"; return true; }
        String r2 = su(cmd);
        if (wait(c)) { log = "activado (su)"; return true; }
        log = "depuración: " + r1 + " · su: " + r2;
        return false;
    }
    private static boolean wait(Context c) { for (int i = 0; i < 12 && !V1Read.on(); i++) try { Thread.sleep(250); } catch (InterruptedException e) { break; } return V1Read.on(); }

    private static String su(String cmd) {
        for (String[] a : new String[][]{{"su", "-c", cmd}, {"su", "0", "sh", "-c", cmd}}) try {
            final Process p = Runtime.getRuntime().exec(a);
            p.getOutputStream().close();
            for (int i = 0; i < 30; i++) { try { return p.exitValue() == 0 ? "ok" : "no (" + p.exitValue() + ")"; } catch (IllegalThreadStateException e) { Thread.sleep(100); } }
            p.destroy();
        } catch (Throwable ignored) { }
        return "no hay";
    }

    // ── cliente mínimo de la depuración de la propia pantalla (127.0.0.1) ──
    private static final int CNXN = 0x4e584e43, OPEN = 0x4e45504f, OKAY = 0x59414b4f, WRTE = 0x45545257, CLSE = 0x45534c43, AUTH = 0x48545541;
    private static void send(OutputStream o, int cmd, int a, int b, byte[] d) throws Exception {
        int sum = 0; for (byte x : d) sum += x & 255;
        ByteBuffer h = ByteBuffer.allocate(24 + d.length).order(ByteOrder.LITTLE_ENDIAN);
        h.putInt(cmd).putInt(a).putInt(b).putInt(d.length).putInt(sum).putInt(~cmd).put(d);
        o.write(h.array()); o.flush();
    }
    private static void full(InputStream i, byte[] b) throws Exception { int n = 0; while (n < b.length) { int r = i.read(b, n, b.length - n); if (r < 0) throw new java.io.EOFException(); n += r; } }
    private static int[] recv(InputStream i) throws Exception {
        byte[] h = new byte[24]; full(i, h);
        ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        int c = b.getInt(), a0 = b.getInt(), a1 = b.getInt(), n = b.getInt();
        if (n < 0 || n > 1 << 20) throw new java.io.IOException("respuesta rara");
        full(i, new byte[n]);
        return new int[]{c, a0, a1};
    }
    static int port() {
        for (String k : new String[]{"service.adb.tcp.port", "persist.adb.tcp.port"}) try { int p = Integer.parseInt(V1Ts.prop(k)); if (p > 0) return p; } catch (Throwable ignored) { }
        return 5555;
    }
    private static String adb(String cmd) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress("127.0.0.1", port()), 1500);
            s.setSoTimeout(6000);
            InputStream in = s.getInputStream(); OutputStream out = s.getOutputStream();
            send(out, CNXN, 0x01000000, 4096, "host::\0".getBytes("UTF-8"));
            int[] r = recv(in);
            if (r[0] == AUTH) return "abierta, pero pide clave";
            if (r[0] != CNXN) return "respuesta rara";
            send(out, OPEN, 1, 0, ("shell:" + cmd + "\0").getBytes("UTF-8"));
            for (int i = 0; i < 50; i++) {
                r = recv(in);
                if (r[0] == WRTE) send(out, OKAY, 1, r[1], new byte[0]);
                else if (r[0] == CLSE) return "ok";
            }
            return "sin final";
        } catch (java.net.ConnectException e) { return "cerrada";
        } catch (Throwable e) { return e.getClass().getSimpleName();
        } finally { try { s.close(); } catch (Throwable ignored) { } }
    }

    /** Pantallas de la app del coche que podrían enseñar los datos de viaje, y si se dejan abrir desde fuera. */
    static String screens(Context c) {
        StringBuilder sb = new StringBuilder();
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(V1Ts.PKG, PackageManager.GET_ACTIVITIES);
            int all = 0, n = 0;
            for (ActivityInfo a : p.activities) {
                all++;
                String s = a.name.toLowerCase(Locale.ROOT);
                if (s.contains("golf") && (s.contains("dri") || s.contains("data") || s.contains("trip") || s.contains("oil") || s.contains("main")) && n++ < 14)
                    sb.append(a.exported ? "+ " : "- ").append(a.name.substring(a.name.lastIndexOf('.') + 1)).append('\n');
            }
            sb.insert(0, "Pantallas (" + all + "):\n");
        } catch (Throwable e) { sb.append("Pantallas: ").append(e.getClass().getSimpleName()).append('\n'); }
        return sb.toString();
    }
}
