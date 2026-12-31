"""
Escena del fondo del menú: Engrasaman sentado en un tronco junto a la hoguera grande, leyendo el libro del cuento,
de noche en un claro de abetos. Render 3D (Blender/Cycles) con el estilo de bloques de Minecraft.
Todo se mueve en ciclos que caben justos en 200 fotogramas (10 s a 20 fps): el bucle no tiene salto.

Uso:  python3 escena.py [--ancho 1920 --alto 1080 --muestras 64] [--desde 0 --hasta 199] [--salida dir] [--foto N]
"""
import bpy, bmesh, json, math, os, sys, random
from mathutils import Vector, Matrix, Euler

AQUI = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(AQUI, 'tex')
MOD = os.path.join(AQUI, 'modelos')
N = 200  # fotogramas del bucle

args = sys.argv[1:]
def arg(n, d):
    return type(d)(args[args.index('--' + n) + 1]) if '--' + n in args else d
ANCHO, ALTO, MUESTRAS = arg('ancho', 960), arg('alto', 540), arg('muestras', 24)
DESDE, HASTA = arg('desde', 0), arg('hasta', N - 1)
SALIDA = arg('salida', os.path.join(AQUI, 'cuadros'))
FOTO = arg('foto', -1)

bpy.ops.wm.read_factory_settings(use_empty=True)
esc = bpy.context.scene
esc.render.engine = 'CYCLES'
esc.cycles.device = 'CPU'
esc.cycles.samples = MUESTRAS
esc.cycles.use_denoising = True
esc.cycles.max_bounces = 4
esc.render.resolution_x, esc.render.resolution_y = ANCHO, ALTO
esc.render.fps = 20
esc.frame_start, esc.frame_end = 0, N - 1
esc.view_settings.view_transform = 'Standard'
esc.view_settings.look = 'Medium High Contrast'
esc.view_settings.exposure = 0.3
esc.render.film_transparent = False

def M(p):  # coordenadas de Minecraft (x este, y arriba, z sur), en bloques -> Blender (z arriba)
    return Vector((p[0], -p[2], p[1]))

# ---------------- materiales ----------------
_mats = {}
def material(nombre, tinte=None, brillo=0.0, recorte=True, color_brillo=None):
    clave = (nombre, tinte, brillo)
    if clave in _mats: return _mats[clave]
    m = bpy.data.materials.new(f'{nombre}{"_t" if tinte else ""}{"_e" if brillo else ""}')
    m.use_nodes = True
    nt = m.node_tree; nt.nodes.clear()
    out = nt.nodes.new('ShaderNodeOutputMaterial')
    bs = nt.nodes.new('ShaderNodeBsdfPrincipled')
    bs.inputs['Roughness'].default_value = 0.9
    im = nt.nodes.new('ShaderNodeTexImage')
    im.image = bpy.data.images.load(os.path.join(TEX, nombre + '.png'), check_existing=True)
    im.interpolation = 'Closest'
    col = im.outputs['Color']
    if tinte:
        mix = nt.nodes.new('ShaderNodeMixRGB'); mix.blend_type = 'MULTIPLY'; mix.inputs[0].default_value = 1
        nt.links.new(col, mix.inputs[1]); mix.inputs[2].default_value = (*tinte, 1)
        col = mix.outputs[0]
    nt.links.new(col, bs.inputs['Base Color'])
    if recorte:
        nt.links.new(im.outputs['Alpha'], bs.inputs['Alpha'])
    if brillo:
        nt.links.new(col, bs.inputs['Emission Color'])
        bs.inputs['Emission Strength'].default_value = brillo
    nt.links.new(bs.outputs[0], out.inputs[0])
    m['imagen'] = im.image.name
    _mats[clave] = m
    return m

def material_fuego(nombre, cuadros, periodo):
    """Fuego animado: la tira de cuadros de la textura se recorre en 'periodo' fotogramas (divide a 200)."""
    m = material(nombre, brillo=0.9)
    nt = m.node_tree
    im = next(n for n in nt.nodes if n.type == 'TEX_IMAGE')
    uv = nt.nodes.new('ShaderNodeTexCoord'); mp = nt.nodes.new('ShaderNodeMapping')
    nt.links.new(uv.outputs['UV'], mp.inputs['Vector']); nt.links.new(mp.outputs[0], im.inputs['Vector'])
    # sin los píxeles sueltos de la parte de arriba de la textura (en grande parecían cuadros blancos flotando)
    bs = next(n for n in nt.nodes if n.type == 'BSDF_PRINCIPLED')
    sep = nt.nodes.new('ShaderNodeSeparateXYZ'); nt.links.new(uv.outputs['UV'], sep.inputs[0])
    corte = nt.nodes.new('ShaderNodeMath'); corte.operation = 'LESS_THAN'; corte.inputs[1].default_value = 1 - 0.32 / cuadros
    nt.links.new(sep.outputs['Y'], corte.inputs[0])
    por = nt.nodes.new('ShaderNodeMath'); por.operation = 'MULTIPLY'
    nt.links.new(im.outputs['Alpha'], por.inputs[0]); nt.links.new(corte.outputs[0], por.inputs[1])
    nt.links.new(por.outputs[0], bs.inputs['Alpha'])
    loc = mp.inputs['Location']
    # la UV del modelo apunta al primer cuadro (arriba): se baja un cuadro cada periodo/cuadros fotogramas
    for f in range(0, N + 1):
        k = int(f * cuadros / periodo) % cuadros
        loc.default_value = (0, -k / cuadros, 0)
        loc.keyframe_insert('default_value', frame=f)
    return m

# ---------------- mallas desde modelos ----------------
CARAS = {
    'north': lambda a, b: [(b[0], b[1], a[2]), (a[0], b[1], a[2]), (a[0], a[1], a[2]), (b[0], a[1], a[2])],
    'south': lambda a, b: [(a[0], b[1], b[2]), (b[0], b[1], b[2]), (b[0], a[1], b[2]), (a[0], a[1], b[2])],
    'east':  lambda a, b: [(b[0], b[1], b[2]), (b[0], b[1], a[2]), (b[0], a[1], a[2]), (b[0], a[1], b[2])],
    'west':  lambda a, b: [(a[0], b[1], a[2]), (a[0], b[1], b[2]), (a[0], a[1], b[2]), (a[0], a[1], a[2])],
    'up':    lambda a, b: [(a[0], b[1], a[2]), (b[0], b[1], a[2]), (b[0], b[1], b[2]), (a[0], b[1], b[2])],
    'down':  lambda a, b: [(a[0], a[1], b[2]), (b[0], a[1], b[2]), (b[0], a[1], a[2]), (a[0], a[1], a[2])],
}

class Malla:
    """Junta caras con su UV y material en una sola malla."""
    def __init__(self, nombre):
        self.nombre = nombre; self.v = []; self.f = []; self.uv = []; self.mi = []; self.mats = []
    def cara(self, pts, uvs, mat):
        if mat not in self.mats: self.mats.append(mat)
        i0 = len(self.v); self.v += [tuple(p) for p in pts]
        self.f.append((i0, i0 + 1, i0 + 2, i0 + 3)); self.uv.append(uvs); self.mi.append(self.mats.index(mat))
    def objeto(self, padre=None):
        me = bpy.data.meshes.new(self.nombre)
        me.from_pydata(self.v, [], self.f)
        lay = me.uv_layers.new()
        for pi, poly in enumerate(me.polygons):
            poly.material_index = self.mi[pi]
            poly.use_smooth = False
            for k, li in enumerate(poly.loop_indices): lay.data[li].uv = self.uv[pi][k]
        for m in self.mats: me.materials.append(m)
        ob = bpy.data.objects.new(self.nombre, me)
        bpy.context.collection.objects.link(ob)
        if padre: ob.parent = padre
        return ob

def tam_imagen(mat):
    im = bpy.data.images[mat['imagen']]
    return im.size[0], im.size[1]

def uv_mc(mat, uv, fuego_cuadros=1):
    w, h = tam_imagen(mat)
    sx = w / 16.0; hh = h / fuego_cuadros  # para tiras animadas, el primer cuadro
    u1, v1, u2, v2 = [c * sx for c in uv]
    f = lambda u, v: (u / w, 1 - v / h)
    return [f(u1, v1), f(u2, v1), f(u2, v2), f(u1, v2)]

def modelo_mc(malla, ruta, base_m, mats, giro_y=0, fuego=None):
    """Modelo de bloque de Minecraft (elements) colocado en el bloque base_m (coords de Minecraft, en bloques)."""
    js = json.load(open(ruta))
    rot_bloque = Matrix.Rotation(math.radians(-giro_y), 4, 'Y')
    for e in js['elements']:
        a = [c / 16 for c in e['from']]; b = [c / 16 for c in e['to']]
        r = e.get('rotation')
        for nom, fc in e['faces'].items():
            pts = [Vector(p) for p in CARAS[nom](a, b)]
            if r:
                o = Vector([c / 16 for c in r['origin']])
                ang = math.radians(r['angle'])
                eje = {'x': 'X', 'y': 'Y', 'z': 'Z'}[r['axis']]
                R = Matrix.Rotation(ang, 3, eje)
                esc_v = Vector((1, 1, 1))
                if r.get('rescale'):
                    s = 1 / math.cos(abs(ang))
                    esc_v = Vector([1 if k == 'xyz'.index(r['axis']) else s for k in range(3)])
                pts = [o + R @ Vector([(p - o)[k] * esc_v[k] for k in range(3)]) for p in pts]
            c = Vector((0.5, 0, 0.5))
            pts = [c + (rot_bloque.to_3x3() @ (p - c)) for p in pts]
            tex = fc['texture'].lstrip('#')
            mat = mats[tex]
            uv = fc.get('uv', [0, 0, 16, 16])
            cuadros = fuego.get(tex, 1) if fuego else 1
            uvs = uv_mc(mat, uv, cuadros)
            malla.cara([M([p[0] + base_m[0], p[1] + base_m[1], p[2] + base_m[2]]) for p in pts], uvs, mat)

# ---------------- Engrasaman (GeckoLib) ----------------
def engrasaman(pos_m, giro_y, pose):
    g = json.load(open(os.path.join(MOD, 'embarraman.geo.json' if '--malo' in args else 'engrasaman.geo.json')))['minecraft:geometry'][0]
    mat = material('embarraman' if '--malo' in args else 'engrasaman')  # --malo: Embarraman, para el glitch
    W, H = g['description']['texture_width'], g['description']['texture_height']
    raiz = bpy.data.objects.new('engrasaman', None); bpy.context.collection.objects.link(raiz)
    raiz.location = M(pos_m)
    raiz.rotation_euler = (0, 0, math.radians(giro_y))
    huesos = {}
    for bo in g['bones']:
        piv = Vector(bo.get('pivot', [0, 0, 0])) / 16
        em = bpy.data.objects.new(bo['name'], None); bpy.context.collection.objects.link(em)
        huesos[bo['name']] = (em, piv, bo)
    for nom, (em, piv, bo) in huesos.items():
        padre = bo.get('parent')
        if padre:
            em.parent = huesos[padre][0]; em.location = M(piv - huesos[padre][1])
        else:
            em.parent = raiz; em.location = M(piv)
        em.rotation_mode = 'ZXY'
        rx, ry, rz = [math.radians(c) for c in bo.get('rotation', [0, 0, 0])]
        prx, pry, prz = [math.radians(c) for c in pose.get(nom, (0, 0, 0))]
        # Bedrock: x e y giran al revés que en Java
        em.rotation_euler = Euler((-(rx + prx), (rz + prz) * -1, -(ry + pry)), 'ZXY')
        if nom in pose.get('_ocultos', ()): continue
        ma = Malla(nom + '_m')
        for cu in bo.get('cubes', []):
            o = Vector(cu['origin']) / 16; s = Vector(cu['size']) / 16
            a = o - Vector((cu.get('inflate', 0),) * 3) / 16; b = o + s + Vector((cu.get('inflate', 0),) * 3) / 16
            uvd = cu.get('uv', [0, 0])
            w, h, d = cu['size']
            if isinstance(uvd, list):
                u, v = uvd
                caja = {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'east': (u, v + d, d, h),
                        'north': (u + d, v + d, w, h), 'west': (u + d + w, v + d, d, h), 'south': (u + 2 * d + w, v + d, w, h)}
            else:
                caja = {k: (fv['uv'][0], fv['uv'][1], fv['uv_size'][0], fv['uv_size'][1]) for k, fv in uvd.items()}
            giro_z = -1 if '--malo' in args and nom not in ('libro', 'hoja') else 1   # cejas y bigote de Embarraman, como en el juego
            crot = cu.get('rotation'); cpiv = Vector(cu.get('pivot', [0, 0, 0])) / 16
            for nomc, (u0, v0, uw, vh) in caja.items():
                # en Bedrock el eje x está espejado: este y oeste se cambian
                cara = {'east': 'west', 'west': 'east'}.get(nomc, nomc)
                pts = [Vector(p) for p in CARAS[cara](a, b)]
                if crot:
                    R = Euler([math.radians(-crot[0]), math.radians(-crot[1]), math.radians(crot[2] * giro_z)], 'ZYX').to_matrix()
                    pts = [cpiv + R @ (p - cpiv) for p in pts]
                pts = [p - piv for p in pts]
                f = lambda uu, vv: (uu / W, 1 - vv / H)
                uvs = [f(u0, v0), f(u0 + uw, v0), f(u0 + uw, v0 + vh), f(u0, v0 + vh)]
                ma.cara([M(p) for p in pts], uvs, mat)
        if ma.f: ma.objeto(em)
    return raiz, huesos

# ---------------- escena ----------------
random.seed(3)
suelo = Malla('suelo')
m_grava = material('gravel'); m_tg = material('coarse_dirt'); m_mud = material('packed_mud')
VERDE = (0.47, 0.70, 0.35)
m_hierba = material('grass_block_top', tinte=VERDE)
m_tierra = material('dirt'); m_lado = material('grass_block_side')
R_SUELO = 22
for x in range(-R_SUELO, R_SUELO + 1):
    for z in range(-R_SUELO, R_SUELO + 1):
        d = math.hypot(x, z) + random.random() * 0.8
        if d > R_SUELO: continue
        if d <= 2.2: m = m_tg
        elif d <= 4.6: f = random.random(); m = m_tg if f < 0.7 else m_mud if f < 0.9 else m_grava
        elif d <= 5.6 and random.random() < 0.5: m = m_tg
        else: m = m_hierba
        suelo.cara([M(p) for p in CARAS['up']((x, -1, z), (x + 1, 0, z + 1))], [(0, 1), (1, 1), (1, 0), (0, 0)], m)
suelo.objeto()

# hoguera grande en el bloque (0,0,0)
hog = Malla('hoguera')
mats_h = {'particle': material('hoguera_corteza'), 'p1': material('andesite'), 'p2': material('stone'), 'p3': material('tuff'),
          'corteza': material('hoguera_corteza'), 'corte': material('hoguera_corte'), 'brasas': material('hoguera_corteza_brasas', brillo=1.2)}
modelo_mc(hog, os.path.join(MOD, 'hoguera_base.json'), (0, 0, 0), mats_h)
hog.objeto()
fue = Malla('fuego')
m_fuego = material_fuego('hoguera_fuego', 8, 20)
modelo_mc(fue, os.path.join(MOD, 'hoguera_llama.json'), (0, 0, 0), {'fuego': m_fuego, 'particle': m_fuego}, fuego={'fuego': 8})
ob_fuego = fue.objeto()
# segunda llama, girada y desfasada, para que el fuego se vea más lleno
fue2 = Malla('fuego2'); m_fuego2 = material_fuego('hoguera_fuego_cuento_alto', 8, 25) if False else m_fuego
modelo_mc(fue2, os.path.join(MOD, 'hoguera_llama.json'), (0, 0.02, 0), {'fuego': m_fuego, 'particle': m_fuego}, giro_y=22.5, fuego={'fuego': 8})
o2 = fue2.objeto(); o2.scale = (0.8, 0.8, 0.85); o2.location = (0.5 * 0.2, -0.5 * 0.2, 0)

# troncos para sentarse
tro = Malla('troncos')
mats_t = {'particle': material('hoguera_corteza'), 'corteza': material('hoguera_corteza'), 'corte': material('hoguera_corte')}
for (bx, bz, giro) in [(0, -3, 0), (0, 3, 0), (3, 0, 90), (-3, 0, 90)]:
    modelo_mc(tro, os.path.join(MOD, 'tronco_asiento.json'), (bx, 0, bz), mats_t, giro_y=giro)
tro.objeto()

# leña apilada
lena = Malla('lena')
m_log = material('spruce_log'); m_logt = material('spruce_log_top')
def bloque(malla, x, y, z, lados, arriba, abajo=None):
    for nom in CARAS:
        m = arriba if nom == 'up' else (abajo or arriba) if nom == 'down' else lados
        malla.cara([M(p) for p in CARAS[nom]((x, y, z), (x + 1, y + 1, z + 1))], [(0, 1), (1, 1), (1, 0), (0, 0)], m)
def tronco_x(malla, x, y, z):
    for nom in CARAS:
        m = m_logt if nom in ('east', 'west') else m_log
        uv = [(0, 1), (1, 1), (1, 0), (0, 0)] if nom in ('east', 'west') else [(1, 1), (1, 0), (0, 0), (0, 1)]
        malla.cara([M(p) for p in CARAS[nom]((x, y, z), (x + 1, y + 1, z + 1))], uv, m)
tronco_x(lena, 4, 0, 4); tronco_x(lena, 5, 0, 4); tronco_x(lena, 4.5, 1, 4)
lena.objeto()

# abetos alrededor (como el árbol de abeto de Minecraft)
arb = Malla('abetos')
m_hoja = material('spruce_leaves', tinte=(0.38, 0.6, 0.38))
def abeto(x, z, alto):
    for y in range(alto): bloque(arb, x, y, z, m_log, m_logt)
    for y in range(2, alto + 1):
        rad = 0 if y == alto else (1 if (alto - y) % 2 == 0 else 2)
        if y > alto - 2: rad = min(rad, 1)
        for dx in range(-rad, rad + 1):
            for dz in range(-rad, rad + 1):
                if abs(dx) + abs(dz) > rad + 1 or (dx == 0 and dz == 0 and y < alto): continue
                bloque(arb, x + dx, y, z + dz, m_hoja, m_hoja)
    bloque(arb, x, alto, z, m_hoja, m_hoja); bloque(arb, x, alto + 1, z, m_hoja, m_hoja)
puestos = []
for i in range(60):
    a = random.uniform(0, 2 * math.pi); r = random.uniform(8.5, 20)
    x, z = int(round(math.cos(a) * r)), int(round(math.sin(a) * r))
    if any(abs(x - px) < 3 and abs(z - pz) < 3 for px, pz in puestos): continue
    puestos.append((x, z)); abeto(x, z, random.randint(7, 11))
arb.objeto()

# hierba alta y helechos en el borde del claro (cruces)
hier = Malla('hierba')
m_hc = material('short_grass', tinte=VERDE); m_he = material('fern', tinte=VERDE)
for i in range(260):
    a = random.uniform(0, 2 * math.pi); r = random.uniform(5.6, 13)
    x, z = math.floor(math.cos(a) * r), math.floor(math.sin(a) * r)
    if (x, z) in puestos: continue
    m = m_hc if random.random() < 0.7 else m_he
    for (p, q) in [((0.15, 0.15), (0.85, 0.85)), ((0.15, 0.85), (0.85, 0.15))]:
        pts = [(x + p[0], 1, z + p[1]), (x + q[0], 1, z + q[1]), (x + q[0], 0, z + q[1]), (x + p[0], 0, z + p[1])]
        hier.cara([M(pp) for pp in pts], [(0, 1), (1, 1), (1, 0), (0, 0)], m)
hier.objeto()

# Engrasaman sentado en el tronco del norte, mirando al fuego (sur), leyendo
POSE = {
    'leg_l': (-80, -12, 0), 'leg_r': (-80, 12, 0),
    'arm_l': (-58, -24, 0), 'arm_r': (-58, 24, 0),
    'head': (18, 0, 0), 'beard': (-18, 0, 0),
    'libro': (-38, 0, 0), 'hoja': (0, 0, 0),
    '_ocultos': ('pipe', 'staff'),
}
raiz, huesos = engrasaman((0.5, 10 / 16 - 4 / 16 + 0.01, -2.5), 180, {'_ocultos': ('pipe', 'staff', 'libro', 'hoja')} if '--sinpose' in args else POSE)

if '--malo' in args: huesos['falda'][0].scale = (1, 1, 0.35)   # sentado, la túnica se recoge
# respirar, mirar al libro y pasar la hoja (todo en ciclos de 200)
cuerpo = huesos['body'][0]; cabeza = huesos['head'][0]; hoja = huesos['hoja'][0]; libro = huesos['libro'][0]
base_c = cuerpo.scale.copy(); base_h = cabeza.rotation_euler.copy(); base_l = libro.rotation_euler.copy()
for f in range(0, N + 1, 2):
    t = f / N
    k = math.sin(2 * math.pi * 2 * t)            # 2 respiraciones por bucle (5 s cada una)
    cuerpo.scale = (1 + 0.015 * k, 1 + 0.015 * k, 1 + 0.025 * k); cuerpo.keyframe_insert('scale', frame=f)
    cabeza.rotation_euler = (base_h.x + math.radians(2.0 * k), base_h.y, base_h.z + math.radians(3 * math.sin(2 * math.pi * t)))
    cabeza.keyframe_insert('rotation_euler', frame=f)
    libro.rotation_euler = (base_l.x + math.radians(1.5 * k), base_l.y, base_l.z); libro.keyframe_insert('rotation_euler', frame=f)
# la hoja: de 80 a 104 pasa de derecha a izquierda; el resto del tiempo se esconde al final
hoja.rotation_mode = 'XYZ'
def hoja_en(f):
    if f < 80: return -0.17, False
    if f <= 104:
        k = (f - 80) / 24; k = k * k * (3 - 2 * k); return -0.17 + k * (math.pi + 0.34), False
    return math.pi + 0.17, True
for f in range(0, N + 1):
    ang, oculta = hoja_en(f)
    hoja.rotation_euler = (0, -ang, 0); hoja.keyframe_insert('rotation_euler', frame=f)
    hoja.hide_render = oculta; hoja.keyframe_insert('hide_render', frame=f)
    for ch in hoja.children:
        ch.hide_render = oculta; ch.keyframe_insert('hide_render', frame=f)

# humo de la pipa: cubitos grises que suben y se deshacen (ciclo de 50)
m_humo = bpy.data.materials.new('humo'); m_humo.use_nodes = True
bsdf = m_humo.node_tree.nodes['Principled BSDF']; bsdf.inputs['Base Color'].default_value = (0.75, 0.75, 0.78, 1)
bsdf.inputs['Alpha'].default_value = 0.6; bsdf.inputs['Roughness'].default_value = 1
def cubito(nombre, lado, mat):
    me = bpy.data.meshes.new(nombre); bm = bmesh.new(); bmesh.ops.create_cube(bm, size=lado); bm.to_mesh(me); bm.free()
    me.materials.append(mat); ob = bpy.data.objects.new(nombre, me); bpy.context.collection.objects.link(ob); return ob
# la boca de la cazoleta de la pipa, fotograma a fotograma (la cabeza se mueve al respirar)
MALO = '--malo' in args   # Embarraman no fuma pipa: sin humo
pm = None if MALO else bpy.data.objects['pipe_mouth_m']
BOCA = {}
for f in range(0, 0 if MALO else N + 1, 2):
    esc.frame_set(f); bpy.context.view_layer.update()
    vs = [pm.matrix_world @ v.co for v in pm.data.vertices]
    zt = max(v.z for v in vs)
    arriba = [v for v in vs if v.z > zt - 0.004]
    BOCA[f] = sum(arriba, Vector()) / len(arriba)
boca = BOCA.get(0)
for i in range(0 if MALO else 5):
    ob = cubito(f'humo{i}', 0.045, m_humo)
    for f in range(0, N + 1, 2):
        t = ((f / 50.0) + i / 5) % 1
        ob.location = BOCA[f] + Vector((0.06 * math.sin(t * 6 + i) * t, 0.04 * math.cos(t * 5) * t, 0.02 + t * 0.9))
        s = 0.6 + 1.2 * t; ob.scale = (s, s, s)
        ob.keyframe_insert('location', frame=f); ob.keyframe_insert('scale', frame=f)
        ob.hide_render = t > 0.92; ob.keyframe_insert('hide_render', frame=f)

# chispas que suben del fuego (cada una con un ciclo que divide a 200)
m_chispa = bpy.data.materials.new('chispa'); m_chispa.use_nodes = True
b = m_chispa.node_tree.nodes['Principled BSDF']; b.inputs['Emission Color'].default_value = (1.0, 0.55, 0.15, 1)
b.inputs['Emission Strength'].default_value = 3; b.inputs['Base Color'].default_value = (1, 0.5, 0.1, 1)
for i in range(24):
    ob = cubito(f'chispa{i}', 0.022, m_chispa)
    periodo = random.choice([40, 50, 100]); fase = random.random(); dx, dz = random.uniform(-0.4, 0.4), random.uniform(-0.4, 0.4)
    giro = random.uniform(0, 6.28); alto = random.uniform(2.2, 4.0)
    for f in range(0, N + 1, 2):
        t = ((f / periodo) + fase) % 1
        ob.location = M((0.5 + dx * (1 + t) + 0.25 * math.sin(giro + t * 9), 0.6 + t * alto, 0.5 + dz * (1 + t) + 0.25 * math.cos(giro + t * 7)))
        ob.keyframe_insert('location', frame=f)
        ob.hide_render = t > 0.85; ob.keyframe_insert('hide_render', frame=f)

# ---------------- luz ----------------
luz = bpy.data.lights.new('fuego', 'POINT'); luz.color = (1.0, 0.55, 0.22); luz.shadow_soft_size = 0.35
ol = bpy.data.objects.new('luz_fuego', luz); bpy.context.collection.objects.link(ol); ol.location = M((0.5, 1.1, 0.5))
for f in range(0, N + 1):
    t = f / N
    p = 1 + 0.18 * math.sin(2 * math.pi * 10 * t) + 0.12 * math.sin(2 * math.pi * 23 * t + 1) + 0.08 * math.sin(2 * math.pi * 37 * t + 2)
    luz.energy = 180 * p; luz.keyframe_insert('energy', frame=f)
luna = bpy.data.lights.new('luna', 'SUN'); luna.color = (0.55, 0.65, 1.0); luna.energy = 2.2; luna.angle = math.radians(2)
olu = bpy.data.objects.new('luna', luna); bpy.context.collection.objects.link(olu); olu.rotation_euler = (math.radians(55), 0, math.radians(-35))

# contraluz azul de luna detrás de Engrasaman (lo despega del fondo)
contra = bpy.data.lights.new('contraluz', 'AREA'); contra.color = (0.45, 0.6, 1.0); contra.energy = 60; contra.size = 3
oco = bpy.data.objects.new('contraluz', contra); bpy.context.collection.objects.link(oco)
oco.location = M((0.5, 3.5, -6.5)); oco.rotation_euler = (M((0.5, 1.0, -2.5)) - M((0.5, 3.5, -6.5))).to_track_quat('-Z', 'Y').to_euler()

# cielo de noche con estrellas
mundo = bpy.data.worlds.new('noche'); esc.world = mundo; mundo.use_nodes = True
nt = mundo.node_tree; nt.nodes.clear()
out = nt.nodes.new('ShaderNodeOutputWorld'); fondo = nt.nodes.new('ShaderNodeBackground')
coord = nt.nodes.new('ShaderNodeTexCoord'); sep = nt.nodes.new('ShaderNodeSeparateXYZ')
grad = nt.nodes.new('ShaderNodeValToRGB')
grad.color_ramp.elements[0].color = (0.030, 0.040, 0.090, 1); grad.color_ramp.elements[1].color = (0.006, 0.008, 0.025, 1)
nt.links.new(coord.outputs['Generated'], sep.inputs[0]); nt.links.new(sep.outputs['Z'], grad.inputs[0])
ruido = nt.nodes.new('ShaderNodeTexVoronoi'); ruido.inputs['Scale'].default_value = 900
umbral = nt.nodes.new('ShaderNodeMath'); umbral.operation = 'LESS_THAN'; umbral.inputs[1].default_value = 0.035
nt.links.new(coord.outputs['Generated'], ruido.inputs['Vector']); nt.links.new(ruido.outputs['Distance'], umbral.inputs[0])
suma = nt.nodes.new('ShaderNodeMixRGB'); suma.blend_type = 'ADD'
nt.links.new(umbral.outputs[0], suma.inputs[0]); nt.links.new(grad.outputs[0], suma.inputs[1]); suma.inputs[2].default_value = (0.8, 0.85, 1, 1)
nt.links.new(suma.outputs[0], fondo.inputs['Color']); fondo.inputs['Strength'].default_value = 2.5
nt.links.new(fondo.outputs[0], out.inputs[0])

# niebla suave entre los árboles (volumen del mundo, poca densidad)
vol = nt.nodes.new('ShaderNodeVolumePrincipled'); vol.inputs['Density'].default_value = 0.012
vol.inputs['Color'].default_value = (0.35, 0.40, 0.55, 1)
nt.links.new(vol.outputs[0], out.inputs['Volume'])

# ---------------- cámara ----------------
cam = bpy.data.cameras.new('cam'); cam.lens = arg('lente', 29.0); cam.dof.use_dof = '--sindof' not in args
cam.dof.aperture_fstop = 11.0
oc = bpy.data.objects.new('cam', cam); bpy.context.collection.objects.link(oc); esc.camera = oc
cp = [float(c) for c in arg('cam', '3.9,1.9,1.9').split(',')]   # en coords de Minecraft
mira = [float(c) for c in arg('mira', '-0.3,0.95,-1.7').split(',')]
oc.location = M(cp)
d = M(mira) - M(cp)
oc.rotation_euler = d.to_track_quat('-Z', 'Y').to_euler()
cam.dof.focus_distance = (M((0.5, 1.0, -2.5)) - M(cp)).length

if '--claro' in args:
    luna.energy = 4; fondo.inputs['Strength'].default_value = 40; vol.inputs['Density'].default_value = 0
if '--sinrender' in args:
    bpy.context.view_layer.update()
    pm = bpy.data.objects['pipe_mouth_m']
    vs = [pm.matrix_world @ v.co for v in pm.data.vertices]
    print('PIPA min', [round(min(v[i] for v in vs), 3) for i in range(3)], 'max', [round(max(v[i] for v in vs), 3) for i in range(3)])
    print('HUMO', [round(c, 3) for c in boca])
    sys.exit(0)
os.makedirs(SALIDA, exist_ok=True)
if FOTO >= 0:
    esc.frame_set(FOTO)
    esc.render.filepath = os.path.join(SALIDA, f'foto_{FOTO:03d}.png')
    bpy.ops.render.render(write_still=True)
else:
    for f in range(DESDE, HASTA + 1):
        esc.frame_set(f)
        esc.render.filepath = os.path.join(SALIDA, f'c{f:04d}.png')
        bpy.ops.render.render(write_still=True)
print('listo')
