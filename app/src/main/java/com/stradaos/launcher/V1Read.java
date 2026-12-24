package com.stradaos.launcher;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LAHLAHI’s Track: lee los números de «Driving data» tal como los enseña la app del coche de la pantalla (com.ts.MainUI).
 * Solo está suscrito a esa app. Se usa cuando el servicio de datos (V1Ts) no trae el consumo: abre la pantalla de datos de
 * conducción, copia lo que pone en «Since start» y vuelve. Lo único que pulsa es «Driving data» y la flecha de página.
 */
public class V1Read extends AccessibilityService {
    static final class Data { int page = -1, min = -1, range = -1; float km = -1, l100 = -1, kmh = -1; long at; boolean ok() { return page == 0 && km >= 0 && l100 > 0; } }
    interface Done { void on(Data d); }

    private static V1Read me;
    static volatile Data last;            // última lectura de «Since start»
    static String log = "";
    static boolean on() { return me != null; }

    private final Handler h = new Handler(Looper.getMainLooper());
    private long lastRead;

    @Override protected void onServiceConnected() { me = this; }
    @Override public boolean onUnbind(Intent i) { me = null; return super.onUnbind(i); }
    @Override public void onDestroy() { me = null; super.onDestroy(); }
    @Override public void onInterrupt() { }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        long now = SystemClock.uptimeMillis();
        if (now - lastRead < 300) return;
        lastRead = now;
        try { look(); } catch (Throwable ignored) { }   // también cuando abres tú la pantalla
    }

    private static final class T { String s; Rect r = new Rect(); AccessibilityNodeInfo n; }

    private static void walk(AccessibilityNodeInfo n, List<T> texts, List<T> taps, int depth) {
        if (n == null || depth > 30) return;
        if (n.isVisibleToUser()) {
            CharSequence s = n.getText();
            T t = new T(); t.n = n; n.getBoundsInScreen(t.r);
            if (s != null && s.toString().trim().length() > 0) { t.s = s.toString().trim(); texts.add(t); }
            else if (n.isClickable()) taps.add(t);
        }
        for (int i = 0; i < n.getChildCount(); i++) walk(n.getChild(i), texts, taps, depth + 1);
    }

    private static final Pattern L100 = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*l\\s*/\\s*100"), KMH = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*km/h"),
        HOURS = Pattern.compile("(\\d+):(\\d{2})(?:\\s*h)?$"), KM = Pattern.compile("^(\\d+(?:[.,]\\d+)?)\\s*km$");
    private static float f(String s) { return Float.parseFloat(s.replace(',', '.')); }

    /** Saca los datos de los textos de la pantalla: a la izquierda los km del viaje, a la derecha la autonomía. */
    private static Data parse(List<T> ts) {
        Data d = new Data();
        int kmX = 0;
        for (T t : ts) {
            String s = t.s.toLowerCase(Locale.ROOT);
            Matcher m;
            if ((m = L100.matcher(s)).find()) d.l100 = f(m.group(1));
            else if ((m = KMH.matcher(s)).find()) d.kmh = f(m.group(1));
            else if ((m = KM.matcher(s)).find()) {
                float v = f(m.group(1));
                if (d.km < 0) { d.km = v; kmX = t.r.left; }
                else if (t.r.left < kmX) { d.range = Math.round(d.km); d.km = v; kmX = t.r.left; }
                else d.range = Math.round(v);
            }
            else if (s.contains("refuel") || s.contains("repost")) d.page = 1;
            else if (s.contains("long") && s.contains("term") || s.contains("largo plazo")) d.page = 2;
            else if (s.contains("since start") || s.contains("desde el inicio") || s.contains("desde la salida") || s.contains("desde el arranque")) d.page = 0;
        }
        if (d.l100 >= 0) for (T t : ts) {   // la hora de la barra de arriba no es la duración: esta va con «h»
            Matcher m = HOURS.matcher(t.s.toLowerCase(Locale.ROOT));
            if (m.find() && t.s.toLowerCase(Locale.ROOT).endsWith("h")) d.min = Integer.parseInt(m.group(1)) * 60 + Integer.parseInt(m.group(2));
        }
        d.at = System.currentTimeMillis();
        return d;
    }

    private List<T> texts = new ArrayList<T>(), taps = new ArrayList<T>();
    private Data look() {
        texts = new ArrayList<T>(); taps = new ArrayList<T>();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null || !V1Ts.PKG.contentEquals(root.getPackageName())) return null;
        walk(root, texts, taps, 0);
        Data d = parse(texts);
        if (d.ok()) last = d;
        return d;
    }

    private static boolean tap(AccessibilityNodeInfo n) {
        for (int i = 0; n != null && i < 6; i++, n = n.getParent()) if (n.isClickable()) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        return false;
    }

    private static boolean busy;
    static boolean busy() { return busy; }

    /** Abre la app del coche, lee «Since start» y vuelve a LAHLAHI’s Track. Llama siempre a done (null si no se pudo). */
    static void fetch(final Context c, final Done done) {
        final V1Read s = me;
        if (s == null || busy) { done.on(null); return; }
        busy = true;
        final long t0 = SystemClock.uptimeMillis(), wall = System.currentTimeMillis();
        try {
            c.startActivity(new Intent().setComponent(new ComponentName(V1Ts.PKG, "com.ts.can.CanMainActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable e) { busy = false; log = "no abre: " + e.getClass().getSimpleName(); done.on(null); return; }
        s.h.postDelayed(new Runnable() {
            int pages, opens; long wait; String step = "abriendo";
            public void run() {
                Data d = null;
                try {
                    d = s.look();
                    long now = SystemClock.uptimeMillis();
                    if (d != null && !d.ok() && now > wait) {
                        T menu = null;
                        for (T t : s.texts) { String x = t.s.toLowerCase(Locale.ROOT); if (x.equals("driving data") || x.startsWith("datos de conducc") || x.equals("datos de viaje")) menu = t; }
                        if (menu != null && d.l100 < 0) { if (opens++ < 2) { step = "menú"; tap(menu.n); wait = now + 900; } }
                        else if (d.page > 0 && pages++ < 3) {   // otra página: la flecha de la derecha, junto al título
                            T best = null; int w = s.getResources().getDisplayMetrics().widthPixels, hh = s.getResources().getDisplayMetrics().heightPixels;
                            for (T t : s.taps) if (t.r.centerX() > w * 0.7f && t.r.centerY() > hh * 0.12f && t.r.centerY() < hh * 0.55f && (best == null || t.r.width() < best.r.width())) best = t;
                            if (best != null) { step = "página"; best.n.performAction(AccessibilityNodeInfo.ACTION_CLICK); wait = now + 700; }
                        }
                    }
                } catch (Throwable e) { step = "error " + e.getClass().getSimpleName(); }
                boolean good = last != null && last.at >= wall;
                if (!good && SystemClock.uptimeMillis() - t0 < 7000) { s.h.postDelayed(this, 300); return; }
                StringBuilder sb = new StringBuilder(good ? "leído" : "no leído, paso: " + step + ". Textos: ");
                if (!good) for (int i = 0; i < Math.min(25, s.texts.size()); i++) sb.append(s.texts.get(i).s).append(" | ");
                log = sb.toString();
                busy = false;
                try { c.startActivity(new Intent(c, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); } catch (Throwable ignored) { }
                final Data r = good ? last : null;
                s.h.postDelayed(new Runnable() { public void run() { done.on(r); } }, 450);
            }
        }, 700);
    }
}
