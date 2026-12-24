package com.stradaos.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;

/**
 * StradaV1 / LAHLAHI’s Track: datos del coche en las pantallas TS / forfan (app de sistema com.ts.MainUI, MCU «TS-G5»,
 * procesador AutoChips 8257/8259…), que no son FYT.
 *
 * <ul>
 * <li><b>Temperatura exterior:</b> MainUI la escribe en la propiedad {@code forfan.user.info} («13,5℃»).</li>
 * <li><b>Ordenador de a bordo:</b> servicio {@code com.ts.MainUI/com.ts.can.carinfo.CarInfoService}
 *     (interfaz {@code com.ts.can.carinfo.ICarInfoService}), transacción 6 = requestCarBaseInfo(), un int[82]:
 *     11 AveOil, 12 InstantOil, 13 EndurOil (autonomía), 14 Distance, 39 AveSpeed, 40/41 DriveDis, 67 OutTemp…
 *     Solo se LEE (nunca se llaman los métodos que mandan órdenes al CAN) y nunca se guarda ni enseña el VIN (42–58).</li>
 * </ul>
 * Fuentes: github.com/P13rlU/android-car-radio-tweaks (MIT) y github.com/zsabbasi/ev-range-headunit (Apache-2.0).
 */
final class V1Ts implements ServiceConnection {
    static final String PKG = "com.ts.MainUI";
    private static final String DESCRIPTOR = "com.ts.can.carinfo.ICarInfoService";
    private static final int TX_BASE_INFO = 6;

    static final String[] NAMES = new String[82];
    static {
        String[] n = {"Avalid", "SpeedDw", "Speed", "Rpm", "WaterTemp", "TpmsDw", "Tpms0", "Tpms1", "Tpms2", "Tpms3",
            "OilDw", "AveOil", "InstantOil", "EndurOil", "Distance", "BatV", "DistanceDw", "TurnLeft", "TurnRight",
            "DriveSafe", "HighBeam", "LowBeam", "FootBrake", "HandBrake", "Stalls", "Ill", "WarnLed", "FrontFog", "RearFog",
            "Jqmwz", "Syyl", "Lqywd", "Jyyl", "Dqyl", "Syyw", "Zcbz", "PassengerSafe", "Bsqyw", "RearOpen", "AveSpeed",
            "DriveDis1", "DriveDis2"};
        for (int i = 0; i < n.length; i++) NAMES[i] = n[i];
        for (int i = 42; i <= 58; i++) NAMES[i] = "VIN";
        String[] m = {"WidthLight", "WiperSpeed", "Door1", "Door2", "Door3", "Door4", "Door5", "Door6", "OutTemp", "OilTemp",
            "DoorLock", "ChargeSta", "WarnSta", "ACC", "Fdjqdhsj", "Jqwd", "Ymtbxdwz", "Maintenance", "Soc", "DriveMode",
            "Belt1", "Belt2", "Belt3"};
        for (int i = 0; i < m.length; i++) NAMES[59 + i] = m[i];
    }

    /** ¿Tiene la app de sistema com.ts.MainUI? */
    static boolean detect(Context c) {
        try { c.getPackageManager().getPackageInfo(PKG, 0); return true; } catch (Throwable e) { return false; }
    }

    /** Temperatura exterior en décimas de °C desde la propiedad de MainUI, o Integer.MIN_VALUE. */
    static int tempDeci() {
        String v = prop("forfan.user.info");
        if (v.length() == 0) return Integer.MIN_VALUE;
        StringBuilder num = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char ch = v.charAt(i);
            if (ch >= '0' && ch <= '9' || ch == '-') num.append(ch);
            else if (ch == ',' || ch == '.') num.append('.');
            else if (num.length() > 0) break;
        }
        try {
            float t = Float.parseFloat(num.toString());
            return t > -50 && t < 70 ? Math.round(t * 10) : Integer.MIN_VALUE;
        } catch (Throwable e) { return Integer.MIN_VALUE; }
    }

    static String prop(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Object v = sp.getMethod("get", String.class, String.class).invoke(null, key, "");
            return v == null ? "" : v.toString().trim();
        } catch (Throwable e) { return ""; }
    }

    // ───────────────────────── ordenador de a bordo ─────────────────────────

    private final Context ctx;
    private HandlerThread thread;
    private Handler handler;
    private volatile IBinder binder;
    private boolean bound;
    /** Última lectura (sin el VIN: esas casillas se dejan a 0), o null. */
    volatile int[] base;
    volatile long at;
    volatile String state = "sin conectar";

    V1Ts(Context c) { ctx = c.getApplicationContext(); }

    synchronized void start() {
        if (thread != null) return;
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName(PKG, "com.ts.can.carinfo.CarInfoService"));
            bound = ctx.bindService(i, this, Context.BIND_AUTO_CREATE);
            state = bound ? "conectando" : "no se pudo conectar";
        } catch (Throwable e) { state = "error: " + e; }
        thread = new HandlerThread("v1ts");
        thread.start();
        handler = new Handler(thread.getLooper());
        handler.post(poll);
    }

    synchronized void stop() {
        if (handler != null) handler.removeCallbacks(poll);
        if (thread != null) { thread.quit(); thread = null; handler = null; }
        if (bound) { try { ctx.unbindService(this); } catch (Throwable ignored) { } bound = false; }
    }

    public void onServiceConnected(ComponentName n, IBinder s) { binder = s; state = "conectado"; }
    public void onServiceDisconnected(ComponentName n) { binder = null; state = "desconectado"; }

    private final Runnable poll = new Runnable() { public void run() {
        try { readOnce(); } catch (Throwable e) { state = "error: " + e.getClass().getSimpleName(); }
        Handler hh = handler;
        if (hh != null) hh.postDelayed(this, 1000);
    }};

    private void readOnce() throws Exception {
        IBinder b = binder;
        if (b == null || !b.isBinderAlive()) {   // la app del coche se reinició o no estaba lista: se vuelve a pedir cada 10 s
            long now = System.currentTimeMillis();
            if (now - retry > 10000) {
                retry = now;
                try { if (bound) ctx.unbindService(this); } catch (Throwable ignored) { }
                try {
                    bound = ctx.bindService(new Intent().setComponent(new ComponentName(PKG, "com.ts.can.carinfo.CarInfoService")), this, Context.BIND_AUTO_CREATE);
                    if (!bound) state = "la app del coche no acepta la conexión";
                } catch (Throwable e) { bound = false; state = "error: " + e; }
            }
            return;
        }
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(DESCRIPTOR);
            b.transact(TX_BASE_INFO, d, r, 0);
            r.readException();
            int[] v = r.createIntArray();
            if (v != null) {
                for (int i = 42; i <= 58 && i < v.length; i++) v[i] = 0;   // el VIN no se guarda
                for (int i = 0; i < v.length && i < alive.length; i++) if (v[i] != 0 && v[i] != 65535) alive[i] = true;
                base = v;
                at = System.currentTimeMillis();
                state = "leyendo (" + v.length + " datos)";
            }
        } finally { d.recycle(); r.recycle(); }
    }

    /** Repaso, solo lectura, de los datos sueltos (tx 25) y de la clase de caja CAN (tx 26): qué responde que no sea cero. */
    volatile String extra = "";
    void scan() {
        Handler hh = handler;
        if (hh == null) return;
        extra = "repasando…";
        hh.post(new Runnable() { public void run() {
            StringBuilder sb = new StringBuilder();
            int n = 0, err = 0;
            for (int i = 0; i < 256; i++) { String r = ask(25, null, i); if (r == null) { if (++err > 5 && n == 0) break; } else if (r.length() > 0) { n++; if (n <= 24) sb.append(String.format(java.util.Locale.ROOT, "%02X ", i)).append(r).append('\n'); } }
            sb.insert(0, "Sueltos: " + n + (err > 0 ? " (" + err + " errores)" : "") + "\n");
            for (String k : new String[]{"GetCanFsTp", "GetSubType"}) { String r = ask(26, k, 0); sb.append(k).append(' ').append(r == null ? "error" : r).append('\n'); }
            extra = sb.toString();
        } });
    }
    /** null = error, "" = todo a cero. */
    private String ask(int tx, String str, int arg) {
        IBinder b = binder;
        if (b == null) return null;
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(DESCRIPTOR);
            if (str != null) d.writeString(str);
            d.writeInt(arg);
            if (!b.transact(tx, d, r, 0)) return null;
            r.readException();
            StringBuilder sb = new StringBuilder(); boolean any = false; int len = 0;
            while (r.dataAvail() >= 4 && len++ < 40) { int v = r.readInt(); if (v != 0 && len > 1) any = true; sb.append(v).append(' '); }
            if (len == 1) any = !"0 ".contentEquals(sb);
            String t = sb.toString().trim();
            // nunca se enseña nada que parezca el número de bastidor (17 letras o cifras seguidas)
            int run = 0; for (String x : t.split(" ")) { int v; try { v = Integer.parseInt(x); } catch (Throwable e) { v = 0; } run = v >= 48 && v <= 90 ? run + 1 : 0; if (run >= 12) return "(oculto)"; }
            return any ? t : "";
        } catch (Throwable e) { return null; } finally { d.recycle(); r.recycle(); }
    }

    private long retry = System.currentTimeMillis();
    /** Casillas que alguna vez han traído algo: un 0 en las demás no significa «apagado», significa que el coche no las llena. */
    final boolean[] alive = new boolean[128];
    boolean has(int i) { return fresh() && i < alive.length && alive[i]; }

    boolean fresh() { return base != null && System.currentTimeMillis() - at < 5000; }

    /** Consumo medio en L/100 km (índice 11, AveOil), con la escala adivinada (×1, ×10 o ×100), o NaN. */
    float aveL100() {
        int v = get(11);
        if (v == Integer.MIN_VALUE || v <= 0) {   // no llega por el servicio: lo último leído en «Driving data» en este viaje
            V1Read.Data d = V1Read.last;
            return d != null && d.l100 > 0 && System.currentTimeMillis() - d.at < 600000 ? d.l100 : Float.NaN;
        }
        float l = v < 30 ? v : v < 400 ? v / 10f : v < 4000 ? v / 100f : Float.NaN;
        return l >= 2 && l <= 30 ? l : Float.NaN;
    }

    /** Autonomía en km (índice 13, EndurOil), o -1. */
    int rangeKm() {
        int v = get(13);
        if (v > 0 && v < 2000) return v;
        V1Read.Data d = V1Read.last;
        return d != null && d.range > 0 && System.currentTimeMillis() - d.at < 600000 ? d.range : -1;
    }

    int get(int i) { int[] v = base; return fresh() && v != null && i < v.length ? v[i] : Integer.MIN_VALUE; }
}
