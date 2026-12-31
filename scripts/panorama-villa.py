"""Convierte seis capturas (panorama_0..5.png) en la panorámica de FancyMenu con luz cálida de tarde. Uso: panorama-villa.py <carpeta> [giro inicial]
Todo el tono sale de la dirección de cada píxel, así las caras empalman sin costuras."""
import sys, os, numpy as np
from PIL import Image
N = 1024; D = 'modpack/overrides/config/fancymenu/panoramas/villa_engrasa/'
os.makedirs(D + 'panorama', exist_ok=True)
u, v = np.meshgrid((np.arange(N) + .5) / N * 2 - 1, (np.arange(N) + .5) / N * 2 - 1)
def direccion(k):
    if k < 4:
        a = np.radians(90 * k); x, y, z = u, -v, np.ones_like(u); x, z = x * np.cos(a) + z * np.sin(a), -x * np.sin(a) + z * np.cos(a)
    elif k == 4: x, y, z = u, np.ones_like(u), v
    else: x, y, z = u, -np.ones_like(u), -v
    n = np.sqrt(x * x + y * y + z * z); return x / n, y / n, z / n
for k in range(6):
    I = np.asarray(Image.open(f'{sys.argv[1]}/panorama_{k}.png').convert('RGB').resize((N, N), Image.LANCZOS)).astype(np.float32) / 255
    x, y, z = direccion(k); L = I.mean(-1, keepdims=True)
    I = np.clip(L + (I - L) * 1.12, 0, 1) * (1.09, .98, .80)                          # sol de tarde
    I = I + (np.array((.055, .030, .012)) * (1 - L))                                     # sombras cálidas
    cielo = np.clip((np.asarray(L)[..., 0] - .52) / .2, 0, 1) * np.clip((y + .12) / .1, 0, 1) # solo lo claro y por encima del horizonte
    g = np.exp(-np.clip(y, 0, 1) / .20)                                                      # franja dorada pegada al horizonte
    m = (cielo * g * .62)[..., None]; I = I * (1 - m) + np.array((1.0, .77, .47)) * m
    I = np.clip(I, 0, 1); I = I * I * (3 - 2 * I) * .35 + I * .65
    Image.fromarray((np.clip(I, 0, 1) * 255).astype('uint8')).save(f'{D}panorama/panorama_{k}.png')
giro = sys.argv[2] if len(sys.argv) > 2 else '10'
open(D + 'properties.txt', 'w').write(f'type = panorama\n\npanorama-meta {{\n  name = villa_engrasa\n  speed = 0.6\n  fov = 78\n  angle = 6\n  start_rotation = {giro}\n}}\n')
