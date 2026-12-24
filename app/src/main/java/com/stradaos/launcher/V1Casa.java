package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;

/** LAHLAHI’s Track: la primera vez que se pulsa Casa (o Trabajo) pregunta dónde está. Se puede guardar donde está el coche ahora. */
final class V1Casa extends Nx.Piece {
    interface Act { void close(); void here(); void talk(); void write(); void map(); void save(); void back(); void done(); }
    static final int ASK = 0, MAP = 1, DONE = 2;
    final boolean work; int step; private final Act act; private String street = "", gps = ""; private boolean ok;
    private final Nx.Body body; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final RectF r = new RectF(); private final Path q = new Path(); private float in;
    V1Casa(Context c, float k, boolean light, boolean work, int step, Act act) { super(c, k, light); this.work = work; this.step = step; this.act = act; body = new Nx.Body(light); }

    void step(int s) { step = s; in = 0; down = -1; invalidate(); }
    /** Calle donde estamos y precisión del GPS; ok = se puede guardar este punto. */
    void here(String street, String gps, boolean ok) { if (street.equals(this.street) && gps.equals(this.gps) && ok == this.ok) return; this.street = street; this.gps = gps; this.ok = ok; invalidate(); }

    private String icon() { return work ? "work" : "home"; }
    private void t(Canvas c, String s, float x, float y, float z, int col, android.graphics.Typeface f, Paint.Align a) { Nx.text(c, s, x, y, z, col, f, a); }
    private void fill(int col) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(col); }
    private void panel(Canvas c, float x, float y, float w, float h) {
        for (int i = 6; i > 0; i--) { fill(0x14000000); r.set(x - i * 3, y - i * 2, x + w + i * 3, y + h + i * 4); c.drawRoundRect(r, 26 + i * 3, 26 + i * 3, p); }
        q.reset(); r.set(x, y, x + w, y + h); q.addRoundRect(r, 26, 26, Path.Direction.CW); body.draw(c, q, y, y + h);
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(light ? 0x33000000 : 0x2EFFFFFF); c.drawRoundRect(r, 26, 26, p); p.setStyle(Paint.Style.FILL);
    }
    private void red(Canvas c, float x, float y, float w, float h, boolean on) { r.set(x, y, x + w, y + h); fill(0xFFFFFFFF); p.setShader(new LinearGradient(0, y, 0, y + h, on ? 0xFFB8141C : 0xFFEE3A42, on ? 0xFF8E1016 : 0xFFB8141C, Shader.TileMode.CLAMP)); c.drawRoundRect(r, 20, 20, p); p.setShader(null); }
    private void soft(Canvas c, float x, float y, float w, float h, boolean on) { r.set(x, y, x + w, y + h); fill(on ? Nx.RED : light ? 0x1C000000 : 0x1AFFFFFF); c.drawRoundRect(r, 20, 20, p); }

    @Override void paint(Canvas c, float w, float h) {
        in = Math.min(1, in + dt() / 0.35f); int I = Nx.ink(light), S = Nx.soft(light);
        if (step != MAP) { fill(0xB8000000); c.drawRect(0, 0, w, h, p); }
        float ox = (w - 1024) / 2, oy = (h - 600) / 2; c.save();
        if (step == ASK) {
            c.translate(ox, oy + (1 - Nx.ease(in)) * 30); panel(c, 142, 52, 740, 496);
            Nx.icon(c, icon(), 206, 119, 58, I, Nx.RED); t(c, work ? "¿Dónde trabajas?" : "¿Dónde vives?", 256, 118, 40, I, Nx.bold(), Paint.Align.LEFT); t(c, "Solo te lo pregunto esta vez", 256, 148, 20, S, Nx.med(), Paint.Align.LEFT);
            Nx.closeBtn(c, 834, 100, light, down == 1);
            if (ok) red(c, 176, 184, 672, 128, down == 2); else { r.set(176, 184, 848, 312); fill(light ? 0x14000000 : 0x12FFFFFF); c.drawRoundRect(r, 20, 20, p); }
            int f = ok ? 0xFFFFFFFF : S; Nx.icon(c, "center", 232, 248, 50, f, f); t(c, work ? "Mi trabajo está aquí" : "Mi casa está aquí", 284, 244, 30, f, Nx.bold(), Paint.Align.LEFT);
            t(c, ok ? "Guardar la ubicación actual del GPS" : "Sin buena señal GPS: sal a la calle o escribe la dirección", 284, 274, 20, ok ? 0xFFFFE3E3 : S, Nx.med(), Paint.Align.LEFT);
            if (ok) { t(c, Nx.fit(street, 17, Nx.med(), 210), 824, 242, 17, 0xFFFFE3E3, Nx.med(), Paint.Align.RIGHT); t(c, gps, 824, 266, 17, 0xFFFFE3E3, Nx.med(), Paint.Align.RIGHT); }
            String[] ic = {"mic", "kbd", "pin"}, nm = {"Decir la dirección", "Escribirla", "Elegir en el mapa"};
            for (int i = 0; i < 3; i++) { float x = 176 + i * 228.7f; soft(c, x, 328, 214.6f, 118, down == 3 + i); int k = down == 3 + i ? 0xFFFFFFFF : I; Nx.icon(c, ic[i], x + 107, 372, 42, k, down == 3 + i ? k : Nx.RED); t(c, nm[i], x + 107, 425, 21, k, Nx.semi(), Paint.Align.CENTER); }
            t(c, "Se guarda en esta pantalla, no en internet", 512, 492, 17.5f, S, Nx.med(), Paint.Align.CENTER); t(c, "Para cambiarla, mantén pulsado el botón", 512, 518, 17.5f, S, Nx.med(), Paint.Align.CENTER);
        } else if (step == MAP) {   // el punto elegido es el centro del mapa
            float px = w / 2, py = h / 2, up = (1 - Nx.ease(in)) * 40; fill(0x33E3262E); c.drawCircle(px, py, 46, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(0x99FF4A4A); c.drawCircle(px, py, 46, p); fill(0x66000000); r.set(px - 12, py - 4, px + 12, py + 4); c.drawRoundRect(r, 12, 4, p);
            c.save(); c.translate(px, py - up); q.reset(); q.moveTo(0, 0); q.cubicTo(-20, -21, -30, -32, -30, -47); q.cubicTo(-30, -64, -17, -77, 0, -77); q.cubicTo(17, -77, 30, -64, 30, -47); q.cubicTo(30, -32, 20, -21, 0, 0); q.close(); fill(Nx.RED); c.drawPath(q, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); p.setColor(0xFFFFFFFF); c.drawPath(q, p); Nx.icon(c, icon(), 0, -47, 34, 0xFFFFFFFF, 0xFFFFFFFF); c.restore();
            c.translate(ox, h - 600); panel(c, 132, 402, 760, 184); t(c, work ? "¿Es aquí tu trabajo?" : "¿Es aquí tu casa?", 164, 450, 33, I, Nx.bold(), Paint.Align.LEFT); t(c, Nx.fit(street, 20, Nx.med(), 400), 164, 480, 20, S, Nx.med(), Paint.Align.LEFT); t(c, "Mueve el mapa para afinar", 860, 480, 18, S, Nx.med(), Paint.Align.RIGHT);
            soft(c, 160, 502, 214, 64, down == 6); t(c, "Volver", 267, 542, 23, down == 6 ? 0xFFFFFFFF : I, Nx.semi(), Paint.Align.CENTER); red(c, 388, 502, 476, 64, down == 7); t(c, work ? "Sí, guardar como mi trabajo" : "Sí, guardar como mi casa", 626, 542, 23, 0xFFFFFFFF, Nx.bold(), Paint.Align.CENTER);
        } else {
            c.translate(ox, oy + (1 - Nx.ease(in)) * 30); panel(c, 202, 102, 620, 396); fill(Nx.RED); c.drawCircle(512, 186, 48, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(8); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(0xFFFFFFFF); q.reset(); q.moveTo(491, 188); q.lineTo(505, 202); q.lineTo(533, 170); c.drawPath(q, p); p.setStyle(Paint.Style.FILL);
            t(c, work ? "Trabajo guardado" : "Casa guardada", 512, 286, 40, I, Nx.bold(), Paint.Align.CENTER); t(c, Nx.fit(street, 21, Nx.med(), 560), 512, 318, 21, S, Nx.med(), Paint.Align.CENTER);
            String s = "Desde ahora, pulsa", u = "y te llevo directo"; float A = Nx.width(s, 20, Nx.med()), B = Nx.width(u, 20, Nx.med()), x = 512 - (A + 52 + B) / 2; t(c, s, x, 372, 20, I, Nx.med(), Paint.Align.LEFT); Nx.icon(c, icon(), x + A + 26, 364, 32, I, Nx.RED); t(c, u, x + A + 52, 372, 20, I, Nx.med(), Paint.Align.LEFT);
            soft(c, 240, 406, 182, 58, down == 8); t(c, "Cambiar", 331, 443, 23, down == 8 ? 0xFFFFFFFF : I, Nx.semi(), Paint.Align.CENTER); red(c, 436, 406, 348, 58, down == 9); t(c, "Listo", 610, 443, 23, 0xFFFFFFFF, Nx.bold(), Paint.Align.CENTER);
        }
        c.restore(); if (in < 1) again(); else rest();
    }
    @Override int hit(float x, float y) {
        float w = getWidth() / k, h = getHeight() / k; x -= (w - 1024) / 2; y -= step == MAP ? h - 600 : (h - 600) / 2;
        if (step == MAP) return y < 396 || x < 126 || x > 898 ? -1 : y > 492 ? x < 381 ? 6 : 7 : -2;   // fuera de la tarjeta, el dedo mueve el mapa
        if (step == DONE) return y > 396 && y < 476 && x > 230 && x < 796 ? x < 429 ? 8 : 9 : -2;
        if (x > 790 && x < 882 && y > 52 && y < 146) return 1; if (y > 180 && y < 316 && x > 170 && x < 854) return ok ? 2 : -2; if (y > 324 && y < 450 && x > 170 && x < 854) return 3 + Math.min(2, (int) ((x - 176) / 228.7f)); return -2;
    }
    @Override void onTap(int z) { if (z == 1) act.close(); else if (z == 2) act.here(); else if (z == 3) act.talk(); else if (z == 4) act.write(); else if (z == 5) act.map(); else if (z == 6) act.back(); else if (z == 7) act.save(); else if (z == 8) act.back(); else if (z == 9) act.done(); }
}
