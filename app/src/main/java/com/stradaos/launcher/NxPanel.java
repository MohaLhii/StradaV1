package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Pieza de la carrocería del diseño «Salpicadero» con otras vistas dentro (sustituye al vidrio de Cristal.Glass). */
final class NxPanel extends Cristal.Glass {
    static final int FREE = 0, TOP_RIGHT = 1, TOP = 2;
    private final int at;
    private final float k, q;
    private final Nx.Body body;
    private final Path shape = new Path(), rim = new Path();
    private int fw, fh;

    NxPanel(Context c, float s, float radius, boolean light, int at) {
        super(c, s, radius, light, 0, null);
        this.at = at; k = s; q = Math.min(radius, 24);
        body = new Nx.Body(light);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth() / k, h = getHeight() / k;
        if (w <= 0 || h <= 0) return;
        if (fw != getWidth() || fh != getHeight()) {
            fw = getWidth(); fh = getHeight();
            shape.reset(); rim.reset();
            for (Path a : new Path[]{shape, rim}) {
                if (at == FREE) { float r = Math.min(q, Math.min(w, h) / 2); a.addRoundRect(new RectF(0, 0, w, h), r, r, Path.Direction.CW); }
                else if (at == TOP) { a.moveTo(-4, -4); a.lineTo(-4, h - q); a.quadTo(0, h, q, h); a.lineTo(w - q, h); a.quadTo(w, h, w + 4, h - q); a.lineTo(w + 4, -4); }
                else { a.moveTo(0, -4); a.lineTo(0, h - q); a.quadTo(0, h, q, h); a.lineTo(w + 4, h); }
            }
            if (at == TOP_RIGHT) { shape.lineTo(w + 4, -4); shape.close(); }
            else if (at == TOP) shape.close();
        }
        if (Az.on && at != FREE) {   // «Azulejo»: una pieza suelta sobre su mortero
            c.save(); c.scale(k, k);
            float m = at == TOP ? 6 : 4;
            Az.pad(c, m, m, w - 2 * m, h - m - 2, light); Az.tile(c, m + 2, m + 2, w - 2 * m - 4, h - m - 6, 1, light, 1);
            c.restore(); return;
        }
        c.save();
        c.scale(k, k);
        body.shadow(c, rim);
        body.draw(c, shape, 0, h);
        body.edge(c, rim);
        c.restore();
    }

    /** Fondo de las pantallas completas (Ajustes, Apps, Música). */
    static final class Sheet extends Drawable {
        private final float k; private final Nx.Body body; private final Path p = new Path();
        Sheet(float k, boolean light) { this.k = k; body = new Nx.Body(light); }
        @Override public void draw(Canvas c) {
            c.save(); c.translate(getBounds().left, getBounds().top); c.scale(k, k);
            Nx.sheet(c, body, p, getBounds().width() / k, getBounds().height() / k);
            c.restore();
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }
}
