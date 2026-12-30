# Generar muchos candidatos por item, limpiarlos como pixel art y quedarse con los mejores
import numpy as np, torch
from modelo import mezcla
@torch.no_grad()
def lote(ema, c, inicio, fuerzas, pasos=50, cfg=3.0, sem=0):
    """SDEdit en lote: cada muestra arranca desde su propia fuerza (0..1)."""
    g = torch.Generator().manual_seed(sem)
    B = c.shape[0]; f = fuerzas.float()
    x = torch.randn(B, 4, 16, 16, generator=g)
    a, s_ = mezcla(f); x = a[:, None, None, None] * inicio + s_[:, None, None, None] * x
    nul = torch.zeros_like(c)
    for k in range(pasos):
        t = f * (1 - k / pasos); t2 = f * (1 - (k + 1) / pasos)
        v = ema(torch.cat([x, x]), torch.cat([t, t]), torch.cat([c, nul]))
        vc, vu = v.chunk(2); v = vu + cfg * (vc - vu)
        a, s_ = mezcla(t); a = a[:, None, None, None]; s_ = s_[:, None, None, None]
        x0 = (a * x - s_ * v).clamp(-1, 1); eps = (x - a * x0) / s_.clamp(min=1e-4)
        a2, s2 = mezcla(t2); x = a2[:, None, None, None] * x0 + s2[:, None, None, None] * eps
    return x0
def a_rgba(x):
    a = ((x.permute(0, 2, 3, 1).numpy() + 1) / 2).clip(0, 1)
    al = a[..., 3] > 0.5
    out = np.zeros(a.shape[:3] + (4,), np.uint8)
    out[..., :3] = (a[..., :3] * 255).round(); out[..., 3] = al * 255
    out[~al] = 0
    return out
V4 = [(0, 1), (1, 0), (0, -1), (-1, 0)]
V8 = V4 + [(1, 1), (1, -1), (-1, 1), (-1, -1)]
def vecinos(m, y, x, vs):
    for dy, dx in vs:
        yy, xx = y + dy, x + dx
        if 0 <= yy < 16 and 0 <= xx < 16: yield yy, xx
def limpiar(im, max_col=16, junta=22.0):
    """Paleta reducida (como el pixel art de verdad) + quitar píxeles sueltos."""
    im = im.copy(); al = im[..., 3] > 0
    # 1) bordes: quitar motas sueltas y tapar huecos
    for _ in range(2):
        nal = al.copy()
        for y in range(16):
            for x in range(16):
                n = sum(al[yy, xx] for yy, xx in vecinos(al, y, x, V4))
                if al[y, x] and n <= 1: nal[y, x] = False
                if not al[y, x] and n >= 3: nal[y, x] = True
        al = nal
    # rellenar color de huecos tapados con la media de vecinos
    for y in range(16):
        for x in range(16):
            if al[y, x] and im[y, x, 3] == 0:
                vs = [im[yy, xx, :3].astype(float) for yy, xx in vecinos(al, y, x, V8) if im[yy, xx, 3] > 0]
                im[y, x, :3] = np.mean(vs, 0) if vs else 0
    px = im[al][:, :3].astype(float)
    if len(px) == 0: return im
    # 2) k-means con unión de colores parecidos
    rng = np.random.default_rng(0)
    k = min(max_col, len(px)); C = px[rng.choice(len(px), k, replace=False)]
    for _ in range(25):
        d = ((px[:, None] - C[None]) ** 2).sum(-1); l = d.argmin(1)
        C = np.array([px[l == i].mean(0) if (l == i).any() else C[i] for i in range(len(C))])
    while True:  # unir colores casi iguales
        D = np.sqrt(((C[:, None] - C[None]) ** 2).sum(-1)) + np.eye(len(C)) * 1e9
        i, j = np.unravel_index(D.argmin(), D.shape)
        if D[i, j] > junta or len(C) <= 3: break
        C[i] = (C[i] + C[j]) / 2; C = np.delete(C, j, 0)
    d = ((px[:, None] - C[None]) ** 2).sum(-1); l = d.argmin(1)
    lab = -np.ones((16, 16), int); lab[al] = l
    # 3) píxel suelto: ningún vecino de su color y la mayoría de vecinos de otro → ese otro
    for _ in range(2):
        nl = lab.copy()
        for y in range(16):
            for x in range(16):
                if lab[y, x] < 0: continue
                vs = [lab[yy, xx] for yy, xx in vecinos(lab, y, x, V4) if lab[yy, xx] >= 0]
                if vs and lab[y, x] not in vs:
                    vals, cn = np.unique(vs, return_counts=True)
                    if cn.max() >= 3: nl[y, x] = vals[cn.argmax()]
        lab = nl
    out = np.zeros_like(im)
    for y in range(16):
        for x in range(16):
            if lab[y, x] >= 0: out[y, x, :3] = C[lab[y, x]].round(); out[y, x, 3] = 255
    return out
def sueltos(im):
    al = im[..., 3] > 0; n = 0
    for y in range(16):
        for x in range(16):
            if not al[y, x]: continue
            c = im[y, x, :3].astype(int)
            if all(np.abs(im[yy, xx, :3].astype(int) - c).sum() > 40 for yy, xx in vecinos(al, y, x, V4) if al[yy, xx]): n += 1
    return n
def puntuar(cand, semilla):
    """Mayor es mejor: misma silueta, colores fieles al diseño, poco ruido, nº de colores como Minecraft."""
    a, b = cand[..., 3] > 0, semilla[..., 3] > 0
    iou = (a & b).sum() / max(1, (a | b).sum())
    m = a & b
    col = np.abs(cand[m][:, :3].astype(float) - semilla[m][:, :3].astype(float)).mean() / 255 if m.any() else 1
    ncol = len({tuple(p) for p in cand[a][:, :3]})
    pen_col = 0 if 7 <= ncol <= 18 else 0.04 * min(abs(ncol - 7), abs(ncol - 18))
    return 2.0 * iou - 1.2 * col - 0.03 * sueltos(cand) - pen_col
@torch.no_grad()
def repintar(ema, c, mascara, pasos=50, cfg=3.0, sem=0, pegar_hasta=0.15):
    """La IA dibuja desde cero (ruido puro) pero solo dentro de la silueta:
    fuera de la máscara se fuerza 'transparente' en cada paso (estilo RePaint)."""
    g = torch.Generator().manual_seed(sem)
    B = c.shape[0]
    fondo = -torch.ones(B, 4, 16, 16)  # transparente y negro = como en el entrenamiento
    m = mascara.float()[:, None]       # 1 = dentro de la silueta
    x = torch.randn(B, 4, 16, 16, generator=g)
    nul = torch.zeros_like(c)
    for k in range(pasos):
        t = torch.full((B,), 1 - k / pasos); t2 = torch.full((B,), 1 - (k + 1) / pasos)
        v = ema(torch.cat([x, x]), torch.cat([t, t]), torch.cat([c, nul]))
        vc, vu = v.chunk(2); v = vu + cfg * (vc - vu)
        a, s_ = mezcla(t); a = a[:, None, None, None]; s_ = s_[:, None, None, None]
        x0 = (a * x - s_ * v).clamp(-1, 1)
        if float(t[0]) > pegar_hasta:  # silueta: dentro opaco, fuera transparente
            x0 = x0 * m + fondo * (1 - m)
            x0[:, 3:] = torch.where(m > 0, torch.ones_like(x0[:, 3:]), -torch.ones_like(x0[:, 3:]))
        eps = (x - a * x0) / s_.clamp(min=1e-4)
        a2, s2 = mezcla(t2); x = a2[:, None, None, None] * x0 + s2[:, None, None, None] * eps
    return x0
def puntuar_forma(cand, semilla):
    """Solo silueta y limpieza: ya no premia copiar los colores de mi dibujo."""
    a, b = cand[..., 3] > 0, semilla[..., 3] > 0
    iou = (a & b).sum() / max(1, (a | b).sum())
    ncol = len({tuple(p) for p in cand[a][:, :3]})
    pen_col = 0 if 7 <= ncol <= 18 else 0.04 * min(abs(ncol - 7), abs(ncol - 18))
    return 2.0 * iou - 0.03 * sueltos(cand) - pen_col
@torch.no_grad()
def dibujar(ema, c, b, pasos=50, cfg=3.0, sem=0):
    """Desde ruido puro, siguiendo el boceto b (colores planos) y las palabras c."""
    g = torch.Generator().manual_seed(sem)
    B = c.shape[0]; x = torch.randn(B, 4, 16, 16, generator=g); nul = torch.zeros_like(c)
    for k in range(pasos):
        t = torch.full((B,), 1 - k / pasos); t2 = torch.full((B,), 1 - (k + 1) / pasos)
        v = ema(torch.cat([x, x]), torch.cat([t, t]), torch.cat([c, nul]), torch.cat([b, b]))
        vc, vu = v.chunk(2); v = vu + cfg * (vc - vu)
        a, s_ = mezcla(t); a = a[:, None, None, None]; s_ = s_[:, None, None, None]
        x0 = (a * x - s_ * v).clamp(-1, 1); eps = (x - a * x0) / s_.clamp(min=1e-4)
        a2, s2 = mezcla(t2); x = a2[:, None, None, None] * x0 + s2[:, None, None, None] * eps
    return x0
def puntuar_boceto(cand, semilla):
    """Silueta + colores parecidos a mi diseño (sin exigir píxel a píxel) + limpieza."""
    a, b = cand[..., 3] > 0, semilla[..., 3] > 0
    iou = (a & b).sum() / max(1, (a | b).sum()); m = a & b
    col = np.abs(cand[m][:, :3].astype(float) - semilla[m][:, :3].astype(float)).mean() / 255 if m.any() else 1
    ncol = len({tuple(p) for p in cand[a][:, :3]})
    pen_col = 0 if 7 <= ncol <= 18 else 0.04 * min(abs(ncol - 7), abs(ncol - 18))
    return 2.0 * iou - 0.6 * col - 0.03 * sueltos(cand) - pen_col
def fijar_forma(cand, semilla, bocet):
    """La forma es la de mi diseño, píxel por píxel: misma silueta (cordones, vapor, cucharas incluidos).
    Donde la IA dejó hueco dentro de la silueta, se pone el color del boceto."""
    out = cand.copy(); m = semilla[..., 3] > 0
    hueco = m & (cand[..., 3] == 0)
    out[hueco, :3] = bocet[hueco, :3]
    out[..., 3] = m * 255; out[~m] = 0
    return out
def limpiar_sin_tocar_forma(im, max_col=16, junta=22.0):
    """Como limpiar(), pero sin quitar píxeles del borde (no se comen detalles finos)."""
    al = im[..., 3] > 0
    px = im[al][:, :3].astype(float)
    if len(px) == 0: return im
    rng = np.random.default_rng(0)
    k = min(max_col, len(px)); C = px[rng.choice(len(px), k, replace=False)]
    for _ in range(25):
        l = ((px[:, None] - C[None]) ** 2).sum(-1).argmin(1)
        C = np.array([px[l == i].mean(0) if (l == i).any() else C[i] for i in range(len(C))])
    while True:
        D = np.sqrt(((C[:, None] - C[None]) ** 2).sum(-1)) + np.eye(len(C)) * 1e9
        i, j = np.unravel_index(D.argmin(), D.shape)
        if D[i, j] > junta or len(C) <= 3: break
        C[i] = (C[i] + C[j]) / 2; C = np.delete(C, j, 0)
    l = ((px[:, None] - C[None]) ** 2).sum(-1).argmin(1)
    out = im.copy(); out[al, :3] = C[l].round()
    return out
@torch.no_grad()
def sombrear(ema, c, b, fuerzas, pasos=40, cfg=1.5, sem=0):
    """Parte del propio boceto (colores planos) con poco ruido: conserva las zonas y bordes internos
    del diseño, y la IA solo añade sombreado/brillos. El boceto también va como guía."""
    g = torch.Generator().manual_seed(sem)
    B = c.shape[0]; f = fuerzas.float(); nul = torch.zeros_like(c)
    a, s_ = mezcla(f); x = a[:, None, None, None] * b + s_[:, None, None, None] * torch.randn(B, 4, 16, 16, generator=g)
    for k in range(pasos):
        t = f * (1 - k / pasos); t2 = f * (1 - (k + 1) / pasos)
        v = ema(torch.cat([x, x]), torch.cat([t, t]), torch.cat([c, nul]), torch.cat([b, b]))
        vc, vu = v.chunk(2); v = vu + cfg * (vc - vu)
        a, s_ = mezcla(t); a = a[:, None, None, None]; s_ = s_[:, None, None, None]
        x0 = (a * x - s_ * v).clamp(-1, 1); eps = (x - a * x0) / s_.clamp(min=1e-4)
        a2, s2 = mezcla(t2); x = a2[:, None, None, None] * x0 + s2[:, None, None, None] * eps
    return x0
