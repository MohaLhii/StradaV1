package com.stradaos.launcher;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/**
 * LAHLAHI’s Track: destinos de España sin internet (comercios, calles con sus portales y pueblos), de la base que se prepara
 * cada mes con Overture Maps (.github/datos). Aguanta lo que el dictado oye mal: compara cómo suena, no cómo se escribe.
 */
final class V1Dest {
    private V1Dest() { }
    static final String FILE = "destinos.db";
    private static final HashSet<String> SMALL = set("de la el del los las y i l d en a les els dels al");
    private static final HashSet<String> TYPES = set("calle carrer cl c cr avenida avinguda av avda avd plaza placa pl pza paseo passeig ps pg camino cami cmno carretera ctra crta travesia trav tr urbanizacion urb poligono pol partida ronda rambla via");
    private static HashSet<String> set(String s) { return new HashSet<String>(Arrays.asList(s.split(" "))); }

    private static SQLiteDatabase db;
    static String date = "";
    private static File file(Context c) { return new File(MapDownload.folder(c), FILE); }
    static boolean has(Context c) { return file(c).length() > 1000000; }
    static synchronized SQLiteDatabase open(Context c) {
        if (db != null && db.isOpen()) return db;
        if (!has(c)) return null;
        try {
            db = SQLiteDatabase.openDatabase(file(c).getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS);
            Cursor q = db.rawQuery("SELECT v FROM info WHERE k='fecha'", null); if (q.moveToFirst()) date = q.getString(0); q.close();
        } catch (Throwable e) { db = null; }
        return db;
    }
    static synchronized void close() { if (db != null) try { db.close(); } catch (Throwable ignored) { } db = null; date = ""; }

    // ── texto (las mismas reglas que destinos.py) ──
    static String norm(String t) {
        t = Normalizer.normalize(t.toLowerCase(Locale.ROOT).replace("·", ""), Normalizer.Form.NFD);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (Character.getType(ch) == Character.NON_SPACING_MARK) continue;
            if (ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9') b.append(ch); else if (b.length() > 0 && b.charAt(b.length() - 1) != ' ') b.append(' ');
        }
        return b.toString().trim();
    }
    static String fon(String w) {
        w = w.replace("ph", "f").replace("ny", "n").replace("ll", "y").replace("tx", "x").replace("ch", "x").replace("tz", "s").replace("qu", "k").replace("ck", "k");
        w = w.replaceAll("c(?=[ei])", "s").replaceAll("g(?=[ei])", "j").replaceAll("gu(?=[ei])", "g");
        w = w.replace('c', 'k').replace('q', 'k').replace('z', 's').replace('v', 'b').replace('w', 'b').replace("h", "").replace('y', 'i');
        return w.replaceAll("(.)\\1+", "$1");
    }

    /** Lo que se busca, ya limpio: «Llévame a la calle Joan Fuster número dos de Alcora» → joan fuster alcora, 2, calle. */
    static final class Query { String text; List<String> words = new ArrayList<String>(); int num = -1; boolean street; }
    private static final String[] LEAD = {"llevame a", "llevame al", "llevame hasta", "quiero ir a", "quiero ir al", "vamos a", "vamos al", "ir a", "ir al", "navega a", "navega hasta", "navegar a", "buscame", "busca", "buscar", "encuentra", "pon rumbo a", "como llegar a", "destino", "a", "al"};
    private static final HashMap<String, Integer> NUM = new HashMap<String, Integer>();
    static {
        String[] u = "cero uno dos tres cuatro cinco seis siete ocho nueve diez once doce trece catorce quince dieciseis diecisiete dieciocho diecinueve veinte veintiuno veintidos veintitres veinticuatro veinticinco veintiseis veintisiete veintiocho veintinueve treinta".split(" ");
        for (int i = 0; i < u.length; i++) NUM.put(u[i], i);
        String[] d = "cuarenta cincuenta sesenta setenta ochenta noventa".split(" "); for (int i = 0; i < d.length; i++) NUM.put(d[i], 40 + 10 * i);
        NUM.put("cien", 100); NUM.put("ciento", 100); NUM.put("doscientos", 200); NUM.put("trescientos", 300);
    }
    static Query parse(String raw) {
        Query q = new Query(); String t = norm(raw).replaceAll("\\bvilla (r?real)\\b", "villarreal").replaceAll("\\bvilla (franca|fames|nueva|vieja|lonso)", "villa$1"); boolean cut = true;   // el dictado parte los nombres
        while (cut) { cut = false; for (String l : LEAD) if (t.startsWith(l + " ") && t.length() > l.length() + 2) { t = t.substring(l.length() + 1); cut = true; break; } }
        q.text = t;
        String[] w = t.split(" "); List<String> k = new ArrayList<String>();
        for (int i = 0; i < w.length; i++) {
            if (w[i].equals("numero") || w[i].equals("num") || w[i].equals("n")) continue;
            if (i > 0 && w[i].matches("\\d{1,4}")) { q.num = Integer.parseInt(w[i]); continue; }
            if (i > 0 && NUM.containsKey(w[i]) && q.num < 0) {   // «quince», «treinta y dos»
                int n = NUM.get(w[i]); int j = i;
                while (j + 1 < w.length) { if (w[j + 1].equals("y") && j + 2 < w.length && NUM.containsKey(w[j + 2]) && NUM.get(w[j + 2]) < 10) { n += NUM.get(w[j + 2]); j += 2; } else if (n >= 100 && NUM.containsKey(w[j + 1])) { n += NUM.get(w[j + 1]); j++; } else break; }
                q.num = n; k.add("#"); i = j; continue;
            }
            if (TYPES.contains(w[i]) && w[i].length() > 1) { q.street = true; k.add("~" + w[i]); continue; }
            k.add(w[i]);
        }
        // «calle dos de mayo»: si al quitar el número no queda nombre, el número era el nombre
        int real = 0; for (String x : k) if (!x.startsWith("~") && !x.equals("#") && !SMALL.contains(x)) real++;
        if (q.num >= 0 && !q.street && t.matches(".*\\b(dos|tres|cuatro|cinco|siete|once|quince) de [a-z]+.*")) { q.num = -1; real = 0; }
        if (real == 0) { q.words.clear(); for (String x : w) if (!SMALL.contains(x)) q.words.add(x); if (q.words.isEmpty()) q.words.addAll(Arrays.asList(w)); q.num = -1; return q; }
        for (String x : k) if (!x.startsWith("~") && !x.equals("#") && !SMALL.contains(x)) q.words.add(x);
        return q;
    }

    /** Lo menos que hay que cambiar para encontrar p dentro de t (empezando y acabando donde sea). */
    static int inside(String p, String t, int[] end) {
        int n = p.length(), m = t.length(); int[] a = new int[m + 1], b = new int[m + 1];
        for (int i = 1; i <= n; i++) {
            b[0] = i; char x = p.charAt(i - 1);
            for (int j = 1; j <= m; j++) { int s = a[j - 1] + (x == t.charAt(j - 1) ? 0 : near(x, t.charAt(j - 1)) ? 1 : 2), d = Math.min(a[j], b[j - 1]) + (vowel(x) ? 1 : 2); b[j] = Math.min(s, d); }
            int[] z = a; a = b; b = z;
        }
        int best = a[0], e = 0; for (int j = 1; j <= m; j++) if (a[j] < best) { best = a[j]; e = j; }
        if (end != null) end[0] = e;
        return best;   // en medios errores
    }
    private static boolean vowel(char c) { return "aeiou".indexOf(c) >= 0; }
    private static boolean near(char a, char b) {
        if (vowel(a) && vowel(b)) return true;
        for (String g : new String[]{"bpf", "dt", "kgj", "sx", "mn", "rl", "iy"}) if (g.indexOf(a) >= 0 && g.indexOf(b) >= 0) return true;
        return false;
    }
    static String join(List<String> w) { StringBuilder b = new StringBuilder(); for (String x : w) b.append(fon(x)); return b.toString(); }

    static final class Hit { long id; int k, w, lo; String name, cat, loc, addr; double lat, lon, km, score; boolean fuzzy; }

    /** Puntuación por sonido 0…1 del nombre p (ya en sonidos, con espacios) dentro de la petición q (sonidos, todo junto). */
    static double sound(String p, String q) {
        String j = p.replace(" ", ""); if (j.length() < 3) return 0;
        // el nombre entero dentro de lo dicho, o lo dicho dentro del nombre (nombres largos que nadie dice enteros)
        double a = 1 - inside(j, q, null) / (2.0 * j.length()), b = 1 - inside(q, j, null) / (2.0 * q.length());
        double cov = Math.min(1, j.length() / (double) q.length());
        return Math.max(a * (0.62 + 0.38 * cov), b * (0.75 + 0.25 * Math.min(1, q.length() / (double) j.length())));
    }

    private static final String COLS = "d.id,d.k,d.n,cat.n,loc.n,d.a,d.y,d.x,d.w,d.lo,d.p";
    private static final String FROM = " JOIN d ON d.id=f.docid LEFT JOIN loc ON loc.id=d.lo LEFT JOIN cat ON cat.id=d.c ";
    private static Hit read(Cursor c, double lat, double lon) {
        Hit h = new Hit(); h.id = c.getLong(0); h.k = c.getInt(1); h.name = c.getString(2); h.cat = c.getString(3); h.loc = c.getString(4); h.addr = c.getString(5);
        h.lat = c.getInt(6) / 1e5; h.lon = c.getInt(7) / 1e5; h.w = c.getInt(8); h.lo = c.getInt(9); h.km = Double.isNaN(lat) ? 0 : OfflineMap.distM(lat, lon, h.lat, h.lon) / 1000; return h;
    }

    /** Lo que se puede pedir por su clase («la gasolinera», «una farmacia»), con el nombre que lleva en la base. */
    private static final HashMap<String, String> KINDS = new HashMap<String, String>();
    static { for (String x : "gasolinera:Gasolinera;gasolineras:Gasolinera;farmacia:Farmacia;supermercado:Supermercado;super:Supermercado;taller:Taller;hospital:Hospital;parking:Aparcamiento;aparcamiento:Aparcamiento;restaurante:Restaurante;bar:Bar;cafeteria:Cafetería;hotel:Hotel;cajero:Cajero;banco:Banco;mezquita:Mezquita;iglesia:Iglesia;playa:Playa;panaderia:Panadería;ferreteria:Ferretería;peluqueria:Peluquería;barberia:Barbería;gimnasio:Gimnasio;lavadero:Lavado de coches;neumaticos:Neumáticos;recambios:Recambios;correos:Correos;policia:Policía;parque:Parque;museo:Museo;cine:Cine;dentista:Dentista;veterinario:Veterinario;colegio:Colegio;camping:Camping;pizzeria:Pizzería;hamburgueseria:Hamburguesería;kebab:Kebab;concesionario:Concesionario;electrolinera:Punto de recarga;cargador:Punto de recarga;piscina:Piscina;biblioteca:Biblioteca;ayuntamiento:Ayuntamiento;aeropuerto:Aeropuerto".split(";")) KINDS.put(x.split(":")[0], x.split(":")[1]); }

    static ArrayList<Hit> search(Context ctx, String raw, double lat, double lon, int limit) {
        ArrayList<Hit> out = new ArrayList<Hit>(); SQLiteDatabase q = open(ctx); if (q == null) return out;
        Query z = parse(raw); if (z.words.isEmpty()) return out;
        boolean here = !Double.isNaN(lat) && !Double.isNaN(lon);
        HashMap<Long, Hit> all = new HashMap<Long, Hit>(); long t0 = System.currentTimeMillis();
        String kind = z.street ? null : KINDS.get(z.words.get(0));
        try {
            if (kind != null && here) {
                ArrayList<String> rest = new ArrayList<String>(z.words.subList(1, z.words.size()));
                double[] at = {lat, lon}; boolean town = !rest.isEmpty() && town(q, rest, at);   // «gasolinera en Onda»
                if (rest.isEmpty() || town) kind(q, z, kind, at[0], at[1], lat, lon, all);
                else { Query y = new Query(); y.words = rest; y.text = z.text; words(q, y, lat, lon, here, all); for (Hit h : all.values()) h.score += h.cat != null && h.cat.startsWith(kind) ? 14 : -10; }
            }
            if (all.size() < 6) words(q, z, lat, lon, here, all);
            double bs = 0; boolean by = false; for (Hit h : all.values()) { bs = Math.max(bs, h.score); by |= h.km < 120; }
            if (here && (all.isEmpty() || !by && bs < 72)) sounds(q, z, lat, lon, all);   // lo ha oído mal: por cómo suena
        } catch (Throwable e) { if (all.isEmpty()) android.util.Log.w("LHTrack", "destinos: " + e); }
        out.addAll(all.values());
        Collections.sort(out, new Comparator<Hit>() { public int compare(Hit a, Hit b) { return Double.compare(b.score, a.score); } });
        // sin repetidos (mismo nombre a menos de 150 m) ni los que quedan muy por debajo del mejor
        ArrayList<Hit> r = new ArrayList<Hit>(); double top = out.isEmpty() ? 0 : out.get(0).score;
        for (Hit h : out) {
            if (r.size() >= limit || h.score < top - 24) break; boolean dup = false; String a = norm(h.name);
            for (Hit o : r) { double d = OfflineMap.distM(o.lat, o.lon, h.lat, h.lon); String b = norm(o.name); if (d < 150 && (b.contains(a) || a.contains(b)) || h.k == 1 && o.k == 1 && d < 900 && a.equals(b)) { dup = true; break; } }
            if (!dup) r.add(h);
        }
        if (z.num > 0) for (Hit h : r) if (h.k == 1) number(q, h, z.num);
        android.util.Log.i("LHTrack", "destinos: " + raw + " → " + r.size() + " en " + (System.currentTimeMillis() - t0) + " ms");
        return r;
    }

    private static long edge(SQLiteDatabase q, double la, boolean top) { Cursor c = q.rawQuery("SELECT id FROM d WHERE cell>=" + (long) ((la + 90) / .05) * 10000 + " ORDER BY cell LIMIT 1", null); try { return c.moveToFirst() ? c.getLong(0) : top ? Long.MAX_VALUE : 0; } finally { c.close(); } }

    private static void words(SQLiteDatabase q, Query z, double lat, double lon, boolean here, HashMap<Long, Hit> all) {
        StringBuilder m = new StringBuilder(), f = new StringBuilder(); for (String w : z.words) { m.append(w).append(w.length() > 3 ? "* " : " "); f.append(f.length() > 0 ? " " : "").append(w); }
        String full = f.toString(); int near = 0;
        // el pueblo con ese nombre, antes que las calles que se llaman como él
        if (!z.street && z.num < 0) for (Object[] t : towns(q)) {
            int ok = 0; for (String n : (String[]) t[1]) ok = Math.max(ok, n.equals(full) ? 2 : same(n, full) ? 1 : 0); if (ok == 0) continue;
            double km = here ? OfflineMap.distM(lat, lon, (Double) t[2], (Double) t[3]) / 1000 : 0; if (here && km > 130 && (ok == 1 || (Integer) t[4] < 32)) continue;
            Cursor c = q.rawQuery("SELECT " + COLS + " FROM d LEFT JOIN loc ON loc.id=d.lo LEFT JOIN cat ON cat.id=d.c WHERE d.id=" + t[0], null);
            try { if (c.moveToFirst()) { Hit h = read(c, lat, lon); h.score = 100 + h.w * 0.6 - (here ? Math.min(20, h.km * 0.06) : 0); all.put(h.id, h); } } finally { c.close(); }
        }
        for (int go = here ? 0 : 1; go < 2; go++) {   // primero alrededor (unos 50 km); si hay poco, toda España
            if (go == 1 && near >= 8) break;
            String lim = go == 0 ? " AND f.docid BETWEEN " + edge(q, lat - 0.45, false) + " AND " + edge(q, lat + 0.45, true) : "";
            Cursor c = q.rawQuery("SELECT " + COLS + " FROM f" + FROM + "WHERE f MATCH ?" + lim + (go == 0 ? " AND d.x BETWEEN " + Math.round((lon - 0.6) * 1e5) + " AND " + Math.round((lon + 0.6) * 1e5) + " LIMIT 6000" : " LIMIT 3000"), new String[]{m.toString().trim()});
            try { while (c.moveToNext()) {
                if (all.containsKey(c.getLong(0))) continue;
                Hit h = read(c, lat, lon); String nn = norm(h.name), nl = h.loc != null ? norm(h.loc) : "", bare = strip(nn); int in = 0, at = 0; StringBuilder said = new StringBuilder(); for (String w : z.words) if (has(nn, w)) { in++; said.append(said.length() > 0 ? " " : "").append(w); } else if (has(nl, w)) at++;
                if (in == 0) continue;   // solo coincide el pueblo
                h.score = 60 + 25.0 * in / z.words.size() + (same(bare, full) ? 18 : bare.startsWith(full) ? 9 : 0) - Math.min(12, Math.max(0, bare.length() - full.length()) * 0.35);
                if (in < z.words.size() && nl.length() > 0) h.score += in + at == z.words.size() ? 18 + 25.0 * at / z.words.size() * 0.6 + (same(bare, said.toString()) ? 18 : 0) - (has(nn, z.words.get(0)) ? 0 : 12) : 12;   // dijo también el pueblo
                rank(h, z, here);
                if (h.k == 2 && h.w >= 12 && here && h.km < 40 && !z.street && z.num < 0 && norm2(h.name).contains(full)) h.score = 107 - h.km * 0.06;   // aldeas y masías de alrededor
                all.put(h.id, h); if (h.km < 60) near++;
            } } finally { c.close(); }
        }
    }
    private static boolean has(String name, String w) { if ((" " + name).contains(" " + w)) return true; String f = fon(w); for (String x : name.split(" ")) if (fon(x).equals(f)) return true; return "mayor".equals(w) && name.contains("major") || "san".equals(w) && name.contains("sant"); }
    private static boolean same(String a, String b) { if (a.equals(b)) return true; String x = fon(a.replace(" ", "")), y = fon(b.replace(" ", "")); return x.equals(y) || Math.min(x.length(), y.length()) > 5 && Math.abs(x.length() - y.length()) < 2 && inside(x.length() <= y.length() ? x : y, x.length() <= y.length() ? y : x, null) <= 1; }
    private static String strip(String n) { StringBuilder b = new StringBuilder(); for (String w : n.split(" ")) if (!SMALL.contains(w) && !TYPES.contains(w)) b.append(b.length() > 0 ? " " : "").append(w); return b.length() > 0 ? b.toString() : n; }
    private static void rank(Hit h, Query z, boolean here) {
        if (here) h.score -= Math.min(34, 7.5 * Math.log(1 + h.km / 2.5));
        h.score += h.w * 0.3;
        if (z.street || z.num > 0) h.score += h.k == 1 ? 14 : -4;
    }
    private static String cells(double cy, double cx, double ry) {
        double rx = ry * 1.3; StringBuilder in = new StringBuilder();
        for (double y = cy - ry; y <= cy + ry + 0.049; y += 0.05) for (double x = cx - rx; x <= cx + rx + 0.049; x += 0.05) in.append(in.length() > 0 ? "," : "").append((int) ((y + 90) / .05) * 10000 + (int) ((x + 180) / .05));
        return in.toString();
    }
    private static void kind(SQLiteDatabase q, Query z, String kind, double cy, double cx, double lat, double lon, HashMap<Long, Hit> all) {
        Cursor c = q.rawQuery("SELECT id,n FROM cat WHERE n LIKE ?", new String[]{kind + "%"}); StringBuilder in = new StringBuilder("0"); while (c.moveToNext()) in.append(',').append(c.getInt(0)); c.close();
        for (double r = 0.1; r < 0.5 && all.size() < 8; r *= 2) {
            c = q.rawQuery("SELECT " + COLS + " FROM d LEFT JOIN loc ON loc.id=d.lo LEFT JOIN cat ON cat.id=d.c WHERE d.cell IN(" + cells(cy, cx, r) + ") AND d.c IN(" + in + ") AND d.w>=7", null);
            while (c.moveToNext()) { Hit h = read(c, lat, lon); double d = OfflineMap.distM(cy, cx, h.lat, h.lon) / 1000; h.score = 120 - Math.min(24, d); String nn = norm(h.name); for (String w : z.words) if (z.words.size() > 1 && has(nn, w)) h.score += 8; all.put(h.id, h); } c.close();
        }
    }

    /** Los pueblos y ciudades (7.000), en memoria: {id, nombres[], lat, lon, peso}. */
    private static ArrayList<Object[]> towns; private static SQLiteDatabase townsOf;
    private static synchronized List<Object[]> towns(SQLiteDatabase q) {
        if (towns != null && townsOf == q) return towns;
        ArrayList<Object[]> r = new ArrayList<Object[]>(7200); long last = -1; int n;
        do {   // por tandas: así cada una cabe de una vez en la ventana del cursor
            n = 0; Cursor c = q.rawQuery("SELECT id,n,y,x,w FROM town WHERE id>" + last + " ORDER BY id LIMIT 2500", null);
            try { while (c.moveToNext()) { n++; last = c.getLong(0); r.add(new Object[]{last, norm2(c.getString(1)).toArray(new String[0]), c.getInt(2) / 1e5, c.getInt(3) / 1e5, c.getInt(4)}); } } finally { c.close(); }
        } while (n == 2500);
        towns = r; townsOf = q; return r;
    }
    /** ¿Las palabras son el nombre de un pueblo? Deja en at dónde está. */
    private static boolean town(SQLiteDatabase q, List<String> w, double[] at) {
        StringBuilder f = new StringBuilder(); for (String x : w) f.append(f.length() > 0 ? " " : "").append(x);
        double best = -1e9, y = 0, x = 0;
        for (Object[] t : towns(q)) for (String n : (String[]) t[1]) if (same(n, f.toString())) { double la = (Double) t[2], lo = (Double) t[3], s = (Integer) t[4] * 4 - OfflineMap.distM(at[0], at[1], la, lo) / 1000; if (s > best) { best = s; y = la; x = lo; } }
        if (best < -1e8) return false; at[0] = y; at[1] = x; return true;
    }
    /** Las formas en que se dice un pueblo: «Castelló de la Plana» → castello plana, castello. */
    private static List<String> norm2(String n) {
        List<String> r = new ArrayList<String>(); for (String p : n.split("/")) { r.add(strip(norm(p))); int d = norm(p).indexOf(" de "); if (d > 5) r.add(strip(norm(p).substring(0, d))); } return r;
    }

    private static void sounds(SQLiteDatabase q, Query z, double lat, double lon, HashMap<Long, Hit> all) {
        String said = join(z.words); if (said.length() < 4) return;
        double cy = lat, cx = lon; String rest = said; boolean town = false;
        // ¿ha dicho un pueblo? El que mejor suene al final de la frase: cuanto más largo, grande y cercano, mejor
        double bt = 0.90;
        for (Object[] o : towns(q)) if (Math.abs((Double) o[2] - lat) < 1.6 && Math.abs((Double) o[3] - lon) < 2) for (String n : (String[]) o[1]) {
            StringBuilder b = new StringBuilder(); for (String w : n.split(" ")) b.append(fon(w));
            String t = b.toString(); if (t.length() < 4 || t.length() + 3 > said.length()) continue;
            int[] e = new int[1]; double s = 1 - inside(t, said, e) / (2.0 * t.length()); if (s < 0.8) continue;
            double la = (Double) o[2], lo = (Double) o[3]; s += Math.min(10, t.length()) * 0.012 - (said.length() - e[0]) * 0.04 - OfflineMap.distM(lat, lon, la, lo) / 1000 * 0.0009 + (Integer) o[4] * 0.002;
            if (s > bt) { bt = s; town = true; cy = la; cx = lo; rest = said.substring(0, Math.max(0, e[0] - t.length())); }
        }
        double best = 0;
        if (town && rest.length() >= 3) best = around(q, z, rest, cy, cx, 0.09, lat, lon, all, 6, cy, cx);
        if (best < 0.8) around(q, z, town && rest.length() >= 4 ? rest : said, lat, lon, 0.22, lat, lon, all, town ? -4 : 0, town ? cy : lat, town ? cx : lon);
    }
    private static double around(SQLiteDatabase q, Query z, String said, double cy, double cx, double r, double lat, double lon, HashMap<Long, Hit> all, double plus, double ty, double tx) {
        Cursor c = q.rawQuery("SELECT id,p FROM d WHERE cell IN(" + cells(cy, cx, r) + ")", null);
        ArrayList<double[]> best = new ArrayList<double[]>();
        while (c.moveToNext()) { double s = sound(c.getString(1), said); if (s > 0.64) best.add(new double[]{c.getLong(0), s}); }
        c.close();
        Collections.sort(best, new Comparator<double[]>() { public int compare(double[] a, double[] b) { return Double.compare(b[1], a[1]); } });
        for (int i = 0; i < Math.min(60, best.size()); i++) {
            long id = (long) best.get(i)[0]; if (all.containsKey(id)) continue;
            c = q.rawQuery("SELECT " + COLS + " FROM d LEFT JOIN loc ON loc.id=d.lo LEFT JOIN cat ON cat.id=d.c WHERE d.id=" + id, null);
            if (c.moveToFirst()) { Hit h = read(c, lat, lon); h.fuzzy = true; h.score = 160 * best.get(i)[1] - 70 + plus; double km = h.km; h.km = OfflineMap.distM(ty, tx, h.lat, h.lon) / 1000; rank(h, z, true); h.km = km; all.put(id, h); }
            c.close();
        }
        return best.isEmpty() ? 0 : best.get(0)[1];
    }
    private static String i5(double v) { return String.valueOf(Math.round(v * 1e5)); }

    /** Pone el punto en el portal pedido o en el más cercano que haya. */
    private static void number(SQLiteDatabase q, Hit h, int num) {
        Cursor c = q.rawQuery("SELECT b FROM num WHERE id=" + h.id, null);
        try {
            if (!c.moveToFirst()) return;
            byte[] b = c.getBlob(0); int[] p = {0}; long n = 0, y = Math.round(h.lat * 1e5), x = Math.round(h.lon * 1e5), bn = -1, by = 0, bx = 0;
            while (p[0] < b.length) { n += vi(b, p); y += vi(b, p); x += vi(b, p); if (n > 0 && (bn < 0 || Math.abs(n - num) + (((n ^ num) & 1) != 0 ? 3 : 0) < Math.abs(bn - num) + (((bn ^ num) & 1) != 0 ? 3 : 0))) { bn = n; by = y; bx = x; } }
            if (bn > 0 && Math.abs(bn - num) <= 12) { h.lat = by / 1e5; h.lon = bx / 1e5; h.name += ", " + bn; }
        } catch (Throwable ignored) { } finally { c.close(); }
    }
    static long vi(byte[] b, int[] p) { long v = 0; int s = 0; while (true) { int x = b[p[0]++]; v |= (long) (x & 127) << s; if (x >= 0) break; s += 7; } return (v >>> 1) ^ -(v & 1); }

    static List<Nav.Place> places(Context c, String text, double lat, double lon, int limit) {
        List<Nav.Place> r = new ArrayList<Nav.Place>();
        for (Hit h : search(c, text, lat, lon, limit)) {
            Nav.Place p = new Nav.Place(); p.name = h.name; p.lat = h.lat; p.lon = h.lon; p.offline = true;
            StringBuilder s = new StringBuilder(h.cat != null ? h.cat : ""); if (h.addr != null && h.addr.length() > 0) s.append(" · ").append(h.addr); if (h.loc != null) s.append(" · ").append(h.loc);
            p.sub = s.toString(); p.km = Double.isNaN(lat) ? -1 : h.km; r.add(p);
        }
        return r;
    }
}
