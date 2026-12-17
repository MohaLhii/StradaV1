#!/usr/bin/env python3
"""StradaV1: baja los radares anunciados de España (feed abierto de Radares Anunciados, ODbL 1.0, datos de la DGT,
SCT, Navarra, País Vasco, ayuntamientos y OpenStreetMap) y los deja en app/src/main/assets/v1/radares.csv para
usarlos sin internet. Si la descarga falla, la compilación sigue (el APK queda sin la lista o con la anterior)."""
import json, math, os, sys, urllib.request

URL = "https://geiserx.github.io/radares-anunciados-ha/feed.geojson"
OUT = os.path.join("app", "src", "main", "assets", "v1", "radares.csv")
KINDS = {"fixed": "F", "section": "S", "trailer": "T", "mobile_announced": "M", "mobile_stretch": "M",
         "mobile_recurring": "M", "stretch": "S"}

def bearing(a, b):
    la1, lo1, la2, lo2 = map(math.radians, (a[1], a[0], b[1], b[0]))
    y = math.sin(lo2 - lo1) * math.cos(la2)
    x = math.cos(la1) * math.sin(la2) - math.sin(la1) * math.cos(la2) * math.cos(lo2 - lo1)
    return int(round(math.degrees(math.atan2(y, x)))) % 360

def main():
    try:
        req = urllib.request.Request(URL, headers={"User-Agent": "StradaV1-build"})
        data = json.load(urllib.request.urlopen(req, timeout=60))
    except Exception as e:
        print("radares: no se pudo bajar el feed:", e)
        return 0
    rows = []
    for f in data.get("features", []):
        p = f.get("properties") or {}
        if p.get("active") is False:
            continue
        k = KINDS.get(p.get("kind"))
        if not k:
            continue
        g = f.get("geometry") or {}
        sp = p.get("maxspeed") or 0
        try:
            sp = int(sp)
        except Exception:
            sp = 0
        b = p.get("bearing")
        if b is None:
            d = p.get("direction")
            b = int(d) if isinstance(d, str) and d.isdigit() else -1
        if g.get("type") == "Point":
            lo, la = g["coordinates"][:2]
            rows.append((la, lo, k, sp, int(b)))
        elif g.get("type") == "LineString" and len(g.get("coordinates", [])) >= 2:
            c = g["coordinates"]
            rows.append((c[0][1], c[0][0], k, sp, bearing(c[0], c[1])))   # el inicio del tramo, en su sentido
    if not rows:
        print("radares: feed vacío")
        return 0
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w") as fo:
        for la, lo, k, sp, b in rows:
            fo.write("%.5f,%.5f,%s,%d,%d\n" % (la, lo, k, sp, b))
    print("radares:", len(rows), "puntos en", OUT)
    return 0

if __name__ == "__main__":
    sys.exit(main())
