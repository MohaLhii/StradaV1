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
 * LAHLAHI’s Track: animación de encendido. Se enciende un medio reloj, la flecha del logo sube como una aguja y aparece el nombre;
 * después la esfera baja a su sitio en la pantalla, la flecha vuela al mapa y una luz recorre la barra. Todo dibujado aquí, sin vídeo.
 * Un toque la salta.
 */
final class V1Intro extends View {
    static final String[] SND = {"original", "toques", "gota", "respiro", "cuenco", "nada"};
    static final String[] SND_N = {"Original, sin zumbido", "Tres toques suaves", "Gota de agua", "Respiración", "Cuenco de metal", "Sin sonido"};
    static final float LINE = 1.95f, END = 4.4f;

    private final float k; private final Runnable skip; private float t = -1, W, H, cx, cy;   // (cx, cy): dónde está el coche en el mapa
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path a = new Path(), seg = new Path(), rim = new Path(); private final PathMeasure pr = new PathMeasure(rim, false);
    private final RectF box = new RectF(); private final float[] at = new float[2], tn = new float[2]; private static final String NAME = "LAHLAHI's TRACK"; private static Typeface mark; private MediaPlayer mp;
    V1Intro(Context c, float k, Runnable skip) {
        super(c); this.k = k; this.skip = skip; p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND);
        a.moveTo(0, -14); a.lineTo(10, 11); a.lineTo(0, 5); a.lineTo(-10, 11); a.close();   // la flecha del logo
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
        // el logo se dibuja en sus propias unidades (z por unidad), con el centro de la esfera en (0, 38)
        final float z = 0.74f, ox = W / 2, oy = 265, R = 205; float mv = smooth((t - 1.95f) / 0.55f), out = smooth((t - 1.95f) / 0.3f), gone = 1 - smooth((t - 2.45f) / 0.15f), arc = smooth((t - 0.18f) / 0.70f) * 180;
        if (arc > 0 && gone > 0) {   // la esfera: se enciende de izquierda a derecha y luego baja a su sitio en la pantalla
            float q = z + ((Nx.DR - 3) / R - z) * mv, x = ox + (Nx.DCX - ox) * mv, y = oy + 38 * z + (H - Nx.CONSOLE_VH + Nx.DCY - oy - 38 * z) * mv;
            c.save(); c.translate(x, y); c.scale(q, q); box.set(-R, -R, R, R);
            for (int i = 3; i >= 0; i--) {   // de fuera a dentro: resplandor y trazo
                float w = 13.3f + i * 9, al = (i == 0 ? 1 : 0.07f) * gone; stroke(w, Nx.alpha(0xFFFFFFFF, al)); c.drawArc(box, 180, Math.min(112, arc), false, p);
                if (arc > 120) { stroke(w, Nx.alpha(Nx.RED, al * (i == 0 ? 1 : 1.6f))); c.drawArc(box, 300, arc - 120, false, p); }
            }
            for (int i = 1; i < 12; i++) {
                float e = smooth((arc - 15 * i) / 14), g = 180 + 15 * i; boolean b = i % 2 == 0; if (e <= 0) continue;
                stroke(R * (b ? 0.035f : 0.02f), Nx.alpha(g >= 300 ? Nx.RED : 0xFFFFFFFF, gone)); c.save(); c.rotate(g + 90); c.drawLine(0, -R * 0.88f, 0, -R * (0.88f - (b ? 0.14f : 0.08f) * e), p); c.restore();
            }
            if (arc < 180) { double g = Math.toRadians(180 + arc); float X = (float) Math.cos(g) * R, Y = (float) Math.sin(g) * R; for (int i = 3; i > 0; i--) { fill(0x2EFF8A7A); c.drawCircle(X, Y, 10 + i * 6, p); } fill(0xFFFFFFFF); c.drawCircle(X, Y, 10, p); }
            c.restore();
        }
        float seen = smooth((t - 0.35f) / 0.15f) * (1 - smooth((t - 2.62f) / 0.2f));
        if (seen > 0) {   // la aguja es la flecha del mapa: sube, se pasa un poco, se asienta y vuela a donde está el coche
            float u = Math.max(0, Math.min(1, (t - 0.42f) / 0.70f)), g = u < 1 ? 186 + 114 * smooth(u) : 300 + 7 * (float) (Math.exp(-(t - 1.12f) * 7) * Math.sin((t - 1.12f) * 26)), fl = smooth((t - 1.95f) / 0.6f); double e = Math.toRadians(g);
            float x = ox + (float) Math.cos(e) * R * 0.4f * z, y = oy + (38 + (float) Math.sin(e) * R * 0.4f) * z, q = R * 0.0205f * z; x += (cx - x) * fl; y += (cy - y) * fl; q += (1.12f - q) * fl;
            c.save(); c.translate(x, y); c.rotate((g + 90 - 360) * (1 - fl)); c.scale(q, q);
            for (int i = 3; i > 0; i--) { stroke(2 + i * 1.8f, Nx.alpha(0xFFFF3324, 0.09f * seen * (1 - fl))); c.drawPath(a, p); }
            fill(0xFFFFFFFF); p.setShader(new LinearGradient(0, -14, 0, 11, Nx.alpha(0xFFFF6048, seen), Nx.alpha(0xFFD9140D, seen), Shader.TileMode.CLAMP)); c.drawPath(a, p); stroke(2, Nx.alpha(0xFFFFFFFF, seen)); c.drawPath(a, p); c.restore();
        }
        float wp = smooth((t - 1.0f) / 0.55f);
        if (wp > 0 && out < 1) {   // el nombre, con las letras del logo, una a una
            float size = 40, gap = size * 0.10f, tot = -gap; Paint q = Nx.T; q.setTypeface(mark); q.setTextSize(size); q.setTextAlign(Paint.Align.LEFT); for (int i = 0; i < NAME.length(); i++) tot += q.measureText(NAME, i, i + 1) + gap;
            float X = W / 2 - tot / 2; for (int i = 0; i < NAME.length(); i++) {
                float al = Math.max(0, Math.min(1, wp * (NAME.length() + 3) / 3f - i / 3f)); q.setTypeface(mark); q.setTextSize(size); q.setFakeBoldText(i < 9); q.setColor(Nx.alpha(i < 9 ? 0xFFFF3324 : 0xFFFFFFFF, al * (1 - out))); c.drawText(NAME, i, i + 1, X, oy + 38 * z + 66 + 10 * (1 - al), q); X += q.measureText(NAME, i, i + 1) + gap;
            } q.setFakeBoldText(false);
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
