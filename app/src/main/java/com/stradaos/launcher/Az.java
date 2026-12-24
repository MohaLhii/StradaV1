package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;

/**
 * LAHLAHI’s Track · diseño «Azulejo»: la pantalla es una pared alicatada, como la cerámica de l'Alcora. Azulejos blancos con
 * relieve cobalto de día, cobalto con relieve blanco de noche y el amarillo de siempre para lo que importa. Las piezas
 * están modeladas y renderizadas con Blender (arte/azulejo_blender.py → assets/az). Mismas unidades que {@link Nx}.
 */
final class Az {
    private Az() { }
    /** ¿Está puesto este diseño? */
    static boolean on;
    static final int BLUE = 0xFF2B55D4, COBALT = 0xFF1B2F86, YELLOW = 0xFFF2A71B, ALARM = 0xFFD8262C;
    static final float W = 212, DH = 200;   // pared de la izquierda y azulejo doble del velocímetro

    static void set(boolean v) {
        on = v;
        Nx.RED = v ? BLUE : 0xFFE3262E; Nx.RED_HI = v ? 0xFFFFC04D : 0xFFFF4A4A; Nx.RED_LO = v ? 0xFF1B3A9C : 0xFF8E1016;
        if (!v) im.clear();
    }

    static int ink(boolean l) { return l ? 0xFF14246B : 0xFFF1F4FA; }
    static int soft(boolean l) { return l ? 0xFF4C587F : 0xFFB3BFE0; }
    static int mortar(boolean l) { return l ? 0xFFB4BBC2 : 0xFF050813; }

    // ───────────────────────── piezas de Blender ─────────────────────────
    private static final HashMap<String, Bitmap> im = new HashMap<String, Bitmap>();
    static Context app;
    static Bitmap img(String n, boolean l) {
        String k = n + (l ? "_d" : "_n");
        Bitmap b = im.get(k);
        if (b != null || im.containsKey(k)) return b;
        try {
            InputStream i = app.getAssets().open("az/" + k + ".png");
            b = BitmapFactory.decodeStream(i); i.close();
            if (b != null) b.setHasMipMap(true);
        } catch (Throwable e) { b = null; }
        im.put(k, b);
        return b;
    }
    private static final Paint B = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final Rect S = new Rect();
    private static final RectF D = new RectF();

    /** Azulejo de cualquier medida: esquinas y cantos fijos, el centro se estira. Trae dentro la junta (1,2 a cada lado). */
    static void tile(Canvas c, float x, float y, float w, float h, int v, boolean l, float a) {
        Bitmap b = img("t" + (v % 3), l);
        if (b == null) { B.setAlpha(255); B.setColor(Nx.alpha(l ? 0xFFE9EDEE : 0xFF1D2C66, a)); D.set(x + 1.5f, y + 1.5f, x + w - 1.5f, y + h - 1.5f); c.drawRoundRect(D, 9, 9, B); return; }
        B.setColor(0xFFFFFFFF); B.setAlpha(Math.round(255 * a));
        int z = b.getWidth(), m = 26; float q = Math.min(13, Math.min(w, h) / 2);
        int[] sx = {0, m, z - m, z}, sy = {0, m, z - m, z};
        float[] dx = {x, x + q, x + w - q, x + w}, dy = {y, y + q, y + h - q, y + h};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            if (dx[i + 1] <= dx[i] || dy[j + 1] <= dy[j]) continue;
            S.set(sx[i], sy[j], sx[i + 1], sy[j + 1]); D.set(dx[i], dy[j], dx[i + 1], dy[j + 1]); c.drawBitmap(b, S, D, B);
        }
    }
    static void relief(Canvas c, String n, float cx, float cy, float size, boolean l, float a) {
        if (!on) { Nx.icon(c, n, cx, cy, size * 0.88f, Nx.ink(l), Nx.RED); return; }
        String k = "aa".equals(n) ? "carplay" : "nav_home".equals(n) ? "home" : n;
        Bitmap b = img("i_" + k, l);
        if (b == null) b = img("i_app", l);
        float z = size * 28 / 24f;
        if (b == null) { Nx.icon(c, n, cx, cy, size, ink(l), YELLOW); return; }
        B.setColor(0xFFFFFFFF); B.setAlpha(Math.round(255 * a)); D.set(cx - z / 2, cy - z / 2, cx + z / 2, cy + z / 2); c.drawBitmap(b, null, D, B);
    }
    private static final Paint G = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF R = new RectF();
    /** Base de mortero con su sombra: lo que sujeta un grupo de azulejos sobre el mapa. */
    static void pad(Canvas c, float x, float y, float w, float h, boolean l) {
        G.setShader(null); G.setStyle(Paint.Style.FILL);
        for (int i = 5; i > 0; i--) { G.setColor(l ? 0x10101B3A : 0x20000000); R.set(x - i, y - i + 2, x + w + i, y + h + i + 2); c.drawRoundRect(R, 12 + i, 12 + i, G); }
        G.setColor(mortar(l)); R.set(x, y, x + w, y + h); c.drawRoundRect(R, 12, 12, G);
    }
    /** Al pulsar, el esmalte se enciende en amarillo. */
    static void press(Canvas c, float x, float y, float w, float h, float p) {
        if (p < 0.01f) return;
        G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(Nx.alpha(YELLOW, 0.5f * p)); R.set(x + 2, y + 2, x + w - 2, y + h - 2); c.drawRoundRect(R, 9, 9, G);
        G.setStyle(Paint.Style.STROKE); G.setStrokeWidth(3); G.setColor(Nx.alpha(YELLOW, p)); c.drawRoundRect(R, 9, 9, G); G.setStyle(Paint.Style.FILL);
    }
    /** Fondo de las pantallas completas: mortero y una hilada de azulejos arriba del todo. */
    static void wall(Canvas c, float w, float h, boolean l) {
        G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(mortar(l)); c.drawRect(-2, -2, w + 2, h + 2, G);
    }
    /** Fondo liso para las listas (Ajustes, Apps): esmalte con la junta apenas marcada. */
    static void plain(Canvas c, float w, float h, boolean l) {
        G.setStyle(Paint.Style.FILL); G.setColor(0xFFFFFFFF);
        G.setShader(new LinearGradient(0, 0, w, h, l ? new int[]{0xFFEFF2F4, 0xFFD6DCE3} : new int[]{0xFF14204F, 0xFF080D24}, null, Shader.TileMode.CLAMP));
        c.drawRect(-2, -2, w + 2, h + 2, G); G.setShader(null);
        float z = 100; G.setColor(l ? 0x14102050 : 0x33000000);
        for (float x = z; x < w; x += z) c.drawRect(x - 1, 0, x + 1, h, G);
        for (float y = z; y < h; y += z) c.drawRect(0, y - 1, w, y + 1, G);
        G.setColor(l ? 0x66FFFFFF : 0x0FFFFFFF);
        for (float x = z; x < w; x += z) c.drawRect(x + 1, 0, x + 2, h, G);
        for (float y = z; y < h; y += z) c.drawRect(0, y + 1, w, y + 2, G);
    }
    private static float t(Canvas c, String s, float x, float y, float z, int col, Typeface f, Paint.Align a) { return Nx.text(c, s, x, y, z, col, f, a); }

    // ───────────────────────── pared de mandos ─────────────────────────
    static final class Wall extends Nx.Console {
        Wall(Context c, float k, boolean light, List<Nx.Key> keys) { super(c, k, light, keys); }
        private int rows() { return (keys.size() + 1) / 2; }
        /** Casilla de cada tecla: si son impares, la primera ocupa las dos columnas. */
        private void cell(int i, float h, RectF r) {
            boolean odd = keys.size() % 2 == 1; float ch = (h - DH - 4) / Math.max(1, rows()), cw = (W - 4) / 2;
            if (odd && i == 0) { r.set(2, DH, 2 + 2 * cw, DH + ch); return; }
            int n = odd ? i + 1 : i; float x = 2 + (n % 2) * cw, y = DH + (n / 2) * ch; r.set(x, y, x + cw, y + ch);
        }
        private final RectF q = new RectF();
        @Override void paint(Canvas c, float w, float h) {
            float dt = dt(); boolean busy = false;
            G.setShader(null); G.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 9; i++) { G.setColor(light ? 0x0C101B3A : 0x1E000000); c.drawRect(W, 0, W + 2 + i * 1.6f, h, G); }
            G.setColor(mortar(light)); c.drawRect(0, 0, W, h, G);
            for (int i = 0; i < keys.size(); i++) {
                Nx.Key e = keys.get(i); float goal = down == i ? 1 : 0;
                e.p = to(e.p, goal, dt, goal > e.p ? 0.03f : 0.18f); if (e.p != goal) busy = true;
                cell(i, h, q);
                float a = Math.max(0, Math.min(1, intro * (keys.size() + 3) / 3f - i / 3f)), z = 1.25f - 0.25f * Nx.ease(a);
                if (a <= 0) continue;
                float cx = q.centerX(), cy = q.centerY(), bw = q.width(), bh = q.height();
                c.save(); c.translate(cx, cy + 1.5f * e.p); c.scale(z * (1 - 0.025f * e.p), z * (1 - 0.025f * e.p)); c.translate(-cx, -cy);
                tile(c, q.left, q.top, bw, bh, i, light, a); press(c, q.left, q.top, bw, bh, e.p);
                int col = Nx.alpha(ink(light), a);
                if (bw > 150) {
                    float s = Math.min(58, bh * 0.6f); face(c, e, q.left + 50, cy, s, a);
                    t(c, Nx.fit(e.label, 28, Nx.bold(), bw - 98), q.left + 90, cy + 10, 28, col, Nx.bold(), Paint.Align.LEFT);
                } else {
                    float s = Math.min(50, bh * 0.5f); face(c, e, cx, q.top + bh * 0.40f, s, a);
                    t(c, Nx.fit(e.label, 18, Nx.semi(), bw - 10), cx, q.bottom - bh * 0.12f, 18, col, Nx.semi(), Paint.Align.CENTER);
                }
                c.restore();
            }
            if (busy) again(); else rest();
        }
        private void face(Canvas c, Nx.Key e, float x, float y, float s, float a) {
            if (e.bmp == null) { relief(c, e.icon, x, y, s, light, a); return; }
            B.setColor(0xFFFFFFFF); B.setAlpha(Math.round(255 * a)); D.set(x - s / 2, y - s / 2, x + s / 2, y + s / 2); c.drawBitmap(e.bmp, null, D, B);
        }
        @Override int hit(float x, float y) {
            if (x > W) return -1;
            float h = getHeight() / k;
            for (int i = 0; i < keys.size(); i++) { cell(i, h, q); if (x >= q.left && x <= q.right && y >= q.top && y <= q.bottom) return i; }
            return -2;
        }
    }

    // ───────────────────────── plato ─────────────────────────
    /** Plato hondo con la escala pintada a mano. Centro en (0,0), en la medida del azulejo de 212 × 200. */
    static void plate(Canvas c, float f, boolean l, int col, float glow) {
        G.setShader(null); G.setStyle(Paint.Style.STROKE); G.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i <= 20; i++) {   // rayas del borde
            float g = i / 20f; boolean big = i % 5 == 0;
            c.save(); c.rotate(225 + 270 * g); G.setStrokeWidth(big ? 3.4f : 2); G.setColor(Nx.alpha(ink(l), big ? 0.9f : 0.45f)); c.drawLine(0, -83.5f, 0, big ? -76 : -79, G); c.restore();
        }
        R.set(-66, -66, 66, 66);
        G.setStrokeWidth(8); G.setColor(Nx.alpha(ink(l), 0.13f)); c.drawArc(R, 135, 270, false, G);
        if (f > 0.004f) {
            if (glow > 0) { G.setStrokeWidth(17); G.setColor(Nx.alpha(col, 0.3f * glow)); c.drawArc(R, 135, 270 * f, false, G); }
            G.setStrokeWidth(8); G.setColor(col); c.drawArc(R, 135, 270 * f, false, G);
        }
        G.setStrokeCap(Paint.Cap.BUTT); G.setStyle(Paint.Style.FILL);
    }
    static void plateTile(Canvas c, float x, float y, float w, float h, boolean l) {
        Bitmap b = img("plato", l);
        if (b == null) { tile(c, x, y, w, h, 0, l, 1); return; }
        B.setColor(0xFFFFFFFF); D.set(x, y, x + w, y + h); c.drawBitmap(b, null, D, B);
    }

    static final class Dial extends Nx.Dial {
        Dial(Context c, float k, boolean light, boolean mph, Runnable tap, Runnable hold) { super(c, k, mph, tap, hold); day = light; }
        private final boolean day;
        @Override void paint(Canvas c, float w, float h) {
            float dt = dt();
            val = to(val, goal, dt, 0.28f); alarm = to(alarm, over && limit > 0 ? 1 : 0, dt, 0.2f); sign = to(sign, limit > 0 ? 1 : 0, dt, 0.12f);
            boolean ring = mode == COST || mode == OIL || mode == SPEED; float f = ring ? val : 0;
            boolean sw = sweep >= 0 && sweep < 1;
            if (sw) f = Math.max(f, (float) Math.sin(Math.PI * sweep));
            float beat = alarm > 0 ? alarm * (0.6f + 0.4f * (float) Math.sin(SystemClock.uptimeMillis() / 160.0)) : 0;
            plateTile(c, 0, 1, W, DH - 2, day);
            c.save(); c.translate(W / 2, DH / 2);
            if (ring || sw) plate(c, f, day, day ? BLUE : YELLOW, 0);
            if (mode == CLOCK) c.scale(1.12f, 1.12f); else if (mode == LIMIT) { float q = 1.14f + 0.05f * beat; c.scale(q, q); }
            face(c, ink(day), soft(day), YELLOW, ring);
            c.restore();
            if (sign > 0.01f && mode != LIMIT) {
                c.save(); c.translate(W - 32, 32); float z = sign * (1 + 0.1f * beat); c.scale(z, z);
                G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(0x55000000); c.drawCircle(0, 2.5f, 30.5f, G); G.setColor(over ? ALARM : 0xFFFFFFFF); c.drawCircle(0, 0, 29, G);
                G.setStyle(Paint.Style.STROKE); G.setStrokeWidth(6); G.setColor(over ? 0xFFFFFFFF : ALARM); c.drawCircle(0, 0, 24.5f, G); G.setStyle(Paint.Style.FILL);
                t(c, String.valueOf(shown), 0, 9.5f, shown > 99 ? 24 : 28, over ? 0xFFFFFFFF : 0xFF101215, Nx.bold(), Paint.Align.CENTER);
                c.restore();
            }
            if (val != goal || alarm > 0 || sign != (limit > 0 ? 1 : 0)) again(); else { rest(); if (mode == CLOCK) postInvalidateDelayed(5000); }
        }
        @Override int hit(float x, float y) { return x <= W && y <= DH ? 0 : -1; }
    }

    // ───────────────────────── reloj ─────────────────────────
    static final class Clock extends Nx.Clock {
        static final float CW = 380, CH = 96;
        Clock(Context c, float k, boolean light, Runnable tap) { super(c, k, light, tap); }
        private void side(Canvas c, float x, String v, String u, String over, int i) {
            tile(c, x, 4, 92, CH - 8, i, light, 1);
            if (over.length() > 0) t(c, over, x + 46, 28, 15, soft(light), Nx.med(), Paint.Align.CENTER);
            t(c, v, x + 46, over.length() > 0 ? 58 : 52, v.length() > 4 ? 31 : 36, ink(light), Nx.bold(), Paint.Align.CENTER);
            t(c, u, x + 46, over.length() > 0 ? 80 : 76, 16, soft(light), Nx.semi(), Paint.Align.CENTER);
        }
        @Override void paint(Canvas c, float w, float h) {
            boolean ht = trip.length() > 0, hf = date.length() > 0 || temp.length() > 0;
            float cw = ht ? 192 : 220, x0 = (w - cw) / 2;
            pad(c, ht ? 0 : x0 - 4, 0, ht ? w : cw + 8, CH, light);
            if (ht) {
                int i = trip.indexOf("    "); String a = i > 0 ? trip.substring(0, i).trim() : trip, b = i > 0 ? trip.substring(i).trim() : "";
                boolean ap = b.startsWith("aprox."); if (ap) b = b.substring(6).trim();
                side(c, 2, a.replace(" km", ""), "km", "", 0); side(c, w - 94, b.replace(" L/100", ""), "L/100", ap ? "aprox." : "", 2);
            }
            tile(c, x0, 4, cw, CH - 8, 1, light, 1);
            float t = (SystemClock.uptimeMillis() - flip) / 420f, e = Nx.ease(t), sz = 60, by = hf ? 59 : 68, cx = w / 2;
            boolean mv = t < 1 && was.length() == time.length();
            float dw = Nx.width("0", sz, Nx.bold()), kw = Nx.width(":", sz, Nx.bold()), tot = 0;
            for (int i = 0; i < time.length(); i++) tot += time.charAt(i) == ':' ? kw : dw;
            float x = cx - tot / 2;
            for (int i = 0; i < time.length(); i++) {   // la cifra que cambia se funde, como una mano nueva de pintura
                char ch = time.charAt(i); float z = ch == ':' ? kw : dw;
                if (mv && was.charAt(i) != ch) { t(c, String.valueOf(was.charAt(i)), x + z / 2, by, sz, Nx.alpha(ink(light), 1 - e), Nx.bold(), Paint.Align.CENTER); t(c, String.valueOf(ch), x + z / 2, by, sz, Nx.alpha(ink(light), e), Nx.bold(), Paint.Align.CENTER); }
                else t(c, String.valueOf(ch), x + z / 2, by - (ch == ':' ? 4 : 0), sz, ch == ':' ? YELLOW : ink(light), Nx.bold(), Paint.Align.CENTER);
                x += z;
            }
            if (hf) {
                String d = date; float bw = Nx.width(temp, 18, Nx.bold()), gap = d.length() > 0 && temp.length() > 0 ? 9 : 0;
                float z = 18; while (z > 13 && Nx.width(d, z, Nx.semi()) + gap + bw > cw - 14) z -= 0.5f;
                float aw = Nx.width(d, z, Nx.semi()), sx = cx - (aw + gap + bw) / 2;
                t(c, d, sx, 82, z, ink(light), Nx.semi(), Paint.Align.LEFT); t(c, temp, sx + aw + gap, 82, 18, light ? 0xFFB26A00 : YELLOW, Nx.bold(), Paint.Align.LEFT);
            }
            if (mv) again(); else { rest(); postInvalidateDelayed(1000); }
        }
        @Override int hit(float x, float y) { return y < CH ? 0 : -1; }
    }

    // ───────────────────────── mandos del mapa ─────────────────────────
    static final class Strip extends Nx.Strip {
        Strip(Context c, float k, boolean light, String[] ic, Nx.Pick tap, Nx.Pick hold) { super(c, k, light, ic, tap, hold); }
        @Override void paint(Canvas c, float w, float h) {
            float ch = (h - 24) / ic.length, dt = dt(); boolean busy = false;
            pad(c, 8, 10, w - 14, h - 20, light);
            for (int i = 0; i < ic.length; i++) {
                float goal = down == i ? 1 : 0; p[i] = to(p[i], goal, dt, goal > p[i] ? 0.03f : 0.18f); if (p[i] != goal) busy = true;
                float y = 12 + ch * i; tile(c, 10, y, w - 18, ch, i, light, 1); press(c, 10, y, w - 18, ch, p[i]);
                relief(c, ic[i], 10 + (w - 18) / 2, y + ch / 2, Math.min(36, ch * 0.66f), light, 1);
            }
            if (busy) again(); else rest();
        }
    }

    // ───────────────────────── brújula ─────────────────────────
    static final class Compass extends Nx.Compass {
        static final float Z = 84;
        private final Path a = new Path();
        Compass(Context c, float k, boolean light, Nx.Num dir, Runnable tap, Runnable hold) { super(c, k, light, dir, tap, hold); }
        @Override void paint(Canvas c, float w, float h) {
            pad(c, 6, 6, 72, 72, light); tile(c, 8, 8, 68, 68, 0, light, 1);
            float b = ((dir.get() % 360) + 360) % 360; if (Float.isNaN(cur)) cur = b;
            float d = ((b - cur + 540) % 360) - 180, m = to(0, d, dt(), 0.25f); cur = ((cur + m) % 360 + 360) % 360;
            c.save(); c.translate(42, 42); c.rotate(-cur);   // rosa de los vientos: la punta amarilla mira al norte
            G.setShader(null); G.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) { a.reset(); a.moveTo(0, -29); a.lineTo(7.5f, -15); a.lineTo(-7.5f, -15); a.close(); G.setColor(i == 0 ? YELLOW : Nx.alpha(ink(light), 0.35f)); c.drawPath(a, G); c.rotate(90); }
            c.restore();
            t(c, Nx.WIND[Math.round(cur / 45f) % 8], 42, 50, 23, ink(light), Nx.bold(), Paint.Align.CENTER);
            if (Math.abs(d) > 0.4f) again(); else { rest(); postInvalidateDelayed(250); }
        }
        @Override int hit(float x, float y) { return x < 80 && y < 80 ? 0 : -1; }
    }

    // ───────────────────────── lo que suena ─────────────────────────
    /** Lo que suena en CarPlay (o el USB): carátula en su azulejo, título, avance y tres teclas. */
    static final class Now extends Nx.Player {
        static final float NW = 404, NH = 176;
        private String shown = ""; private Bitmap cur, old; private float turn = 1; private long since;
        private final Path clip = new Path();
        Now(Context c, float k, boolean light, Nx.Track t, Nx.Pick tap, Runnable hold) { super(c, k, light, t, tap, hold); }
        private static final float X = 10, Y = 10, CV = 156, TW = 220, BY = 102, BH = 64;
        private float bx(int i) { return X + CV + (i - 1) * TW / 3; }
        private static String mm(long ms) { long s = Math.max(0, ms / 1000); return s >= 3600 ? String.format(Nx.ES, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Nx.ES, "%d:%02d", s / 60, s % 60); }
        private void art(Canvas c, Bitmap b, float sx) {
            float z = CV - 16, cx = X + CV / 2, cy = Y + CV / 2;
            c.save(); c.translate(cx, cy); c.scale(Math.max(0.02f, sx), 1);
            if (b != null) {
                R.set(-z / 2, -z / 2, z / 2, z / 2); clip.reset(); clip.addRoundRect(R, 9, 9, Path.Direction.CW); c.save(); c.clipPath(clip);
                float bw = b.getWidth(), bh = b.getHeight(), q = z / Math.min(bw, bh); D.set(-bw * q / 2, -bh * q / 2, bw * q / 2, bh * q / 2); B.setColor(0xFFFFFFFF); c.drawBitmap(b, null, D, B);
                G.setShader(new LinearGradient(-z / 2, -z / 2, z / 2, z / 2, new int[]{0x59FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x26000000}, new float[]{0, 0.35f, 0.7f, 1}, Shader.TileMode.CLAMP)); G.setColor(0xFFFFFFFF); G.setStyle(Paint.Style.FILL);   // brillo del esmalte
                c.drawRect(-z / 2, -z / 2, z / 2, z / 2, G); G.setShader(null); c.restore();
            } else relief(c, "music", 0, 0, 84, light, 1);
            c.restore();
        }
        @Override void paint(Canvas c, float w, float h) {
            boolean has = t.has(), on = has && t.playing(); float dt = dt(); long now = SystemClock.uptimeMillis();
            String ti = has ? t.title() : "Nada sonando", ar = has ? t.artist() : ""; Bitmap b = has ? t.cover() : null;
            if (ti == null) ti = ""; if (ar == null) ar = "";
            if (!ti.equals(shown)) { shown = ti; since = now; old = cur; cur = b; turn = 0; }
            else if (b != cur) { old = cur; cur = b; turn = 0; }
            boolean busy = turn < 1; turn = Math.min(1, turn + dt / 0.55f);
            pad(c, X - 2, Y - 2, CV + TW + 4, CV + 4, light);
            tile(c, X, Y, CV, CV, 1, light, 1);
            float e = turn < 0.5f ? 1 - Nx.ease(turn * 2) : Nx.ease(turn * 2 - 1); art(c, turn < 0.5f ? old : cur, e);   // la carátula se da la vuelta
            float tx = X + CV, tw = TW - 26; tile(c, tx, Y, TW, BY - Y, 2, light, 1);
            // si el título no cabe, corre una vez y se queda recortado
            float full = Nx.width(ti, 22, Nx.bold()); long run = now - since - 1500; float dur = (full + 50) / 60f * 1000;
            c.save(); c.clipRect(tx + 10, Y, tx + TW - 10, BY);
            if (full > tw && on && run > 0 && run < dur) { float o = run * 60f / 1000; t(c, ti, tx + 13 - o, Y + 32, 22, ink(light), Nx.bold(), Paint.Align.LEFT); t(c, ti, tx + 13 - o + full + 50, Y + 32, 22, ink(light), Nx.bold(), Paint.Align.LEFT); busy = true; }
            else t(c, Nx.fit(ti, 22, Nx.bold(), tw), tx + 13, Y + 32, 22, ink(light), Nx.bold(), Paint.Align.LEFT);
            c.restore();
            t(c, Nx.fit(ar, 17, Nx.med(), tw), tx + 13, Y + 53, 17, soft(light), Nx.med(), Paint.Align.LEFT);
            long d = has ? t.dur() : 0, ps = has ? t.pos() : 0; float f = d > 0 ? Math.max(0, Math.min(1, ps / (float) d)) : 0;
            float y = Y + 66; G.setStyle(Paint.Style.FILL); G.setColor(Nx.alpha(ink(light), 0.16f)); R.set(tx + 13, y, tx + TW - 13, y + 6); c.drawRoundRect(R, 3, 3, G);
            if (f > 0) { G.setColor(YELLOW); R.set(tx + 13, y, tx + 13 + Math.max(6, (TW - 26) * f), y + 6); c.drawRoundRect(R, 3, 3, G); }
            if (d > 0) { t(c, mm(ps), tx + 13, y + 20, 13, soft(light), Nx.semi(), Paint.Align.LEFT); t(c, mm(d), tx + TW - 13, y + 20, 13, soft(light), Nx.semi(), Paint.Align.RIGHT); }
            String[] ic = {"", "prev", on ? "pause" : "play", "next"}; float bw = TW / 3;
            for (int i = 1; i < 4; i++) {
                float goal = down == i ? 1 : 0; p[i] = to(p[i], goal, dt, goal > p[i] ? 0.03f : 0.18f); if (p[i] != goal) busy = true;
                boolean inv = i == 2; tile(c, bx(i), BY, bw, BH, i, inv != light, 1); press(c, bx(i), BY, bw, BH, p[i]);
                Nx.icon(c, ic[i], bx(i) + bw / 2, BY + BH / 2, 30, ink(inv != light), YELLOW);
            }
            if (busy) again(); else { rest(); if (on) postInvalidateDelayed(500); }
        }
        @Override int hit(float x, float y) {
            if (x < X || y < Y || x > X + CV + TW || y > Y + CV) return -1;
            return x > X + CV && y > BY ? Math.min(3, 1 + (int) ((x - X - CV) / (TW / 3))) : 0;
        }
    }

    // ───────────────────────── mosaico que se da la vuelta ─────────────────────────
    /**
     * Animación de azulejos. Sin imagen es el arranque: una pared cobalto en la que se va formando la flecha de LAHLAHI’s Track y
     * que luego se da la vuelta, pieza a pieza, para descubrir el mapa. Con imagen, es la pantalla de antes la que se va girando.
     */
    static final class Mosaic extends Nx.Piece {
        private final Bitmap shot; private final String a, b; private final Runnable end; private final int nx, ny;
        private float t; private boolean done; private Bitmap[] cell;
        private final Path arrow = new Path();
        static final float REVEAL = 2.1f;
        Mosaic(Context c, float k, Bitmap shot, String a, String b, Runnable end) { super(c, k, false); this.shot = shot; this.a = a; this.b = b; this.end = end; nx = shot != null ? 10 : 20; ny = shot != null ? 6 : 12; }
        void at(float s) { t = s; }
        /** 0 pared, 1 mitad blanca de la flecha, 2 mitad amarilla. */
        private static int kind(int i, int j) {
            float y = j - 0.6f, x = i + 0.5f - 10; if (y < 0 || y > 8) return 0;
            float half = 0.3f + y * 0.58f, in = y < 5.6f ? 0 : (y - 5.6f) * 1.75f;
            float ax = Math.abs(x); return ax <= half && ax >= in ? x < 0 ? 1 : 2 : 0;
        }
        private Bitmap make(int kind, float w, float h) {
            int bw = Math.max(1, (int) Math.ceil(w * k)), bh = Math.max(1, (int) Math.ceil(h * k)); Bitmap m = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(m); c.scale(bw / w, bh / h);
            G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(mortar(false)); c.drawRect(0, 0, w, h, G);
            tile(c, 0, 0, w, h, kind, kind == 1, 1); if (kind == 2) { G.setColor(0xE6F2A71B); R.set(1.6f, 1.6f, w - 1.6f, h - 1.6f); c.drawRoundRect(R, 5, 5, G); G.setColor(0x4DFFFFFF); R.set(5, 4, w - 5, 8); c.drawRoundRect(R, 2, 2, G); }
            return m;
        }
        @Override void paint(Canvas c, float w, float h) {
            float dt = Math.min(0.04f, dt()); t += dt;
            float cw = w / nx, ch = h / ny; boolean alive = false;
            if (shot == null && cell == null) { cell = new Bitmap[3]; for (int i = 0; i < 3; i++) cell[i] = make(i, cw, ch); }
            float rv = shot == null ? REVEAL : 0.04f;
            for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) {
                float cx = (i + 0.5f) * cw, cy = (j + 0.5f) * ch;
                float dl = shot == null ? (float) Math.hypot(i + 0.5f - nx / 2f, (j + 0.5f - ny / 2f) * 1.2f) * 0.05f : (i + j) * 0.034f;
                float q = Math.max(0, Math.min(1, (t - rv - dl) / 0.42f)); if (q >= 1) continue;
                alive = true;
                float s = (float) Math.cos(q * Math.PI / 2), dark = q; int kind = 0;
                if (shot == null) { int k = kind(i, j); if (k > 0) { float g = Math.max(0, Math.min(1, (t - 0.25f - (9 - j) * 0.075f - Math.abs(cx - w / 2) / w * 0.5f) / 0.36f)); if (g > 0 && g < 1) { G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(0xFF050813); c.drawRect(cx - cw / 2, cy - ch / 2, cx + cw / 2, cy + ch / 2, G); s = Math.abs((float) Math.cos(g * Math.PI)); dark = 1 - s; } if (g >= 0.5f) kind = k; } }
                c.save(); c.translate(cx, cy); if ((i + j) % 2 == 0 || shot != null) c.scale(Math.max(0.01f, s), 1); else c.scale(1, Math.max(0.01f, s));
                D.set(-cw / 2, -ch / 2, cw / 2 + 0.4f, ch / 2 + 0.4f); B.setColor(0xFFFFFFFF);
                if (shot != null) { int bw = shot.getWidth(), bh = shot.getHeight(); S.set(i * bw / nx, j * bh / ny, (i + 1) * bw / nx, (j + 1) * bh / ny); c.drawBitmap(shot, S, D, B); }
                else c.drawBitmap(cell[kind], null, D, B);
                if (dark > 0.02f) { G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(Nx.alpha(0xFF000000, dark * 0.55f)); c.drawRect(D, G); }
                c.restore();
            }
            if (shot == null) {   // el rótulo, pintado sobre la pared
                float o = Math.max(0, Math.min(1, (t - 1.05f) / 0.35f)) * Math.max(0, Math.min(1, (REVEAL + 0.1f - t) / 0.2f)), y = h * 0.86f + 14 * (1 - Nx.ease((t - 1.05f) / 0.45f));
                if (o > 0.01f) { t(c, a, w / 2, y, 50, Nx.alpha(0xFFFFFFFF, o), Nx.bold(), Paint.Align.CENTER); if (b.length() > 0) t(c, Nx.fit(b, 27, Nx.semi(), w - 80), w / 2, y + 38, 27, Nx.alpha(YELLOW, o), Nx.semi(), Paint.Align.CENTER); }
            }
            if (alive) again(); else if (!done) { done = true; post(end); }
        }
        @Override int hit(float x, float y) { return -1; }
    }

    // ───────────────────────── viajes ─────────────────────────
    static final class Trips extends Nx.TripView {
        Trips(Context c, float k, boolean light, List<Nx.Trip> list, String title, String note, float price, Runnable close, Runnable fuel) { super(c, k, light, list, title, note, price, close, fuel); }
        private static final float TY = 76, TH = 196, BY = 278;
        private float kw(float w) { return w - 12 - 3 * 212; }
        private void dish(Canvas c, float x, float f, String v, String u, String n, boolean tap) {
            plateTile(c, x, TY, 208, TH, light);
            c.save(); c.translate(x + 104, TY + TH / 2); plate(c, Math.min(1, f), light, light ? BLUE : YELLOW, 0);
            t(c, n, 0, -26, 16, soft(light), Nx.semi(), Paint.Align.CENTER); t(c, v, 0, 24, 54, ink(light), Nx.bold(), Paint.Align.CENTER); t(c, u, 0, 46, 17, soft(light), Nx.semi(), Paint.Align.CENTER); c.restore();
            if (tap) edit(c, x + 188, TY + 20);
        }
        /** Punto amarillo con lápiz: se puede tocar para corregirlo. */
        private void edit(Canvas c, float x, float y) {
            G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(YELLOW); c.drawCircle(x, y, 13, G);
            G.setStyle(Paint.Style.STROKE); G.setStrokeWidth(4.4f); G.setStrokeCap(Paint.Cap.ROUND); G.setColor(COBALT); c.drawLine(x - 3.4f, y + 3.4f, x + 4, y - 4, G); G.setStrokeWidth(2); c.drawLine(x - 6, y + 6, x - 4, y + 4, G); G.setStrokeCap(Paint.Cap.BUTT); G.setStyle(Paint.Style.FILL);
        }
        @Override void paint(Canvas c, float w, float h) {
            wall(c, w, h, light);
            float dt = dt(); if (t0 == 0) t0 = SystemClock.uptimeMillis();
            tile(c, 4, 4, w - 88, 68, 2, light, 1); tile(c, w - 82, 4, 78, 68, 0, light, 1); press(c, w - 82, 4, 78, 68, down == 1 ? 1 : 0);
            Nx.icon(c, "close", w - 43, 38, 30, ink(light), YELLOW);
            float tw = t(c, title, 26, 49, 34, ink(light), Nx.bold(), Paint.Align.LEFT);
            if (list.isEmpty()) {
                tile(c, 4, TY, w - 8, h - TY - 4, 1, light, 1);
                t(c, "Aún no hay viajes", w / 2, h / 2 + 20, 34, ink(light), Nx.bold(), Paint.Align.CENTER);
                t(c, "Al terminar el primero verás aquí sus kilómetros, consumo y gasto.", w / 2, h / 2 + 56, 21, soft(light), Nx.med(), Paint.Align.CENTER);
                return;
            }
            Nx.Trip q = list.get(sel); boolean ed = !q.live && fix != null;
            float sp = q.min > 0 ? q.km / (q.min / 60f) : 0;
            vk = to(vk, q.km, dt, 0.18f); vl = to(vl, q.l100, dt, 0.22f); vs = to(vs, sp, dt, 0.22f); ve = to(ve, q.eur, dt, 0.18f); bars = to(bars, 1, dt, 0.25f);
            java.text.SimpleDateFormat hm = new java.text.SimpleDateFormat("HH:mm", Nx.ES);
            String when = q.live ? "En marcha desde las " + hm.format(new java.util.Date(q.t)) : new java.text.SimpleDateFormat("EEEE d 'de' MMMM, HH:mm", Nx.ES).format(new java.util.Date(q.t));
            t(c, Nx.fit(when.substring(0, 1).toUpperCase(Nx.ES) + when.substring(1), 21, Nx.med(), w - 150 - tw), w - 106, 46, 21, soft(light), Nx.med(), Paint.Align.RIGHT);
            // kilómetros
            float kw = kw(w); tile(c, 4, TY, kw, TH, 0, light, 1); press(c, 4, TY, kw, TH, down == 4 ? 1 : 0);
            String ks = String.format(Nx.ES, vk >= 100 ? "%.0f" : "%.1f", vk); float ksz = 104; while (ksz > 60 && Nx.width(ks, ksz, Nx.bold()) > kw - 96) ksz -= 4;
            float nw = t(c, ks, 26, TY + 104, ksz, ink(light), Nx.bold(), Paint.Align.LEFT); t(c, "km", 34 + nw, TY + 104, 32, soft(light), Nx.semi(), Paint.Align.LEFT);
            t(c, dur(q.min), 28, TY + 146, 28, ink(light), Nx.semi(), Paint.Align.LEFT);
            if (range > 0) t(c, "Quedan " + range + " km de gasoil", 28, TY + 174, 19, soft(light), Nx.med(), Paint.Align.LEFT);
            if (ed && fixKm != null) edit(c, 4 + kw - 20, TY + 20);
            float x = 8 + kw;
            dish(c, x, vl / 12f, String.format(Nx.ES, "%.1f", vl), "L/100", "Consumo", ed); dish(c, x + 212, vs / 140f, String.valueOf(Math.round(vs)), "km/h", "Media", false);
            // dinero: arriba lo que ha costado, abajo el precio del litro (se toca)
            float ex = x + 424, ew = w - 4 - ex; tile(c, ex, TY, ew, 118, 1, !light, 1);
            t(c, String.format(Nx.ES, "%.2f €", ve), ex + ew / 2, TY + 66, 46, ink(!light), Nx.bold(), Paint.Align.CENTER); t(c, String.format(Nx.ES, "%.2f litros", q.km * q.l100 / 100f), ex + ew / 2, TY + 96, 20, soft(!light), Nx.med(), Paint.Align.CENTER);
            tile(c, ex, TY + 118, ew, TH - 118, 2, light, 1); press(c, ex, TY + 118, ew, TH - 118, down == 2 ? 1 : 0);
            t(c, String.format(Nx.ES, "%.3f €/L", price), ex + ew / 2 - 12, TY + 166, 25, ink(light), Nx.bold(), Paint.Align.CENTER); edit(c, ex + ew - 20, TY + 138);
            // historial: columnas de esmalte
            tile(c, 4, BY - 2, w - 8, h - BY - 2, 1, light, 1);
            float mk = 0, me = 0, top = 1; java.util.Calendar cal = java.util.Calendar.getInstance(); int mo = cal.get(java.util.Calendar.MONTH), yr = cal.get(java.util.Calendar.YEAR);
            for (Nx.Trip z : list) { cal.setTimeInMillis(z.t); if (cal.get(java.util.Calendar.MONTH) == mo && cal.get(java.util.Calendar.YEAR) == yr) { mk += z.km; me += z.eur; } }
            t(c, "Últimos viajes", 28, BY + 38, 24, ink(light), Nx.bold(), Paint.Align.LEFT); t(c, String.format(Nx.ES, "Este mes: %.0f km, %.2f €", mk, me), w - 28, BY + 38, 21, soft(light), Nx.med(), Paint.Align.RIGHT);
            int f = first(); for (int i = f; i < list.size(); i++) top = Math.max(top, list.get(i).km);
            float bw = bw(w), base = h - 66, max = base - BY - 92;
            for (int i = f; i < list.size(); i++) {
                Nx.Trip z = list.get(i); float bx = 40 + (i - f) * bw, bh = Math.max(14, max * z.km / top) * Nx.ease(Math.max(0, bars * 1.6f - (i - f) * 0.06f)); boolean s = i == sel;
                if (bh > 6) { G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(s ? YELLOW : light ? COBALT : 0xFFC9D3EA); R.set(bx + 10, base - bh, bx + bw - 16, base); float rr = Math.min(9, bh / 2); c.drawRoundRect(R, rr, rr, G);
                    G.setColor(light && !s ? 0x33FFFFFF : 0x66FFFFFF); R.set(bx + 14, base - bh + 4, bx + 19, base - 5); if (R.height() > 5) c.drawRoundRect(R, 2.5f, 2.5f, G); }
                t(c, String.format(Nx.ES, z.km >= 100 ? "%.0f" : "%.1f", z.km), bx + bw / 2 - 3, base - bh - 8, 20, ink(light), Nx.bold(), Paint.Align.CENTER);
                t(c, z.live ? "ahora" : new java.text.SimpleDateFormat("EEE d", Nx.ES).format(new java.util.Date(z.t)).replace(".", ""), bx + bw / 2 - 3, base + 23, 18, s ? ink(light) : soft(light), s ? Nx.bold() : Nx.med(), Paint.Align.CENTER);
            }
            if (note != null) t(c, note, 28, h - 18, 16, soft(light), Nx.med(), Paint.Align.LEFT);
            if (vk != q.km || vl != q.l100 || vs != sp || ve != q.eur || bars != 1) again(); else rest();
        }
        @Override int hit(float x, float y) {
            float w = getWidth() / k; if (x > w - 84 && y < 74) return 1;
            if (list.isEmpty()) return -2;
            float kw = kw(w), x1 = 8 + kw; boolean ed = !list.get(sel).live && fix != null;
            if (y > TY && y < TY + TH) { if (x < x1) return ed && fixKm != null ? 4 : -2; if (x < x1 + 210) return ed ? 3 : -2; if (x > x1 + 422 && y > TY + 112) return 2; return -2; }
            if (y > BY + 44 && x > 40) { int i = first() + (int) ((x - 40) / bw(w)); if (i < list.size()) return 100 + i; }
            return -2;
        }
    }

    // ───────────────────────── teclado de azulejos ─────────────────────────
    static final class Pump extends Nx.Pump {
        Pump(Context c, float k, boolean light, String title, String sub, float p, Nx.Price ok, Runnable close) { super(c, k, light, title, sub, p, ok, close); }
        private float gx(float w) { return w - 4 - 3 * 134; }
        @Override void paint(Canvas c, float w, float h) {
            wall(c, w, h, light);
            float dt = dt(), gx = gx(w), lw = gx - 6; boolean busy = false, good = good();
            tile(c, 4, 4, lw, 142, 0, light, 1);
            t(c, Nx.fit(title, 40, Nx.bold(), lw - 50), 28, 62, 40, ink(light), Nx.bold(), Paint.Align.LEFT);
            String a = sub, b = ""; if (Nx.width(sub, 22, Nx.med()) > lw - 50) { int i = sub.length(); while (i > 0 && (sub.charAt(i - 1) != ' ' || Nx.width(sub.substring(0, i), 22, Nx.med()) > lw - 50)) i--; if (i > 0) { a = sub.substring(0, i); b = sub.substring(i); } }
            t(c, a, 28, b.length() > 0 ? 94 : 102, 22, soft(light), Nx.med(), Paint.Align.LEFT); if (b.length() > 0) t(c, Nx.fit(b, 22, Nx.med(), lw - 50), 28, 120, 22, soft(light), Nx.med(), Paint.Align.LEFT);
            // cifras: cada una pintada en su azulejo, del color contrario
            int n = nd(); float cm = 34, dw = (lw - cm) / n, y = 148, dh = 250, x = 4;
            for (int i = 0; i < n; i++) {
                if (i == comma()) { t(c, ",", x + cm / 2, y + 186, 100, ink(light), Nx.bold(), Paint.Align.CENTER); x += cm; }
                float goal = digit(i); roll[i] = to(roll[i], goal, dt, 0.09f); if (roll[i] != goal) busy = true;
                tile(c, x, y, dw, dh, i, !light, 1);
                c.save(); c.clipRect(x, y + 8, x + dw, y + dh - 8);
                int lo = (int) Math.floor(roll[i]); float fr = roll[i] - lo;
                for (int d = -1; d <= 1; d++) { int v = lo + d; if (v < 0 || v > 9) continue; t(c, String.valueOf(v), x + dw / 2, y + 174 + (d - fr) * 210, 140, Nx.alpha(i == n - 1 && kind == 0 ? YELLOW : ink(!light), Math.max(0, 1 - Math.abs(d - fr))), Nx.bold(), Paint.Align.CENTER); }
                c.restore(); x += dw;
            }
            t(c, unit(), lw - 12, y + dh - 16, 22, soft(!light), Nx.semi(), Paint.Align.RIGHT);
            float by = 400, bh = h - by - 4, sw = lw * 0.62f;
            tile(c, 4, by, sw, bh, 1, light, 1);
            G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(good ? YELLOW : Nx.alpha(YELLOW, 0.35f)); R.set(14, by + 10, 4 + sw - 10, by + bh - 10); c.drawRoundRect(R, 14, 14, G);
            t(c, "Guardar", 4 + sw / 2, by + bh / 2 + 14, 40, COBALT, Nx.bold(), Paint.Align.CENTER); press(c, 4, by, sw, bh, down == 50 ? 1 : 0);
            tile(c, 4 + sw, by, lw - sw, bh, 2, light, 1); press(c, 4 + sw, by, lw - sw, bh, down == 51 ? 1 : 0);
            t(c, "Ahora no", 4 + sw + (lw - sw) / 2, by + bh / 2 + 10, 27, ink(light), Nx.semi(), Paint.Align.CENTER);
            float kh = (h - 8) / 4;
            for (int i = 0; i < 12; i++) {
                float kx = gx + (i % 3) * 134, ky = 4 + (i / 3) * kh; tile(c, kx, ky, 134, kh, i, light, 1);
                if (K[i].length() == 0) continue;
                press(c, kx, ky, 134, kh, down == i ? 1 : 0);
                if ("del".equals(K[i])) Nx.icon(c, "del", kx + 67, ky + kh / 2, 46, ink(light), YELLOW); else t(c, K[i], kx + 67, ky + kh / 2 + 24, 68, ink(light), Nx.bold(), Paint.Align.CENTER);
            }
            if (busy) again(); else rest();
        }
        @Override int hit(float x, float y) {
            float w = getWidth() / k, h = getHeight() / k, gx = gx(w), sw = (gx - 6) * 0.62f;
            if (x >= gx) { int i = Math.min(3, (int) ((y - 4) / ((h - 8) / 4))) * 3 + Math.min(2, (int) ((x - gx) / 134)); return i >= 0 && K[i].length() > 0 ? i : -2; }
            return y > 400 ? x < 4 + sw ? 50 : 51 : -2;
        }
    }

    // ───────────────────────── piezas comunes a los dos diseños ─────────────────────────
    static int hot() { return on ? YELLOW : 0xFFE3262E; }
    static int hotInk() { return on ? COBALT : 0xFFFFFFFF; }
    /** Azulejo o, en «Salpicadero», placa metálica. */
    static void slab(Canvas c, float x, float y, float w, float h, int v, boolean l) {
        if (on) { tile(c, x, y, w, h, v, l, 1); return; }
        G.setStyle(Paint.Style.FILL); G.setColor(0xFFFFFFFF); G.setShader(new LinearGradient(0, y, 0, y + h, l ? new int[]{0xFFF7F8F9, 0xFFD3D8DD} : new int[]{0xFF2B2F34, 0xFF14161A}, null, Shader.TileMode.CLAMP));
        R.set(x + 2, y + 2, x + w - 2, y + h - 2); c.drawRoundRect(R, 10, 10, G); G.setShader(null);
    }
    static void hotSlab(Canvas c, float x, float y, float w, float h) {
        slab(c, x, y, w, h, 1, true); G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(hot()); R.set(x + 2.5f, y + 2.5f, x + w - 2.5f, y + h - 2.5f); c.drawRoundRect(R, 10, 10, G);
        G.setColor(0xFFFFFFFF); G.setShader(new LinearGradient(0, y, 0, y + h, new int[]{0x4DFFFFFF, 0x0AFFFFFF, 0x1F000000}, new float[]{0, 0.4f, 1}, Shader.TileMode.CLAMP)); c.drawRoundRect(R, 10, 10, G); G.setShader(null);
    }

    // ───────────────────────── flechas de las maniobras ─────────────────────────
    private static final Path T1 = new Path(), T2 = new Path();
    private static void head(Path h, float x, float y, double deg, float z) {   // punta: triángulo macizo mirando a deg (0 = arriba)
        double a = Math.toRadians(deg); float ux = (float) Math.sin(a), uy = (float) -Math.cos(a), px = -uy, py = ux;
        h.moveTo(x + ux * z, y + uy * z); h.lineTo(x + px * z * 0.86f - ux * z * 0.1f, y + py * z * 0.86f - uy * z * 0.1f); h.lineTo(x - px * z * 0.86f - ux * z * 0.1f, y - py * z * 0.86f - uy * z * 0.1f); h.close();
    }
    /** Flecha gorda de la maniobra, en una casilla de 100 centrada en (cx, cy). exit: número de salida de la rotonda. */
    static void turn(Canvas c, int icon, int exit, float cx, float cy, float size, int col, int ghost) {
        float k = size / 100f; c.save(); c.translate(cx, cy); c.scale(k, k);
        T1.reset(); T2.reset(); G.setShader(null); G.setStrokeCap(Paint.Cap.ROUND); G.setStrokeJoin(Paint.Join.ROUND); G.setStrokeWidth(14);
        if (icon == 9) {
            G.setStyle(Paint.Style.FILL); G.setColor(col); c.drawCircle(0, -10, 28, G); T1.moveTo(-23, 5); T1.lineTo(23, 5); T1.lineTo(0, 42); T1.close(); c.drawPath(T1, G);
            G.setColor(ghost); for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) if ((i + j) % 2 == 0) c.drawRect(-14 + i * 7, -24 + j * 7, -7 + i * 7, -17 + j * 7, G);
        } else if (icon == 8) {
            int e = exit > 0 ? exit : 2; double[] at = {0, 80, 0, -80, -150}; double deg = at[Math.min(4, e)]; float r = 23;
            G.setStyle(Paint.Style.STROKE); G.setColor(Nx.alpha(col, 0.28f)); c.drawCircle(0, 0, r, G);
            float sweep = (float) (180 - deg); G.setColor(col); R.set(-r, -r, r, r);   // se entra por abajo y se gira a la izquierda del reloj, como en España
            c.drawArc(R, 90, -sweep, false, G); c.drawLine(0, 46, 0, r, G);
            double a = Math.toRadians(deg); float ux = (float) Math.sin(a), uy = (float) -Math.cos(a); c.drawLine(ux * r, uy * r, ux * 34, uy * 34, G);
            G.setStyle(Paint.Style.FILL); head(T2, ux * 34, uy * 34, deg, 18); c.drawPath(T2, G);
            if (exit > 0) Nx.text(c, String.valueOf(exit), 0, 10, 28, col, Nx.bold(), Paint.Align.CENTER);
        } else if (icon == 4) {
            G.setStyle(Paint.Style.STROKE); G.setColor(col); T1.moveTo(20, 40); T1.lineTo(20, -10); T1.cubicTo(20, -44, -22, -44, -22, -10); T1.lineTo(-22, 8); c.drawPath(T1, G);
            G.setStyle(Paint.Style.FILL); head(T2, -22, 12, 180, 26); c.drawPath(T2, G);
        } else {
            double deg = icon == 0 ? 0 : icon == 1 ? 45 : icon == 2 ? 90 : icon == 3 ? 135 : icon == 5 ? -135 : icon == 6 ? -90 : -45; int d = deg > 0 ? 1 : deg < 0 ? -1 : 0;
            double a = Math.toRadians(deg); float ux = (float) Math.sin(a), uy = (float) -Math.cos(a), bx = -d * 16, by = icon == 0 ? 0 : Math.abs(deg) == 45 ? 4 : Math.abs(deg) == 90 ? -12 : -18, len = icon == 0 ? 20 : 30;
            if (d != 0) { G.setStyle(Paint.Style.STROKE); G.setColor(Nx.alpha(col, 0.2f)); c.drawLine(bx, by, bx, -40, G); }   // por donde NO se sigue
            G.setStyle(Paint.Style.STROKE); G.setColor(col); T1.moveTo(bx, 42); T1.lineTo(bx, by + (d == 0 ? 0 : 14)); if (d != 0) T1.quadTo(bx, by, bx + ux * 14, by + uy * 14); T1.lineTo(bx + ux * len, by + uy * len); c.drawPath(T1, G);
            G.setStyle(Paint.Style.FILL); head(T2, bx + ux * len, by + uy * len, deg, 24); c.drawPath(T2, G);
        }
        G.setStrokeCap(Paint.Cap.BUTT); G.setStrokeJoin(Paint.Join.MITER); G.setStyle(Paint.Style.FILL); c.restore();
    }

    private static final java.util.regex.Pattern REF = java.util.regex.Pattern.compile("^(AP|A|N|E|[A-Z]{1,3})[- ]?(\\d{1,4})\\b[ ,;·-]*");
    /** Placa de la carretera con su color de verdad: azul autovía, roja nacional, naranja autonómica. Devuelve lo que ocupa. */
    static float sign(Canvas c, String ref, float x, float y, float z) {
        String p = ref.replaceAll("[^A-Z]", ""); boolean auto = p.equals("A") || p.equals("AP") || p.equals("E"), nac = p.equals("N"); float w = Nx.width(ref, z, Nx.bold()) + z * 0.7f, h = z * 1.36f;
        G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(0xFFFFFFFF); R.set(x, y - h, x + w, y); c.drawRoundRect(R, 6, 6, G); G.setColor(auto ? 0xFF1B57B0 : nac ? 0xFFC8202A : 0xFFE07A12); R.set(x + 2, y - h + 2, x + w - 2, y - 2); c.drawRoundRect(R, 4.5f, 4.5f, G);
        Nx.text(c, ref, x + w / 2, y - h * 0.27f, z, 0xFFFFFFFF, Nx.bold(), Paint.Align.CENTER); return w;
    }

    // ───────────────────────── cartel de la ruta ─────────────────────────
    static final class Guide extends Nx.Piece {
        static final float GH = 146;
        private final Runnable menu, stop;
        private int icon = -1, exit, nIcon = -1; private String dist = "", verb = "", street = "", ref = "", next = "", clock = "", left = "", km = "", warn = "", key = ""; private boolean delay; private float near;
        private int wasIcon, wasExit; private float flip = 1, bar;
        Guide(Context c, float k, boolean light, Runnable menu, Runnable stop) { super(c, k, light); this.menu = menu; this.stop = stop; }
        /** near: 0 lejos … 1 encima de la maniobra. */
        void set(int icon, String text, String street, String dist, float near, int nIcon, String next, String clock, String left, String km, String warn, boolean delay) {
            java.util.regex.Matcher e = java.util.regex.Pattern.compile("salida (\\d{1,2})").matcher(text); int ex = icon == 8 && e.find() ? Integer.parseInt(e.group(1)) : 0;
            String st = street == null ? "" : street.trim(), v = text; String r = "";
            int at = st.length() > 0 ? text.indexOf(st) : -1; if (at > 0) v = text.substring(0, at).trim();
            java.util.regex.Matcher m = REF.matcher(st); if (m.find()) { r = m.group(1) + "-" + m.group(2); st = st.substring(m.end()).trim(); }
            if (st.length() == 0 && r.length() == 0) { int cut = text.indexOf(", "); if (cut > 0 && icon == 8) { v = text.substring(0, cut); st = text.substring(cut + 2); } else { st = text; v = ""; } }
            if (st.length() > 0) st = st.substring(0, 1).toUpperCase(Nx.ES) + st.substring(1);
            String nk = icon + "|" + ex + "|" + st + "|" + r;
            if (!nk.equals(key)) { if (key.length() > 0) { wasIcon = this.icon; wasExit = this.exit; flip = 0; } key = nk; }
            this.icon = icon; exit = ex; verb = v; this.street = st; ref = r; this.dist = dist; this.near = near; this.nIcon = nIcon; this.next = next; this.clock = clock; this.left = left; this.km = km; this.warn = warn; this.delay = delay; invalidate();
        }
        private static final float CW = 212; private String hour = "", wasH = "", date = "", temp = ""; private long flipH;
        /** El reloj, dentro del cartel, a la derecha («» = sin reloj). */
        void clock(String t, String d, String q) { if (!t.equals(hour)) { wasH = hour; hour = t; flipH = SystemClock.uptimeMillis(); } else if (d.equals(date) && q.equals(temp)) return; date = d; temp = q; invalidate(); }
        @Override void paint(Canvas c, float w, float h) {
            boolean tick = false;
            if (hour.length() > 0) {
                pad(c, 6, 6, w - 12, GH - 14, light); float x = w - CW, cx = x + (CW - 8) / 2; slab(c, x, 8, CW - 8, GH - 18, 1, light); float z = 80; while (z > 50 && Nx.width(hour, z, Nx.bold()) > CW - 24) z -= 2;
                tick = Nx.Clock.digits(c, hour, wasH, flipH, cx, date.length() + temp.length() > 0 ? 82 : 98, z, Nx.ink(light));
                float a = Nx.width(date, 19, Nx.semi()), b = Nx.width(temp, 19, Nx.bold()), g = a > 0 && b > 0 ? 14 : 0, sx = cx - (a + g + b) / 2; t(c, date, sx, 116, 19, Nx.ink(light), Nx.semi(), Paint.Align.LEFT); t(c, temp, sx + a + g, 116, 19, Nx.Clock.warm(temp, light), Nx.bold(), Paint.Align.LEFT);
                w -= CW - 6; if (tick) again();
            }
            float dt = dt(); boolean busy = flip < 1 || tick; flip = Math.min(1, flip + dt / 0.5f); bar = to(bar, near, dt, 0.3f); if (bar != near) busy = true;
            if (hour.length() == 0) pad(c, 6, 6, w - 12, GH - 14, light);
            // flecha
            float ax = 8, ay = 8, az = GH - 18, cx = ax + az / 2, cy = ay + az / 2, s = (float) Math.abs(Math.cos(flip * Math.PI)); boolean old = flip < 0.5f;
            slab(c, ax, ay, az, az, 0, light); c.save(); c.translate(cx, cy); c.scale(Math.max(0.03f, s), 1); c.translate(-cx, -cy); hotSlab(c, ax, ay, az, az); turn(c, old ? wasIcon : icon, old ? wasExit : exit, cx, cy - 2, az * 0.80f, hotInk(), hot()); c.restore();
            if (bar > 0.01f) { G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(Nx.alpha(hotInk(), 0.25f)); R.set(ax + 12, ay + az - 13, ax + az - 12, ay + az - 7); c.drawRoundRect(R, 3, 3, G); G.setColor(hotInk()); R.right = R.left + Math.max(6, (az - 24) * bar); c.drawRoundRect(R, 3, 3, G); }
            // distancia y calle
            float x = ax + az, rw = next.length() > 0 ? 128 : 0, mw = w - 8 - x - rw, mh = 78; slab(c, x, ay, mw, mh, 1, light);
            float in = Nx.ease(flip), dw = Nx.width(dist, 46, Nx.bold()); t(c, dist, x + 18, ay + 57, 46, Nx.ink(light), Nx.bold(), Paint.Align.LEFT);
            float tx = x + 18 + Math.max(dw, 96) + 20, tw = x + mw - 14 - tx; G.setColor(Nx.alpha(Nx.ink(light), 0.16f)); c.drawRect(tx - 11, ay + 16, tx - 9, ay + mh - 14, G);
            c.save(); c.clipRect(tx, ay, tx + tw, ay + mh); float dy = (1 - in) * 26; float sy = verb.length() > 0 ? ay + 62 : ay + 50, sx = tx;
            if (verb.length() > 0) t(c, Nx.fit(verb, 20, Nx.semi(), tw), tx, ay + 29 + dy, 20, Nx.alpha(Nx.soft(light), in), Nx.semi(), Paint.Align.LEFT);
            if (ref.length() > 0) sx += sign(c, ref, tx, sy + 6 + dy, 22) + 10;
            float room = tx + tw - sx, z = 32; while (z > 23 && Nx.width(street, z, Nx.bold()) > room) z -= 1; t(c, Nx.fit(street, z, Nx.bold(), room), sx, sy + dy, z, Nx.alpha(Nx.ink(light), in), Nx.bold(), Paint.Align.LEFT); c.restore();
            if (rw > 0) { float nx = w - 8 - rw; slab(c, nx, ay, rw, mh, 2, light); t(c, "luego", nx + rw / 2, ay + 19, 14, Nx.soft(light), Nx.semi(), Paint.Align.CENTER); turn(c, nIcon, 0, nx + 32, ay + 48, 44, Nx.ink(light), light ? 0xFFFFFFFF : 0xFF1D2C66); t(c, next, nx + 58, ay + 54, next.length() > 5 ? 15 : 18, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); }
            // llegada
            float by = ay + mh, bh = az - mh, cw = 58, ww = warn.length() > 0 ? Math.min(220, Nx.width(warn, 19, Nx.bold()) + 34) : 0, iw = w - 8 - x - cw - ww; slab(c, x, by, iw, bh, 2, light);
            float ty = by + bh / 2 + 8, px = x + 18; px += t(c, clock, px, ty, 26, Nx.ink(light), Nx.bold(), Paint.Align.LEFT) + 8; px += t(c, "llegada", px, ty, 17, Nx.soft(light), Nx.med(), Paint.Align.LEFT) + 24;
            px += t(c, left, px, ty, 24, delay ? (light ? 0xFFB4541A : 0xFFFFB454) : Nx.ink(light), Nx.semi(), Paint.Align.LEFT) + 24; if (px + Nx.width(km, 24, Nx.semi()) < x + iw - 10) t(c, km, px, ty, 24, Nx.soft(light), Nx.semi(), Paint.Align.LEFT);
            if (ww > 0) { float wx = x + iw; slab(c, wx, by, ww, bh, 0, light); G.setShader(null); G.setColor(ALARM); R.set(wx + 3, by + 3, wx + ww - 3, by + bh - 3); c.drawRoundRect(R, 9, 9, G); t(c, warn, wx + ww / 2, ty - 1, 19, 0xFFFFFFFF, Nx.bold(), Paint.Align.CENTER); }
            slab(c, w - 8 - cw, by, cw, bh, 1, light); if (down == 1) press(c, w - 8 - cw, by, cw, bh, 1); Nx.icon(c, "close", w - 8 - cw / 2, by + bh / 2, 24, Nx.ink(light), hot());
            if (busy) again(); else rest();
        }
        @Override int hit(float x, float y) { float w = getWidth() / k; if (y > GH) return -1; if (hour.length() > 0) { w -= CW - 6; if (x > w) return -2; } return x > w - 74 && y > 84 ? 1 : 0; }
        @Override void onTap(int z) { if (z == 1) stop.run(); else menu.run(); }
    }

    // ───────────────────────── ¿a dónde vamos? ─────────────────────────
    interface Go { void act(int what); void place(Nav.Place p); void hold(Nav.Place p); }
    static final int A_MIC = 1, A_WRITE = 2, A_HOME = 3, A_WORK = 4, A_CLOSE = 5, A_STOP = 6, A_PACKS = 7;
    static final class Where extends Nx.Piece {
        private final Go go; final boolean route; boolean packs;
        private List<Nav.Place> list = new java.util.ArrayList<Nav.Place>(); private int page, mode; private String head = "¿A dónde vamos?", sub = ""; private float lv, goal, in; private final float[] wave = new float[24]; private int wi; private long tick;
        static final int IDLE = 0, EAR = 1, THINK = 2;
        Where(Context c, float k, boolean light, boolean route, Go go) { super(c, k, light); this.go = go; this.route = route; }
        void state(int m, String head, String sub) { mode = m; this.head = head; this.sub = sub; if (m == EAR) java.util.Arrays.fill(wave, 0); invalidate(); }
        void list(List<Nav.Place> l) { list = l; page = 0; in = 0; invalidate(); }
        void level(float v) { goal = v; }
        private static final float LW = 300, TOP = 84; private int rows(float h) { return Math.max(3, (int) ((h - TOP - 4) / 84)); }
        private boolean more(float h) { return list.size() > rows(h); }
        @Override void paint(Canvas c, float w, float h) {
            if (on) wall(c, w, h, light); else { G.setShader(null); G.setStyle(Paint.Style.FILL); G.setColor(light ? 0xFFB9BFC5 : 0xFF08090B); c.drawRect(0, 0, w, h, G); }
            float dt = dt(); long now = SystemClock.uptimeMillis(); boolean busy = mode != IDLE; if (in < 1.6f) { in += dt * 2.6f; busy = true; }
            // el micrófono, grande
            float mh = 300; if (mode == EAR) hotSlab(c, 4, 4, LW, mh); else slab(c, 4, 4, LW, mh, 0, light); if (mode != EAR) press(c, 4, 4, LW, mh, down == A_MIC ? 1 : 0);
            float cx = 4 + LW / 2, cy = 4 + 122; lv = to(lv, mode == EAR ? goal : 0, dt, 0.08f);
            if (mode == EAR) { G.setShader(null); G.setStyle(Paint.Style.STROKE); for (int i = 0; i < 3; i++) { float ph = ((now % 1500) / 1500f + i / 3f) % 1; G.setStrokeWidth(5); G.setColor(Nx.alpha(hotInk(), (1 - ph) * (0.25f + 0.6f * lv))); c.drawCircle(cx, cy, 62 + ph * (22 + 46 * lv), G); } G.setStyle(Paint.Style.FILL); }
            if (mode == THINK) { G.setShader(null); G.setStyle(Paint.Style.FILL); for (int i = 0; i < 9; i++) { float ph = (float) Math.max(0, Math.sin(now / 160.0 - (i % 3 + i / 3) * 0.8)); slab(c, cx - 66 + (i % 3) * 44, cy - 66 + (i / 3) * 44, 44, 44, i, !light); G.setColor(Nx.alpha(hot(), ph)); R.set(cx - 63 + (i % 3) * 44, cy - 63 + (i / 3) * 44, cx - 25 + (i % 3) * 44, cy - 25 + (i / 3) * 44); c.drawRoundRect(R, 6, 6, G); } }
            else if (on) relief(c, "mic", cx, cy, 132 + 10 * lv, mode == EAR || light, 1); else Nx.icon(c, "mic", cx, cy, 124 + 10 * lv, mode == EAR ? hotInk() : Nx.ink(light), mode == EAR ? hotInk() : Nx.RED);
            t(c, mode == EAR ? "Escuchando…" : mode == THINK ? "Un momento…" : "Pulsa y di el destino", cx, 4 + 262, mode == IDLE ? 25 : 30, mode == EAR ? hotInk() : Nx.ink(light), Nx.bold(), Paint.Align.CENTER);
            if (mode == EAR) { if (now - tick > 55) { tick = now; wave[wi++ % wave.length] = goal; } G.setColor(hotInk()); for (int i = 0; i < wave.length; i++) { float v = 3 + 20 * wave[(wi + i) % wave.length]; R.set(cx - 118 + i * 10, 282 - v / 2, cx - 112 + i * 10, 282 + v / 2); c.drawRoundRect(R, 3, 3, G); } }
            // escribir, casa, trabajo
            String[] ic = {"kbd", "home", "work"}, nm = {"Escribir", "Casa", "Trabajo"}; float y0 = 4 + mh, bh = (h - 8 - mh) / 2;
            slab(c, 4, y0, LW, bh, 1, light); press(c, 4, y0, LW, bh, down == A_WRITE ? 1 : 0); relief(c, "kbd", 66, y0 + bh / 2, 64, light, 1); t(c, "Escribir", 116, y0 + bh / 2 + 11, 30, Nx.ink(light), Nx.bold(), Paint.Align.LEFT);
            for (int i = 1; i < 3; i++) { float bx = 4 + (i - 1) * LW / 2; slab(c, bx, y0 + bh, LW / 2, bh, i, light); press(c, bx, y0 + bh, LW / 2, bh, down == A_HOME + i - 1 ? 1 : 0); relief(c, ic[i], bx + LW / 4, y0 + bh + bh * 0.40f, 60, light, 1); t(c, nm[i], bx + LW / 4, y0 + 2 * bh - 17, 21, Nx.ink(light), Nx.semi(), Paint.Align.CENTER); }
            // cabecera
            float x = 8 + LW, rw = w - x - 4, xw = 80, sw = route ? 150 : 0; slab(c, x, 4, rw - xw - sw, 78, 2, light); slab(c, w - 4 - xw, 4, xw, 78, 0, light); press(c, w - 4 - xw, 4, xw, 78, down == A_CLOSE ? 1 : 0); Nx.icon(c, "close", w - 4 - xw / 2, 43, 30, Nx.ink(light), hot());
            if (sw > 0) { slab(c, w - 4 - xw - sw, 4, sw, 78, 1, light); press(c, w - 4 - xw - sw, 4, sw, 78, down == A_STOP ? 1 : 0); t(c, "Quitar ruta", w - 4 - xw - sw / 2, 51, 23, light ? 0xFFB3202A : 0xFFFF8A80, Nx.bold(), Paint.Align.CENTER); }
            float hw = rw - xw - sw - 40; t(c, Nx.fit(head, 32, Nx.bold(), hw), x + 22, sub.length() > 0 ? 42 : 54, 32, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); if (sub.length() > 0) t(c, Nx.fit(sub, 19, Nx.med(), hw), x + 22, 68, 19, Nx.soft(light), Nx.med(), Paint.Align.LEFT);
            // resultados: entran uno detrás de otro
            int n = rows(h), from = page * n; float rh = (h - TOP - 4) / n, mw = more(h) ? 80 : 0, lw = rw - mw;
            for (int i = 0; i < n; i++) {
                float y = TOP + i * rh; int q = from + i;
                if (q >= list.size()) { slab(c, x, y, lw, rh, i, light); if (packs && q == Math.max(list.size(), n - 1) && i == n - 1) { press(c, x, y, lw, rh, down == A_PACKS ? 1 : 0); t(c, "Instala la voz natural y los destinos de España", x + 22, y + rh / 2 + 1, 23, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); t(c, "Para buscar hablando y sin internet. Toca aquí", x + 22, y + rh / 2 + 25, 18, Nx.soft(light), Nx.med(), Paint.Align.LEFT); } continue; }
                Nav.Place p = list.get(q); float a = Nx.ease(Math.max(0, Math.min(1, in - i * 0.11f))), sx = (float) Math.max(0.02, Math.sin(a * Math.PI / 2)); c.save(); c.translate(x + lw / 2, y + rh / 2); c.scale(1, sx); c.translate(-x - lw / 2, -y - rh / 2);
                slab(c, x, y, lw, rh, i, light); press(c, x, y, lw, rh, down == 100 + i ? 1 : 0); String cat = p.sub == null ? "" : p.sub;
                relief(c, cat.startsWith("Calle") || cat.startsWith("Pobl") || cat.startsWith("Barrio") ? "nav" : p.km < 0 ? "recent" : "pin", x + 42, y + rh / 2, 44, light, 1);
                String d = p.km < 0 ? "" : p.km < 1 ? Math.max(10, Math.round(p.km * 100) * 10) + " m" : String.format(Nx.ES, p.km < 10 ? "%.1f km" : "%.0f km", p.km); float dw = d.length() > 0 ? t(c, d, x + lw - 20, y + rh / 2 + 9, 27, Nx.ink(light), Nx.bold(), Paint.Align.RIGHT) + 20 : 0, room = lw - 78 - 24 - dw;
                boolean two = cat.length() > 0; t(c, Nx.fit(p.name, 27, Nx.bold(), room), x + 78, y + rh / 2 + (two ? -2 : 9), 27, Nx.ink(light), Nx.bold(), Paint.Align.LEFT); if (two) t(c, Nx.fit(cat, 18, Nx.med(), room), x + 78, y + rh / 2 + 23, 18, Nx.soft(light), Nx.med(), Paint.Align.LEFT); c.restore();
            }
            if (mw > 0) { float hh = (h - TOP - 4) / 2; int last = (list.size() - 1) / n; for (int i = 0; i < 2; i++) { boolean can = i == 0 ? page > 0 : page < last; slab(c, w - 4 - mw, TOP + i * hh, mw, hh, i, light); press(c, w - 4 - mw, TOP + i * hh, mw, hh, down == 50 + i ? 1 : 0); c.save(); c.rotate(i == 0 ? 90 : -90, w - 4 - mw / 2, TOP + (i + 0.5f) * hh); Nx.icon(c, "back", w - 4 - mw / 2, TOP + (i + 0.5f) * hh, 38, Nx.alpha(Nx.ink(light), can ? 1 : 0.25f), hot()); c.restore(); } }
            if (busy) again(); else rest();
        }
        @Override int hit(float x, float y) {
            float w = getWidth() / k, h = getHeight() / k, bh = (h - 308) / 2;
            if (x < 6 + LW) return y < 304 ? A_MIC : y < 304 + bh ? A_WRITE : x < 4 + LW / 2 ? A_HOME : A_WORK;
            if (y < TOP) return x > w - 84 ? A_CLOSE : route && x > w - 234 ? A_STOP : -2;
            int n = rows(h); if (more(h) && x > w - 84) return y < TOP + (h - TOP - 4) / 2 ? 50 : 51;
            int i = Math.min(n - 1, (int) ((y - TOP) / ((h - TOP - 4) / n))); return page * n + i < list.size() ? 100 + i : packs && i == n - 1 ? A_PACKS : -2;
        }
        @Override void onTap(int z) {
            int n = rows(getHeight() / k);
            if (z >= 100) { int q = page * n + z - 100; if (q < list.size()) go.place(list.get(q)); }
            else if (z == 50 || z == 51) { int p = Math.max(0, Math.min((list.size() - 1) / n, page + (z == 50 ? -1 : 1))); if (p != page) { page = p; in = 0; } invalidate(); }
            else go.act(z);
        }
        @Override boolean onHold(int z) { if (z < 100) return false; int q = page * rows(getHeight() / k) + z - 100; if (q >= list.size()) return false; go.hold(list.get(q)); return true; }
    }
}
