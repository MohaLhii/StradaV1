package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * LAHLAHI’s Track · diseño «Salpicadero»: la pantalla continúa el salpicadero del Golf. Una consola de aluminio (de día) o
 * negra (de noche) que sale del borde de abajo, con el mando rojo moleteado del clima convertido en velocímetro y una
 * línea de luz roja que recorre todo el contorno. Todo se dibuja por código en unidades de un lienzo de 600 de alto.
 */
final class Nx {
    private Nx() { }

    static int RED = 0xFFE3262E, RED_HI = 0xFFFF4A4A, RED_LO = 0xFF8E1016;
    static final Locale ES = new Locale("es", "ES");

    // ───────────────────────── letra ─────────────────────────
    static Typeface med, semi, bold;
    /** Barlow Semi Condensed (OFL): sale de las matrículas y los rótulos de carretera; estrecha y clara de lejos. */
    static boolean fontsAz;
    static void fonts(Context c) {
        Az.app = c.getApplicationContext();
        if (med != null && fontsAz == Az.on) return;
        fontsAz = Az.on;
        if (Az.on) try {   // Gabarito (OFL): redonda y gorda, como un rótulo pintado en azulejo
            med = Typeface.createFromAsset(c.getAssets(), "az/Med.ttf");
            semi = Typeface.createFromAsset(c.getAssets(), "az/Semi.ttf");
            bold = Typeface.createFromAsset(c.getAssets(), "az/Bold.ttf");
            return;
        } catch (Throwable ignored) { }
        try {
            med = Typeface.createFromAsset(c.getAssets(), "nx/BMedium.ttf");
            semi = Typeface.createFromAsset(c.getAssets(), "nx/BSemiBold.ttf");
            bold = Typeface.createFromAsset(c.getAssets(), "nx/BBold.ttf");
        } catch (Throwable e) { med = Typeface.DEFAULT; semi = bold = Typeface.DEFAULT_BOLD; }
    }
    static Typeface med() { return med != null ? med : Typeface.DEFAULT; }
    static Typeface semi() { return semi != null ? semi : Typeface.DEFAULT_BOLD; }
    static Typeface bold() { return bold != null ? bold : Typeface.DEFAULT_BOLD; }

    // ───────────────────────── color y materiales ─────────────────────────
    static int ink(boolean l) { return Az.on ? Az.ink(l) : l ? 0xFF101215 : 0xFFF5F6F7; }
    static int soft(boolean l) { return Az.on ? Az.soft(l) : l ? 0xFF4A5057 : 0xFFA9AFB6; }
    static int groove(boolean l) { return l ? 0x26000000 : 0x1FFFFFFF; }

    static int alpha(int c, float a) { return (c & 0xFFFFFF) | (Math.max(0, Math.min(255, Math.round((c >>> 24) * a))) << 24); }
    static float ease(float t) { t = Math.max(0, Math.min(1, t)); float u = 1 - t; return 1 - u * u * u; }

    static Bitmap grain;
    /** Vetas horizontales finas del aluminio cepillado. */
    static Bitmap grain() {
        if (grain != null) return grain;
        int w = 256, h = 128;
        int[] px = new int[w * h];
        java.util.Random r = new java.util.Random(7);
        for (int y = 0; y < h; y++) {
            float row = r.nextFloat() - 0.5f, v = 0;
            for (int x = 0; x < w; x++) {
                v = v * 0.985f + (r.nextFloat() - 0.5f) * 0.12f;
                float edge = Math.min(1, Math.min(x, w - 1 - x) / 24f);
                float g = row * 0.7f + v * edge;
                int a = Math.min(34, (int) (Math.abs(g) * 46));
                px[y * w + x] = (a << 24) | (g > 0 ? 0xFFFFFF : 0);
            }
        }
        return grain = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    /** Pinta una pieza de la carrocería: degradado, vetas y filo de luz. */
    static final class Body {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), tex = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG),
            sh = new Paint(Paint.ANTI_ALIAS_FLAG);
        final boolean light;
        float top = Float.NaN, bot;
        Body(boolean light) {
            this.light = light;
            tex.setShader(new BitmapShader(grain(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            tex.setAlpha(light ? 150 : 90);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(1.4f);
            line.setColor(light ? 0xE6FFFFFF : 0x40FFFFFF);
            sh.setStyle(Paint.Style.STROKE);
            sh.setStrokeJoin(Paint.Join.ROUND);
        }
        void shadow(Canvas c, Path p) {
            float[] w = {30, 22, 15, 9, 4};
            for (float x : w) { sh.setStrokeWidth(x); sh.setColor(light ? 0x0D0B1220 : 0x1A000000); c.drawPath(p, sh); }
        }
        void draw(Canvas c, Path p, float y0, float y1) {
            if (y0 != top || y1 != bot) {
                top = y0; bot = y1;
                fill.setShader(new LinearGradient(0, y0, 0, y1,
                    Az.on ? light ? new int[]{0xFFF6F8F9, 0xFFE9EDEF, 0xFFDDE2E6} : new int[]{0xFF223479, 0xFF192661, 0xFF131D4C} : light ? new int[]{0xFFF7F8F9, 0xFFDADEE2, 0xFFC2C8CE} : new int[]{0xFF24272B, 0xFF131518, 0xFF08090A},
                    new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
            }
            c.drawPath(p, fill);
            if (!Az.on) c.drawPath(p, tex);
        }
        void edge(Canvas c, Path p) { c.drawPath(p, line); }
    }

    static final Paint T = new Paint(Paint.ANTI_ALIAS_FLAG);   // solo desde el hilo principal
    static float text(Canvas c, String t, float x, float y, float size, int color, Typeface f, Paint.Align al) {
        T.setTypeface(f); T.setTextSize(size); T.setColor(color); T.setTextAlign(al);
        c.drawText(t, x, y, T);
        return T.measureText(t);
    }
    static float width(String t, float size, Typeface f) { T.setTypeface(f); T.setTextSize(size); return T.measureText(t); }
    static String fit(String t, float size, Typeface f, float w) {
        if (t == null) return "";
        if (width(t, size, f) <= w) return t;
        int n = t.length();
        while (n > 1 && width(t.substring(0, n) + "…", size, f) > w) n--;
        return t.substring(0, n).trim() + "…";
    }

    // ───────────────────────── iconos ─────────────────────────
    static final Paint I = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Path IP = new Path();
    static final RectF IR = new RectF();

    /** Iconos propios: trazo grueso de 2,2 sobre 24, con una sola parte en el color de acento. */
    static void icon(Canvas c, String n, float cx, float cy, float size, int col, int acc) {
        c.save();
        c.translate(cx - size / 2, cy - size / 2);
        c.scale(size / 24f, size / 24f);
        Paint p = I; Path a = IP; RectF r = IR;
        a.reset();
        p.setShader(null); p.setColor(col); p.setStrokeWidth(2.2f); p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
        if ("nav".equals(n)) {
            a.moveTo(12, 2.5f); a.lineTo(20, 20.5f); a.lineTo(12, 16.6f); a.lineTo(4, 20.5f); a.close();
            c.drawPath(a, p);
            a.reset(); a.moveTo(12, 2.5f); a.lineTo(12, 16.6f); a.lineTo(4, 20.5f); a.close();
            p.setStyle(Paint.Style.FILL); p.setColor(acc); c.drawPath(a, p);
        } else if ("carplay".equals(n) || "aa".equals(n)) {
            r.set(2.5f, 4, 21.5f, 20); c.drawRoundRect(r, 4.5f, 4.5f, p);
            a.moveTo(9.8f, 8.2f); a.lineTo(16, 12); a.lineTo(9.8f, 15.8f); a.close();
            p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawPath(a, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f); c.drawPath(a, p);
        } else if ("obd".equals(n)) {
            r.set(2.5f, 4, 21.5f, 23); c.drawArc(r, 160, 220, false, p);
            p.setColor(acc); c.drawLine(12, 14, 16.4f, 8.8f, p); p.setStyle(Paint.Style.FILL); c.drawCircle(12, 14, 2.1f, p);
        } else if ("carset".equals(n)) {
            a.moveTo(3, 17.5f); a.lineTo(3, 13.2f); a.lineTo(5.6f, 7.2f); a.quadTo(6.2f, 6, 7.6f, 6); a.lineTo(16.4f, 6); a.quadTo(17.8f, 6, 18.4f, 7.2f);
            a.lineTo(21, 13.2f); a.lineTo(21, 17.5f); a.close();
            c.drawPath(a, p);
            c.drawLine(5.5f, 17.8f, 5.5f, 20, p); c.drawLine(18.5f, 17.8f, 18.5f, 20, p);
            p.setColor(acc); c.drawLine(6.2f, 13.6f, 8.4f, 13.6f, p); c.drawLine(15.6f, 13.6f, 17.8f, 13.6f, p);
        } else if ("music".equals(n) || "m_note".equals(n)) {
            a.moveTo(9, 17.8f); a.lineTo(9, 5.2f); a.lineTo(19.5f, 3); a.lineTo(19.5f, 15.6f); c.drawPath(a, p);
            p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawCircle(6.4f, 18, 3.3f, p); c.drawCircle(16.9f, 15.8f, 3.3f, p);
        } else if ("apps".equals(n)) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
                p.setColor(i == 1 && j == 1 ? acc : col);
                r.set(3 + i * 6.8f, 3 + j * 6.8f, 7.4f + i * 6.8f, 7.4f + j * 6.8f); c.drawRoundRect(r, 1.4f, 1.4f, p);
            }
        } else if ("settings".equals(n)) {   // tres mandos deslizantes: se entiende como «ajustar»
            for (int i = 0; i < 8; i++) {
                double t = i * Math.PI / 4;
                p.setStrokeWidth(4.2f); p.setStrokeCap(Paint.Cap.BUTT);
                c.drawLine((float) (12 + 6.4 * Math.cos(t)), (float) (12 + 6.4 * Math.sin(t)), (float) (12 + 10.6 * Math.cos(t)), (float) (12 + 10.6 * Math.sin(t)), p);
            }
            p.setStrokeWidth(3.4f); c.drawCircle(12, 12, 6, p);
            p.setStyle(Paint.Style.FILL); p.setColor(acc); c.drawCircle(12, 12, 2.4f, p);
        } else if ("home".equals(n) || "nav_home".equals(n)) {
            a.moveTo(3, 11.5f); a.lineTo(12, 3.8f); a.lineTo(21, 11.5f); c.drawPath(a, p);
            a.reset(); a.moveTo(5.8f, 9.6f); a.lineTo(5.8f, 20.2f); a.lineTo(18.2f, 20.2f); a.lineTo(18.2f, 9.6f); c.drawPath(a, p);
            p.setColor(acc); p.setStrokeWidth(3); c.drawLine(12, 15.4f, 12, 18.6f, p);
        } else if ("plus".equals(n)) { c.drawLine(4.5f, 12, 19.5f, 12, p); c.drawLine(12, 4.5f, 12, 19.5f, p);
        } else if ("minus".equals(n)) { c.drawLine(4.5f, 12, 19.5f, 12, p);
        } else if ("locate".equals(n)) {
            c.drawCircle(12, 12, 6.8f, p);
            c.drawLine(12, 1.8f, 12, 5, p); c.drawLine(12, 19, 12, 22.2f, p); c.drawLine(1.8f, 12, 5, 12, p); c.drawLine(19, 12, 22.2f, 12, p);
            p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawCircle(12, 12, 2.9f, p);
        } else if ("sun".equals(n)) {
            for (int i = 0; i < 8; i++) { double t = i * Math.PI / 4;
                c.drawLine((float) (12 + 7.6 * Math.cos(t)), (float) (12 + 7.6 * Math.sin(t)), (float) (12 + 10.2 * Math.cos(t)), (float) (12 + 10.2 * Math.sin(t)), p); }
            p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawCircle(12, 12, 4.4f, p);
        } else if ("moon".equals(n)) {
            a.moveTo(15.2f, 3.4f); a.cubicTo(7.6f, 3.2f, 3.4f, 8.2f, 3.8f, 13.2f); a.cubicTo(4.4f, 21.4f, 15.6f, 23.4f, 20.4f, 15.8f);
            a.cubicTo(13.4f, 17.2f, 9.8f, 9.6f, 15.2f, 3.4f); a.close(); c.drawPath(a, p);
            p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawCircle(18.6f, 7, 1.8f, p);
        } else if ("daynight".equals(n)) {   // automático: con las luces del coche
            c.drawCircle(12, 12, 8.6f, p); p.setStyle(Paint.Style.FILL); p.setColor(acc);
            r.set(3.4f, 3.4f, 20.6f, 20.6f); c.drawArc(r, 90, 180, true, p);
        } else if ("play".equals(n)) {
            a.moveTo(7, 4); a.lineTo(19.5f, 12); a.lineTo(7, 20); a.close(); p.setStyle(Paint.Style.FILL_AND_STROKE); c.drawPath(a, p);
        } else if ("pause".equals(n)) {
            p.setStyle(Paint.Style.FILL); r.set(5, 3.6f, 10, 20.4f); c.drawRoundRect(r, 1.6f, 1.6f, p); r.set(14, 3.6f, 19, 20.4f); c.drawRoundRect(r, 1.6f, 1.6f, p);
        } else if ("next".equals(n) || "prev".equals(n)) {
            if ("prev".equals(n)) c.scale(-1, 1, 12, 12);
            p.setStyle(Paint.Style.FILL);
            a.moveTo(4, 4.4f); a.lineTo(15.6f, 12); a.lineTo(4, 19.6f); a.close(); c.drawPath(a, p);
            r.set(16.4f, 4.4f, 20, 19.6f); c.drawRoundRect(r, 1.2f, 1.2f, p);
        } else if ("folder".equals(n)) {
            a.moveTo(3, 19); a.lineTo(3, 6); a.lineTo(9.4f, 6); a.lineTo(11.6f, 8.6f); a.lineTo(21, 8.6f); a.lineTo(21, 19); a.close(); c.drawPath(a, p);
        } else if ("close".equals(n)) { c.drawLine(5.5f, 5.5f, 18.5f, 18.5f, p); c.drawLine(18.5f, 5.5f, 5.5f, 18.5f, p);
        } else if ("back".equals(n)) { a.moveTo(14.5f, 4.5f); a.lineTo(7, 12); a.lineTo(14.5f, 19.5f); c.drawPath(a, p);
        } else if ("del".equals(n)) {
            a.moveTo(8.2f, 5); a.lineTo(21.5f, 5); a.lineTo(21.5f, 19); a.lineTo(8.2f, 19); a.lineTo(2.5f, 12); a.close(); c.drawPath(a, p);
            p.setColor(acc); c.drawLine(12, 9.5f, 17, 14.5f, p); c.drawLine(17, 9.5f, 12, 14.5f, p);
        } else if ("flag".equals(n)) {   // bandera de meta
            c.drawLine(5, 3, 5, 21.5f, p);
            a.moveTo(5, 4); a.lineTo(20.5f, 4); a.lineTo(20.5f, 14); a.lineTo(5, 14); c.drawPath(a, p);
            p.setStyle(Paint.Style.FILL); p.setColor(acc);
            c.drawRect(5.9f, 4.9f, 10.2f, 9, p); c.drawRect(10.2f, 9, 15, 13.1f, p); c.drawRect(15, 4.9f, 19.6f, 9, p);
        } else if ("phone".equals(n)) { r.set(6.5f, 2.5f, 17.5f, 21.5f); c.drawRoundRect(r, 2.8f, 2.8f, p); p.setColor(acc); c.drawLine(10.6f, 18, 13.4f, 18, p);
        } else if ("center".equals(n)) {   // «mi ubicación»: la flecha inclinada
            a.moveTo(21.6f, 2.4f); a.lineTo(14.2f, 21.4f); a.lineTo(11.2f, 12.8f); a.lineTo(2.6f, 9.8f); a.close(); p.setStrokeWidth(1.8f); c.drawPath(a, p); p.setStyle(Paint.Style.FILL); c.drawPath(a, p);
        } else if ("mic".equals(n)) {
            r.set(8.2f, 2.2f, 15.8f, 14.2f); p.setStyle(Paint.Style.FILL); p.setColor(acc); c.drawRoundRect(r, 3.8f, 3.8f, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(col); r.set(4.6f, 3.4f, 19.4f, 17.8f); c.drawArc(r, 12, 156, false, p);
            c.drawLine(12, 17.8f, 12, 21.4f, p); c.drawLine(8.2f, 21.6f, 15.8f, 21.6f, p);
        } else if ("kbd".equals(n)) {
            r.set(1.8f, 5, 22.2f, 19); c.drawRoundRect(r, 2.8f, 2.8f, p); p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) c.drawCircle(6 + i * 4, 9.6f, 1.25f, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(acc); c.drawLine(8, 14.6f, 16, 14.6f, p);
        } else if ("work".equals(n)) {
            r.set(2.6f, 7.4f, 21.4f, 20.2f); c.drawRoundRect(r, 2.4f, 2.4f, p);
            a.moveTo(8.4f, 7.2f); a.lineTo(8.4f, 3.8f); a.lineTo(15.6f, 3.8f); a.lineTo(15.6f, 7.2f); c.drawPath(a, p);
            c.drawLine(3, 13, 9.4f, 13, p); c.drawLine(14.6f, 13, 21, 13, p); p.setColor(acc); p.setStrokeWidth(3); c.drawLine(12, 12, 12, 14.4f, p);
        } else if ("pin".equals(n)) {
            a.moveTo(12, 22); a.cubicTo(7.4f, 16.6f, 4.6f, 13.4f, 4.6f, 9.4f); a.cubicTo(4.6f, 5.2f, 7.8f, 2.2f, 12, 2.2f); a.cubicTo(16.2f, 2.2f, 19.4f, 5.2f, 19.4f, 9.4f); a.cubicTo(19.4f, 13.4f, 16.6f, 16.6f, 12, 22); a.close(); c.drawPath(a, p);
            p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawCircle(12, 9.4f, 2.9f, p);
        } else if ("recent".equals(n)) {
            c.drawCircle(12, 12, 9, p); p.setColor(acc); a.moveTo(12, 6.8f); a.lineTo(12, 12.4f); a.lineTo(15.6f, 14.4f); c.drawPath(a, p);
        } else {   // cualquier otra función
            c.drawCircle(12, 12, 8.6f, p); p.setColor(acc); p.setStyle(Paint.Style.FILL); c.drawCircle(12, 12, 3.2f, p);
        }
        c.restore();
    }

    // ───────────────────────── instrumento redondo ─────────────────────────
    /** El mando del clima hecho reloj: aro de aluminio, anillo rojo moleteado, esfera negra (igual de día y de noche). */
    static final class Knob {
        static final float A0 = 135, SW = 270;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Path tri = new Path();
        final Shader metal = new SweepGradient(0, 0, new int[]{0xFF8B9096, 0xFFF4F5F6, 0xFF767B81, 0xFFD9DCDF, 0xFF565A5F, 0xFFC6CACE, 0xFFFFFFFF, 0xFF7C8187, 0xFF8B9096},
            new float[]{0, 0.1f, 0.22f, 0.36f, 0.5f, 0.62f, 0.74f, 0.88f, 1});
        final Shader rubber = new LinearGradient(0, -98, 0, 98, new int[]{0xFFFF5A55, RED, 0xFFB4141C, 0xFF6D0A10}, new float[]{0, 0.3f, 0.7f, 1}, Shader.TileMode.CLAMP);
        final Shader face = new RadialGradient(0, -26, 104, new int[]{0xFF26292D, 0xFF101214, 0xFF050506}, new float[]{0, 0.55f, 1}, Shader.TileMode.CLAMP);
        final Shader gloss = new LinearGradient(0, -82, 0, -39, 0x2EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);

        boolean needle = true;
        /** Centrado en 0,0 con radio exterior 104. f: parte del recorrido 0…1; rot: giro del moleteado en grados. */
        void draw(Canvas c, float f, float rot, float alarm) {
            f = Math.max(0, Math.min(1, f));
            p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
            p.setShader(metal); c.drawCircle(0, 0, 104, p);
            p.setShader(null); p.setColor(0xFF0A0A0B); c.drawCircle(0, 0, 98.4f, p);
            p.setColor(0xFFFFFFFF); p.setShader(rubber); c.drawCircle(0, 0, 97, p); p.setShader(null);
            c.save(); c.rotate(rot);
            ln.setStyle(Paint.Style.STROKE); ln.setStrokeCap(Paint.Cap.BUTT);
            for (int i = 0; i < 90; i++) {   // moleteado: cada diente, un canto oscuro y otro claro
                ln.setStrokeWidth(2.2f); ln.setColor(0x52200003); c.drawLine(0.6f, -97, 0.6f, -86, ln);
                ln.setStrokeWidth(1.1f); ln.setColor(0x47FFD0CC); c.drawLine(-1.4f, -96.4f, -1.4f, -86.6f, ln);
                c.rotate(4);
            }
            c.restore();
            p.setColor(0xFFFFFFFF); p.setShader(metal); c.drawCircle(0, 0, 85.5f, p); p.setShader(null);
            p.setColor(0xFFFFFFFF); p.setShader(face); c.drawCircle(0, 0, 83, p); p.setShader(null);
            // escala
            for (int i = 0; i <= 40; i++) {
                float g = i / 40f; boolean big = i % 4 == 0, on = g <= f + 0.001f && f > 0.002f;
                c.save(); c.rotate(A0 + 90 + SW * g);
                ln.setStrokeWidth(big ? 2.8f : 1.5f);
                ln.setColor(on ? 0xFFFFFFFF : big ? 0x8CFFFFFF : 0x40FFFFFF);
                c.drawLine(0, -79, 0, big ? -68.5f : -73, ln);
                c.restore();
            }
            // recorrido encendido, con halo
            if (f > 0.002f) {
                r.set(-62, -62, 62, 62);
                ln.setStrokeCap(Paint.Cap.ROUND);
                int col = alarm > 0 ? RED_HI : RED;
                ln.setStrokeWidth(15); ln.setColor(alpha(col, 0.13f + 0.2f * alarm)); c.drawArc(r, A0, SW * f, false, ln);
                ln.setStrokeWidth(10); ln.setColor(alpha(col, 0.22f + 0.2f * alarm)); c.drawArc(r, A0, SW * f, false, ln);
                ln.setStrokeWidth(5); ln.setColor(col); c.drawArc(r, A0, SW * f, false, ln);
                ln.setStrokeCap(Paint.Cap.BUTT);
            }
            // aguja corta, por fuera del número
            if (needle) {
            c.save(); c.rotate(A0 + 90 + SW * f);
            tri.reset(); tri.moveTo(-3.6f, -52); tri.lineTo(3.6f, -52); tri.lineTo(1.3f, -80); tri.lineTo(-1.3f, -80); tri.close();
            p.setColor(0xFFFFFFFF); c.drawPath(tri, p);
            c.restore();
            }
            r.set(-70, -81, 70, 4);
            p.setColor(0xFFFFFFFF); p.setShader(gloss); c.drawArc(r, 180, 180, false, p); p.setShader(null);
        }
    }

    /** Base de las piezas: dibuja en unidades y anima mientras haga falta. */
    abstract static class Piece extends View {
        final float k;
        final boolean light;
        long last;
        Piece(Context c, float k, boolean light) { super(c); this.k = k; this.light = light; }
        /** Segundos desde el dibujo anterior (acotado). */
        float dt() { long n = SystemClock.uptimeMillis(); float d = last == 0 ? 0.016f : Math.min(0.05f, (n - last) / 1000f); last = n; return d; }
        void again() { postInvalidateOnAnimation(); }
        void rest() { last = 0; }
        static float to(float v, float goal, float dt, float tau) { float x = v + (goal - v) * (1f - (float) Math.exp(-dt / tau)); return Math.abs(goal - x) < 0.0015f ? goal : x; }
        abstract void paint(Canvas c, float w, float h);
        @Override protected void onDraw(Canvas c) { c.save(); c.scale(k, k); paint(c, getWidth() / k, getHeight() / k); c.restore(); }

        // toques: zona, pulsación larga y respuesta
        int down = -1;
        boolean held;
        final Runnable hold = new Runnable() { public void run() {
            if (down >= 0 && onHold(down)) { held = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); down = -1; invalidate(); }
        } };
        /** Zona tocable en (x, y), -2 = es parte de la pieza pero no hace nada, -1 = no es de la pieza (pasa al mapa). */
        abstract int hit(float x, float y);
        void onTap(int z) { }
        boolean onHold(int z) { return false; }
        void onDrag(float x, float y) { }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / k, y = e.getY() / k;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                int z = hit(x, y);
                if (z == -1) return false;
                held = false; down = z;
                if (z >= 0) { removeCallbacks(hold); postDelayed(hold, 520); onDrag(x, y); }
                invalidate();
                return true;
            }
            if (a == MotionEvent.ACTION_MOVE) { if (down >= 0) { onDrag(x, y); if (hit(x, y) != down) { removeCallbacks(hold); down = -1; invalidate(); } } return true; }
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                removeCallbacks(hold);
                int z = down; down = -1; invalidate();
                if (a == MotionEvent.ACTION_UP && z >= 0 && !held) { playSoundEffect(SoundEffectConstants.CLICK); onTap(z); }
            }
            return true;
        }
    }

    // ───────────────────────── consola ─────────────────────────
    static final class Key {
        final String icon, label; final Bitmap bmp; final Runnable tap, hold;
        float p;
        Key(String icon, String label, Bitmap bmp, Runnable tap, Runnable hold) { this.icon = icon; this.label = label; this.bmp = bmp; this.tap = tap; this.hold = hold; }
    }

    static final float DCX = 130, DR = 130, CONSOLE_VH = 250, CONSOLE_TOP = 156, DCY = 216;   // medidas dentro de la vista de la consola

    static class Console extends Piece {
        final List<Key> keys;
        final Body body;
        final Path shape = new Path(), rim = new Path(), seg = new Path();
        final PathMeasure pm = new PathMeasure(rim, false);
        final Paint lit = new Paint(Paint.ANTI_ALIAS_FLAG), g = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final float[] at = new float[2], tan = new float[2];
        float forW = -1;
        float intro = 1;

        Console(Context c, float k, boolean light, List<Key> keys) {
            super(c, k, light);
            this.keys = keys;
            body = new Body(light);
            lit.setStyle(Paint.Style.STROKE); lit.setStrokeCap(Paint.Cap.ROUND); lit.setStrokeJoin(Paint.Join.ROUND);
        }

        /** Arranque: 0 = apagada … 1 = línea de luz completa. */
        void setIntro(float v) { intro = v; invalidate(); }

        void build(float w, float h) {
            forW = w;
            float R = DR + 9, f = 20, yl = CONSOLE_TOP, dy = yl - f - DCY, dx = (float) Math.sqrt((R + f) * (R + f) - dy * dy);
            float fx = DCX + dx, fy = yl - f, tilt = (float) Math.toDegrees(Math.atan2(dy, dx));
            rim.reset();
            // de izquierda a derecha: rodea el velocímetro y sigue recta hasta el borde
            r.set(DCX - R, DCY - R, DCX + R, DCY + R);
            rim.moveTo(DCX - R, DCY);
            rim.arcTo(r, 180, 180 + tilt);
            r.set(fx - f, fy - f, fx + f, fy + f);
            rim.arcTo(r, 180 + tilt, -(90 + tilt));
            rim.lineTo(w + 4, yl);
            shape.reset();
            r.set(DCX - R, DCY - R, DCX + R, DCY + R);
            shape.moveTo(DCX - R, DCY);
            shape.arcTo(r, 180, 180 + tilt);
            r.set(fx - f, fy - f, fx + f, fy + f);
            shape.arcTo(r, 180 + tilt, -(90 + tilt));
            shape.lineTo(w + 4, yl); shape.lineTo(w + 4, h + 4); shape.lineTo(DCX - R, h + 4); shape.close();
            pm.setPath(rim, false);
        }

        float x0() { return DCX + DR + 18; }

        @Override void paint(Canvas c, float w, float h) {
            if (w != forW) build(w, h);
            float dt = dt();
            body.shadow(c, rim);
            body.draw(c, shape, 20, h);
            body.edge(c, rim);
            // teclas
            float x0 = x0(), cw = (w - 12 - x0) / Math.max(1, keys.size()), top = CONSOLE_TOP;
            boolean busy = false;
            for (int i = 0; i < keys.size(); i++) {
                Key q = keys.get(i);
                float goal = down == i ? 1 : 0;
                q.p = to(q.p, goal, dt, goal > q.p ? 0.035f : 0.16f);
                if (q.p != goal) busy = true;
                float cx = x0 + cw * (i + 0.5f);
                if (q.p > 0.01f) {   // al pulsar, la luz roja cae desde el contorno sobre la tecla
                    g.setShader(new LinearGradient(0, top, 0, h, alpha(RED, 0.6f * q.p), alpha(RED, 0.04f * q.p), Shader.TileMode.CLAMP));
                    c.drawRect(cx - cw / 2, top, cx + cw / 2, h, g);
                }
                if (i > 0) {   // ranura entre teclas
                    g.setShader(null);
                    g.setColor(light ? 0x2E000000 : 0x8C000000); c.drawRect(cx - cw / 2 - 1, top + 18, cx - cw / 2, h - 14, g);
                    g.setColor(light ? 0xB3FFFFFF : 0x1AFFFFFF); c.drawRect(cx - cw / 2, top + 18, cx - cw / 2 + 1, h - 14, g);
                }
                float z = 41 * (1 - 0.1f * q.p), a = Math.max(0, Math.min(1, intro * 1.8f - 0.12f * i));
                boolean cp = "carplay".equals(q.icon) && q.bmp == null, fin = "flag".equals(q.icon);
                if (cp && a > 0.01f) {   // CarPlay: luz roja que cae desde el borde y la línea encendida encima
                    if (!light) { g.setShader(null); g.setColor(alpha(0xFF101215, a)); c.drawRect(cx - cw / 2, top + 5, cx + cw / 2, h, g); }
                    g.setColor(0xFFFFFFFF);
                    g.setShader(new RadialGradient(cx, top + 2, cw, new int[]{alpha(0xFFFF3A3F, (light ? 0.55f : 0.70f) * a), alpha(RED, 0.25f * a), alpha(RED, 0)}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
                    c.drawRect(cx - cw / 2, top + 3, cx + cw / 2, h, g); g.setShader(null); z *= 1.07f;
                }
                if (fin && a > 0.01f) {   // Fin viaje: fondo y borde rojos
                    float hw = Math.min(46, cw / 2 - 3); r.set(cx - hw, top + 7, cx + hw, h - 5);
                    g.setShader(null); g.setColor(alpha(light ? 0xFFF6DADB : 0xFF2A1215, a)); c.drawRoundRect(r, 14, 14, g);
                    if (q.p > 0.01f) { g.setColor(alpha(RED, 0.7f * q.p)); c.drawRoundRect(r, 14, 14, g); }
                    g.setStyle(Paint.Style.STROKE); g.setStrokeWidth(2.2f); g.setColor(alpha(RED, a)); c.drawRoundRect(r, 14, 14, g); g.setStyle(Paint.Style.FILL); z = 34 * (1 - 0.1f * q.p);
                }
                float ky = top + 37 + (1 - ease(a)) * 26;
                int col = alpha(light && q.p < 0.5f ? ink(true) : light ? 0xFFFFFFFF : ink(false), a);
                if (q.bmp != null) { r.set(cx - z / 2, ky - z / 2, cx + z / 2, ky + z / 2); g.setShader(null); g.setColor(alpha(0xFFFFFFFF, a)); c.drawBitmap(q.bmp, null, r, g); }
                else icon(c, q.icon, cx, ky, z, col, q.p > 0.5f ? col : alpha(RED, a));
                text(c, fit(q.label, cp ? 20 : 18, cp || fin ? bold() : semi(), cw - 6), cx, ky + (fin ? 42 : 44), cp ? 20 : 18, col, cp || fin ? bold() : semi(), Paint.Align.CENTER);
            }
            // línea de luz del contorno
            float len = pm.getLength(), end = len * ease(intro);
            seg.reset();
            if (end > 1 && pm.getSegment(0, end, seg, true)) {
                lit.setStrokeWidth(12); lit.setColor(light ? 0x1FE3262E : 0x26E3262E); c.drawPath(seg, lit);
                lit.setStrokeWidth(6.5f); lit.setColor(light ? 0x33E3262E : 0x4DE3262E); c.drawPath(seg, lit);
                lit.setStrokeWidth(2.8f); lit.setColor(light ? RED : 0xFFFF3B42); c.drawPath(seg, lit);
            }
            for (int i = 0; i < keys.size(); i++) if ("carplay".equals(keys.get(i).icon) && keys.get(i).bmp == null) {   // encima de la línea roja, para que mande
                float cx = x0 + cw * (i + 0.5f), hw = cw * 0.36f, a = Math.max(0, Math.min(1, intro * 1.8f - 0.12f * i)); if (a < 0.01f) continue;
                lit.setStrokeWidth(9); lit.setColor(alpha(0xFFFF4A4A, 0.4f * a)); c.drawLine(cx - hw - 4, top + 2, cx + hw + 4, top + 2, lit);
                lit.setStrokeWidth(4.5f); lit.setColor(alpha(light ? 0xFFB4141C : 0xFFFFFFFF, a)); c.drawLine(cx - hw, top + 2, cx + hw, top + 2, lit);
            }
            if (intro > 0 && intro < 1 && pm.getPosTan(end, at, tan)) arrow(c, at[0], at[1], (float) Math.toDegrees(Math.atan2(tan[1], tan[0])) + 90, 1.25f);
            if (busy) again(); else rest();
        }

        @Override int hit(float x, float y) {
            if (y < CONSOLE_TOP) return -1;
            float x0 = x0(), cw = (getWidth() / k - 12 - x0) / Math.max(1, keys.size());
            int i = (int) Math.floor((x - x0) / cw);
            return i < 0 || i >= keys.size() ? -2 : i;
        }
        @Override void onTap(int z) { if (keys.get(z).tap != null) keys.get(z).tap.run(); }
        @Override boolean onHold(int z) { if (keys.get(z).hold == null) return false; keys.get(z).hold.run(); return true; }
    }

    static final Path AR = new Path();
    /** La flecha roja de LAHLAHI’s Track. */
    static void arrow(Canvas c, float x, float y, float deg, float z) {
        c.save(); c.translate(x, y); c.rotate(deg); c.scale(z, z);
        AR.reset(); AR.moveTo(0, -15); AR.lineTo(11, 13); AR.lineTo(0, 7); AR.lineTo(-11, 13); AR.close();
        I.setShader(null); I.setStyle(Paint.Style.FILL_AND_STROKE); I.setStrokeWidth(4); I.setStrokeJoin(Paint.Join.ROUND); I.setColor(0xFFFFFFFF); c.drawPath(AR, I);
        I.setStyle(Paint.Style.FILL); I.setColor(RED); c.drawPath(AR, I);
        c.restore();
    }

    // ───────────────────────── velocímetro ─────────────────────────
    static final float DVW = 276, DVH = 204, DY = 170;   // vista del medio reloj: el centro va en (DCX, DY)
    /** Medio reloj: esfera negra, escala 0-200 que se pone roja a partir del límite, aguja y número en el centro. Centrado en (0,0). */
    static final class Half {
        final float R, a0, sw, hub; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final RectF r = new RectF(); final Path n = new Path(); final Shader rim, face;
        Half(float R, float a0, float sw, float hub) {
            this.R = R; this.a0 = a0; this.sw = sw; this.hub = hub;
            rim = new LinearGradient(0, -R, 0, R, new int[]{0xFFF3F5F6, 0xFF8B9096, 0xFF4A4E53}, null, Shader.TileMode.CLAMP);
            face = new RadialGradient(0, 0, R, new int[]{0xFF2C2F34, 0xFF0B0C0E}, null, Shader.TileMode.CLAMP);
        }
        void fill(int c) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(c); }
        void line(float w, int c) { p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.BUTT); p.setStrokeWidth(w); p.setColor(c); }
        void disc(Canvas c) {
            for (int i = 5; i > 0; i--) { fill(0x18000000); c.drawCircle(0, 0, R + i * 2.6f, p); }
            fill(0xFFFFFFFF); p.setShader(rim); c.drawCircle(0, 0, R, p);
            fill(0xFFFFFFFF); p.setShader(face); c.drawCircle(0, 0, R - (R > 100 ? 5 : 4), p); p.setShader(null);
        }
        /** v: 0…max; lim: límite de la vía (0 = sin límite conocido). */
        void draw(Canvas c, float v, float max, float lim, String num, float beat) {
            boolean big = R > 100; float k = Math.min(1, R / 130), q = R - (big ? 12 : 10), L = lim > 0 ? Math.min(1, lim / max) : 1; int step = max > 150 ? 40 : 20;
            disc(c);
            r.set(-q, -q, q, q); line(big ? 6.5f : 5, 0xFFE9ECEE); c.drawArc(r, a0, sw * L, false, p);
            if (L < 1) { line((big ? 6.5f : 5) + 2.5f * beat, beat > 0 ? RED_HI : RED); c.drawArc(r, a0 + sw * L, sw * (1 - L), false, p); }
            int m = (int) (max / 10); float o = big ? 19 : 15;
            for (int i = 0; i <= m; i++) {
                float g = a0 + sw * i / m; boolean b = i % 2 == 0;
                c.save(); c.rotate(g + 90); line(b ? (big ? 3 : 2.4f) : 1.4f, b ? 0xFFFFFFFF : 0x99FFFFFF); c.drawLine(0, -(R - o), 0, -(R - o - (b ? 10 : 5)), p); c.restore();
                if (i * 10 % step == 0) { double t = Math.toRadians(g); float z = big ? 20 : 16.5f, d = R - (big ? 43 : 38); text(c, String.valueOf(i * 10), (float) Math.cos(t) * d, (float) Math.sin(t) * d + z * 0.35f, z, 0xFFFFFFFF, bold(), Paint.Align.CENTER); }
            }
            float g = a0 + sw * Math.max(0, Math.min(1, v / max)), w = big ? 4.4f : 3.4f;
            n.reset(); n.moveTo(-w, -hub + 6); n.lineTo(-w * 0.3f, -(R - 14)); n.lineTo(w * 0.3f, -(R - 14)); n.lineTo(w, -hub + 6); n.close();
            c.save(); c.translate(1.5f, 2.5f); c.rotate(g + 90); fill(0x66000000); c.drawPath(n, p); c.restore();
            c.save(); c.rotate(g + 90); fill(RED); c.drawPath(n, p); c.restore();
            fill(0xFF0B0C0E); c.drawCircle(0, 0, hub, p); if (beat > 0) { fill(alpha(RED, 0.75f * beat)); c.drawCircle(0, 0, hub, p); }
            line(big ? 2.6f : 2, RED); c.drawCircle(0, 0, hub, p);
            if (num != null) { float z = big ? (num.length() > 2 ? 42 : 50) : num.length() > 2 ? 21 : 25; text(c, num, 0, big ? (num.length() > 2 ? 12 : 14) : -3, z, 0xFFFFFFFF, bold(), Paint.Align.CENTER); }
        }
    }
    /** Señal redonda de límite, centrada en (x, y). */
    static void limit(Canvas c, float x, float y, float R, int v, boolean over) {
        Paint p = I; p.setShader(null); c.save(); c.translate(x, y); p.setStyle(Paint.Style.FILL);
        for (int i = 4; i > 0; i--) { p.setColor(0x16000000); c.drawCircle(0, 3, R + i * 2, p); }
        p.setColor(over ? RED : 0xFFFFFFFF); c.drawCircle(0, 0, R, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(R * 0.2f); p.setColor(over ? 0xFFFFFFFF : RED); c.drawCircle(0, 0, R * 0.84f, p); p.setStyle(Paint.Style.FILL);
        text(c, v > 0 ? String.valueOf(v) : "–", 0, R * (v > 99 ? 0.28f : 0.33f), R * (v > 99 ? 0.78f : 0.94f), over ? 0xFFFFFFFF : 0xFF101215, bold(), Paint.Align.CENTER); c.restore();
    }
    static class Dial extends Piece {
        final Knob knob = new Knob(); final Half half = new Half(130, 186, 168, 46);
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float goal, val, sweep = -1, alarm, sign;
        boolean ok, mph, over;
        int limit, shown;
        final Runnable tap, hold;
        Dial(Context c, float k, boolean mph, Runnable tap, Runnable hold) { super(c, k, false); this.mph = mph; this.tap = tap; this.hold = hold; }
        // qué enseña (ya no es un velocímetro): lo elige el usuario
        static final int COST = 0, CLOCK = 1, LIMIT = 2, OIL = 3, SPEED = 4;
        int mode = COST; String big = "––", unit = "", top = "";
        void setInfo(int mode, String big, String unit, String top, float frac) {
            this.mode = mode; this.big = big; this.unit = unit; this.top = top; goal = Math.max(0, Math.min(1, frac)); invalidate();
        }
        /** Contenido centrado en (0,0) para una esfera de radio 60. */
        void face(Canvas c, int ink, int soft, int acc, boolean marks) {
            if (mode == CLOCK) {
                java.util.Calendar q = java.util.Calendar.getInstance(); float m = q.get(java.util.Calendar.MINUTE) + q.get(java.util.Calendar.SECOND) / 60f, hr = q.get(java.util.Calendar.HOUR) + m / 60f;
                p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                for (int i = 0; i < 12; i++) { boolean h3 = i % 3 == 0; c.save(); c.rotate(i * 30); p.setColor(h3 ? ink : soft); p.setStrokeWidth(h3 ? 5 : 3); c.drawLine(0, -65, 0, h3 ? -54 : -59, p); c.restore(); }
                c.save(); c.rotate(hr * 30); p.setColor(ink); p.setStrokeWidth(9); c.drawLine(0, 6, 0, -32, p); c.restore();
                c.save(); c.rotate(m * 6); p.setStrokeWidth(6); c.drawLine(0, 8, 0, -50, p); c.restore();
                p.setStyle(Paint.Style.FILL); p.setColor(acc); c.drawCircle(0, 0, 7, p); p.setStrokeCap(Paint.Cap.BUTT);
                return;
            }
            if (mode == LIMIT) {
                boolean has = limit > 0; int ring = has ? 0xFFD8262C : alpha(soft, 0.5f);
                p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(has ? over ? 0xFFD8262C : 0xFFFFFFFF : 0); if (has) c.drawCircle(0, 0, 62, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(13); p.setColor(over && has ? 0xFFFFFFFF : ring); c.drawCircle(0, 0, 54, p); p.setStyle(Paint.Style.FILL);
                if (has) text(c, String.valueOf(limit), 0, 20, limit > 99 ? 50 : 60, over ? 0xFFFFFFFF : 0xFF101215, bold(), Paint.Align.CENTER);
                else { text(c, "sin", 0, -1, 21, soft, semi(), Paint.Align.CENTER); text(c, "límite", 0, 21, 21, soft, semi(), Paint.Align.CENTER); }
                return;
            }
            if (mode == SPEED) { text(c, big, 0, 21, big.length() > 2 ? 62 : 72, ink, bold(), Paint.Align.CENTER); text(c, unit, 0, 44, 18, soft, semi(), Paint.Align.CENTER); return; }
            float z = 50; while (z > 24 && width(big, z, bold()) > 108) z -= 1;
            text(c, top, 0, -24, 17, soft, semi(), Paint.Align.CENTER); text(c, big, 0, 17, z, ink, bold(), Paint.Align.CENTER); text(c, unit, 0, 40, 17, soft, semi(), Paint.Align.CENTER);
        }
        void setLimit(int l, boolean o) { if (l == limit && o == over) return; limit = l; over = o; if (l > 0) shown = l; invalidate(); }
        /** Barrido de agujas al dar el contacto: 0…1 (-1 = no). */
        void setSweep(float v) { sweep = v; invalidate(); }
        @Override void paint(Canvas c, float w, float h) {
            float dt = dt();
            val = to(val, goal, dt, 0.28f);
            alarm = to(alarm, over && limit > 0 ? 1 : 0, dt, 0.2f);
            sign = to(sign, limit > 0 ? 1 : 0, dt, 0.12f);
            boolean ring = mode == COST || mode == OIL || mode == SPEED; float f = ring ? val : 0;
            if (sweep >= 0) f = Math.max(f, (float) Math.sin(Math.PI * Math.min(1, sweep)));
            float beat = alarm > 0 ? alarm * (0.6f + 0.4f * (float) Math.sin(SystemClock.uptimeMillis() / 160.0)) : 0;
            float max = mph ? 140 : 200;
            c.save(); c.translate(DCX, DY);
            if (mode == SPEED || sweep >= 0) half.draw(c, f * max, max, limit > 0 ? limit : 0, mode == SPEED ? (sweep >= 0 && f > val ? String.valueOf(Math.round(f * max)) : big) : "", beat);
            else { half.disc(c); c.save(); c.translate(0, -50); c.scale(0.94f, 0.94f); face(c, 0xFFFFFFFF, 0xFFB4B9BF, RED, ring); c.restore(); }
            c.restore();
            if (sign > 0.01f && mode != LIMIT) {   // señal de límite, arriba a la izquierda de la esfera
                c.save(); float z = sign * (1 + 0.1f * beat); c.translate(DCX - 92, DY - 128); c.scale(z, z); limit(c, 0, 0, 33, shown, over); c.restore();
            }
            if (val != goal || alarm > 0 || sign != (limit > 0 ? 1 : 0)) again(); else { rest(); if (mode == CLOCK) postInvalidateDelayed(5000); }
        }
        @Override int hit(float x, float y) { return Math.hypot(x - DCX, y - DY) <= DR || Math.hypot(x - DCX + 92, y - DY + 128) < 33 && limit > 0 ? 0 : -1; }
        @Override void onTap(int z) { tap.run(); }
        @Override boolean onHold(int z) { hold.run(); return true; }
    }

    // ───────────────────────── reloj colgante ─────────────────────────
    static class Clock extends Piece {
        String time = "", date = "", temp = "", trip = "", ampm = "";
        String was = "";
        long flip;
        final Body body;
        final Path shape = new Path(), rim = new Path();
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        float fw = -1;
        final Runnable tap;
        Clock(Context c, float k, boolean light, Runnable tap) { super(c, k, light); body = new Body(light); this.tap = tap; }
        void set(String time, String ampm, String date, String temp, String trip) {
            if (!time.equals(this.time)) { was = this.time; this.time = time; flip = SystemClock.uptimeMillis(); }
            this.ampm = ampm; this.date = date; this.temp = temp; this.trip = trip;
            invalidate();
        }
        static float height(boolean foot) { return foot ? 124 : 98; }
        static int warm(String temp, boolean light) {   // por debajo de 10° va en azul
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-−]?\\d+([.,]\\d+)?").matcher(temp); float t = 99; if (m.find()) try { t = Float.parseFloat(m.group().replace(',', '.').replace('−', '-')); } catch (Throwable ignored) { }
            if (temp.contains("F")) t = (t - 32) / 1.8f;
            return t < 10 ? (light ? 0xFF1466C8 : 0xFF4FA8FF) : light ? 0xFFC4161E : RED_HI;
        }
        /** La hora, grande y centrada; solo se mueven las cifras que cambian. Devuelve si sigue moviéndose. */
        static boolean digits(Canvas c, String time, String was, long flip, float cx, float by, float z, int ink) {
            float t = (SystemClock.uptimeMillis() - flip) / 420f, e = ease(t), dw = width("0", z, bold()), cw = width(":", z, bold()), tot = 0; boolean mv = t < 1 && was.length() == time.length();
            for (int i = 0; i < time.length(); i++) tot += time.charAt(i) == ':' ? cw : dw;
            float x = cx - tot / 2; c.save(); c.clipRect(cx - tot, by - z * 0.86f, cx + tot, by + z * 0.12f);
            for (int i = 0; i < time.length(); i++) {
                char ch = time.charAt(i); float q = ch == ':' ? cw : dw;
                if (mv && was.charAt(i) != ch) {
                    text(c, String.valueOf(was.charAt(i)), x + q / 2, by - z * 0.94f * e, z, alpha(ink, 1 - e), bold(), Paint.Align.CENTER);
                    text(c, String.valueOf(ch), x + q / 2, by + z * 0.94f * (1 - e), z, ink, bold(), Paint.Align.CENTER);
                } else text(c, String.valueOf(ch), x + q / 2, by - (ch == ':' ? z * 0.076f : 0), z, ch == ':' ? RED : ink, bold(), Paint.Align.CENTER);
                x += q;
            }
            c.restore(); return mv;
        }
        @Override void paint(Canvas c, float w, float h) {
            boolean hf = date.length() > 0 || temp.length() > 0 || trip.length() > 0;
            float H = height(hf);
            if (fw != w * 1000 + H) {
                fw = w * 1000 + H;
                float in = 34, q = 22;
                rim.reset(); rim.moveTo(-2 + 10, -2); rim.lineTo(10 + in - 8, H - q); rim.quadTo(10 + in, H, 10 + in + q, H);
                rim.lineTo(w - 10 - in - q, H); rim.quadTo(w - 10 - in, H, w - 10 - in + 8, H - q); rim.lineTo(w - 8, -2);
                shape.reset(); shape.moveTo(8, -2); shape.lineTo(10 + in - 8, H - q); shape.quadTo(10 + in, H, 10 + in + q, H);
                shape.lineTo(w - 10 - in - q, H); shape.quadTo(w - 10 - in, H, w - 10 - in + 8, H - q); shape.lineTo(w - 8, -2); shape.close();
            }
            body.shadow(c, rim); body.draw(c, shape, 0, H); body.edge(c, rim);
            float cx = w / 2;
            boolean mv = digits(c, time, was, flip, cx, 80, 92, ink(light));
            if (hf) {   // fecha y temperatura; los km del viaje, pequeños y en gris
                float a = width(date, 20, semi()), b = width(temp, 20, bold()), m = width(trip, 18, med()), g1 = a > 0 && b > 0 ? 12 : 0, g2 = m > 0 && a + b > 0 ? 16 : 0, sx = cx - (a + g1 + b + g2 + m) / 2, fy = H - 14;
                text(c, date, sx, fy, 20, ink(light), semi(), Paint.Align.LEFT);
                text(c, temp, sx + a + g1, fy, 20, warm(temp, light), bold(), Paint.Align.LEFT);
                text(c, trip, sx + a + g1 + b + g2, fy, 18, soft(light), med(), Paint.Align.LEFT);
            }
            // los segundos: una línea roja que se llena cada minuto en el borde de abajo
            long now = System.currentTimeMillis();
            float s = (now / 1000 % 60) / 59f, l0 = 66, l1 = w - 66;
            p.setColor(groove(light)); r.set(l0, H - 4, l1, H - 1.4f); c.drawRoundRect(r, 1.3f, 1.3f, p);
            p.setColor(RED); r.set(l0, H - 4, l0 + (l1 - l0) * s, H - 1.4f); c.drawRoundRect(r, 1.3f, 1.3f, p);
            if (mv) again(); else { rest(); postInvalidateDelayed(1000 - now % 1000); }
        }
        @Override int hit(float x, float y) { return y < height(date.length() > 0 || temp.length() > 0 || trip.length() > 0) && x > 30 && x < getWidth() / k - 30 ? 0 : -1; }
        @Override void onTap(int z) { tap.run(); }
    }

    // ───────────────────────── mandos del mapa ─────────────────────────
    interface Pick { void on(int i); }

    /** Regleta pegada al borde derecho: acercar, alejar, centrar, casa y día/noche. */
    static class Strip extends Piece {
        final String[] ic;
        final float[] p;
        final Pick tap, hold;
        final Body body;
        final Path shape = new Path(), rim = new Path();
        final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        float fh = -1;
        Strip(Context c, float k, boolean light, String[] ic, Pick tap, Pick hold) { super(c, k, light); this.ic = ic; p = new float[ic.length]; this.tap = tap; this.hold = hold; body = new Body(light); }
        void setIcon(int i, String n) { ic[i] = n; invalidate(); }
        @Override void paint(Canvas c, float w, float h) {
            float x0 = 12, y0 = 12, y1 = h - 12, q = 22;
            if (fh != h) {
                fh = h;
                for (Path a : new Path[]{shape, rim}) {
                    a.reset(); a.moveTo(w + 4, y0); a.lineTo(x0 + q, y0); a.quadTo(x0, y0, x0, y0 + q); a.lineTo(x0, y1 - q); a.quadTo(x0, y1, x0 + q, y1); a.lineTo(w + 4, y1);
                }
                shape.close();
            }
            body.shadow(c, rim); body.draw(c, shape, y0, y1); body.edge(c, rim);
            float ch = (y1 - y0) / ic.length, dt = dt(); boolean busy = false;
            for (int i = 0; i < ic.length; i++) {
                float goal = down == i ? 1 : 0; p[i] = to(p[i], goal, dt, goal > p[i] ? 0.035f : 0.16f); if (p[i] != goal) busy = true;
                float cy = y0 + ch * (i + 0.5f), cx = (x0 + w) / 2;
                if (p[i] > 0.01f) { g.setColor(alpha(RED, 0.9f * p[i])); r.set(x0 + 5, cy - ch / 2 + 4, w - 5, cy + ch / 2 - 4); c.drawRoundRect(r, 14, 14, g); }
                if (i > 0) { g.setColor(groove(light)); c.drawRect(x0 + 13, cy - ch / 2 - 0.6f, w - 13, cy - ch / 2 + 0.6f, g); }
                int col = p[i] > 0.5f ? 0xFFFFFFFF : ink(light);
                icon(c, ic[i], cx, cy, 27 * (1 - 0.1f * p[i]), col, p[i] > 0.5f ? 0xFFFFFFFF : RED);
            }
            if (busy) again(); else rest();
        }
        @Override int hit(float x, float y) { float h = getHeight() / k; if (x < 12 || y < 12 || y > h - 12) return -1; return Math.min(ic.length - 1, (int) ((y - 12) / ((h - 24) / ic.length))); }
        @Override void onTap(int z) { tap.on(z); }
        @Override boolean onHold(int z) { hold.on(z); return true; }
    }

    // ───────────────────────── brújula ─────────────────────────
    interface Num { float get(); }
    static final String[] WIND = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};
    static final String[] WINDS = {"Norte", "Noreste", "Este", "Sureste", "Sur", "Suroeste", "Oeste", "Noroeste"};
    /** Brújula: aro fino con la marca del norte en rojo y la aguja. Centrada en (x, y); z = 1 → radio 21,5. */
    static void needle(Canvas c, float x, float y, float z, float dir, boolean light) {
        Paint g = I; g.setShader(null); c.save(); c.translate(x, y); c.scale(z, z);
        g.setStyle(Paint.Style.STROKE); g.setStrokeCap(Paint.Cap.ROUND); g.setStrokeWidth(1.3f); g.setColor(light ? 0x80404850 : 0x80C8CDD3); c.drawCircle(0, 0, 19.5f, g);
        c.rotate(-dir);
        for (int q = 0; q < 4; q++) { g.setStrokeWidth(q == 0 ? 3 : 1.6f); g.setColor(q == 0 ? RED_HI : light ? 0xFF3A4046 : 0xFFDDE1E5); c.drawLine(0, -21.5f, 0, -17.5f, g); c.rotate(90); }
        g.setStyle(Paint.Style.FILL); int[] k = {0xFFFF5A55, 0xFFC0161E, light ? 0xFF2A2F34 : 0xFFF4F6F8, light ? 0xFF6A7178 : 0xFF9AA1A8};
        for (int q = 0; q < 4; q++) { float d = q < 2 ? -13.5f : 13.5f, e = q % 2 == 0 ? -4 : 4; IP.reset(); IP.moveTo(0, d); IP.lineTo(e, 0); IP.lineTo(0, 0); IP.close(); g.setColor(k[q]); c.drawPath(IP, g); }
        g.setColor(light ? 0xFFE9ECEE : 0xFF101215); c.drawCircle(0, 0, 1.9f, g); c.restore();
    }
    static class Compass extends Piece {
        static final float VW = 222, VH = 70;
        final Num dir; final Runnable tap, hold; final Body body; final Path shape = new Path(), rim = new Path(); final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cur = Float.NaN, vel; int sec = -1;
        Compass(Context c, float k, boolean light, Num dir, Runnable tap, Runnable hold) {
            super(c, k, light); this.dir = dir; this.tap = tap; this.hold = hold; body = new Body(light);
            for (Path q : new Path[]{rim, shape}) { q.moveTo(208, -4); q.lineTo(208, 30); q.quadTo(208, 54, 184, 54); q.lineTo(-6, 54); } shape.lineTo(-6, -4); shape.close();
        }
        @Override void paint(Canvas c, float w, float h) {
            float b = dir.get(); b = ((b % 360) + 360) % 360;
            if (Float.isNaN(cur)) cur = b;
            float d = ((b - cur + 540) % 360) - 180, dt = Math.min(0.05f, dt());
            vel += (d * 38 - vel * 9) * dt; cur = ((cur + vel * dt) % 360 + 360) % 360;   // aguja con peso: se pasa un poco y vuelve
            body.shadow(c, rim); body.draw(c, shape, 0, 54); body.edge(c, rim);
            needle(c, 33, 26, 1, cur, light);
            g.setColor(light ? 0x33000000 : 0x33FFFFFF); c.drawRect(66, 14, 67.2f, 40, g);
            if (sec < 0 || Math.abs(((cur - sec * 45 + 540) % 360) - 180) > 27) sec = Math.round(cur / 45f) % 8;   // con margen, para que no baile entre dos rumbos
            float x = 79 + text(c, WIND[sec], 79, 36, 27, ink(light), bold(), Paint.Align.LEFT) + 10;
            text(c, WINDS[sec], x, 35, 17, soft(light), med(), Paint.Align.LEFT);
            if (Math.abs(d) > 0.4f || Math.abs(vel) > 1.5f) again(); else { vel = 0; rest(); postInvalidateDelayed(250); }
        }
        @Override int hit(float x, float y) { return x < 212 && y < 58 ? 0 : -1; }
        @Override void onTap(int z) { tap.run(); }
        @Override boolean onHold(int z) { hold.run(); return true; }
    }

    // ───────────────────────── salvapantallas ─────────────────────────
    /** En reposo: límite, velocímetro y brújula abajo en el centro; con ruta, solo el límite abajo a la izquierda. */
    static final class Dash extends Piece {
        static final float VH = 116;
        final Half half = new Half(92, 190, 160, 30); final Num dir; boolean nav, over, mph; int lim; private float goal, val, cur = Float.NaN, vel, beat; private String num = "0";
        Dash(Context c, float k, boolean mph, Num dir) { super(c, k, false); this.mph = mph; this.dir = dir; }
        void speed(String n, float v) { if (n.equals(num) && goal == v) return; num = n; goal = v; invalidate(); }
        void limit(int l, boolean o) { if (l == lim && o == over) return; lim = l; over = o; invalidate(); }
        void nav(boolean n) { if (n != nav) { nav = n; invalidate(); } }
        @Override void paint(Canvas c, float w, float h) {
            float dt = dt(), cx = w / 2; val = to(val, goal, dt, 0.28f); beat = over && lim > 0 ? 0.6f + 0.4f * (float) Math.sin(SystemClock.uptimeMillis() / 160.0) : 0; boolean busy = val != goal || beat > 0;
            if (nav) { if (lim > 0) Nx.limit(c, 50, h - 50, 36, lim, over); }
            else {
                c.save(); c.translate(cx, h - 2); half.draw(c, val, mph ? 140 : 200, lim, num, beat); c.restore();
                if (lim > 0) Nx.limit(c, cx - 120, h - 44, 36, lim, over);
                float b = ((dir.get() % 360) + 360) % 360; if (Float.isNaN(cur)) cur = b; float d = ((b - cur + 540) % 360) - 180, q = Math.min(0.05f, dt); vel += (d * 38 - vel * 9) * q; cur = ((cur + vel * q) % 360 + 360) % 360;
                c.save(); c.translate(cx + 120, h - 44); I.setStyle(Paint.Style.FILL); I.setShader(null); for (int i = 5; i > 0; i--) { I.setColor(0x18000000); c.drawCircle(0, 0, 38 + i * 2.4f, I); }
                c.scale(38 / 92f, 38 / 92f); half.fill(0xFFFFFFFF); half.p.setShader(half.rim); c.drawCircle(0, 0, 92, half.p); half.fill(0xFFFFFFFF); half.p.setShader(half.face); c.drawCircle(0, 0, 83, half.p); half.p.setShader(null); c.restore();
                needle(c, cx + 120, h - 44, 1.35f, cur, false);
                if (Math.abs(d) > 0.4f || Math.abs(vel) > 1.5f) busy = true; else { vel = 0; if (!busy) postInvalidateDelayed(250); }
            }
            if (busy) again(); else rest();
        }
        @Override int hit(float x, float y) { return -1; }
    }

    // ───────────────────────── reproductor ─────────────────────────
    interface Track { boolean has(); String title(); String artist(); Bitmap cover(); boolean playing(); float progress(); long pos(); long dur(); }

    static Bitmap phone;   // carátula propia para lo que suena por CarPlay sin imagen
    static final Path CP = new Path();
    static void cover(Canvas c, Bitmap b, float x, float y, float z, float q, boolean light) {
        IR.set(x, y, x + z, y + z);
        CP.reset(); CP.addRoundRect(IR, q, q, Path.Direction.CW);
        I.setStyle(Paint.Style.FILL);
        if (b != null) { c.save(); c.clipPath(CP); I.setShader(null); I.setColor(0xFFFFFFFF); c.drawBitmap(b, null, IR, I); c.restore(); }
        else {
            I.setShader(new LinearGradient(x, y, x + z, y + z, RED, RED_LO, Shader.TileMode.CLAMP)); I.setColor(0xFFFFFFFF); c.drawPath(CP, I); I.setShader(null);
            icon(c, "music", x + z / 2, y + z / 2, z * 0.52f, 0xFFFFFFFF, 0xFFFFFFFF);
        }
        I.setShader(null); I.setStyle(Paint.Style.STROKE); I.setStrokeWidth(1.2f); I.setColor(light ? 0x33000000 : 0x33FFFFFF); c.drawPath(CP, I);
    }

    static class Player extends Piece {
        final Track t; final Pick tap; final Runnable hold; final Body body;
        final Path shape = new Path(), rim = new Path();
        final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final float[] p = new float[4];
        float fw = -1;
        Player(Context c, float k, boolean light, Track t, Pick tap, Runnable hold) { super(c, k, light); this.t = t; this.tap = tap; this.hold = hold; body = new Body(light); }
        float bx(int i, float w) { return w - 160 + (i - 1) * 56; }
        @Override void paint(Canvas c, float w, float h) {
            float x0 = 14, y0 = 14, y1 = h - 14, q = 24;
            if (fw != w) { fw = w; for (Path a : new Path[]{shape, rim}) { a.reset(); a.moveTo(w + 4, y0); a.lineTo(x0 + q, y0); a.quadTo(x0, y0, x0, y0 + q); a.lineTo(x0, y1 - q); a.quadTo(x0, y1, x0 + q, y1); a.lineTo(w + 4, y1); } shape.close(); }
            body.shadow(c, rim); body.draw(c, shape, y0, y1); body.edge(c, rim);
            boolean has = t.has(), on = has && t.playing();
            float z = y1 - y0 - 18; cover(c, has ? t.cover() : null, x0 + 9, y0 + 9, z, 15, light);
            if (on && (phone == null || t.cover() != phone)) {   // barras de sonido sobre la carátula
                double ms = SystemClock.uptimeMillis() / 1000.0;
                g.setColor(0x8C000000); r.set(x0 + 9 + z - 28, y0 + 9 + z - 24, x0 + 9 + z - 4, y0 + 9 + z - 4); c.drawRoundRect(r, 6, 6, g);
                g.setColor(0xFFFFFFFF);
                for (int i = 0; i < 3; i++) { float b = 4 + 9 * (float) Math.abs(Math.sin(ms * (3.1 + i * 1.3) + i * 1.7)); r.set(x0 + z - 14 + i * 6, y0 + z + 1.5f - b, x0 + z - 10.4f + i * 6, y0 + z + 1.5f); c.drawRoundRect(r, 1.4f, 1.4f, g); }
            }
            float tx = x0 + 9 + z + 14, tw = bx(1, w) - 30 - tx, my = (y0 + y1) / 2;
            text(c, fit(has ? t.title() : "Tu música", 21, bold(), tw), tx, my - 2, 21, ink(light), bold(), Paint.Align.LEFT);
            text(c, fit(has ? t.artist() : "Toca para elegir", 17, med(), tw), tx, my + 21, 17, soft(light), med(), Paint.Align.LEFT);
            float dt = dt(); boolean busy = false; String[] ic = {"", "prev", on ? "pause" : "play", "next"};
            for (int i = 1; i < 4; i++) {
                float goal = down == i ? 1 : 0; p[i] = to(p[i], goal, dt, goal > p[i] ? 0.035f : 0.16f); if (p[i] != goal) busy = true;
                float cx = bx(i, w), rr = i == 2 ? 27 : 25;
                if (i == 2) { g.setColor(RED); c.drawCircle(cx, my, rr * (1 - 0.08f * p[i]), g); }
                else if (p[i] > 0.01f) { g.setColor(alpha(RED, 0.9f * p[i])); c.drawCircle(cx, my, rr, g); }
                icon(c, ic[i], cx, my, i == 2 ? 24 : 25, i == 2 || p[i] > 0.5f ? 0xFFFFFFFF : ink(light), RED);
            }
            if (has) { g.setColor(groove(light)); c.drawRect(x0 + q, y1 - 3, w, y1, g); g.setColor(RED); c.drawRect(x0 + q, y1 - 3, x0 + q + (w - x0 - q) * Math.max(0, Math.min(1, t.progress())), y1, g); }
            if (busy) again(); else { rest(); if (on) postInvalidateDelayed(110); }
        }
        @Override int hit(float x, float y) {
            float w = getWidth() / k, h = getHeight() / k; if (x < 14 || y < 14 || y > h - 14) return -1;
            for (int i = 1; i < 4; i++) if (Math.abs(x - bx(i, w)) < 28) return i;
            return 0;
        }
        @Override void onTap(int z) { tap.on(z); }
        @Override boolean onHold(int z) { if (z != 0) return false; hold.run(); return true; }
    }

    // ───────────────────────── pantalla de viajes ─────────────────────────
    static final class Trip { long t, min; float km, l100, eur; boolean live; String a = "", b = "";
        /** «Alcora - Castellón», o «Por Alcora» si no se salió del pueblo. */
        String route() { return a.length() == 0 && b.length() == 0 ? "" : a.length() == 0 || b.length() == 0 || a.equals(b) ? "Por " + (b.length() > 0 ? b : a) : a + " - " + b; } }

    /** Fondo de las pantallas completas: la misma chapa de la consola con la línea roja arriba. */
    static void sheet(Canvas c, Body b, Path p, float w, float h) {
        if (Az.on) { Az.plain(c, w, h, b.light); return; }
        p.reset(); p.moveTo(-2, -2); p.lineTo(w + 2, -2); p.lineTo(w + 2, h + 2); p.lineTo(-2, h + 2); p.close();
        b.draw(c, p, 0, h);
        I.setShader(null); I.setStyle(Paint.Style.FILL); I.setColor(RED); c.drawRect(0, 0, w, 3, I);
    }
    static void closeBtn(Canvas c, float x, float y, boolean light, boolean on) {
        I.setShader(null); I.setStyle(Paint.Style.FILL); I.setColor(on ? RED : light ? 0x1F000000 : 0x24FFFFFF); c.drawCircle(x, y, 28, I);
        icon(c, "close", x, y, 26, on ? 0xFFFFFFFF : ink(light), on ? 0xFFFFFFFF : RED);
    }
    static void pill(Canvas c, float x, float y, float w, float h, int col) { I.setShader(null); I.setStyle(Paint.Style.FILL); I.setColor(col); IR.set(x, y, x + w, y + h); c.drawRoundRect(IR, h * 0.32f, h * 0.32f, I); }

    static class TripView extends Piece {
        final List<Trip> list; int sel;
        String title, note; float price; int range = -1; Runnable fix, fixKm;
        final Runnable close, fuel;
        final Body body; final Path bg = new Path(); final Knob a = new Knob(), b = new Knob();
        final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG); final RectF r = new RectF();
        long t0; float vl, vs, vk, ve, bars;
        TripView(Context c, float k, boolean light, List<Trip> list, String title, String note, float price, Runnable close, Runnable fuel) {
            super(c, k, light); this.list = list; sel = list.size() - 1; this.title = title; this.note = note; this.price = price; this.close = close; this.fuel = fuel; body = new Body(light);
        }
        static final int N = 9;
        int first() { return Math.max(0, list.size() - N); }
        float bw(float w) { return (w - 80) / N; }
        void gauge(Canvas c, Knob q, float x, float y, float f, String v, String u, String n) {
            c.save(); c.translate(x, y); c.scale(0.94f, 0.94f); q.draw(c, f, f * 270, 0);
            text(c, v, 0, 16, 52, 0xFFFFFFFF, bold(), Paint.Align.CENTER); text(c, u, 0, 40, 19, 0xFFB4B9BF, med(), Paint.Align.CENTER); c.restore();
            text(c, n, x, y + 124, 20, ink(light), semi(), Paint.Align.CENTER);
        }
        @Override void paint(Canvas c, float w, float h) {
            sheet(c, body, bg, w, h);
            float dt = dt();
            if (t0 == 0) t0 = SystemClock.uptimeMillis();
            String rt = list.isEmpty() ? "" : list.get(sel).route();
            text(c, fit(rt.length() > 0 ? rt : title, 38, bold(), w - 160), 40, 60, 38, ink(light), bold(), Paint.Align.LEFT);
            closeBtn(c, w - 52, 52, light, down == 1);
            if (list.isEmpty()) {
                text(c, "Aún no hay viajes", w / 2, h / 2 - 6, 32, ink(light), bold(), Paint.Align.CENTER);
                text(c, "Al terminar el primero verás aquí sus kilómetros, consumo y gasto.", w / 2, h / 2 + 28, 21, soft(light), med(), Paint.Align.CENTER);
                return;
            }
            Trip t = list.get(sel);
            float sp = t.min > 0 ? t.km / (t.min / 60f) : 0;
            vk = to(vk, t.km, dt, 0.18f); vl = to(vl, t.l100, dt, 0.22f); vs = to(vs, sp, dt, 0.22f); ve = to(ve, t.eur, dt, 0.18f); bars = to(bars, 1, dt, 0.25f);
            String when = new java.text.SimpleDateFormat("EEEE d 'de' MMMM, HH:mm", ES).format(new java.util.Date(t.t));
            text(c, (rt.length() > 0 && !t.live && title.startsWith("Viaje t") ? title + " · " : "") + (t.live ? "En marcha desde las " + new java.text.SimpleDateFormat("HH:mm", ES).format(new java.util.Date(t.t)) : rt.length() > 0 && title.startsWith("Viaje t") ? when : when.substring(0, 1).toUpperCase(ES) + when.substring(1)), 40, 90, 21, soft(light), med(), Paint.Align.LEFT);
            float nw = text(c, String.format(ES, vk >= 100 ? "%.0f" : "%.1f", vk), 36, 226, 124, ink(light), bold(), Paint.Align.LEFT);
            text(c, "km", 44 + nw, 226, 36, soft(light), semi(), Paint.Align.LEFT);
            text(c, dur(t.min), 40, 272, 30, ink(light), semi(), Paint.Align.LEFT);
            if (range > 0) text(c, "Te quedan " + range + " km de gasoil", 40, 304, 21, soft(light), med(), Paint.Align.LEFT);
            float gx = w - 560;
            gauge(c, a, gx, 196, vl / 12f, String.format(ES, "%.1f", vl), "L/100", fix != null && !t.live ? "Consumo (toca)" : "Consumo medio");
            gauge(c, b, gx + 222, 196, vs / 140f, String.valueOf(Math.round(vs)), "km/h", "Velocidad media");
            float ex = gx + 348;
            text(c, String.format(ES, "%.2f €", ve), ex, 176, 48, ink(light), bold(), Paint.Align.LEFT);
            text(c, String.format(ES, "%.2f litros", t.km * t.l100 / 100f), ex, 206, 22, soft(light), med(), Paint.Align.LEFT);
            pill(c, ex, 226, 168, 54, down == 2 ? RED : light ? 0x1F000000 : 0x24FFFFFF);
            text(c, String.format(ES, "%.3f €/L", price), ex + 84, 261, 23, down == 2 ? 0xFFFFFFFF : ink(light), semi(), Paint.Align.CENTER);
            // historial
            g.setColor(groove(light)); c.drawRect(40, 350, w - 40, 351.4f, g);
            text(c, "Últimos viajes", 40, 386, 23, ink(light), bold(), Paint.Align.LEFT);
            float mk = 0, me = 0, top = 1; java.util.Calendar cal = java.util.Calendar.getInstance(); int mo = cal.get(java.util.Calendar.MONTH), yr = cal.get(java.util.Calendar.YEAR);
            for (Trip q : list) { cal.setTimeInMillis(q.t); if (cal.get(java.util.Calendar.MONTH) == mo && cal.get(java.util.Calendar.YEAR) == yr) { mk += q.km; me += q.eur; } }
            text(c, String.format(ES, "Este mes: %.0f km, %.2f €", mk, me), w - 40, 386, 21, soft(light), med(), Paint.Align.RIGHT);
            int f = first(); for (int i = f; i < list.size(); i++) top = Math.max(top, list.get(i).km);
            float bw = bw(w), base = 548, max = 104;
            for (int i = f; i < list.size(); i++) {
                Trip q = list.get(i); float x = 40 + (i - f) * bw, bh = Math.max(5, max * q.km / top) * ease(Math.max(0, bars * 1.6f - (i - f) * 0.06f)); boolean s = i == sel;
                g.setColor(s ? RED : light ? 0xFF8D949B : 0xFF454A50); r.set(x + 6, base - bh, x + bw - 12, base); c.drawRoundRect(r, 5, 5, g);
                text(c, String.format(ES, q.km >= 100 ? "%.0f" : "%.1f", q.km), x + bw / 2 - 3, base - bh - 8, 19, s ? (light ? 0xFFC4161E : RED_HI) : ink(light), bold(), Paint.Align.CENTER);
                text(c, q.live ? "ahora" : new java.text.SimpleDateFormat("EEE d", ES).format(new java.util.Date(q.t)).replace(".", ""), x + bw / 2 - 3, base + 24, 18, s ? ink(light) : soft(light), semi(), Paint.Align.CENTER);
            }
            if (note != null) text(c, note, 40, h - 6, 15, soft(light), med(), Paint.Align.LEFT);
            if (vk != t.km || vl != t.l100 || vs != sp || ve != t.eur || bars != 1) again(); else rest();
        }
        static String dur(long m) { return m >= 60 ? m / 60 + " h " + m % 60 + " min" : m + " min"; }
        @Override int hit(float x, float y) {
            float w = getWidth() / k; if (x > w - 100 && y < 100) return 1;
            if (list.isEmpty()) return -2;
            float ex = w - 212; if (x > ex - 10 && y > 214 && y < 292) return 2;
            if (fix != null && !list.get(sel).live && Math.hypot(x - (w - 560), y - 196) < 100) return 3;
            if (fixKm != null && !list.get(sel).live && x < w - 680 && y > 110 && y < 290) return 4;
            if (y > 400 && x > 40) { int i = first() + (int) ((x - 40) / bw(w)); if (i < list.size()) return 100 + i; }
            return -2;
        }
        @Override void onTap(int z) { if (z == 1) close.run(); else if (z == 2) fuel.run(); else if (z == 3) fix.run(); else if (z == 4) fixKm.run(); else { sel = z - 100; invalidate(); } }
    }

    // ───────────────────────── surtidor ─────────────────────────
    interface Price { void set(float p); }
    /** Precio del litro como en el surtidor: cifras que ruedan y teclas grandes para ponerlo con un dedo. */
    static class Pump extends Piece {
        int v; boolean fresh = true; final String title, sub; final Price ok; final Runnable close;
        final Body body; final Path bg = new Path(); final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG); final RectF r = new RectF();
        final float[] roll = new float[4];
        /** Modo consumo: 00,0 L/100 en vez de 0,000 €/L. */
        int kind;   // 0 precio (0,000), 1 consumo (00,0), 2 kilómetros (000,0)
        int nd() { return kind == 1 ? 3 : 4; }
        int comma() { return kind == 0 ? 1 : kind == 1 ? 2 : 3; }
        String unit() { return kind == 0 ? "€/L" : kind == 1 ? "L/100 km" : "km"; }
        float val() { return kind == 0 ? v / 1000f : v / 10f; }
        boolean good() { return kind == 0 ? v >= 300 && v < 5000 : kind == 1 ? v >= 20 && v <= 300 : v >= 1; }
        Pump kind(int t, float x) { kind = t; v = Math.max(0, Math.min(t == 1 ? 999 : 9999, Math.round(x * 10))); return this; }
        Pump(Context c, float k, boolean light, String title, String sub, float p, Price ok, Runnable close) {
            super(c, k, light); this.title = title; this.sub = sub; v = Math.max(0, Math.min(9999, Math.round(p * 1000))); this.ok = ok; this.close = close; body = new Body(light);
        }
        int digit(int i) { int d = v; for (int j = nd() - 1; j > i; j--) d /= 10; return d % 10; }
        static final String[] K = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "del"};
        float kx(float w) { return w - 400; }
        @Override void paint(Canvas c, float w, float h) {
            sheet(c, body, bg, w, h);
            text(c, title, 48, 92, 42, ink(light), bold(), Paint.Align.LEFT);
            text(c, sub, 48, 126, 23, soft(light), med(), Paint.Align.LEFT);
            float dt = dt(); boolean busy = false, good = good();
            float dw = 100, x = 48, y = 176, dh = 156;
            for (int i = 0; i < nd(); i++) {
                if (i == comma()) { text(c, ",", x + 1, y + 124, 90, ink(light), bold(), Paint.Align.LEFT); x += 28; }
                float goal = digit(i); roll[i] = to(roll[i], goal, dt, 0.09f); if (roll[i] != goal) busy = true;
                g.setShader(new LinearGradient(0, y, 0, y + dh, new int[]{0xFF000000, 0xFF25282C, 0xFF000000}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP)); g.setColor(0xFFFFFFFF);
                r.set(x, y, x + dw, y + dh); c.drawRoundRect(r, 14, 14, g); g.setShader(null);
                c.save(); c.clipRect(x, y + 3, x + dw, y + dh - 3);
                int lo = (int) Math.floor(roll[i]); float fr = roll[i] - lo;
                for (int d = -1; d <= 1; d++) { int n = lo + d; if (n < 0 || n > 9) continue; float yy = y + 122 + (d - fr) * 140; text(c, String.valueOf(n), x + dw / 2, yy, 124, alpha(i == nd() - 1 ? 0xFFFF6A66 : 0xFFFFFFFF, Math.max(0, 1 - Math.abs(d - fr) * 0.8f)), bold(), Paint.Align.CENTER); }
                c.restore(); x += dw + 8;
            }
            text(c, unit(), 52, y + dh + 44, 32, soft(light), semi(), Paint.Align.LEFT);
            pill(c, 48, h - 118, 300, 78, !good ? alpha(RED, 0.35f) : down == 50 ? RED_LO : RED);
            text(c, kind != 0 ? "Guardar" : "Guardar precio", 198, h - 69, 29, 0xFFFFFFFF, bold(), Paint.Align.CENTER);
            pill(c, 362, h - 118, 170, 78, down == 51 ? RED : light ? 0x1F000000 : 0x24FFFFFF);
            text(c, "Ahora no", 447, h - 69, 26, down == 51 ? 0xFFFFFFFF : ink(light), semi(), Paint.Align.CENTER);
            float kx = kx(w), kw = 116, kh = (h - 80) / 4;
            for (int i = 0; i < 12; i++) {
                if (K[i].length() == 0) continue;
                float cx = kx + (i % 3 + 0.5f) * kw, cy = 40 + (i / 3 + 0.5f) * kh; boolean on = down == i;
                pill(c, cx - kw / 2 + 5, cy - kh / 2 + 5, kw - 10, kh - 10, on ? RED : light ? 0x99FFFFFF : 0x1AFFFFFF);
                int col = on ? 0xFFFFFFFF : ink(light);
                if ("del".equals(K[i])) icon(c, "del", cx, cy, 38, col, on ? col : RED); else text(c, K[i], cx, cy + 18, 50, col, semi(), Paint.Align.CENTER);
            }
            if (busy) again(); else rest();
        }
        @Override int hit(float x, float y) {
            float w = getWidth() / k, h = getHeight() / k, kx = kx(w);
            if (y > h - 118 && y < h - 40) { if (x > 48 && x < 348) return 50; if (x > 362 && x < 532) return 51; }
            if (x > kx && x < kx + 348 && y > 40 && y < h - 40) { int i = (int) ((y - 40) / ((h - 80) / 4)) * 3 + (int) ((x - kx) / 116); return i < 12 && K[i].length() > 0 ? i : -2; }
            return -2;
        }
        @Override void onTap(int z) {
            if (z == 51) close.run();
            else if (z == 50) { if (good()) { close.run(); ok.set(val()); } }
            else { if ("del".equals(K[z])) { v = v / 10; fresh = false; } else { int d = K[z].charAt(0) - '0'; v = fresh ? d : v % (kind == 1 ? 100 : 1000) * 10 + d; fresh = false; } invalidate(); }
        }
    }

    // ───────────────────────── música a pantalla completa ─────────────────────────
    interface Seek { void to(float f); }
    static final class Deck extends Piece {
        final Track t; final Pick tap; final Seek seek; final Paint g = new Paint(Paint.ANTI_ALIAS_FLAG); final RectF r = new RectF();
        final float[] p = new float[5]; float drag = -1;
        Deck(Context c, float k, boolean light, Track t, Pick tap, Seek seek) { super(c, k, light); this.t = t; this.tap = tap; this.seek = seek; }
        float cz(float h) { return Math.min(300, h - 250); }
        @Override void paint(Canvas c, float w, float h) {
            boolean has = t.has(), on = has && t.playing(); float z = cz(h), x = (w - z) / 2, y = 0;
            cover(c, has ? t.cover() : null, x, y, z, 24, light);
            text(c, fit(has ? t.title() : "Elige una canción", 29, bold(), w - 10), w / 2, z + 42, 29, ink(light), bold(), Paint.Align.CENTER);
            text(c, fit(has ? t.artist() : "Están a la derecha, por carpetas", 21, med(), w - 10), w / 2, z + 70, 21, soft(light), med(), Paint.Align.CENTER);
            float sy = z + 100, f = drag >= 0 ? drag : has ? Math.max(0, Math.min(1, t.progress())) : 0, l = 20, rr = w - 20;
            g.setColor(light ? 0x33000000 : 0x33FFFFFF); r.set(l, sy - 3, rr, sy + 3); c.drawRoundRect(r, 3, 3, g);
            g.setColor(RED); r.set(l, sy - 3, l + (rr - l) * f, sy + 3); c.drawRoundRect(r, 3, 3, g);
            g.setColor(light ? 0xFF101215 : 0xFFFFFFFF); c.drawCircle(l + (rr - l) * f, sy, drag >= 0 ? 12 : 9, g);
            float cy = z + 164, dt = dt(); boolean busy = false; String[] ic = {"", "prev", on ? "pause" : "play", "next"};
            for (int i = 1; i < 4; i++) { float goal = down == i ? 1 : 0; p[i] = to(p[i], goal, dt, goal > p[i] ? 0.035f : 0.16f); if (p[i] != goal) busy = true; float cx = w / 2 + (i - 2) * 96;
                if (i == 2) { g.setColor(RED); c.drawCircle(cx, cy, 42 * (1 - 0.07f * p[i]), g); } else { g.setColor(p[i] > 0.01f ? alpha(RED, p[i]) : light ? 0x14000000 : 0x14FFFFFF); c.drawCircle(cx, cy, 34, g); }
                icon(c, ic[i], cx, cy, i == 2 ? 36 : 30, i == 2 || p[i] > 0.5f ? 0xFFFFFFFF : ink(light), RED); }
            if (busy) again(); else { rest(); if (on) postInvalidateDelayed(400); }
        }
        @Override int hit(float x, float y) { float w = getWidth() / k, z = cz(getHeight() / k); if (y > z + 80 && y < z + 120) return 4; for (int i = 1; i < 4; i++) if (Math.hypot(x - (w / 2 + (i - 2) * 96), y - z - 164) < 46) return i; return -2; }
        @Override void onDrag(float x, float y) { if (down == 4 || hit(x, y) == 4) { float w = getWidth() / k; drag = Math.max(0, Math.min(1, (x - 20) / (w - 40))); invalidate(); } }
        @Override void onTap(int z) { if (z == 4) { if (drag >= 0) seek.to(drag); drag = -1; } else tap.on(z); }
        @Override boolean onHold(int z) { return false; }
        @Override public boolean onTouchEvent(MotionEvent e) { boolean b = super.onTouchEvent(e); int a = e.getActionMasked(); if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) { drag = -1; invalidate(); } return b; }
    }

    /** Fila de carpeta o canción. */
    static final class Row extends View {
        final float k; final boolean light; String title = "", sub = ""; boolean folder, on;
        Row(Context c, float k, boolean light) { super(c); this.k = k; this.light = light; }
        @Override protected void onDraw(Canvas c) {
            c.save(); c.scale(k, k); float w = getWidth() / k, h = getHeight() / k;
            if (on) pill(c, 0, 3, w, h - 6, RED);
            else { I.setShader(null); I.setStyle(Paint.Style.FILL); I.setColor(groove(light)); c.drawRect(64, h - 1.2f, w - 8, h, I); }
            int col = on ? 0xFFFFFFFF : ink(light);
            icon(c, folder ? "folder" : "music", 34, h / 2, 27, col, on ? col : RED);
            float sw = sub.length() > 0 ? width(sub, 19, med()) + 16 : 0;
            text(c, fit(title, 24, semi(), w - 84 - sw), 68, h / 2 + 8, 24, col, semi(), Paint.Align.LEFT);
            if (sw > 0) text(c, sub, w - 14, h / 2 + 7, 19, on ? 0xFFFFFFFF : soft(light), med(), Paint.Align.RIGHT);
            c.restore();
        }
    }
}
