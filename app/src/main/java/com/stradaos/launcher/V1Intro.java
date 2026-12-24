package com.stradaos.launcher;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.view.MotionEvent;
import android.view.View;

/**
 * LH's Track: animación de encendido. Una línea de luz dibuja la flecha del logo, se llena de rojo, aparece el nombre, la
 * flecha vuela a su sitio en el mapa y la luz recorre la barra. Todo dibujado aquí, sin vídeo. Un toque la salta.
 */
final class V1Intro extends View {
    static final String[] SND = {"original", "toques", "gota", "respiro", "cuenco", "nada"};
    static final String[] SND_N = {"Original, sin zumbido", "Tres toques suaves", "Gota de agua", "Respiración", "Cuenco de metal", "Sin sonido"};
    static final float LINE = 1.95f, END = 4.4f;

    private final float k; private final Runnable skip; private float t = -1, W, H, cx, cy;   // (cx, cy): dónde está el coche en el mapa
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path a = new Path(), seg = new Path(), rim = new Path(); private final PathMeasure pa = new PathMeasure(a, false), pr = new PathMeasure(rim, false);
    private final float[] at = new float[2], tn = new float[2]; private final float[][] sp = new float[70][4]; private static Typeface mark; private MediaPlayer mp;
    V1Intro(Context c, float k, Runnable skip) {
        super(c); this.k = k; this.skip = skip; p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND);
        java.util.Random r = new java.util.Random(4); for (float[] q : sp) { q[0] = 0.05f + 0.9f * r.nextFloat(); q[1] = 6.283f * r.nextFloat(); q[2] = 40 + 130 * r.nextFloat(); q[3] = 0.25f + 0.35f * r.nextFloat(); }
        if (mark == null) try { mark = Typeface.createFromAsset(c.getAssets(), "nx/Marca.ttf"); } catch (Throwable e) { mark = Nx.bold(); }
    }
    static float smooth(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }

    void car(float x, float y) { cx = x / k; cy = y / k; }
    void at(float t) { this.t = t; invalidate(); }

    /** Suena sin quitarle el turno a la música; con su propio volumen. */
    void play(Context c, String what, float vol) {
        if ("nada".equals(what)) return;
        try {
            AssetFileDescriptor f = c.getAssets().openFd("nx/arranque-" + what + ".ogg"); mp = new MediaPlayer(); mp.setAudioStreamType(AudioManager.STREAM_MUSIC); mp.setDataSource(f.getFileDescriptor(), f.getStartOffset(), f.getLength()); f.close();
            mp.setVolume(vol, vol); mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { public void onCompletion(MediaPlayer m) { quiet(); } }); mp.prepare(); mp.start();
        } catch (Throwable e) { quiet(); }
    }
    void quiet() { MediaPlayer m = mp; mp = null; if (m != null) try { m.release(); } catch (Throwable ignored) { } }

    @Override public boolean onTouchEvent(MotionEvent e) { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) skip.run(); return true; }

    private void stroke(float w, int c) { p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setColor(c); }
    private void fill(int c) { p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(c); }
    /** Trazo con resplandor: capas anchas y tenues debajo de la fina. */
    private void glow(Canvas c, Path q, float w, int col, float al) { for (int i = 4; i > 0; i--) { stroke(w + i * i * 2.4f, Nx.alpha(col, 0.09f * al)); c.drawPath(q, p); } }

    @Override protected void onDraw(Canvas c) {
        if (t < 0) return; c.save(); c.scale(k, k); W = getWidth() / k; H = getHeight() / k; if (cx == 0) { cx = W / 2; cy = H * 0.47f; }
        float mv = smooth((t - 2.0f) / 0.55f), x = W / 2 + (cx - W / 2) * mv, y = 235 + (cy - 235) * mv, z = 6.4f + (1.12f - 6.4f) * mv, fi = smooth((t - 1) / 0.35f), tr = smooth((t - 0.18f) / 0.95f), gone = 1 - smooth((t - 2.62f) / 0.25f);
        if (gone > 0) {
            c.save(); c.translate(x, y); c.rotate(28 * (1 - mv)); c.scale(z, z);
            a.reset(); a.moveTo(0, -14); a.lineTo(10, 11); a.lineTo(0, 5); a.lineTo(-10, 11); a.close(); pa.setPath(a, false);
            float w = smooth((t - 1.15f) / 0.3f) * (1 - smooth((t - 1.95f) / 0.2f));   // estela del logo
            if (w > 0) for (int i = -1; i < 2; i++) { stroke(0.55f, Nx.alpha(0xFFFF3324, (i == 0 ? 0.35f : 0.55f) * w)); c.drawLine(i * 6, 15, i * 6, 15 + (i == 0 ? 10 : 7.5f) * w, p); }
            if (t < 0.35f) { float r = Nx.ease(t / 0.3f); fill(Nx.alpha(0xFFFF4033, r * (1 - smooth((t - 0.2f) / 0.15f)))); c.drawCircle(0, -14, (3 + 3 * r) / 6.4f, p); }
            if (fi > 0) { fill(0xFFFFFFFF); p.setShader(new LinearGradient(0, -14, 0, 11, Nx.alpha(0xFFFF6B4D, fi * gone), Nx.alpha(0xFFD9140D, fi * gone), Shader.TileMode.CLAMP)); c.drawPath(a, p); p.setShader(null); }
            float len = pa.getLength(); seg.reset(); pa.getSegment(0, len * tr, seg, true);
            c.save(); if (tr > 0) { if (fi < 1) { for (int i = 3; i > 0; i--) { stroke(2 + i * 1.6f, Nx.alpha(0xFFFF3324, 0.10f * (1 - fi * 0.6f))); c.drawPath(seg, p); } } int q = Math.round(51 + 204 * fi); stroke(2, Nx.alpha(0xFF000000 | 255 << 16 | q << 8 | Math.round(41 + 214 * fi), (0.5f + 0.5f * fi) * gone)); c.drawPath(seg, p); }
            if (tr > 0 && tr < 1) { seg.reset(); pa.getSegment(len * Math.max(0, tr - 0.22f), len * tr, seg, true); stroke(0.9f, 0xFFFFBFB3); c.drawPath(seg, p); if (pa.getPosTan(len * tr, at, tn)) { for (int i = 3; i > 0; i--) { fill(0x24FFB0A0); c.drawCircle(at[0], at[1], 1.1f + i * 0.9f, p); } fill(0xFFFFFFFF); c.drawCircle(at[0], at[1], 1.1f, p); } }
            if (fi < 1) for (float[] q : sp) {   // chispas que salta la punta
                float d = t - 0.18f - q[0] * 0.95f; if (d <= 0 || d >= q[3] || !pa.getPosTan(len * smooth(q[0]), at, tn)) continue;
                float vx = (float) Math.cos(q[1]) * q[2] / 6.4f, vy = (float) Math.sin(q[1]) * q[2] / 6.4f, X = at[0] + vx * d, Y = at[1] + vy * d + 25 * d * d; stroke(0.28f, Nx.alpha(0xFFFF7340, 1 - d / q[3])); c.drawLine(X, Y, X - vx * 0.05f, Y - vy * 0.05f - 1.2f * d, p);
            }
            c.restore(); c.restore();
        }
        float wa = 1 - smooth((t - 1.95f) / 0.25f), wp = smooth((t - 1) / 0.65f);
        if (wp > 0 && wa > 0) {   // LH'S TRACK, letra a letra
            String s = "LH'S TRACK"; float size = 38, gap = size * 0.125f, tot = -gap; Paint q = Nx.T; q.setTypeface(mark); q.setTextSize(size); q.setTextAlign(Paint.Align.LEFT); for (int i = 0; i < s.length(); i++) tot += q.measureText(s, i, i + 1) + gap;
            float X = W / 2 - tot / 2; for (int i = 0; i < s.length(); i++) { float al = Math.max(0, Math.min(1, wp * (s.length() + 3) / 3f - i / 3f)) * wa; q.setTypeface(mark); q.setTextSize(size); q.setColor(Nx.alpha(i < 4 ? 0xFFFF291F : 0xFFFFFFFF, al)); q.setFakeBoldText(i < 4); c.drawText(s, i, i + 1, X, 446, q); X += q.measureText(s, i, i + 1) + gap; } q.setFakeBoldText(false);
        }
        float l = (t - LINE) / 0.65f; if (l > 0 && l < 2) {   // la luz recorre la barra, de derecha a izquierda, y rodea el velocímetro
            if (rim.isEmpty()) contour(); float e = smooth(l), len = pr.getLength(), al = 1 - smooth(l - 1); seg.reset(); pr.getSegment(0, len * e, seg, true); glow(c, seg, 5, 0xFFFF2E26, al); stroke(4, Nx.alpha(0xFFFF2E26, 0.9f * al)); c.drawPath(seg, p);
            if (e < 1) { seg.reset(); pr.getSegment(len * Math.max(0, e - 0.12f), len * e, seg, true); stroke(4, 0xFFFFCCBF); c.drawPath(seg, p); if (pr.getPosTan(len * e, at, tn)) { for (int i = 4; i > 0; i--) { fill(0x22FFB0A0); c.drawCircle(at[0], at[1], 6 + i * 6, p); } fill(0xFFFFFFFF); c.drawCircle(at[0], at[1], 6, p); } }
        }
        c.restore();
    }
    /** El contorno de la consola (Nx.Console), empezando por la derecha. */
    private void contour() {
        float x0 = Nx.DCX, y0 = H - Nx.CONSOLE_VH + Nx.DCY, R = Nx.DR + 9, f = 20, yl = H - Nx.CONSOLE_VH + Nx.CONSOLE_TOP, dy = yl - f - y0, dx = (float) Math.sqrt((R + f) * (R + f) - dy * dy), fx = x0 + dx, fy = yl - f, ti = (float) Math.toDegrees(Math.atan2(dy, dx)); RectF r = new RectF(fx - f, fy - f, fx + f, fy + f);
        rim.moveTo(W + 6, yl); rim.lineTo(fx, yl); rim.arcTo(r, 90, 90 + ti); r.set(x0 - R, y0 - R, x0 + R, y0 + R); rim.arcTo(r, ti, -(180 + ti)); pr.setPath(rim, false);
    }

    /** Lo negro entre el mapa y las piezas: se abre en círculo desde el coche. */
    static final class Cover extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final float k; private float t = -1, x, y;
        Cover(Context c, float k) { super(c); this.k = k; }
        void car(float x, float y) { this.x = x; this.y = y; }
        void at(float t) { this.t = t; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(); p.setShader(null); p.setColor(0xFF000000);
            if (t >= 2.25f) {
                float r = 1300 * (float) Math.pow(Nx.ease((t - 2.25f) / 0.8f), 1.3) * k, e = 70 * k; if (r > e) p.setShader(new RadialGradient(x, y, r + e, new int[]{0, 0, 0xFF000000}, new float[]{0, (r - e) / (r + e), 1}, Shader.TileMode.CLAMP));
            }
            c.drawRect(0, 0, w, h, p);
        }
        @Override public boolean onTouchEvent(MotionEvent e) { return false; }
    }
}
