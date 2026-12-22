package com.ts.can.carinfo;
import android.app.Service; import android.content.Intent; import android.os.*;
/** Imita al coche de verdad en lo que falla: contesta, pero con el consumo y las distancias a cero. */
public class CarInfoService extends Service {
    public IBinder onBind(Intent i) { return new Binder() { protected boolean onTransact(int c, Parcel d, Parcel r, int f) throws RemoteException {
        if (c != 6) return super.onTransact(c, d, r, f);
        d.enforceInterface("com.ts.can.carinfo.ICarInfoService"); r.writeNoException(); int[] v = new int[82]; v[0] = 1; r.writeIntArray(v); return true; } }; }
}
