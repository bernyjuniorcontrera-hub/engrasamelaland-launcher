"""
Glitch del fondo del menú: por un instante la imagen falla y Engrasaman se cambia por Embarraman,
con toda la escena en tres tonos (gris claro, negro y blanco) y franjas corridas.

Uso:  python3 glitch.py <carpeta de cuadros normales> <carpeta de cuadros de Embarraman>
Cambia en su sitio los cuadros normales del glitch (c0116.png ... c0125.png).
"""
import os, random, sys
from PIL import Image, ImageDraw, ImageOps

NORMAL, MALO = sys.argv[1], sys.argv[2]

# cuadro: (de dónde sale, fuerza de las franjas)
PLAN = {
    116: ('normal', 0.5),   # empieza a fallar
    117: (None, 0),         # un cuadro limpio, como un parpadeo
    118: ('normal', 0.7),
    119: ('malo', 0.8),     # Embarraman
    120: ('malo', 0.6),
    121: ('malo', 0.9),
    122: ('malo', 0.5),
    123: ('malo', 0.8),
    124: ('malo', 0.7),
    125: ('normal', 0.6),   # vuelve
}
NEGRO, GRIS, BLANCO = 20, 190, 245


def tres_tonos(im):
    g = ImageOps.grayscale(im)
    return g.point(lambda v: NEGRO if v < 40 else (GRIS if v < 150 else BLANCO)).convert('RGB')


def glitch(im, fuerza, semilla):
    random.seed(semilla)
    W, H = im.size
    k = W / 960  # las medidas se pensaron a 960 de ancho
    g = tres_tonos(im)
    out = g.copy()
    # franjas corridas, sin tapar la cara del personaje (franja de en medio)
    libre = (int(H * 0.28), int(H * 0.61))
    y = 0
    while y < H:
        h = int(random.randint(6, 40) * k)
        if random.random() < 0.35 * fuerza and not (libre[0] <= y <= libre[1]):
            dx = int(random.randint(-70, 70) * k)
            banda = g.crop((0, y, W, min(H, y + h)))
            out.paste(banda, (dx, y))
            if dx > 0:
                out.paste(g.crop((W - dx, y, W, min(H, y + h))), (0, y))
            elif dx < 0:
                out.paste(g.crop((0, y, -dx, min(H, y + h))), (W + dx, y))
        y += h
    d = ImageDraw.Draw(out)
    for _ in range(int(6 * fuerza)):
        yy = random.randint(0, H - 3)
        d.rectangle((0, yy, W, yy + max(1, int(random.randint(1, 3) * k))), fill=(BLANCO,) * 3)
    return out


for f, (fuente, fuerza) in PLAN.items():
    if fuente is None:
        continue
    carpeta = MALO if fuente == 'malo' else NORMAL
    ruta = os.path.join(carpeta, f'c{f:04d}.png')
    if not os.path.exists(ruta):
        print('falta', ruta)
        continue
    glitch(Image.open(ruta).convert('RGB'), fuerza, f).save(os.path.join(NORMAL, f'c{f:04d}.png'))
    print('glitch', f, fuente)
