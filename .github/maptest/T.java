package com.stradaos.launcher;
import java.io.File;
/** Prueba del lector de mapas con un mapa real: abre el .map y dibuja las teselas alrededor de un punto. */
public class T {
    public static void main(String[] a) throws Exception {
        OfflineMap m = OfflineMap.open(new File(a[0]));
        System.out.println("open ok " + m.minLat + "," + m.minLon + " .. " + m.maxLat + "," + m.maxLon);
        double[][] pts = {{40.0663, -0.2004}, {39.9437, -0.1066}, {39.9864, -0.0513}};   // l'Alcora, Vila-real, Castelló
        int ok = 0, err = 0, places = 0;
        for (double[] p : pts) for (int z = 10; z <= 18; z++) {
            long cx = OfflineMap.tileX(p[1], z), cy = OfflineMap.tileY(p[0], z);
            for (long x = cx - 1; x <= cx + 1; x++) for (long y = cy - 1; y <= cy + 1; y++) {
                try { OfflineMap.RenderResult r = m.renderWithLabels(z, (int) x, (int) y, 256, true, 0, 0); ok++; if (r != null && r.labels != null && r.labels.places != null) places += r.labels.places.length; }
                catch (Throwable e) { err++; if (err < 6) { System.out.println("z" + z + " " + x + "," + y); e.printStackTrace(System.out); } }
            }
        }
        System.out.println("tiles ok=" + ok + " err=" + err + " places=" + places);
        if (err > 0) System.exit(1);
    }
}
