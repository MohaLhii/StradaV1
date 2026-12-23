package com.ts.can.carinfo;
import android.app.Service; import android.content.Intent; import android.os.*; import java.io.*; import java.nio.*;
/** Imita al coche de verdad en lo que falla: contesta, pero con el consumo y las distancias a cero. */
public class CarInfoService extends Service {
    // ZLink simulado: reparte lo que suena en el puerto 1555, con el mismo formato de tramas
    static byte[] n(long v, int z) { byte[] b = new byte[z]; for (int i = z - 1; i >= 0; i--) { b[i] = (byte) v; v >>>= 8; } return b; }
    static byte[] f(int id, byte[]... vs) { int l = 0; for (byte[] v : vs) l += v.length; ByteBuffer b = ByteBuffer.allocate(4 + l).putShort((short) (4 + l)).putShort((short) id); for (byte[] v : vs) b.put(v); return b.array(); }
    static byte[] t(int id, String s) throws IOException { return f(id, (s + "\0").getBytes("UTF-8")); }
    static void frame(OutputStream o, int type, byte[]... ps) throws IOException { int l = 0; for (byte[] p : ps) l += p.length; ByteBuffer b = ByteBuffer.allocate(8 + l).order(ByteOrder.LITTLE_ENDIAN).putInt(type).putInt(l); for (byte[] p : ps) b.put(p); o.write(b.array()); o.flush(); }
    static boolean on;
    public void onCreate() { super.onCreate(); if (on) return; on = true; new Thread() { public void run() { try { java.net.ServerSocket ss = new java.net.ServerSocket(1555); while (true) { final java.net.Socket k = ss.accept(); new Thread() { public void run() { try { serve(k.getOutputStream()); } catch (Exception e) { } } }.start(); } } catch (Exception e) { } } }.start(); }
    static void serve(OutputStream o) throws Exception {
        String[][] q = {{"Camino de la playa", "Grupo de prueba"}, {"Episodio 12: todo lo que nunca te contaron sobre las carreteras", "Podcast de prueba"}};
        for (int i = 0; ; i++) {
            String[] z = q[i % 2]; long d = i % 2 == 0 ? 214000 : 3125000;
            frame(o, 10, f(0, f(0, n(77 + i, 8)), t(1, z[0]), f(4, n(d, 4)), t(12, z[1])), f(1, f(0, n(1, 1)), f(1, n(d / 3, 4))));
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(300, 300, android.graphics.Bitmap.Config.ARGB_8888); android.graphics.Canvas c = new android.graphics.Canvas(b); c.drawColor(i % 2 == 0 ? 0xFF1C9E77 : 0xFFB4436C); android.graphics.Paint p = new android.graphics.Paint(1); p.setColor(0xFFFFE0A3); c.drawCircle(150, 150, 90, p); p.setColor(0xFF20304A); c.drawCircle(150, 150, 26, p);
            ByteArrayOutputStream j = new ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, j); frame(o, 11, f(0, j.toByteArray()));
            Thread.sleep(40000);
        }
    }
    public IBinder onBind(Intent i) { return new Binder() { protected boolean onTransact(int c, Parcel d, Parcel r, int f) throws RemoteException {
        if (c != 6) return super.onTransact(c, d, r, f);
        d.enforceInterface("com.ts.can.carinfo.ICarInfoService"); r.writeNoException(); int[] v = new int[82]; v[0] = 1; r.writeIntArray(v); return true; } }; }
}
