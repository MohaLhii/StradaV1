"""Piezas de cerámica vidriada del diseño «Azulejo» de LH's Track, con Blender (Cycles). Uso: python3 az.py SALIDA [pieza ...]"""
import sys, math, os
import bpy
from shapely.geometry import Point, Polygon, LineString, box
from shapely.ops import unary_union
from shapely import affinity
OUT = sys.argv[1]; ONLY = sys.argv[2:]

# ── iconos en una rejilla de 24, (piezas azules, piezas amarillas) ──
def st(pts, w=3.6): return LineString(pts).buffer(w / 2, quad_segs=12)
def rr(x0, y0, x1, y1, r): return box(x0 + r, y0 + r, x1 - r, y1 - r).buffer(r, quad_segs=24)
def soft(g, r=0.7): return g.buffer(-r).buffer(2 * r, quad_segs=10).buffer(-r)
def arc(cx, cy, r, a0, a1, w=3.6): return st([(cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))) for a in range(a0, a1 + 1, 4)], w)
def C(x, y, r): return Point(x, y).buffer(r, quad_segs=24)
def icons():
    d = {}
    L = Polygon([(11.2, 1.8), (11.2, 16.6), (3.2, 21)]); R = Polygon([(12.8, 1.8), (20.8, 21), (12.8, 16.6)])
    d['nav'] = (soft(L, .6), soft(R, .6))
    d['carplay'] = (rr(1.5, 3.5, 22.5, 20.5, 4.5).difference(rr(4.6, 6.6, 19.4, 17.4, 2)), soft(Polygon([(9.2, 7.6), (16.4, 12), (9.2, 16.4)]), .5))
    d['aa'] = d['carplay']
    d['obd'] = (arc(12, 14.5, 9, 160, 380), unary_union([st([(12, 14.5), (16, 9.6)], 3), C(12, 14.5, 2.7)]))
    car = unary_union([soft(Polygon([(5.8, 4.5), (18.2, 4.5), (20.6, 11), (22, 12.4), (22, 18.4), (2, 18.4), (2, 12.4), (3.4, 11)]), 1), rr(2.8, 15, 7.2, 21.4, 1.2), rr(16.8, 15, 21.2, 21.4, 1.2)])
    car = car.difference(soft(Polygon([(7.4, 6.8), (16.6, 6.8), (18, 10.6), (6, 10.6)]), .5)).difference(C(6.2, 14.4, 2.3)).difference(C(17.8, 14.4, 2.3))
    d['carset'] = (car, unary_union([C(6.2, 14.4, 1.6), C(17.8, 14.4, 1.6)]))
    sq = [box(5.9 + i * 5.2, 3 + j * 4.6, 5.9 + i * 5.2 + 4.8, 3 + j * 4.6 + 4.2) for i in range(3) for j in range(3)]
    d['flag'] = (unary_union([st([(3.2, 3), (3.2, 21.4)], 2.8)] + [q.buffer(-.4).buffer(.4) for n, q in enumerate(sq) if n % 2 == 0]), unary_union([q.buffer(-.4).buffer(.4) for n, q in enumerate(sq) if n % 2]))
    d['apps'] = (unary_union([rr(2.4, 2.4, 10.9, 10.9, 2.2), rr(2.4, 13.1, 10.9, 21.6, 2.2), rr(13.1, 13.1, 21.6, 21.6, 2.2)]), C(17.35, 6.65, 4.4))
    gear = unary_union([C(12, 12, 7.6)] + [affinity.rotate(rr(9.7, .9, 14.3, 7, 1.1), a, origin=(12, 12)) for a in range(0, 360, 45)])
    d['settings'] = (soft(gear, .5).difference(C(12, 12, 4.1)), C(12, 12, 3))
    d['music'] = (st([(9, 17.4), (9, 5), (19.6, 3), (19.6, 15.2)], 3).difference(unary_union([C(6.6, 18, 4.1), C(17.2, 15.8, 4.1)])), unary_union([C(6.6, 18, 3.7), C(17.2, 15.8, 3.7)]))
    d['plus'] = (unary_union([st([(4, 12), (20, 12)], 4.4), st([(12, 4), (12, 20)], 4.4)]), None)
    d['minus'] = (st([(4, 12), (20, 12)], 4.4), None)
    ring = C(12, 12, 8.4).difference(C(12, 12, 5.3))
    d['locate'] = (unary_union([ring] + [st(p, 3) for p in ([(12, 1.8), (12, 5)], [(12, 19), (12, 22.2)], [(1.8, 12), (5, 12)], [(19, 12), (22.2, 12)])]), C(12, 12, 3))
    house = unary_union([soft(Polygon([(12, 2), (23, 11.6), (1, 11.6)]), .8), rr(4, 9, 20, 21.6, 1.4)])
    d['home'] = (house.difference(rr(8.8, 12.6, 15.2, 23, .8)), rr(9.7, 13.5, 14.3, 21.6, .7))
    d['nav_home'] = d['home']
    d['sun'] = (unary_union([st([(12 + 8 * math.cos(t), 12 + 8 * math.sin(t)), (12 + 9.9 * math.cos(t), 12 + 9.9 * math.sin(t))], 2.9) for t in [i * math.pi / 4 for i in range(8)]]), C(12, 12, 4.7))
    d['moon'] = (soft(C(11, 13, 9.4).difference(C(15.6, 8.8, 7.8)), .4), C(17.8, 7.4, 2.3))
    half = C(12, 12, 9.8).intersection(box(0, 0, 11.3, 24)); d['daynight'] = (half.buffer(-.4).buffer(.4), C(12, 12, 9.8).intersection(box(12.7, 0, 24, 24)).buffer(-.4).buffer(.4))
    d['phone'] = (rr(5.5, 1.5, 18.5, 22.5, 3).difference(rr(8, 4.4, 16, 16.6, .8)), C(12, 19.4, 1.3))
    d['mic'] = (unary_union([arc(12, 10.6, 7.6, 10, 170, 2.6), st([(12, 18.2), (12, 21.4)], 2.6), st([(7.6, 21.6), (16.4, 21.6)], 2.6)]), rr(8, 1.4, 16, 14.8, 4))
    keys = [rr(4.4 + i * 4.1, 7.4 + j * 3.8, 7.2 + i * 4.1, 10 + j * 3.8, .5) for i in range(4) for j in range(2)]
    d['kbd'] = (rr(1.4, 4.4, 22.6, 19.8, 2.4).difference(rr(3.2, 6.2, 20.8, 18, 1)), unary_union(keys))
    d['work'] = (rr(1.8, 7, 22.2, 20.6, 2).difference(rr(1, 12.6, 23, 13.8, 0)).union(rr(7.6, 2.6, 16.4, 9, 1.6).difference(rr(9.8, 4.8, 14.2, 10, .4))), rr(10, 11, 14, 15.6, .8))
    pin = unary_union([C(12, 9, 7.4), soft(Polygon([(5.6, 12.4), (18.4, 12.4), (12, 22.8)]), .5)]); d['pin'] = (pin.difference(C(12, 9, 4)), C(12, 9, 2.9))
    d['recent'] = (C(12, 12, 10).difference(C(12, 12, 7.2)), unary_union([st([(12, 7.2), (12, 12.4)], 2.4), st([(12, 12.4), (15.4, 14.4)], 2.4)]))
    d['app'] = (C(12, 12, 9.8).difference(C(12, 12, 6.6)), C(12, 12, 4))
    return d

THEME = {
    'dia': dict(base=(.86, .88, .87), ink=(.002, .03, .30), acc=(.90, .40, .004), env=.7, key=2.6),
    'noche': dict(base=(.002, .022, .17), ink=(.72, .80, .88), acc=(.95, .46, .006), env=.10, key=2.6)}

def scene(w, h, t, samples=48):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    sc = bpy.context.scene; sc.render.engine = 'CYCLES'; sc.cycles.device = 'CPU'; sc.cycles.samples = samples; sc.cycles.use_denoising = True
    sc.render.resolution_x, sc.render.resolution_y = w, h; sc.render.film_transparent = True
    sc.render.image_settings.file_format = 'PNG'; sc.render.image_settings.color_mode = 'RGBA'
    sc.view_settings.view_transform = 'Standard'
    wo = bpy.data.worlds.new('W'); sc.world = wo; wo.use_nodes = True
    bg = wo.node_tree.nodes['Background']; bg.inputs[0].default_value = (.82, .9, 1, 1); bg.inputs[1].default_value = .55 * t['env']
    def area(loc, size, power, sy=None):
        l = bpy.data.lights.new('a', 'AREA'); l.energy = power; l.size = size
        if sy: l.shape = 'RECTANGLE'; l.size_y = sy
        o = bpy.data.objects.new('a', l); o.location = loc; sc.collection.objects.link(o)
        from mathutils import Vector
        o.rotation_euler = (-Vector(loc)).to_track_quat('-Z', 'Y').to_euler(); return o
    area((-3.2, 4.2, 4.6), 2.2, 130 * t['key'], 1.2); area((3.5, -1.5, 5), 2.5, 24 * t['key'])
    cam = bpy.data.cameras.new('c'); cam.type = 'ORTHO'; co = bpy.data.objects.new('c', cam); co.location = (0, 0, 8); sc.collection.objects.link(co); sc.camera = co
    cam.ortho_scale = 2 * max(w, h) / 200   # 200 px = 100 unidades = 2 de escena
    return sc

def glaze(name, col, rough=.12, wave=.0, scale=2.2):
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']
    b.inputs['Roughness'].default_value = .45; b.inputs['Coat Weight'].default_value = 1; b.inputs['Coat Roughness'].default_value = rough
    b.inputs['Subsurface Weight'].default_value = 0
    # el esmalte se aclara en los cantos y tiene aguas suaves
    geo = nt.nodes.new('ShaderNodeTexCoord'); n = nt.nodes.new('ShaderNodeTexNoise'); n.inputs['Scale'].default_value = scale
    nt.links.new(geo.outputs['Object'], n.inputs['Vector'])
    mx = nt.nodes.new('ShaderNodeMix'); mx.data_type = 'RGBA'
    mx.inputs[6].default_value = (*[c * .82 for c in col], 1); mx.inputs[7].default_value = (*[min(1, c * 1.16) for c in col], 1)
    nt.links.new(n.outputs['Fac'], mx.inputs[0]); nt.links.new(mx.outputs[2], b.inputs['Base Color'])
    if wave:
        bp = nt.nodes.new('ShaderNodeBump'); bp.inputs['Strength'].default_value = wave; bp.inputs['Distance'].default_value = .06
        nt.links.new(n.outputs['Fac'], bp.inputs['Height']); nt.links.new(bp.outputs['Normal'], b.inputs['Coat Normal'])
    return m

def solid(sc, g, m, k, z, height, bev, cx=12, cy=12):
    """Polígono de shapely → relieve con canto redondo."""
    if g is None: return
    cu = bpy.data.curves.new('g', 'CURVE'); cu.dimensions = '2D'; cu.fill_mode = 'FRONT'; cu.extrude = height; cu.bevel_depth = bev; cu.bevel_resolution = 6
    g = g.buffer(-bev / k)
    for p in (g.geoms if hasattr(g, 'geoms') else [g]):
        if p.is_empty: continue
        for ring in [p.exterior] + list(p.interiors):
            c = list(ring.simplify(.0012).coords)[:-1]; s = cu.splines.new('POLY'); s.points.add(len(c) - 1); s.use_cyclic_u = True
            for i, (x, y) in enumerate(c): s.points[i].co = ((x - cx) * k, (cy - y) * k, 0, 1)
    o = bpy.data.objects.new('g', cu); o.location.z = z; cu.materials.append(m); sc.collection.objects.link(o)
    for s in cu.splines: s.use_smooth = True
    return o

def slab(sc, w, h, m, r=.17, bev=.075, z=0):
    g = rr(-w / 2, -h / 2, w / 2, h / 2, r); return solid(sc, g, m, 1, z, .12, bev, 0, 0)

def floor(sc):
    bpy.ops.mesh.primitive_plane_add(size=20, location=(0, 0, 0)); o = bpy.context.object; o.is_shadow_catcher = True
    m = bpy.data.materials.new('f'); o.data.materials.append(m)

def go(sc, name): sc.render.filepath = os.path.join(OUT, name + '.png'); bpy.ops.render.render(write_still=True)
def want(n): return not ONLY or any(n.startswith(x) for x in ONLY)

IC = icons()
for th, t in THEME.items():
    s = th[0]
    for v in range(3):   # azulejo liso, tres aguas distintas (200 px = 100 unidades, 9 trozos con margen 24)
        if not want(f't{v}_{s}'): continue
        sc = scene(200, 200, t, 96); o = slab(sc, 1.95, 1.95, glaze('b', t['base'], .1, .35, 1.7)); o.location.x += 0
        m = o.data.materials[0].node_tree; mp = m.nodes.new('ShaderNodeMapping'); mp.inputs['Location'].default_value = (v * 7.3, v * 3.1, 0)
        tc = [n for n in m.nodes if n.type == 'TEX_COORD'][0]; nz = [n for n in m.nodes if n.type == 'TEX_NOISE'][0]
        m.links.new(tc.outputs['Object'], mp.inputs[0]); m.links.new(mp.outputs[0], nz.inputs['Vector']); go(sc, f't{v}_{s}')
    if want(f'plato_{s}'):   # velocímetro: un plato hondo encajado en el azulejo doble (212 × 200)
        sc = scene(424, 400, t, 128); b = glaze('b', t['base'], .1, .3, 1.5)
        g = rr(-2.095, -1.975, 2.095, 1.975, .17).difference(Point(0, 0).buffer(1.82, quad_segs=64)); solid(sc, g, b, 1, 0, .12, .075, 0, 0)
        prof = [(1.78, -.02), (1.80, .1), (1.77, .19), (1.70, .215), (1.62, .19), (1.52, .10), (1.40, .03), (1.2, -.02), (.6, -.05), (0, -.055)]
        import bmesh
        me = bpy.data.meshes.new('p'); bm = bmesh.new(); N = 160; rows = [[bm.verts.new((r * math.cos(2 * math.pi * i / N), r * math.sin(2 * math.pi * i / N), z)) for i in range(N)] for r, z in prof[:-1]]
        ce = bm.verts.new((0, 0, prof[-1][1]))
        for a, q in zip(rows, rows[1:]):
            for i in range(N): bm.faces.new((a[i], a[(i + 1) % N], q[(i + 1) % N], q[i]))
        for i in range(N): bm.faces.new((rows[-1][i], rows[-1][(i + 1) % N], ce))
        bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bm.to_mesh(me); bm.free(); o = bpy.data.objects.new('p', me); sc.collection.objects.link(o)
        for f in me.polygons: f.use_smooth = True
        md = o.modifiers.new('s', 'SUBSURF'); md.levels = md.render_levels = 2
        me.materials.append(glaze('p', (.86, .88, .87) if s == 'd' else (.0015, .006, .035), .08, .25, 1.2)); go(sc, f'plato_{s}')
    for n, (a, b) in IC.items():
        if not want(f'i_{n}_{s}') : continue
        if n in ('aa', 'nav_home'): continue
        sc = scene(128, 128, t, 64); sc.camera.data.ortho_scale = 2.56   # 128 px = 28 unidades de icono
        floor(sc); k = 2.56 / 28
        solid(sc, a, glaze('i', t['ink'], .1, .1, 3), k, .02, .03, .06); solid(sc, b, glaze('y', t['acc'], .1, .1, 3), k, .02, .03, .06)
        go(sc, f'i_{n}_{s}')
