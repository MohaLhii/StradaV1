"""Base de destinos de España para LAHLAHI’s Track, a partir de Overture Maps. Uso: python3 destinos.py salida.db [comprobar]"""
import duckdb, sqlite3, sys, unicodedata, re, time, zlib, json, urllib.request
OUT = sys.argv[1]
REL = ''
for espera in (0, 30, 90):   # el catálogo a veces contesta «demasiadas peticiones»: se espera y, si sigue, vale la última conocida
    time.sleep(espera)
    try: REL = json.loads(urllib.request.urlopen('https://stac.overturemaps.org/catalog.json', timeout=60).read()).get('latest') or ''; break
    except Exception as e: print('catálogo:', e, flush=True)
if not re.match(r'^\d{4}-\d\d-\d\d\.\d+$', REL): REL = '2026-12-16.0'
print('versión', REL, flush=True)
S = f's3://overturemaps-us-west-2/release/{REL}'
d = duckdb.connect(); d.execute("INSTALL httpfs; LOAD httpfs; INSTALL spatial; LOAD spatial; SET s3_region='us-west-2'; SET preserve_insertion_order=false;")
BB = "((bbox.xmin BETWEEN -9.6 AND 4.6 AND bbox.ymin BETWEEN 35.1 AND 43.9) OR (bbox.xmin BETWEEN -18.3 AND -13.3 AND bbox.ymin BETWEEN 27.5 AND 29.5))"
T0 = time.time()
def lap(x):
    global T0; print(f'{x}: {time.time()-T0:.0f} s', flush=True); T0 = time.time()
d.execute(f"""CREATE TABLE p AS SELECT names.primary n, taxonomy.primary c, confidence q, operating_status st, addresses[1].freeform a, addresses[1].locality l, addresses[1].region r, ST_X(geometry) x, ST_Y(geometry) y
 FROM read_parquet('{S}/theme=places/type=place/*') WHERE {BB} AND addresses[1].country='ES' AND names.primary IS NOT NULL"""); lap('lugares')
d.execute(f"""CREATE TABLE a AS SELECT street s, number n, postal_city pc, address_levels al, postcode cp, ST_X(geometry) x, ST_Y(geometry) y FROM read_parquet('{S}/theme=addresses/type=address/*') WHERE country='ES' AND {BB}"""); lap('portales')
d.execute(f"""CREATE TABLE v AS SELECT names.primary n, subtype t, region r, ST_X(geometry) x, ST_Y(geometry) y, population po FROM read_parquet('{S}/theme=divisions/type=division/*') WHERE country='ES' AND names.primary IS NOT NULL"""); lap('pueblos')

# ── texto: las mismas reglas que V1Dest.java (norm y fon) ──
SMALL = set('de la el del los las y i l d en a les els dels al'.split())
def norm(t):
    t = unicodedata.normalize('NFD', t.lower().replace('·', '')); t = ''.join(c for c in t if unicodedata.category(c) != 'Mn')
    return ' '.join(re.sub(r'[^a-z0-9]+', ' ', t).split())
TYPES = set('calle carrer cl c cr avenida avinguda av avda avd plaza placa pl pza plaça paseo passeig ps pg camino cami cmno carretera ctra crta travesia trav tr urbanizacion urb poligono pol partida ronda rambla via'.split())
def core(n):
    w = [x for x in n.split() if x not in SMALL and x not in TYPES]
    return w or n.split()
F = [('ph', 'f'), ('ny', 'n'), ('ll', 'y'), ('tx', 'x'), ('ch', 'x'), ('tz', 's'), ('qu', 'k'), ('ck', 'k'), ('gue', 'ge'), ('gui', 'gi')]
def fon(w):
    for x, y in F[:8]: w = w.replace(x, y)
    w = re.sub('c(?=[ei])', 's', w); w = re.sub('g(?=[ei])', 'j', w); w = re.sub('gu(?=[ei])', 'g', w)
    w = w.translate(str.maketrans({'c': 'k', 'q': 'k', 'z': 's', 'v': 'b', 'w': 'b', 'h': '', 'y': 'i' }))
    return re.sub(r'(.)\1+', r'\1', w)
LOW = set('de la el del los las y i en a les els dels al'.split())
def title(t):
    out = []
    for k, w in enumerate(re.split(r'(\s+)', t.strip().lower())):
        if k and w in LOW: out.append(w); continue
        m = re.match(r"^([dl])['’](.+)$", w)
        out.append(m.group(1) + "'" + m.group(2)[:1].upper() + m.group(2)[1:] if m else w[:1].upper() + w[1:])
    return ''.join(out)
def tidy(t): return title(t) if t.isupper() else re.sub(r'\s+', ' ', t).strip()
CAT = dict(x.split(':') for x in """restaurant:Restaurante;bar:Bar;tapas_bar:Bar de tapas;hotel:Hotel;grocery_store:Supermercado;supermarket:Supermercado;hair_salon:Peluquería;automotive_repair:Taller;shopping:Tienda;beauty_salon:Estética;clothing_store:Ropa;real_estate_agent:Inmobiliaria;attorney_or_law_firm:Abogados;holiday_rental_home:Casa rural;pharmacy:Farmacia;dental_clinic:Dentista;furniture_store:Muebles;coffee_shop:Cafetería;cafe:Cafetería;spanish_restaurant:Restaurante;gas_station:Gasolinera;bakery:Panadería;historic_site:Monumento;gym:Gimnasio;insurance_agency:Seguros;physical_therapy:Fisioterapia;school:Colegio;bank_or_credit_union:Banco;atm:Cajero;electrician:Electricista;shoe_store:Zapatería;travel_service:Viajes;building_supply_store:Materiales de construcción;auto_dealer:Concesionario;beach:Playa;pub:Pub;pizza_restaurant:Pizzería;hardware_store:Ferretería;barber:Barbería;lodging:Alojamiento;park:Parque;hiking_trail:Ruta;butcher_shop:Carnicería;hospital:Hospital;clinic:Clínica;health_care:Salud;doctor:Médico;parking:Aparcamiento;car_wash:Lavado de coches;ev_charging_station:Punto de recarga;tire_shop:Neumáticos;auto_parts_store:Recambios;church:Iglesia;mosque:Mezquita;place_of_worship:Templo;museum:Museo;library:Biblioteca;airport:Aeropuerto;train_station:Estación de tren;bus_station:Estación de autobuses;shopping_mall:Centro comercial;department_store:Grandes almacenes;electronics_store:Electrónica;mobile_phone_store:Telefonía;computer_store:Informática;pet_store:Mascotas;veterinarian:Veterinario;fast_food_restaurant:Comida rápida;burger_restaurant:Hamburguesería;ice_cream_shop:Heladería;police_station:Policía;government_office:Oficina pública;town_hall:Ayuntamiento;post_office:Correos;university:Universidad;sports_club:Club deportivo;stadium:Estadio;cinema:Cine;campground:Camping;flowers_and_gifts_store:Floristería;jewelry_store:Joyería;bookstore:Librería;manufacturer:Fábrica;corporate_or_business_office:Empresa;professional_service:Empresa;building_or_construction_service:Construcción;contractor:Construcción;driving_school:Autoescuela;funeral_service:Funeraria;motorcycle_repair:Taller de motos;swimming_pool:Piscina;arabic_restaurant:Restaurante;chinese_restaurant:Restaurante chino;kebab_shop:Kebab;winery:Bodega;farm:Finca;preschool:Guardería;optometrist:Óptica;eyewear_and_optician:Óptica""".split(';'))
SYN = {}
for g in 'castello castellon;borriana burriana;mayor major;san sant;iglesia esglesia;playa platja;puerto port;grao grau;almassora almazora;alacant alicante;elx elche;xativa jativa;sagunt sagunto;benicassim benicasim;uixo uxo;ajuntament ayuntamiento;mercado mercat;estacion estacio;jardin jardi;instituto institut;colegio escola escuela;hospital hospitalet;girona gerona;lleida lerida;donostia sebastian;gasteiz vitoria;bilbo bilbao;moro moro;nuevo nou;nueva nova;rey rei;pais pais;valencia valencia;corunya coruna'.split(';'):
    for w in g.split(): SYN.setdefault(w, set()).update(x for x in g.split() if x != w)
def doc(n, l):
    t = norm(n) + ' ' + norm(l); w = t.split(); e = set()
    for x in w: e |= SYN.get(x, set())
    if 'vila real' in t: e.add('villarreal')
    if 'villarreal' in t: e.update(('vila', 'real'))
    e.discard('hospitalet'); return t + ''.join(' ' + x for x in e if x not in w)
import os
if os.path.exists(OUT): os.remove(OUT)
q = sqlite3.connect(OUT); q.executescript("""PRAGMA page_size=4096; PRAGMA journal_mode=OFF; PRAGMA synchronous=OFF; PRAGMA cache_size=-800000;
CREATE TABLE info(k TEXT PRIMARY KEY, v TEXT); CREATE TABLE loc(id INTEGER PRIMARY KEY, n TEXT); CREATE TABLE cat(id INTEGER PRIMARY KEY, n TEXT);
CREATE TABLE d(id INTEGER PRIMARY KEY, k INT, n TEXT, p TEXT, c INT, lo INT, a TEXT, y INT, x INT, w INT, cell INT); CREATE TABLE num(id INTEGER PRIMARY KEY, b BLOB);
CREATE VIRTUAL TABLE f USING fts4(content="", t);""")
locs, cats = {}, {}
def lid(n): return locs.setdefault(n, len(locs) + 1)
def cid(n): return cats.setdefault(n, len(cats) + 1)
rows = []   # celda, tipo, nombre, cat, loc, dirección, y, x, peso, portales
def cell(y, x): return int((y + 90) / .05) * 10000 + int((x + 180) / .05)
seen = {}
for n, c, cf, a, l, x, y in d.execute("SELECT n,c,q,a,l,x,y FROM p WHERE q>=0.5 AND (st IS NULL OR st NOT LIKE '%permanent%') ORDER BY q DESC").fetchall():
    n = re.sub(r'\s+', ' ', n).strip()
    if len(n) < 2 or len(n) > 90: continue
    k = (norm(n), round(y, 3), round(x, 3))
    if not k[0] or k in seen: continue
    seen[k] = 1
    big = 14 if c in ('hospital', 'airport', 'shopping_mall', 'train_station', 'university', 'stadium') else 6 if c in ('gas_station', 'grocery_store', 'supermarket', 'department_store', 'museum', 'beach', 'pharmacy') else 0
    rows.append((cell(y, x), 0, tidy(n), cid(CAT.get(c, 'Lugar')), lid(tidy(l)) if l else 0, tidy(a)[:60] if a else '', round(y * 1e5), round(x * 1e5), int(cf * 10) + big, None))
del seen; lap(f'{len(rows)} lugares')
def vi(o, v):
    v = (v << 1) ^ (v >> 63)
    while v > 127: o.append(v & 127 | 128); v >>= 7
    o.append(v)
cur = None; pts = []; ns = 0
def flush():
    global ns
    if not cur or not pts: return
    s, l = cur
    # una calle con el mismo nombre en dos núcleos del mismo municipio se parte si hay más de 6 km
    groups = []
    for n, y, x in pts:
        for g in groups:
            if abs(g[0][1] - y) < .05 and abs(g[0][2] - x) < .06: g.append((n, y, x)); break
        else: groups.append([(n, y, x)])
    for g in groups:
        g.sort(); m = g[len(g) // 2]; o = bytearray(); py, px, pn = round(m[1] * 1e5), round(m[2] * 1e5), 0; last = None
        for n, y, x in g:
            if n == last: continue
            last = n; iy, ix = round(y * 1e5), round(x * 1e5); vi(o, n - pn); vi(o, iy - py); vi(o, ix - px); pn, py, px = n, iy, ix
        rows.append((cell(m[1], m[2]), 1, title(s), cid('Calle'), lid(l), '', round(m[1] * 1e5), round(m[2] * 1e5), 5, bytes(o))); ns += 1
c = d.execute("SELECT s, al[len(al)].value l, TRY_CAST(regexp_extract(n, '^[0-9]+') AS INT) n, y, x FROM a WHERE s IS NOT NULL AND length(s)>2 AND al[len(al)].value IS NOT NULL ORDER BY 2,1")
while True:
    z = c.fetchmany(200000)
    if not z: break
    for s, l, n, y, x in z:
        if (s, l) != cur: flush(); cur = (s, l); pts = []
        pts.append((n if n and n < 100000 else 0, y, x))
flush(); lap(f'{ns} calles')
for n, t, x, y, po in d.execute("SELECT n,t,x,y,po FROM v WHERE t IN ('locality','neighborhood','macrohood')").fetchall():
    po = po or 0; w = 12 if t == 'locality' else 4
    if t == 'locality': w += 40 if po > 100000 else 30 if po > 20000 else 20 if po > 3000 else 10 if po > 300 else 0
    rows.append((cell(y, x), 2, n, cid('Población' if t == 'locality' else 'Barrio'), 0, '', round(y * 1e5), round(x * 1e5), w, None))
rows.sort(key=lambda r: r[0]); inv = {v: k for k, v in locs.items()}
def gd():
    for i, r in enumerate(rows, 1): yield (i, r[1], r[2], ' '.join(fon(w) for w in core(norm(r[2]))), r[3], r[4], r[5], r[6], r[7], r[8], r[0])
q.executemany("INSERT INTO d VALUES(?,?,?,?,?,?,?,?,?,?,?)", gd())
q.executemany("INSERT INTO num VALUES(?,?)", ((i, r[9]) for i, r in enumerate(rows, 1) if r[9]))
q.executemany("INSERT INTO f(docid,t) VALUES(?,?)", ((i, doc(r[2], inv.get(r[4], ''))) for i, r in enumerate(rows, 1)))
q.executemany("INSERT INTO loc VALUES(?,?)", ((v, k) for k, v in locs.items())); q.executemany("INSERT INTO cat VALUES(?,?)", ((v, k) for k, v in cats.items()))
q.execute("CREATE INDEX dc ON d(cell)"); q.execute("CREATE TABLE town(id INTEGER PRIMARY KEY, n TEXT, y INT, x INT, w INT)"); q.execute("INSERT INTO town SELECT id,n,y,x,w FROM d WHERE k=2 AND w>=22 ORDER BY id"); q.execute("INSERT INTO f(f) VALUES('optimize')")
q.executemany("INSERT INTO info VALUES(?,?)", [('fecha', REL[:10]), ('lugares', str(sum(r[1] == 0 for r in rows))), ('calles', str(ns)), ('formato', '3')])
q.commit(); lap('base'); q.execute('VACUUM'); q.close(); print('MB', os.path.getsize(OUT) >> 20)
q = sqlite3.connect(OUT)
for t in ('d', 'num', 'f_segments'): print(t, q.execute(f"SELECT count(*) FROM {t}").fetchone())
for w in ('joan fuster alcora', 'mercadona alcora', 'decathlon castellon', 'mezquita', 'marza castellon'):
    print(w, '->', q.execute("SELECT d.n,cat.n,loc.n,a,y,x FROM f JOIN d ON d.id=f.docid LEFT JOIN loc ON loc.id=d.lo LEFT JOIN cat ON cat.id=d.c WHERE f MATCH ? LIMIT 4", (' '.join(x + '*' for x in w.split()),)).fetchall())
