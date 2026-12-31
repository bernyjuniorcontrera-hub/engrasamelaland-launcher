"""
Glitch del fondo del menú: la imagen falla un instante, se queda unos 2 segundos en gris con Embarraman
(el hermano malvado de Engrasaman) en vez de Engrasaman, vuelve a fallar y regresa a la normalidad.

Uso:  python3 glitch.py <carpeta de cuadros normales> <carpeta de cuadros de Embarraman>
Cambia en su sitio los cuadros normales del 110 al 153 (20 cuadros por segundo).
"""
import os, random, sys
from PIL import Image, ImageDraw, ImageEnhance, ImageOps

NORMAL, MALO = sys.argv[1], sys.argv[2]
INICIO, FIN = 112, 151          # en gris con Embarraman: 40 cuadros = 2 segundos

# cuadro: (de dónde sale, fuerza de las franjas; 0 = sin franjas)
PLAN = {110: ('normal', 0.7), 111: ('malo', 0.9)}
PLAN.update({f: ('malo', 0) for f in range(INICIO, FIN + 1)})
PLAN.update({152: ('malo', 0.9), 153: ('normal', 0.6)})


def gris(im):
    return ImageEnhance.Brightness(ImageOps.grayscale(im)).enhance(1.3).convert('RGB')


def franjas(g, fuerza, semilla):
    random.seed(semilla)
    W, H = g.size
    k = W / 960  # las medidas se pensaron a 960 de ancho
    out = g.copy()
    y = 0
    while y < H:
        h = max(2, int(random.randint(6, 40) * k))
        if random.random() < 0.35 * fuerza:
            dx = int(random.randint(-70, 70) * k)
            out.paste(g.crop((0, y, W, min(H, y + h))), (dx, y))
            if dx > 0:
                out.paste(g.crop((W - dx, y, W, min(H, y + h))), (0, y))
            elif dx < 0:
                out.paste(g.crop((0, y, -dx, min(H, y + h))), (W + dx, y))
        y += h
    d = ImageDraw.Draw(out)
    for _ in range(int(6 * fuerza)):
        yy = random.randint(0, H - 3)
        d.rectangle((0, yy, W, yy + max(1, int(random.randint(1, 3) * k))), fill=(245, 245, 245))
    return out


for f, (fuente, fuerza) in PLAN.items():
    ruta = os.path.join(MALO if fuente == 'malo' else NORMAL, f'c{f:04d}.png')
    if not os.path.exists(ruta):
        print('falta', ruta)
        continue
    g = gris(Image.open(ruta).convert('RGB'))
    if fuerza:
        g = franjas(g, fuerza, f)
    g.save(os.path.join(NORMAL, f'c{f:04d}.png'))
print('glitch listo: cuadros 110 a 153')
