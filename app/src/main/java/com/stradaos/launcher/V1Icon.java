package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * StradaV1: iconos propios de trazo fino y redondeado (estilo de los sistemas de coche modernos), dibujados con
 * trazos: nítidos a cualquier tamaño. Diseño original; no copia iconos de ninguna marca.
 */
final class V1Icon extends View {
    static boolean has(String fn) {
        return "nav".equals(fn) || "carplay".equals(fn) || "aa".equals(fn) || "obd".equals(fn) || "carset".equals(fn)
            || "nav_home".equals(fn) || "nav_work".equals(fn) || "apps".equals(fn) || "settings".equals(fn)
            || "music".equals(fn) || "phone".equals(fn) || "bt".equals(fn) || "cam".equals(fn) || "radio".equals(fn)
            || fn.startsWith("m_") || "sun".equals(fn) || "moon".equals(fn) || "daynight".equals(fn);
    }

    private String fn;

    void setFn(String f) { if (!f.equals(fn)) { fn = f; invalidate(); } }
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();

    V1Icon(Context c, String fn, int color) {
        super(c);
        this.fn = fn;
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), sz = Math.min(w, h);
        c.save();
        c.translate((w - sz) / 2, (h - sz) / 2);
        float u = sz / 24f;   // se dibuja en una cuadrícula de 24 × 24
        c.scale(u, u);
        p.setStrokeWidth(1.7f);
        p.setStyle(Paint.Style.STROKE);
        path.reset();
        switch (fn) {
            case "nav": {   // flecha de navegación
                path.moveTo(12, 3); path.lineTo(19, 20); path.lineTo(12, 16.5f); path.lineTo(5, 20); path.close();
                c.drawPath(path, p);
                break;
            }
            case "carplay": case "aa": {   // cuadrado redondeado con el triángulo de «reproducir»
                r.set(3.5f, 3.5f, 20.5f, 20.5f); c.drawRoundRect(r, 5, 5, p);
                path.moveTo(10, 8); path.lineTo(16, 12); path.lineTo(10, 16); path.close();
                p.setStyle(Paint.Style.FILL); c.drawPath(path, p);
                break;
            }
            case "obd": {   // reloj del motor
                r.set(3.5f, 5, 20.5f, 22); c.drawArc(r, 150, 240, false, p);
                c.drawLine(12, 13.5f, 16, 9.5f, p);
                p.setStyle(Paint.Style.FILL); c.drawCircle(12, 13.5f, 1.4f, p);
                break;
            }
            case "carset": {   // coche de frente con un engranaje pequeño (ajustes del coche)
                path.moveTo(4, 15); path.lineTo(5.5f, 9.5f); path.quadTo(6, 8, 7.5f, 8); path.lineTo(16.5f, 8);
                path.quadTo(18, 8, 18.5f, 9.5f); path.lineTo(20, 15); path.lineTo(20, 18.5f); path.lineTo(4, 18.5f); path.close();
                c.drawPath(path, p);
                c.drawLine(4.5f, 12.5f, 19.5f, 12.5f, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(7.5f, 15.5f, 1.2f, p); c.drawCircle(16.5f, 15.5f, 1.2f, p);
                r.set(5, 18.5f, 8, 21); c.drawRoundRect(r, 0.8f, 0.8f, p);
                r.set(16, 18.5f, 19, 21); c.drawRoundRect(r, 0.8f, 0.8f, p);
                break;
            }
            case "nav_home": {   // casa
                path.moveTo(3.5f, 11); path.lineTo(12, 4); path.lineTo(20.5f, 11);
                c.drawPath(path, p);
                path.reset();
                path.moveTo(6, 9.5f); path.lineTo(6, 20); path.lineTo(18, 20); path.lineTo(18, 9.5f);
                c.drawPath(path, p);
                r.set(10, 14, 14, 20); c.drawRoundRect(r, 1, 1, p);
                break;
            }
            case "nav_work": {   // maletín
                r.set(3.5f, 8, 20.5f, 19.5f); c.drawRoundRect(r, 2.5f, 2.5f, p);
                path.moveTo(9, 8); path.lineTo(9, 5.5f); path.lineTo(15, 5.5f); path.lineTo(15, 8); c.drawPath(path, p);
                c.drawLine(3.5f, 13, 20.5f, 13, p);
                break;
            }
            case "apps": {   // cuadrícula de 3 × 3
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) c.drawCircle(6 + i * 6, 6 + j * 6, 1.9f, p);
                break;
            }
            case "sun": {
                p.setStyle(Paint.Style.STROKE);
                c.drawCircle(12, 12, 4.2f, p);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    c.drawLine((float) (12 + 7 * Math.cos(a)), (float) (12 + 7 * Math.sin(a)), (float) (12 + 9.6 * Math.cos(a)), (float) (12 + 9.6 * Math.sin(a)), p);
                }
                break;
            }
            case "moon": {
                p.setStyle(Paint.Style.FILL);
                path.addCircle(12, 12, 8.5f, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(16.5f, 8.5f, 7.2f, Path.Direction.CW);
                path.op(cut, Path.Op.DIFFERENCE);
                c.drawPath(path, p);
                break;
            }
            case "daynight": {   // automático: medio sol, media luna
                p.setStyle(Paint.Style.STROKE);
                c.drawCircle(12, 12, 8.5f, p);
                p.setStyle(Paint.Style.FILL);
                r.set(3.5f, 3.5f, 20.5f, 20.5f);
                c.drawArc(r, 90, 180, true, p);
                break;
            }
            case "m_play": {
                p.setStyle(Paint.Style.FILL);
                path.moveTo(7, 4.5f); path.lineTo(20, 12); path.lineTo(7, 19.5f); path.close(); c.drawPath(path, p);
                break;
            }
            case "m_pause": {
                p.setStyle(Paint.Style.FILL);
                r.set(6, 4.5f, 10, 19.5f); c.drawRoundRect(r, 1, 1, p); r.set(14, 4.5f, 18, 19.5f); c.drawRoundRect(r, 1, 1, p);
                break;
            }
            case "m_next": case "m_prev": {
                if ("m_prev".equals(fn)) { c.scale(-1, 1, 12, 12); }
                p.setStyle(Paint.Style.FILL);
                path.moveTo(4, 5); path.lineTo(15, 12); path.lineTo(4, 19); path.close(); c.drawPath(path, p);
                r.set(16, 5, 19.5f, 19); c.drawRoundRect(r, 1, 1, p);
                break;
            }
            case "m_note": {
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(8, 17.5f, 3, p); c.drawCircle(17, 15.5f, 3, p);
                r.set(9.6f, 4, 11, 17.5f); c.drawRect(r, p); r.set(18.6f, 3, 20, 15.5f); c.drawRect(r, p);
                path.moveTo(9.6f, 4); path.lineTo(20, 2); path.lineTo(20, 5.5f); path.lineTo(9.6f, 7.5f); path.close(); c.drawPath(path, p);
                break;
            }
            case "settings": {   // StradaV1: engranaje macizo de 8 dientes, con el agujero en el centro
                p.setStyle(Paint.Style.FILL);
                path.setFillType(Path.FillType.EVEN_ODD);
                double tw = Math.toRadians(13), tt = Math.toRadians(9);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    double[][] q = {{a - Math.PI / 8, 7.6}, {a - tw, 7.6}, {a - tt, 10.2}, {a + tt, 10.2}, {a + tw, 7.6}};
                    for (int j = 0; j < q.length; j++) {
                        float x = (float) (12 + q[j][1] * Math.cos(q[j][0])), y = (float) (12 + q[j][1] * Math.sin(q[j][0]));
                        if (k == 0 && j == 0) path.moveTo(x, y); else path.lineTo(x, y);
                    }
                }
                path.close();
                path.addCircle(12, 12, 3.4f, Path.Direction.CW);
                c.drawPath(path, p);
                path.setFillType(Path.FillType.WINDING);
                break;
            }
            case "music": {   // nota
                c.drawLine(9, 17, 9, 5, p); c.drawLine(9, 5, 19, 3.5f, p); c.drawLine(19, 3.5f, 19, 15.5f, p);
                c.drawCircle(6.5f, 17, 2.5f, p); c.drawCircle(16.5f, 15.5f, 2.5f, p);
                break;
            }
            case "phone": {   // móvil
                r.set(7, 3, 17, 21); c.drawRoundRect(r, 2.5f, 2.5f, p);
                c.drawLine(10.5f, 18, 13.5f, 18, p);
                break;
            }
            case "bt": {
                path.moveTo(7, 7.5f); path.lineTo(16.5f, 16); path.lineTo(12, 20); path.lineTo(12, 4); path.lineTo(16.5f, 8);
                path.lineTo(7, 16.5f);
                c.drawPath(path, p);
                break;
            }
            case "cam": {
                r.set(3, 7, 21, 19); c.drawRoundRect(r, 3, 3, p);
                path.moveTo(8.5f, 7); path.lineTo(10, 4.5f); path.lineTo(14, 4.5f); path.lineTo(15.5f, 7); c.drawPath(path, p);
                c.drawCircle(12, 13, 3.3f, p);
                break;
            }
            case "radio": {
                r.set(3, 8, 21, 20); c.drawRoundRect(r, 2.5f, 2.5f, p);
                c.drawLine(7, 8, 17, 3.5f, p);
                c.drawCircle(15.5f, 14, 2.6f, p);
                c.drawLine(6.5f, 12, 10, 12, p); c.drawLine(6.5f, 15.5f, 10, 15.5f, p);
                break;
            }
        }
        c.restore();
    }
}
