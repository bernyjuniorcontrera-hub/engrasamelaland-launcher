"""Genera el modelo y las texturas de Embarraman (el hermano malvado de Engrasaman).
Mismos huesos que engrasaman.geo.json (las animaciones y los bailes sirven igual), pero cuerpo y ropa propios."""
import json, math, copy, os
import numpy as np
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/engrasaman/')
G = {b['name']: b for b in json.load(open(R + 'geo/entity/engrasaman.geo.json'))['minecraft:geometry'][0]['bones']}
TB = np.array(Image.open(R + 'textures/entity/engrasaman.png').convert('RGBA')).astype(float)
W, H, h = 128, 256, 4                       # h: es 4 píxeles más alto que su hermano
lum = TB[..., :3].mean(2)
A = np.zeros((H, W, 4))
A[:64] = TB
A[:52, :, :3] = np.interp(lum[:52], [80, 93, 129, 159, 193, 219], [88, 98, 146, 188, 206, 226])[..., None]   # cara y quijada en gris
for u, v in ((110, 38), (0, 44)):           # los ojos del hermano, teñidos de gris claro
    z = lum[39:43, 111:116]
    A[v:v+5, u:u+12, :3] = np.clip(104 + (lum[v:v+5, u:u+12] - z.min()) / (z.max() - z.min()) * 128, 104, 232)[..., None]
RND = np.random.default_rng(7).integers(0, 1000, (64, 64))
def tono(c, *k): return [tuple(min(255, x * f) for x in c) for f in k]
PIEL, TELA, FORRO, BORDE, PELO = (188,)*3, (52, 36, 34), (92, 58, 40), (196, 140, 70), (222, 214, 196)
P = tono(PIEL, 1, 1, 1, 1, .93, 1.06); T = tono(TELA, 1, 1, .86, 1.16); FO = tono(FORRO, 1, 1, .88, 1.1)
B = tono(BORDE, 1, 1, .9); HH = tono(PELO, 1, 1, .94, .88); N = [(20, 20, 22)]
bones, px, py, fila, sem = {}, 0, 64, 0, 0
def hueso(n, padre, piv): bones[n] = dict(name=n, parent=padre, pivot=piv, cubes=[])
def r2(l): return [round(float(x), 3) for x in l]
def cara(w, hh, p):
    global px, py, fila
    cw, ch = max(1, math.ceil(w - 1e-6)), max(1, math.ceil(hh - 1e-6))
    if px + cw > W: px, py, fila = 0, py + fila, 0
    for i in range(cw):
        for j in range(ch):
            A[py+j, px+i] = tuple(p[RND[(i + sem*5) % 64, (j//2 + sem*3) % 64] % len(p)]) + (255,)
    uv = dict(uv=[px, py], uv_size=r2([w, hh])); px += cw; fila = max(fila, ch)
    return uv
def c(n, o, s, p, rz=0, pv=None):
    global sem
    sem += 1
    w, hh, d = s
    q = dict(origin=r2(o), size=r2(s), uv={'north': cara(w, hh, p), 'south': cara(w, hh, p), 'east': cara(d, hh, p),
             'west': cara(d, hh, p), 'up': cara(w, d, p), 'down': cara(w, d, p)})
    if rz: q['rotation'] = [0, 0, -rz]; q['pivot'] = r2(pv)   # en el archivo el giro va al revés que visto de frente
    bones[n]['cubes'].append(q)
def copia(n, o, s, uv): bones[n]['cubes'].append(dict(origin=r2(o), size=s, uv=uv))

hueso('root', None, [0, 0, 0]); del bones['root']['parent']
for l in ('leg_l', 'leg_r'):
    hueso(l, 'root', G[l]['pivot'])
    for i, q in enumerate(G[l]['cubes']): c(l, q['origin'], q['size'], P if i < 6 else tono(PIEL, 1.12))
hueso('body', 'root', [0, 4, 0]); hueso('falda', 'body', [0, 4.4, 0]); hueso('cuello', 'body', [0, 13+h, 0])
c('body', [-5, 8, -4], [10, 9, 8], T); c('body', [-5.6, 4, -4.5], [11.2, 5, 9], T); c('falda', [-6.3, .7, -5], [12.6, 3.5, 10], T)
c('body', [-2.2, 8, -4.4], [4.4, 9, 1], FO); c('body', [-2.4, 4, -4.9], [4.8, 4.2, 1], FO); c('falda', [-2.7, .7, -5.4], [5.4, 3.5, 1], FO)
c('falda', [-6.4, .5, -5.1], [12.8, .9, 10.2], B)
c('body', [-5.3, 8.4, -4.7], [10.6, 1.4, 9.2], B); c('body', [-1.2, 8.1, -5.2], [2.4, 2, 1], FO)
for s, l in ((1, 'l'), (-1, 'r')):
    X = lambda a, w: a if s == 1 else -a - w
    c('body', [X(2.2, .8), 9.6, -4.6], [.8, 6.4, 1], B); c('body', [X(2.4, .8), 4, -5.1], [.8, 4.4, 1], B); c('falda', [X(2.7, .8), .7, -5.6], [.8, 3.5, 1], B)
    c('cuello', [X(6.7, 1), 15.8, -1.5], [1, 3.6, 7.4], FO); c('cuello', [X(6.6, 1.2), 19.2, -1.5], [1.2, .6, 7.4], B)
    a = 'arm_' + l; hueso(a, 'body', [s*5.6, 15, 0])
    c(a, [X(4.6, 4.6), 13.6, -2.8], [4.6, 2.6, 5.6], FO); c(a, [X(4.5, 4.8), 13.2, -2.9], [4.8, .7, 5.8], B)      # hombrera
    c(a, [X(5.1, 3.4), 9.6, -2], [3.4, 4, 4], T); c(a, [X(4.9, 4.4), 7.2, -2.6], [4.4, 2.8, 5.2], T)                # manga ancha
    c(a, [X(4.8, 4.6), 6.6, -2.7], [4.6, .9, 5.4], B); c(a, [X(5.6, 2.8), 5, -1.5], [2.8, 1.8, 3], P)
    hueso('item_' + l, a, [s*7, 5.2, 0])
c('cuello', [-7.6, 15.8, 5.4], [15.2, 5, 1], FO); c('cuello', [-7.7, 20.6, 5.3], [15.4, .6, 1.2], B)
c('body', [-6.4, 5, 4.6], [12.8, 11, .8], FO); c('falda', [-7.4, 1.2, 5], [14.8, 4.2, .8], FO); c('falda', [-7.5, .7, 4.9], [15, .7, 1], B)
hueso('head', 'body', [0, 13+h, 0])
copia('head', [-6, 13+h, -5], [12, 5, 10], [40, 0]); copia('head', [-5.5, 12.5+h, -5.2], [11, 1.5, 9], [0, 19])
for x in (-1.6, 1): c('head', [x, 16.4+h, -5.2], [.6, .5, .4], tono(PIEL, .55))
for s, l in ((1, 'l'), (-1, 'r')):
    X = lambda a, w: a if s == 1 else -a - w
    c('head', [X(5.5, 1), 13.5+h, -3], [1, 3, 5], tono(PIEL, .84, .9))
    e = 'eye_' + l; hueso(e, 'head', [s*3.5, 18+h, -2.5]); hueso('pupil_' + l, e, [s*3.5, 19.5+h, -5.6]); hueso('brow_' + l, e, [s*3.5, 22.4+h, -4.6])
    c(e, [X(.5, 6), 17+h, -5], [6, 5, 5], P); copia(e, [X(1, 5), 17.5+h, -5.4], [5, 4, 1], [110, 38] if s == 1 else [0, 44])
    c('pupil_' + l, [X(2, 3), 19+h, -5.8], [3, 1, 1], N)
    c('brow_' + l, [X(.2, 6.9), 20.9+h, -6 - s*.01], [6.9, 1.3, 2.2], HH, s*11, [s*3.4, 21.6+h, -5])
    c('head', [X(0, 3.7), 15+h, -6.1 - s*.01], [3.7, 1, 1.2], HH, -s*7, [0, 15.7+h, -6])     # bigote
hueso('beard', 'head', [0, 13+h, -5.6])
c('beard', [-2.4, 9.6+h, -6.1], [4.8, 3.5, 1.2], HH); c('beard', [-1.8, 6+h, -6.3], [3.6, 3.7, 1.1], HH)
c('beard', [-1.1, 2.8+h, -6.4], [2.2, 3.3, 1], HH); c('beard', [-.5, 1+h, -6.35], [1, 1.9, .9], HH)
for n in ('libro', 'hoja'):                 # el libro que lee sentado, el mismo de su hermano
    b = copy.deepcopy(G[n]); b['pivot'][1] += h
    for q in b['cubes']:
        q['origin'][1] += h
        if 'pivot' in q: q['pivot'][1] += h
    bones[n] = b
assert py + fila <= H, py + fila
json.dump({'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': 'geometry.embarraman', 'texture_width': W, 'texture_height': H,
    'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': list(bones.values())}]},
    open(R + 'geo/entity/embarraman.geo.json', 'w'), indent=1)
Image.fromarray(np.clip(A, 0, 255).astype('uint8')).save(R + 'textures/entity/embarraman.png')
# brazo en primera persona: manga, puño de cobre y mano gris
Z = np.zeros((16, 32, 4))
def mancha(x0, y0, x1, y1, p):
    for y in range(y0, y1):
        for x in range(x0, x1): Z[y, x] = tuple(p[RND[x % 64, (y//2) % 64] % len(p)]) + (255,)
mancha(0, 0, 12, 10, T); mancha(12, 0, 24, 6, P); mancha(0, 10, 16, 15, B)
v = np.array(Image.open(R + 'textures/entity/brazo.png').convert('RGBA')); Z[v[..., 3] == 0] = 0
Image.fromarray(np.clip(Z, 0, 255).astype('uint8')).save(R + 'textures/entity/brazo_embarraman.png')
print('ok', len(bones), 'huesos, textura usada hasta', py + fila)
