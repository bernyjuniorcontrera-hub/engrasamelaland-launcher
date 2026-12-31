"""Arma las pantallas de Cuentos para FancyMenu (menú, pausa, conectando, cargando, desconectado).
Medidas en píxeles de 1920x1080; en el juego se escalan solas a cualquier pantalla. Uso: python3 scripts/menu-cuentos.py"""
import re, uuid
from PIL import Image
B = 'modpack/overrides/config/fancymenu/'; C = B + 'customization/engrasamelaland_'
IMG = '[source:local]/config/fancymenu/assets/engrasamelaland/'
PANO = 'villa_engrasa'
uid = lambda k: str(uuid.uuid5(uuid.NAMESPACE_DNS, 'cuentos.' + k)) + '-1798000000000'

def caja(tipo, d): return tipo + ' {\n' + ''.join(f'  {k} = {v}\n' for k, v in d.items()) + '}\n\n'
def meta(ident, detras=True): return 'type = fancymenu_layout\n\n' + caja('layout-meta', dict(identifier=ident, render_custom_elements_behind_vanilla=str(detras).lower(), last_edited_time=1798000000000, is_enabled='true', widget_identifier_revision=2, randommode='false', randomgroup=1, randomonlyfirsttime='false', layout_index=0))
ESCALA = caja('customization', dict(action='setscale', scale=4)) + caja('customization', dict(action='autoscale', basewidth=1920, baseheight=1080)) + caja('customization', dict(action='backgroundoptions', keepaspectratio='true'))
LISTA = caja('scroll_list_customization', dict(show_screen_background_overlay_on_custom_background='false', apply_vanilla_background_blur='false'))
FONDO_PANO = caja('menu_background', dict(instance_identifier=uid('pano'), background_type='panorama', show_background='true', panorama_name=PANO))
def base(k): return dict(instance_identifier=k, appearance_delay='no_delay', fade_in_v2='no_fading', fade_out='no_fading', auto_sizing='false', sticky_anchor='false', stay_on_screen='false', enable_parallax='false', load_once_per_session='false', base_opacity=1.0)
def sitio(ancla, x, y, w, h):
    """x,y,w,h en píxeles de 1920x1080 -> unidades de interfaz (4 px) desde el ancla."""
    ox = {'left': 0, 'centered': 960, 'right': 1920}[ancla.split('-')[1]]; oy = {'top': 0, 'mid': 540, 'bottom': 1080}[ancla.split('-')[0]]
    for v in (x, y, w, h): assert v % 4 == 0, (x, y, w, h)
    return dict(anchor_point=ancla, x=(x - ox) // 4, y=(y - oy) // 4, width=w // 4, height=h // 4, stretch_x='false', stretch_y='false')
def imagen(k, f, ancla, x, y, w, h, llena=False):
    d = {'element_type': 'image', **base('cuentos_' + k), **sitio(ancla, x, y, w, h), 'source': IMG + f, 'repeat_texture': 'false', 'nine_slice_texture': 'false', 'image_tint': '#FFFFFF'}
    if llena: d['stretch_x'] = d['stretch_y'] = 'true'
    return caja('element', d)
def boton(k, f, ancla, x, y, w, h, accion=None, valor='', vanilla=None):
    b, a = uid('b' + k), uid('a' + k); d = {'button_element_executable_block_identifier': b}
    if accion: d[f'[executable_action_instance:{a}][action_type:{accion}]'] = valor
    d[f'[executable_block:{b}][type:generic]'] = f'[executables:{a + ";" if accion else ""}]'
    d |= {'backgroundnormal': f'{IMG}cuentos/{f}.png', 'backgroundhovered': f'{IMG}cuentos/{f}_encima.png', 'background_texture_inactive': f'{IMG}cuentos/{f}.png', 'restartbackgroundanimations': 'true', 'nine_slice_custom_background': 'false', 'transparent_background': 'false', 'label': ' ', 'hoverlabel': ' ', 'navigatable': 'true', 'is_template': 'false',
          'element_type': 'vanilla_button' if vanilla else 'custom_button', **base(vanilla or 'cuentos_' + k), **sitio(ancla, x, y, w, h)}
    if vanilla: d |= {'automated_button_clicks': 0, 'is_hidden': 'false'}
    return caja('vanilla_button' if vanilla else 'element', d)
def ocultos(texto, menos):
    """Los botones de Minecraft que ya estaban escondidos en la pantalla, tal cual."""
    o = ''
    for m in re.finditer(r'^vanilla_button \{\n.*?^\}\n', texto, re.S | re.M):
        i = re.search(r'instance_identifier = (.*)', m[0])[1]
        if i not in menos and 'is_hidden = true' in m[0]: o += m[0] + '\n'
    return o

# ---------- texturas que se generan aquí ----------
def sombra(f, fn):
    im = Image.new('RGBA', (240, 135)); im.putdata([(8, 6, 8, max(0, min(255, int(fn(x / 239, y / 134))))) for y in range(135) for x in range(240)]); im.save(B + 'assets/engrasamelaland/cuentos/' + f)
suave = lambda t: max(0, min(1, t)) ** 2 * (3 - 2 * max(0, min(1, t)))
sombra('sombra_carga.png', lambda x, y: 150 * suave(1 - ((x - .5) ** 2 / .16 + (y - .27) ** 2 / .13)) + 120 * suave((y - .72) / .28) + 60 * suave((abs(x - .5) - .3) / .2))
sombra('sombra_pausa.png', lambda x, y: 95 + 110 * suave(1 - ((x - .5) / .34) ** 2))
def placa(f, luz, oro, som, fondo, w=200, punta=5):
    h = 20; im = Image.new('RGBA', (w, h)); P = im.load()
    for y in range(h):
        m = round(abs(y - 9.5) / 10 * punta)
        for x in range(w):
            q = min(x, w - 1 - x) - m; v = min(y, h - 1 - y); d = min(q, v)
            if q < 0: continue
            P[x, y] = (28, 12, 6, 255) if d == 0 else ((*(luz if y < 3 else som if y > h - 4 else oro), 255) if d == 1 else (*((24, 10, 5) if d == 2 and fondo[0][0] < 100 else fondo[min(2, y * 3 // h)]), 255))
    im.save(B + 'assets/engrasamelaland/cuentos/' + f)
placa('boton.png', (255, 226, 134), (236, 166, 50), (150, 80, 20), [(74, 38, 18), (58, 28, 13), (46, 21, 10)])
placa('boton_encima.png', (255, 250, 214), (255, 206, 96), (214, 128, 30), [(150, 84, 26), (128, 66, 20), (104, 50, 15)])
placa('boton_apagado.png', (120, 104, 84), (98, 82, 64), (66, 52, 40), [(44, 34, 28), (38, 29, 24), (32, 24, 20)])
placa('barra.png', (150, 80, 20), (118, 62, 18), (96, 50, 15), [(24, 10, 5), (30, 14, 7), (36, 17, 9)])
placa('tirador.png', (255, 240, 180), (246, 186, 74), (150, 80, 20), [(236, 166, 50), (214, 140, 38), (180, 104, 26)], 8, 0)
placa('tirador_encima.png', (255, 252, 226), (255, 222, 130), (214, 128, 30), [(255, 214, 110), (250, 192, 80), (230, 160, 56)], 8, 0)

# ---------- menú ----------
viejo = open(C + 'titulo.txt').read()
servidor = re.search(r'action_type:joinserver\] = (.*)', viejo)[1]
s = meta('title_screen') + caja('menu_background', dict(instance_identifier=uid('video'), background_type='video', show_background='true', source=IMG + 'cuentos/fondo.mp4', loop='true', volume=0.0, sound_source='master', parallax='false', play_in_editor='true')) + ESCALA + LISTA
s += imagen('sombra', 'cuentos/sombra_menu.png', 'top-left', 0, 0, 1920, 1080, True)
s += imagen('estudio', 'cuentos/estudio.png', 'mid-left', 284, 136, 292, 32) + imagen('titulo', 'cuentos/titulo.png', 'mid-left', 40, 180, 780, 300)
s += boton('jugar', 'jugar', 'mid-left', 128, 528, 604, 176, 'joinserver', servidor)
s += boton('opciones', 'opciones', 'mid-left', 128, 704, 604, 72, vanilla='mc_titlescreen_options_button')
s += boton('mods', 'mods', 'mid-left', 128, 776, 604, 76, 'opengui', 'net.neoforged.neoforge.client.gui.ModListScreen')
s += boton('salir', 'salir', 'mid-left', 128, 852, 604, 76, vanilla='mc_titlescreen_quit_button')
s += ocultos(viejo, ())
cop = re.search(r'^vanilla_button \{\n(?:(?!^\}).)*title_screen_copyright_button.*?^\}\n', viejo, re.S | re.M)[0]
for k, v in dict(anchor_point='bottom-left', x=2, y=-11, base_opacity=0.45).items(): cop = re.sub(rf'^  {k} = .*', f'  {k} = {v}', cop, flags=re.M)
open(C + 'titulo.txt', 'w').write(s + cop)

# ---------- pausa ----------
viejo = open(C + 'pausa.txt').read()
s = meta('pause_screen') + ESCALA + LISTA + imagen('sombra', 'cuentos/sombra_pausa.png', 'top-left', 0, 0, 1920, 1080, True)
s += imagen('estudio', 'cuentos/estudio.png', 'mid-centered', 816, 120, 292, 32) + imagen('titulo', 'cuentos/titulo.png', 'mid-centered', 572, 160, 780, 300)
X = 660
s += boton('volver', 'volver', 'mid-centered', X, 508, 604, 176, vanilla='pause_return_to_game_button')
s += boton('opciones', 'opciones', 'mid-centered', X, 684, 604, 72, vanilla='pause_options_button')
s += boton('mods', 'mods', 'mid-centered', X, 756, 604, 76, 'opengui', 'net.neoforged.neoforge.client.gui.ModListScreen')
s += boton('desconectar', 'desconectar', 'mid-centered', X, 832, 604, 72, 'disconnect_server_or_world', 'title_screen')
open(C + 'pausa.txt', 'w').write(s + ocultos(viejo, ()))

# ---------- entrar al mundo ----------
def carga(ident, f, y=48, extra=''):
    t = meta(ident) + FONDO_PANO + ESCALA + LISTA + imagen('sombra', 'cuentos/sombra_carga.png', 'top-left', 0, 0, 1920, 1080, True)
    t += imagen('titulo', 'cuentos/titulo.png', 'top-centered', 648, y, 624, 240)
    open(C + f + '.txt', 'w').write(t + extra)
carga('connect_screen', 'conectar'); carga('receiving_level_screen', 'recibiendo'); carga('level_loading_screen', 'entrada', 24); carga('progress_screen', 'progreso', 440)
v = open(C + 'desconectado.txt').read()
carga('disconnected_screen', 'desconectado', 24, re.search(r'^layout_action_executable_blocks \{.*?^\}\n', v, re.S | re.M)[0])

# ---------- opciones generales: la misma panorámica y los mismos botones en el resto de pantallas ----------
o = open(B + 'options.txt').read()
def pon(k, v):
    global o; o, n = re.subn(rf"^(\w:{k}) = '.*';", lambda m: f"{m[1]} = '{v}';", o, flags=re.M); assert n == 1, (k, n)
pon('custom_window_title', 'Cuentos'); pon('global_background_panorama', PANO)
for k, f in (('normal', 'boton'), ('hover', 'boton_encima'), ('inactive', 'boton_apagado')): pon('global_button_background_' + k, f'{IMG}cuentos/{f}.png')
pon('global_button_background_nine_slice', 'true')
for l, n in (('top', 4), ('bottom', 4), ('left', 8), ('right', 8)): pon('global_button_background_nine_slice_border_' + l, n)
pon('global_slider_background', IMG + 'cuentos/barra.png'); pon('global_slider_background_nine_slice', 'true')
for l, n in (('top', 4), ('bottom', 4), ('left', 8), ('right', 8)): pon('global_slider_background_nine_slice_border_' + l, n)
pon('global_slider_handle_normal', IMG + 'cuentos/tirador.png'); pon('global_slider_handle_hover', IMG + 'cuentos/tirador_encima.png')
pon('global_slider_label_base_color', '#FFF0CE'); pon('global_slider_label_hover_color', '#FFFFFF')
pon('global_button_label_base_color', '#FFF0CE'); pon('global_button_label_hover_color', '#FFFFFF')
open(B + 'options.txt', 'w').write(o)
