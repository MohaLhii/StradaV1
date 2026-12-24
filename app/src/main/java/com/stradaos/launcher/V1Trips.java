package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/** LAHLAHI’s Track: «Mis viajes» (la lista, con el gasto del mes) y el resumen de un viaje con el dibujo de su recorrido. */
final class V1Trips extends Nx.Piece {
    interface Act { void close(); void fuel(); void fix(Nx.Trip t); void open(Nx.Trip t); void list(); double[] track(Nx.Trip t); }

    final List<Nx.Trip> list; final Nx.Trip one; final String title, note; final float price; int range = -1;
    private final Act act; private final Nx.Body body; private final Path bg = new Path(), way = new Path(), seg = new Path();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final RectF r = new RectF(); private final PathMeasure pm = new PathMeasure(way, false);
    private double[] pts; private float[] a = new float[2], b = new float[2]; private float in; private boolean ready;
    private float scroll, vel, grab, downY, downX; private boolean drag; private int month;   // 0 = este mes, 1 = el anterior…

    /** one = null: la lista; si no, el resumen de ese viaje. */
    V1Trips(Context c, float k, boolean light, List<Nx.Trip> list, Nx.Trip one, String title, String note, float price, Act act) {
        super(c, k, light); this.list = list; this.one = one; this.title = title; this.note = note; this.price = price; this.act = act; body = new Nx.Body(light);
    }

    private static String fmt(String f, long t) { return new SimpleDateFormat(f, Nx.ES).format(new Date(t)).replace(".", ""); }
    private static String cap(String s) { return s.length() == 0 ? s : s.substring(0, 1).toUpperCase(Nx.ES) + s.substring(1); }
    private float t(Canvas c, String s, float x, float y, float z, int col, android.graphics.Typeface f, Paint.Align al) { return Nx.text(c, s, x, y, z, col, f, al); }
    private void box(Canvas c, float x, float y, float w, float h, float q, int col) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(col); r.set(x, y, x + w, y + h); c.drawRoundRect(r, q, q, p); }
    private void button(Canvas c, float x, float y, float w, float h, String s, boolean red, int z) {
        boolean on = down == z; box(c, x, y, w, h, 18, red ? on ? Nx.RED_LO : Nx.RED : on ? Nx.RED : light ? 0x1F000000 : 0x24FFFFFF);
        t(c, s, x + w / 2, y + h / 2 + 8, 23, red || on ? 0xFFFFFFFF : Nx.ink(light), Nx.semi(), Paint.Align.CENTER);
    }

    @Override void paint(Canvas c, float w, float h) {
        Nx.sheet(c, body, bg, w, h);
        float dt = dt(); if (in < 1) in = Math.min(1, in + dt / 1.1f);
        if (one != null) detail(c, w, h); else rows(c, w, h, dt);
        if (in < 1 || Math.abs(vel) > 4) again(); else rest();
    }

    // ───────────────────────── resumen de un viaje ─────────────────────────
    private static final float PX = 24, PY = 26, PW = 520;
    private void fit(float h) {
        ready = true; pts = act.track(one); if (pts == null || pts.length < 4) { pts = null; return; }
        double y0 = 90, y1 = -90, x0 = 180, x1 = -180; for (int i = 0; i < pts.length; i += 2) { y0 = Math.min(y0, pts[i]); y1 = Math.max(y1, pts[i]); x0 = Math.min(x0, pts[i + 1]); x1 = Math.max(x1, pts[i + 1]); }
        double k = Math.cos(Math.toRadians((y0 + y1) / 2)), ww = Math.max(1e-4, (x1 - x0) * k), hh = Math.max(1e-4, y1 - y0); float ph = h - 47, iw = PW - 150, ih = ph - 190;
        double q = Math.min(iw / ww, ih / hh); float ox = PX + PW / 2 - (float) (ww * q / 2), oy = PY + ph / 2 - (float) (hh * q / 2);
        way.reset(); float lx = 0, ly = 0;
        for (int i = 0; i < pts.length; i += 2) {
            float x = ox + (float) ((pts[i + 1] - x0) * k * q), y = oy + (float) ((y1 - pts[i]) * q);
            if (i == 0) { way.moveTo(x, y); a[0] = x; a[1] = y; } else way.quadTo(lx, ly, (lx + x) / 2, (ly + y) / 2);
            lx = x; ly = y;
        }
        way.lineTo(lx, ly); b[0] = lx; b[1] = ly; pm.setPath(way, false);
    }
    /** Nombre y hora junto a un extremo, sin salirse del recuadro ni pisar el otro. */
    private void end(Canvas c, float[] at, float[] other, String name, String when, float h) {
        name = Nx.fit(name, 29, Nx.bold(), 330); float tw = Math.max(Nx.width(name, 29, Nx.bold()), Nx.width(when, 20, Nx.med())); boolean up = at[1] <= other[1];
        float x = at[0], y; Paint.Align al = Paint.Align.CENTER;
        if (x - tw / 2 < PX + 22) { x = PX + 22; al = Paint.Align.LEFT; } else if (x + tw / 2 > PX + PW - 22) { x = PX + PW - 22; al = Paint.Align.RIGHT; }
        y = up ? at[1] - 54 : at[1] + 52;
        t(c, name, x, y, 29, Nx.ink(light), Nx.bold(), al); t(c, when, x, y + 26, 20, Nx.soft(light), Nx.med(), al);
    }
    private void detail(Canvas c, float w, float h) {
        if (!ready) fit(h);
        float ph = h - 47; r.set(PX, PY, PX + PW, PY + ph); p.setStyle(Paint.Style.FILL); p.setShader(null); p.setColor(light ? 0xFFF1F3F4 : 0xFF0B0C0E); c.drawRoundRect(r, 20, 20, p);
        c.save(); c.clipRect(PX, PY, PX + PW, PY + ph); p.setColor(0xFFFFFFFF); p.setShader(new RadialGradient(PX + PW * 0.6f, PY + ph * 0.55f, 340, Nx.alpha(Nx.RED, light ? 0.10f : 0.16f), Nx.alpha(Nx.RED, 0), Shader.TileMode.CLAMP)); c.drawRoundRect(r, 20, 20, p); p.setShader(null);
        p.setColor(light ? 0x12000000 : 0x10FFFFFF); for (int i = 1; i < 6; i++) { c.drawRect(PX + i * 86.7f, PY, PX + i * 86.7f + 1, PY + ph, p); c.drawRect(PX, PY + i * ph / 6, PX + PW, PY + i * ph / 6 + 1, p); }
        String from = one.a.length() > 0 ? one.a : "Salida", to = one.live ? one.b.length() > 0 && !one.b.equals(one.a) ? one.b : "Aquí" : one.b.length() > 0 ? one.b : "Llegada", t0 = (one.a.length() > 0 ? "Salida " : "") + fmt("HH:mm", one.t), t1 = one.live ? "Ahora" : (one.b.length() > 0 ? "Llegada " : "") + fmt("HH:mm", one.t + one.min * 60000);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        if (pts == null) {   // viajes de antes de guardar el recorrido: solo salida y llegada
            a[0] = PX + 130; a[1] = PY + 150; b[0] = PX + 390; b[1] = PY + ph - 150; p.setStyle(Paint.Style.FILL); p.setColor(Nx.alpha(Nx.soft(light), 0.45f));
            for (int i = 1; i < 14; i++) { float f = i / 14f; c.drawCircle(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, 2.6f, p); }
        } else {
            seg.reset(); pm.getSegment(0, pm.getLength() * Nx.ease(in), seg, true);
            p.setStrokeWidth(22); p.setColor(Nx.alpha(Nx.RED, 0.26f)); c.drawPath(seg, p); p.setStrokeWidth(9); p.setColor(light ? Nx.RED : 0xFFFF3B42); c.drawPath(seg, p);
        }
        p.setStyle(Paint.Style.FILL); p.setColor(light ? 0xFFFFFFFF : 0xFF0B0C0E); c.drawCircle(a[0], a[1], 14, p); p.setColor(light ? 0xFF14171A : 0xFFFFFFFF); c.drawCircle(a[0], a[1], 9.5f, p);
        p.setColor(0xFFFFFFFF); c.drawCircle(b[0], b[1], 18.5f, p); p.setColor(Nx.RED); c.drawCircle(b[0], b[1], 13.5f, p);
        end(c, a, b, from, t0, h); end(c, b, a, to, t1, h); c.restore();
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(light ? 0x24000000 : 0x24FFFFFF); r.set(PX, PY, PX + PW, PY + ph); c.drawRoundRect(r, 20, 20, p); p.setStyle(Paint.Style.FILL);
        // a la derecha: lo que ha costado y lo demás
        float x = 576, x2 = x + (w - 24 - x) / 2;
        t(c, one.live && title.length() == 0 ? "Viaje en marcha" : title.length() > 0 ? title : "Viaje", x, 54, 22, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); t(c, cap(fmt("EEEE d 'de' MMMM", one.t)), x, 79, 19.5f, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
        Nx.closeBtn(c, w - 50, 51, light, down == 1);
        String eur = String.format(Nx.ES, "%.2f €", one.eur * Nx.ease(in * 1.4f)); float z = 124; while (z > 60 && Nx.width(eur, z, Nx.bold()) > w - 24 - x) z -= 2; t(c, eur, x - 4, 213, z, Nx.ink(light), Nx.bold(), Paint.Align.LEFT);
        t(c, String.format(Nx.ES, "%.2f litros a %.3f €/L", one.km * one.l100 / 100f, one.km * one.l100 > 0.5f ? one.eur / (one.km * one.l100 / 100f) : price), x, 250, 21, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
        p.setColor(Nx.groove(light)); c.drawRect(x, 278, w - 24, 279.4f, p);
        String[] n = {String.format(Nx.ES, one.km >= 100 ? "%.0f" : "%.1f", one.km), one.min >= 60 ? one.min / 60 + ":" + (one.min % 60 < 10 ? "0" : "") + one.min % 60 : String.valueOf(one.min), String.format(Nx.ES, "%.1f", one.l100), String.valueOf(one.min > 0 ? Math.round(one.km / (one.min / 60f)) : 0)}, u = {"km", one.min >= 60 ? "horas" : "min", "L/100", "km/h de media"};
        for (int i = 0; i < 4; i++) { float gx = i % 2 == 0 ? x : x2, gy = i < 2 ? 336 : 398; gx += t(c, n[i], gx, gy, 44, Nx.ink(light), Nx.bold(), Paint.Align.LEFT) + 9; t(c, u[i], gx, gy, 21, Nx.soft(light), Nx.med(), Paint.Align.LEFT); }
        float y = 449, avg = mean(); if (!Float.isNaN(avg)) {
            float d = one.eur - avg; String s = String.format(Nx.ES, "%.2f € %s", Math.abs(d), d <= 0 ? "menos" : "más"); float q = x + t(c, Math.abs(d) < 0.005f ? "Has gastado lo mismo" : "Has gastado ", x, y, 20, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
            if (Math.abs(d) >= 0.005f) q += t(c, s, q, y, 20, d <= 0 ? light ? 0xFF1C7F3A : 0xFF5BD88A : light ? 0xFFB4541A : 0xFFFFB454, Nx.bold(), Paint.Align.LEFT); t(c, " que tu media aquí", q, y, 20, Nx.soft(light), Nx.med(), Paint.Align.LEFT); y += 27;
        } else if (note != null) { t(c, Nx.fit(note, 20, Nx.med(), w - 24 - x), x, y, 20, Nx.soft(light), Nx.med(), Paint.Align.LEFT); y += 27; }
        if (range > 0) t(c, "Te quedan " + range + " km de gasoil", x, y, 20, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
        float by = h - 79, bw = (w - 24 - x - 12) / 2; if (!one.live) button(c, x, by, bw, 58, "Corregir", false, 2);
        button(c, one.live ? x : x + bw + 12, by, one.live ? bw * 2 + 12 : bw, 58, "Mis viajes", true, 3);
    }
    /** Lo que suele costar este mismo trayecto (NaN si es la primera vez). */
    private float mean() {
        if (one.live || one.a.length() == 0 || one.b.length() == 0 || one.a.equals(one.b)) return Float.NaN; float s = 0; int n = 0;
        for (Nx.Trip q : list) if (q.t != one.t && !q.live && q.a.equals(one.a) && q.b.equals(one.b) && q.km > one.km * 0.75f && q.km < one.km * 1.3f) { s += q.eur; n++; }
        return n == 0 ? Float.NaN : s / n;
    }

    // ───────────────────────── la lista ─────────────────────────
    private static final float RH = 66;
    private boolean live() { return !list.isEmpty() && list.get(list.size() - 1).live; }
    private int done() { return list.size() - (live() ? 1 : 0); }
    private float top() { return live() ? 210 : 98; }
    private float bottom(float h) { return h - 46; }
    private float maxScroll(float h) { return Math.max(0, done() * RH - (bottom(h) - top())); }
    private String when(long t) {
        Calendar n = Calendar.getInstance(), q = Calendar.getInstance(); q.setTimeInMillis(t); int d = n.get(Calendar.DAY_OF_YEAR) - q.get(Calendar.DAY_OF_YEAR); boolean y = n.get(Calendar.YEAR) == q.get(Calendar.YEAR);
        return y && d == 0 ? "Hoy " + fmt("HH:mm", t) : y && d == 1 ? "Ayer " + fmt("HH:mm", t) : y && n.get(Calendar.MONTH) == q.get(Calendar.MONTH) ? cap(fmt("EEE d", t)) : fmt("d MMM", t);
    }
    private void rows(Canvas c, float w, float h, float dt) {
        t(c, "Mis viajes", 36, 65, 38, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); if (note != null) t(c, Nx.fit(note, 19, Nx.med(), w - 340), 228, 64, 19, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
        Nx.closeBtn(c, w - 50, 51, light, down == 1);
        if (!drag && Math.abs(vel) > 4) { scroll += vel * dt; vel *= (float) Math.exp(-dt * 4.2f); } scroll = Math.max(0, Math.min(maxScroll(h), scroll)); if (scroll == 0 || scroll == maxScroll(h)) if (!drag) vel = 0;
        float R0 = 668, T = top();
        if (live()) {
            Nx.Trip q = list.get(list.size() - 1); r.set(28, 95, R0, 195); p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); p.setShader(new LinearGradient(0, 95, 0, 195, down == 5 ? 0xFFB8141C : 0xFFEE3A42, down == 5 ? 0xFF8E1016 : 0xFFB8141C, Shader.TileMode.CLAMP)); c.drawRoundRect(r, 18, 18, p); p.setShader(null);
            t(c, Nx.fit(q.a.length() > 0 ? "En marcha desde " + q.a : "En marcha", 28, Nx.bold(), 440), 48, 143, 28, 0xFFFFFFFF, Nx.bold(), Paint.Align.LEFT); t(c, String.format(Nx.ES, "%.1f km, %s", q.km, Nx.TripView.dur(q.min)), 48, 169, 19, 0xFFFFE3E3, Nx.med(), Paint.Align.LEFT);
            t(c, String.format(Nx.ES, "%.2f €", q.eur), R0 - 20, 163, 44, 0xFFFFFFFF, Nx.bold(), Paint.Align.RIGHT);
        }
        int n = done();
        if (n == 0) { float y = (T + bottom(h)) / 2; t(c, "Aún no hay viajes", 348, y, 30, Nx.ink(light), Nx.bold(), Paint.Align.CENTER); t(c, "Al terminar el primero lo verás aquí.", 348, y + 32, 20, Nx.soft(light), Nx.med(), Paint.Align.CENTER); }
        c.save(); c.clipRect(28, T, R0 + 4, bottom(h));
        for (int i = 0; i < n; i++) {
            float y = T + i * RH - scroll; if (y > bottom(h) || y + RH < T) continue; Nx.Trip q = list.get(n - 1 - i);
            if (down == 100 + n - 1 - i) box(c, 28, y + 3, R0 - 28, RH - 5, 14, Nx.alpha(Nx.RED, 0.45f));
            p.setColor(Nx.groove(light)); c.drawRect(36, y, R0 - 6, y + 1.2f, p);
            t(c, when(q.t), 36, y + 41, 19, Nx.soft(light), Nx.med(), Paint.Align.LEFT); String rt = q.route(); t(c, Nx.fit(rt.length() > 0 ? rt : "Viaje de " + Nx.TripView.dur(q.min), 24, Nx.semi(), 330), 140, y + 42, 24, Nx.ink(light), Nx.semi(), Paint.Align.LEFT);
            t(c, "km", 576, y + 42, 19, Nx.soft(light), Nx.med(), Paint.Align.RIGHT); t(c, String.format(Nx.ES, q.km >= 100 ? "%.0f" : "%.1f", q.km), 548, y + 42, 24, Nx.ink(light), Nx.semi(), Paint.Align.RIGHT);
            t(c, String.format(Nx.ES, "%.2f €", q.eur), R0 - 6, y + 42, 25, Nx.ink(light), Nx.bold(), Paint.Align.RIGHT);
        }
        c.restore();
        if (n > 0) t(c, "Toca un viaje para ver su resumen." + (maxScroll(h) > 0 ? " Desliza para ver más" : ""), 36, h - 22, 18, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
        // el mes y el precio del gasoil
        float x = 720, x1 = w - 48; box(c, 700, 95, w - 28 - 700, h - 116, 20, light ? 0x14000000 : 0x12FFFFFF);
        Calendar m = Calendar.getInstance(); m.set(Calendar.DAY_OF_MONTH, 1); m.add(Calendar.MONTH, -month); int mo = m.get(Calendar.MONTH), yr = m.get(Calendar.YEAR); Calendar q = Calendar.getInstance(); int wk = month == 0 ? Math.min(3, (q.get(Calendar.DAY_OF_MONTH) - 1) / 7) : -1;
        float km = 0, eu = 0, mx = 0.01f; int nt = 0; float[] ws = new float[4]; for (Nx.Trip o : list) { q.setTimeInMillis(o.t); if (q.get(Calendar.MONTH) != mo || q.get(Calendar.YEAR) != yr) continue; km += o.km; eu += o.eur; nt++; int i = Math.min(3, (q.get(Calendar.DAY_OF_MONTH) - 1) / 7); ws[i] += o.eur; mx = Math.max(mx, ws[i]); }
        float cx = (x + x1) / 2; t(c, cap(fmt("MMMM", m.getTimeInMillis())) + (yr != Calendar.getInstance().get(Calendar.YEAR) ? " " + yr : ""), cx, 138, 22, Nx.ink(light), Nx.semi(), Paint.Align.CENTER);
        for (int i = 0; i < 2; i++) { boolean can = i == 0 ? month < 11 : month > 0; float ax = i == 0 ? x + 6 : x1 - 6, d = i == 0 ? 1 : -1; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.6f); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(down == 7 + i ? Nx.RED : Nx.alpha(Nx.ink(light), can ? 0.8f : 0.2f)); c.drawLine(ax + 4 * d, 123, ax - 3 * d, 131, p); c.drawLine(ax - 3 * d, 131, ax + 4 * d, 139, p); p.setStyle(Paint.Style.FILL); }
        String es = String.format(Nx.ES, "%.2f €", eu); float z = 66; while (z > 36 && Nx.width(es, z, Nx.bold()) > x1 - x) z -= 2; t(c, es, x - 1, 217, z, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); t(c, String.format(Nx.ES, "%.0f km en %d %s", km, nt, nt == 1 ? "viaje" : "viajes"), x, 250, 20, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
        String[] wn = {"1-7", "8-14", "15-21", "22-31"}; float cw = (x1 - x + 12) / 4;
        for (int i = 0; i < 4; i++) { float bh = Math.max(4, 86 * ws[i] / mx * Nx.ease(in * 1.3f - i * 0.08f)), bx = x + i * cw; box(c, bx, 366 - bh, cw - 12, bh, Math.min(6, bh / 2), i == wk ? Nx.RED : light ? 0xFF9AA1A8 : 0xFF484D54); t(c, wn[i], bx + (cw - 12) / 2, 386, 15.5f, Nx.soft(light), Nx.med(), Paint.Align.CENTER); }
        p.setColor(Nx.groove(light)); c.drawRect(x, 404, x1, 405.2f, p); t(c, "Último repostaje", x, 439, 20, Nx.soft(light), Nx.med(), Paint.Align.LEFT); t(c, String.format(Nx.ES, "%.3f €/L", price), x, 482, 26, Nx.ink(light), Nx.bold(), Paint.Align.LEFT);
        button(c, x, 502, x1 - x, 58, "Cambiar el precio", false, 6);
    }

    @Override int hit(float x, float y) {
        float w = getWidth() / k, h = getHeight() / k; if (x > w - 100 && y < 92) return 1;
        if (one != null) { if (y > h - 92 && x > 566) return one.live ? 3 : x < 576 + (w - 24 - 576) / 2 ? 2 : 3; return -2; }
        if (x > 692) return y < 165 ? x < 790 ? 7 : x > w - 118 ? 8 : -2 : y > 496 ? 6 : -2;
        if (live() && y > 92 && y < 198) return 5;
        if (y > top() && y < bottom(h)) { int i = (int) ((y - top() + scroll) / RH); if (i < done()) return 100 + done() - 1 - i; }
        return -2;
    }
    @Override void onTap(int z) {
        if (z == 1) act.close(); else if (z == 2) act.fix(one); else if (z == 3) act.list(); else if (z == 5) act.open(list.get(list.size() - 1)); else if (z == 6) act.fuel();
        else if (z == 7) { if (month < 11) { month++; in = 0; } } else if (z == 8) { if (month > 0) { month--; in = 0; } } else if (z >= 100) act.open(list.get(z - 100));
        invalidate();
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (one == null) {
            float x = e.getX() / k, y = e.getY() / k; int m = e.getActionMasked();
            if (m == MotionEvent.ACTION_DOWN) { drag = false; vel = 0; downX = x; downY = y; grab = y; }
            else if (m == MotionEvent.ACTION_MOVE && downX < 690 && downY > top() && (drag || Math.abs(y - downY) > 12)) {
                if (!drag) { drag = true; grab = y; removeCallbacks(hold); down = -1; }
                float d = grab - y; grab = y; scroll = Math.max(0, Math.min(maxScroll(getHeight() / k), scroll + d)); vel = vel * 0.6f + d * 60 * 0.4f; invalidate(); return true;
            } else if ((m == MotionEvent.ACTION_UP || m == MotionEvent.ACTION_CANCEL) && drag) { drag = false; invalidate(); return true; }
        }
        return super.onTouchEvent(e);
    }
}
