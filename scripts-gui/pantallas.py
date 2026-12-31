"""Estilo de Cuentos (marrón y dorado) para inventario, cofres, libro de recetas, JEI y libros de cuentos.
Uso (una sola vez sobre las texturas de pergamino): python3 pantallas.py <recursos del mod> <carpeta con el paquete de JEI> <texturas originales de JEI>"""
import sys, glob, os, re, json, shutil, numpy as np
from PIL import Image
from scipy import ndimage as nd
MC = sys.argv[1] + '/assets/minecraft/textures/gui/'
LUZ, ORO, SOM, BOR, HUN = (255,226,134), (236,166,50), (150,80,20), (28,12,6), (24,10,5)
PANEL, CAS, CAS_O, CAS_L, APAG = (58,28,13), (30,14,7), (18,8,4), (108,60,26), (98,58,30)
X = {(232,211,160):PANEL,(240,222,174):PANEL,(221,198,144):PANEL,(207,181,124):PANEL,(211,186,134):PANEL,(218,195,141):PANEL,
 (196,168,116):CAS,(180,151,100):CAS,(178,149,100):CAS,(172,141,93):CAS,(190,162,112):CAS,(110,80,44):CAS_O,(111,81,44):CAS_O,(248,236,204):CAS_L,(240,225,186):CAS_L,
 (42,26,10):(20,9,5),(51,33,14):(20,9,5),(82,58,30):HUN,(60,40,19):HUN,(255,234,120):LUZ,(161,107,36):SOM,(214,177,38):ORO,(150,116,70):CAS_L,(164,132,84):CAS_L,
 (81,73,58):(74,38,18),(160,145,114):(96,50,24),(84,76,59):BOR,(224,202,159):ORO,(107,97,76):(96,50,24),(33,29,23):CAS_O,(51,46,36):CAS_O,
 (182,136,174):(150,84,26),(250,185,239):LUZ,(101,76,97):(80,40,14),(119,120,160):(150,84,26),(78,71,55):CAS,(109,99,77):APAG,(41,37,28):CAS_O}
FIJOS = [(255,0,0),(150,35,0),(186,55,15),(214,190,150),(153,135,108)]
def otro(c):
    """Colores sueltos del pergamino que quedan: misma luz invertida dentro del marrón. Lo que no es pergamino no se toca."""
    r,g,b = c
    if c in FIJOS or not (r >= g >= b and r - b > 18 and r - b < 95 and g > r * .6): return c
    k = min(1, (r+g+b) / 720); return tuple(int(a + (z - a) * k) for a, z in zip((20,9,5), (120,66,30)))
def recolor(f):
    a = np.array(Image.open(f).convert('RGBA')); o = a.copy(); rgb = a[..., :3]
    cl = [tuple(int(v) for v in c) for c in np.unique(rgb[a[..., 3] > 0].reshape(-1, 3), axis=0)]
    for c in cl: o[(rgb == c).all(-1) & (a[..., 3] > 0), :3] = X.get(c) or otro(c)
    n = os.path.basename(f)[:-4]
    if '/gui/container/' in f:
        # flechas y signos: manchas del color de la casilla que no tienen el borde oscuro de una casilla
        if n not in ('furnace', 'smoker', 'blast_furnace', 'brewing_stand', 'crafter', 'loom', 'tab_inventory'):
            hueco = np.isin(rgb.astype(int) @ [65536, 256, 1], [196*65536+168*256+116, 180*65536+151*256+100]) & (a[..., 3] > 0)
            borde = (rgb == (110,80,44)).all(-1); lab, k = nd.label(hueco, np.ones((3,3)))
            for i in range(1, k + 1):
                m = lab == i
                if m.sum() < 400 and not (nd.binary_dilation(m) & borde).any(): o[m, :3] = ORO
        # remaches en las esquinas de la placa
        lab, k = nd.label(a[..., 3] > 0); ys, xs = np.where(lab == lab[8, 8]) if lab[8, 8] else ([], [])
        if len(ys) > 9000:
            x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
            for cx, cy in ((x0+4,y0+4),(x1-4,y0+4),(x0+4,y1-4),(x1-4,y1-4)):
                if (o[cy-1:cy+2, cx-1:cx+2, :3] == PANEL).all():
                    for dx, dy in ((1,0),(-1,0),(0,1),(0,-1)): o[cy+dy, cx+dx, :3] = ORO
                    o[cy, cx, :3] = LUZ
    if n in ('burn_progress', 'brew_progress', 'bubbles', 'trade_arrow'):   # lo que se llena o señala, en dorado
        o[(o[..., :3] == CAS_L).all(-1), :3] = ORO
    Image.fromarray(o).save(f)

class T:
    """Lienzo pequeño con las piezas del estilo."""
    def __init__(s, w, h): s.a = np.zeros((h, w, 4), 'uint8')
    def r(s, x, y, w, h, c): s.a[y:y+h, x:x+w] = c + (255,)
    def placa(s, x, y, w, h, f, luz=LUZ, oro=ORO, som=SOM, bor=BOR, esq=True):
        s.r(x, y, w, h, bor); s.r(x+1, y+1, w-2, h-2, oro); s.r(x+1, y+1, w-2, 1, luz); s.r(x+1, y+h-2, w-2, 1, som); s.r(x+2, y+2, w-4, h-4, HUN)
        for i in range(3):
            y0, y1 = y+3+(h-6)*i//3, y+3+(h-6)*(i+1)//3; s.r(x+3, y0, w-6, y1-y0, f[i])
        if esq:
            for q, p in ((x,y),(x+w-1,y),(x,y+h-1),(x+w-1,y+h-1)): s.a[p, q] = 0
    def hueco(s, x, y, w, h): s.r(x, y, w, h, CAS_L); s.r(x, y, w-1, h-1, CAS_O); s.r(x+1, y+1, w-2, h-2, CAS)
    def dib(s, x, y, P, c):
        for j, f in enumerate(P):
            for i, ch in enumerate(f):
                if ch in c: s.a[y+j, x+i] = c[ch] + (255,)
    def remaches(s, x, y, w, h):
        for cx, cy in ((x+4,y+4),(x+w-5,y+4),(x+4,y+h-5),(x+w-5,y+h-5)):
            for dx, dy in ((0,0),(1,0),(-1,0),(0,1),(0,-1)): s.a[cy+dy, cx+dx] = (LUZ if dx == dy == 0 else ORO) + (255,)
    def ya(s, f, giro=False): os.makedirs(os.path.dirname(f), exist_ok=True); Image.fromarray(s.a[:, ::-1] if giro else s.a).save(f)
N3, ON, FL, NO = [(74,38,18),(58,28,13),(46,21,10)], [(150,84,26),(128,66,20),(104,50,15)], [PANEL]*3, [(40,20,12)]*3
APA = dict(luz=APAG, oro=(84,48,24), som=(60,32,16))
LIB = ['..oooooooooo','.ommmmmmmmdo','.omLLLLLLmdo','.ommmmmmmmdo','.omccccccmdo','.omccccccmdo','.ommmmmmmmdo','.opppppppppo','.oPPPPPPPPPo','..ooooooooo.']
LC = dict(o=BOR, m=(178,92,30), d=(120,58,18), L=LUZ, c=ORO, p=(255,240,206), P=(214,190,140))

def recetas():
    S = MC + 'sprites/recipe_book/'
    t = T(256, 256); t.placa(1, 1, 147, 166, FL); t.remaches(1, 1, 147, 166); t.hueco(25, 13, 84, 16)
    t.dib(14, 17, ['.ooo...','o...o..','o...o..','o...o..','.ooo...','....o..','.....o.','......o'], {'o': ORO}); t.ya(MC + 'recipe_book.png')
    for f, on in (('button', 0), ('button_highlighted', 1)): t = T(20, 18); t.placa(0, 0, 20, 18, ON if on else N3); t.dib(3, 4, LIB, LC); t.ya(S + f + '.png')
    MESA = ['LLL.LLL.LLL','LLL.LLL.LLL','...........','LLL.LLL.LLL','LLL.LLL.LLL']; FUE = ['....L......','...LL..L...','...LoL.LL..','..LooLLoL..','..LoooooL..','...LoooL...']
    for pre, ic in (('', MESA), ('furnace_', FUE)):
        for en in (0, 1):
            for hi in (0, 1):
                t = T(26, 16); t.placa(0, 0, 26, 16, ON if en else N3, **({'oro': LUZ} if hi else {}))
                t.dib(7, 5, ic, dict(L=(255,240,206) if en else ORO if hi else (176,112,44), o=(255,250,214) if en else SOM)); t.ya(S + f'{pre}filter_{"enabled" if en else "disabled"}{"_highlighted" if hi else ""}.png')
    P = ['....LL','...LLo','..LLo.','.LLo..','LLo...','.LLo..','..LLo.','...LLo','....LL']
    for hi in (0, 1):
        for f, g in (('backward', 0), ('forward', 1)): t = T(12, 17); t.dib(3, 4, P, dict(L=LUZ if hi else ORO, o=SOM)); t.ya(S + f'page_{f}{"_highlighted" if hi else ""}.png', g)
    for many in (0, 1):
        for cr in (0, 1):
            t = T(25, 25)
            if many: t.placa(1, 1, 24, 24, NO, **APA)
            t.placa(0, 0, 24 if not many else 23, 24 if not many else 23, [(82,43,20),(72,37,17),(62,31,14)] if cr else NO, **({} if cr else APA)); t.ya(S + f'slot_{"many_" if many else ""}{"craftable" if cr else "uncraftable"}.png')
    for pre in ('crafting', 'furnace'):
        for dis in (0, 1):
            for hi in (0, 1): t = T(24, 24); t.placa(0, 0, 24, 24, ON if hi and not dis else NO if dis else N3, **(APA if dis and not hi else {})); t.ya(S + f'{pre}_overlay{"_disabled" if dis else ""}{"_highlighted" if hi else ""}.png')
    t = T(32, 32); t.placa(0, 0, 32, 32, FL); t.ya(S + 'overlay_recipe.png'); open(S + 'overlay_recipe.png.mcmeta', 'w').write('{"gui":{"scaling":{"type":"nine_slice","width":32,"height":32,"border":4}}}')
    for f, on in (('tab', 0), ('tab_selected', 1)):
        t = T(35, 27); z = T(44, 27); z.placa(0 if on else 3, 0, 40, 27, FL if on else [(36,17,9)]*3); t.a[:] = z.a[:, :35]
        if not on: t.a[:, 32:] = 0
        t.ya(S + f + '.png')

def jei(D, R):
    D += '/assets/jei/'; S = D + 'textures/gui/sprites/'; R += '/'
    V = D + 'textures/jei/atlas/gui/'                                  # carpeta de las versiones de JEI anteriores a la 19.8x
    def g(n, t):
        for d in (S, V): t.ya(d + n + '.png'); (os.path.exists(R + n + '.png.mcmeta') and shutil.copy(R + n + '.png.mcmeta', d + n + '.png.mcmeta'))
        if n == 'brewing_stand_background_v2': t.ya(V + 'brewing_stand_background.png')
    for n in ('gui_background_v2', 'ingredient_list_background_v2', 'bookmark_list_background_v2', 'interactive_ingredient_tooltip_background'): t = T(64, 64); t.placa(0, 0, 64, 64, FL); g(n, t)
    for n in ('single_recipe_background_v2', 'recipe_preview_background_v2'): t = T(64, 64); t.r(0, 0, 64, 64, CAS_L); t.r(1, 1, 62, 62, (50,24,11)); g(n, t)
    for n in ('slot', 'ingredient_list_slot_background_v2', 'bookmark_list_slot_background_v2', 'recipe_catalyst_slot_background_v2'): t = T(18, 18); t.hueco(0, 0, 18, 18); g(n, t)
    t = T(26, 26); t.hueco(0, 0, 26, 26); g('output_slot', t); t = T(14, 50); t.hueco(0, 0, 14, 50); g('scrollbar_background_v2', t); t = T(20, 20); t.hueco(0, 0, 20, 20); g('search_background_v2', t)
    t = T(12, 15); t.r(0, 0, 12, 15, SOM); t.r(0, 0, 11, 14, LUZ); t.r(1, 1, 10, 13, ORO); g('scrollbar_marker_v2', t)
    for n, f, k in (('button_enabled_v2', N3, {}), ('button_disabled_v2', NO, APA), ('button_highlight_v2', ON, {'oro': LUZ}), ('button_pressed_v2', NO, {}), ('button_pressed_highlight_v2', ON, {})): t = T(20, 20); t.placa(0, 0, 20, 20, f, **k); g(n, t)
    for n, f in (('tab_selected', FL), ('tab_unselected', [(36,17,9)]*3)): z = T(24, 30); z.placa(0, 0, 24, 30, f); t = T(24, 24); t.a[:] = z.a[:24]; g(n, t)
    for n, izq in (('catalyst_tab_v2', 1), ('recipe_options_tab_v2', 1)): z = T(34, 28); z.placa(0, 0, 34, 28, FL); t = T(28, 28); t.a[:] = z.a[:, :28]; g(n, t)
    for f in glob.glob(R + '**/*.png', recursive=True):            # iconos grises: el mismo dibujo en dorado
        n = f[len(R):-4]
        if os.path.exists(S + n + '.png') or n in ('exclusion_area_shadow', 'completion_overlay_background', 'icons/info', 'icons/config_button_cheat', 'icons/flame', 'brewing_stand_blaze_heat'): continue
        a = np.array(Image.open(f).convert('RGBA')); q = a[..., :3].astype(float); gris = (q.max(-1) - q.min(-1) < 14); L = q.mean(-1)
        k = np.stack([np.interp(L, [0, 60, 139, 198, 255], v) for v in ((28,120,214,246,255),(12,62,140,190,240),(6,20,40,84,206))], -1)
        if n == 'brewing_stand_background_v2': k = np.stack([np.interp(L, [0, 55, 100, 139, 255], v) for v in ((18,18,74,30,108),(8,8,38,14,60),(4,4,18,7,26))], -1)
        a[..., :3][gris] = k[gris]; t = T(1, 1); t.a = a; g(n, t)
    C = 'F0D8A8'; json.dump({k: '0xFF' + C for k in ('recipeTextWidgetText', 'recipeScrollBoxText', 'recipeBrewingStepsText', 'recipeCompostingChanceText', 'recipeCookingExperienceText', 'recipeCookingTimeText', 'recipeFuelSmeltCountText', 'tagInformationText')}
        | {'recipeCategoryTitleText': '0xFFFFF0CE', 'searchFieldText': '0xFFFFF0CE', 'pageNavigationText': '0xFFFFF0CE', 'lookupHistoryLine': '0xFF965014'}, open(D + 'gui/colors.json', 'w') if os.makedirs(D + 'gui', exist_ok=True) is None else None, indent=1)

for f in glob.glob(MC + 'container/**/*.png', recursive=True) + glob.glob(MC + 'sprites/container/**/*.png', recursive=True): recolor(f)
recetas(); jei(sys.argv[2], sys.argv[3])
def grises(f, sal, X=([0, 55, 85, 139, 170, 198, 230, 255], [(28,12,6),(18,8,4),(30,14,7),(30,14,7),(46,21,10),(58,28,13),(150,80,20),(236,166,50)]), luz=False):
    a = np.array(Image.open(f).convert('RGBA')); q = a[..., :3].astype(float); m = (q.max(-1) - q.min(-1) < 14); L = q.mean(-1)
    k = np.stack([np.interp(L, X[0], [c[i] for c in X[1]]) for i in range(3)], -1); a[..., :3][m] = k[m]
    rosa = (~m) & (q[..., 0] > q[..., 1] + 25) & (abs(q[..., 1] - q[..., 2]) < 25) & (a[..., 3] > 0) & (L < 190)
    if luz: a[..., :3][rosa] = (96, 26, 14)                       # la papelera a punto de borrar
    else: a[..., :3][(q[..., 2] > q[..., 0] + 20)] = (150, 84, 26)  # botones señalados: azul -> encendido
    os.makedirs(os.path.dirname(sal), exist_ok=True); Image.fromarray(a).save(sal)
if len(sys.argv) > 4: grises(sys.argv[4] + '/trash/common/src/main/resources/assets/trashslot/textures/gui/slot.png', sys.argv[2] + '/assets/trashslot/textures/gui/slot.png', luz=True); grises(sys.argv[4] + '/quark/src/main/resources/assets/quark/textures/gui/general_icons.png', sys.argv[2] + '/assets/quark/textures/gui/general_icons.png')

# cubo de la papelera en dorado, para que se vea sobre la casilla oscura
f = sys.argv[4] + '/trash/common/src/main/resources/assets/trashslot/textures/item/trashcan.png'; a = np.array(Image.open(f).convert('RGBA')); L = a[..., :3].mean(-1); v = a[..., 3] > 0
lo, hi = L[v].min(), max(L[v].max(), L[v].min() + 1); k = (L - lo) / (hi - lo)
a[..., :3] = np.stack([np.interp(k, [0, .5, 1], c) for c in ((236, 246, 255), (166, 196, 226), (50, 90, 134))], -1); os.makedirs(sys.argv[2] + '/assets/trashslot/textures/item', exist_ok=True); Image.fromarray(a).save(sys.argv[2] + '/assets/trashslot/textures/item/trashcan.png')
# cuadros de texto (buscadores): hueco oscuro con borde de bronce, dorado al escribir
for n, c in (('text_field', CAS_L), ('text_field_highlighted', ORO)):
    t = T(200, 20); t.r(0, 0, 200, 20, c); t.r(1, 1, 198, 18, CAS); t.ya(MC + f'sprites/widget/{n}.png'); open(MC + f'sprites/widget/{n}.png.mcmeta', 'w').write('{"gui":{"scaling":{"type":"nine_slice","width":200,"height":20,"border":1}}}')
