"""Base de destinos de España para LH's Track, a partir de Overture Maps. Uso: python3 destinos.py salida.db [comprobar]"""
import duckdb, sqlite3, sys, unicodedata, re, time, zlib, json, urllib.request
OUT = sys.argv[1]
idx = urllib.request.urlopen('https://stac.overturemaps.org/catalog.json', timeout=60).read()
REL = json.loads(idx).get('latest') or '2026-11-18.0'
if not re.match(r'^\d{4}-\d\d-\d\d\.\d+$', REL): REL = '2026-11-18.0'
print('versión', REL, flush=True)
S = f's3://overturemaps-us-west-2/release/{REL}'
d = duckdb.connect(); d.execute("INSTALL httpfs; LOAD httpfs; INSTALL spatial; LOAD spatial; SET s3_region='us-west-2'; SET preserve_insertion_order=false;")
BB = "((bbox.xmin BETWEEN -9.6 AND 4.6 AND bbox.ymin BETWEEN 35.1 AND 43.9) OR (bbox.xmin BETWEEN -18.3 AND -13.3 AND bbox.ymin BETWEEN 27.5 AND 29.5))"
t = time.time()
def lap(x):
    global t; print(f'{x}: {time.time()-t:.0f} s', flush=True); t = time.time()
print(d.execute(f"DESCRIBE SELECT * FROM read_parquet('{S}/theme=places/type=place/*')").fetchall())
print(d.execute(f"DESCRIBE SELECT * FROM read_parquet('{S}/theme=addresses/type=address/*')").fetchall())
d.execute(f"""CREATE TABLE p AS SELECT names.primary n, taxonomy.primary c, confidence q, operating_status st, addresses[1].freeform a, addresses[1].locality l, addresses[1].region r, ST_X(geometry) x, ST_Y(geometry) y
 FROM read_parquet('{S}/theme=places/type=place/*') WHERE {BB} AND addresses[1].country='ES' AND names.primary IS NOT NULL"""); lap('lugares')
print(d.execute("SELECT count(*), count(*) FILTER (q>=.5), count(*) FILTER (q>=.7), count(*) FILTER (q>=.9) FROM p").fetchall()); print(d.execute("SELECT st,count(*) FROM p GROUP BY 1").fetchall())
print(d.execute("SELECT c,count(*) k FROM p GROUP BY 1 ORDER BY k DESC LIMIT 60").fetchall())
print(d.execute("SELECT * FROM p WHERE l ILIKE '%alcora%' ORDER BY q DESC LIMIT 25").fetchall())
d.execute(f"""CREATE TABLE a AS SELECT street s, number n, postal_city pc, address_levels al, postcode cp, ST_X(geometry) x, ST_Y(geometry) y FROM read_parquet('{S}/theme=addresses/type=address/*') WHERE country='ES' AND {BB}"""); lap('portales')
print(d.execute("SELECT count(*), count(DISTINCT s) FROM a").fetchall()); print(d.execute("SELECT * FROM a WHERE s ILIKE '%joan fuster%' LIMIT 12").fetchall()); print(d.execute("SELECT * FROM a LIMIT 8").fetchall())
d.execute(f"""CREATE TABLE v AS SELECT names.primary n, subtype t, region r, ST_X(geometry) x, ST_Y(geometry) y, population po FROM read_parquet('{S}/theme=divisions/type=division/*') WHERE country='ES' AND names.primary IS NOT NULL"""); lap('pueblos')
print(d.execute("SELECT t,count(*) FROM v GROUP BY 1").fetchall()); print(d.execute("SELECT * FROM v WHERE n ILIKE '%alcora%'").fetchall())
for k in ('p', 'a', 'v'): d.execute(f"COPY {k} TO '{k}.parquet' (FORMAT parquet, COMPRESSION zstd)")
