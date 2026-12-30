# IA propia: difusión condicionada para items de Minecraft 16x16 (CPU)
import os, sys, glob, time, math, json, random, subprocess, re
import numpy as np, torch, torch.nn as nn, torch.nn.functional as F
from PIL import Image
torch.set_num_threads(os.cpu_count())
MIN = float(os.environ.get('MINUTOS', '300'))
SAL = 'salida'; os.makedirs(SAL, exist_ok=True)
CK = 'modelo/ia.pt'
# ---------- datos ----------
def cargar(f):
    im = Image.open(f)
    if im.mode == 'P': im = im.convert('RGBA')
    im = im.convert('RGBA')
    w, h = im.size
    if w != 16 or h % 16: return None
    im = im.crop((0, 0, 16, 16))
    a = np.asarray(im).astype(np.float32) / 255.
    if (a[..., 3] > 0.5).sum() < 12: return None
    a[..., :3] *= (a[..., 3:] > 0.5)  # rgb negro donde es transparente
    a[..., 3] = (a[..., 3] > 0.5)
    return a
imgs, toks = [], []
for src in sorted(glob.glob('crudo/*')):
    tag = os.path.basename(src)
    for f in glob.glob(src + '/**/textures/item/**/*.png', recursive=True):
        a = cargar(f)
        if a is None: continue
        n = os.path.basename(f)[:-4].lower()
        if n.endswith('_broken'): continue
        t = [x for x in re.split(r'[_\-]', n) if x and not x.isdigit()]
        imgs.append(a); toks.append(['src:' + tag] + t)
print('imagenes', len(imgs), flush=True)
from collections import Counter
cnt = Counter(t for ts in toks for t in ts)
voc = ['<nada>'] + sorted(t for t, c in cnt.items() if c >= 2 or t.startswith('src:'))
vi = {t: i for i, t in enumerate(voc)}
X = torch.tensor(np.stack(imgs)).permute(0, 3, 1, 2) * 2 - 1  # -1..1, 4 canales
sys.path.insert(0, 'ia'); from boceto import boceto
KS = (3, 4, 5, 7)
BOC = torch.stack([torch.tensor(np.stack([boceto(a, k, j) for a in imgs])).permute(0, 3, 1, 2) * 2 - 1 for j, k in enumerate(KS)])  # [len(KS), N, 4, 16, 16]
print('bocetos listos', tuple(BOC.shape), flush=True)
MAXT = 6
def codifica(ts):
    ids = [vi[t] for t in ts if t in vi][:MAXT]
    return ids + [0] * (MAXT - len(ids))
C = torch.tensor([codifica(ts) for ts in toks])
# ---------- modelo ----------
from modelo import UNet, mezcla, adaptar
net = UNet(len(voc)); ema = UNet(len(voc)); paso0 = 0
if os.path.exists(CK):
    d = torch.load(CK, map_location='cpu')
    if d['voc'] == voc:
        net.load_state_dict(adaptar(d['net'])); ema.load_state_dict(adaptar(d['ema'])); paso0 = d['paso']; print('reanudo desde paso', paso0)
    else:
        # vocabulario cambió: copia todo menos la tabla de palabras
        old = {t: i for i, t in enumerate(d['voc'])}
        sd = d['net']; W = net.tok.weight.data
        for t, i in vi.items():
            if t in old: W[i] = sd['tok.weight'][old[t]]
        sd = {k: v for k, v in adaptar(sd).items() if k != 'tok.weight'}; net.load_state_dict(sd, strict=False); paso0 = d['paso']
        print('reanudo (vocabulario nuevo) desde', paso0)
    if not os.path.exists(CK) or d['voc'] != voc: ema.load_state_dict(net.state_dict())
else:
    ema.load_state_dict(net.state_dict())
for p in ema.parameters(): p.requires_grad_(False)
print('parametros', sum(p.numel() for p in net.parameters()) / 1e6, 'M', flush=True)
opt = torch.optim.AdamW(net.parameters(), lr=2e-4, weight_decay=0.01)
@torch.no_grad()
def muestrea(c, n=None, inicio=None, fuerza=1.0, pasos=60, cfg=3.0, sem=0):
    g = torch.Generator().manual_seed(sem)
    B = c.shape[0]
    ts = torch.linspace(fuerza, 0, pasos + 1)
    x = torch.randn(B, 4, 16, 16, generator=g)
    if inicio is not None:
        a, s_ = mezcla(ts[0:1]); x = a * inicio + s_ * x
    nul = torch.zeros_like(c)
    for i in range(pasos):
        t, t2 = ts[i], ts[i + 1]; tt = t.repeat(B)
        v = ema(torch.cat([x, x]), torch.cat([tt, tt]), torch.cat([c, nul]))
        vc, vu = v.chunk(2); v = vu + cfg * (vc - vu)
        a, s_ = mezcla(t.view(1)); x0 = (a * x - s_ * v).clamp(-1, 1); eps = (x - a * x0) / s_.clamp(min=1e-4)
        a2, s2 = mezcla(t2.view(1)); x = a2 * x0 + s2 * eps
    return x0
def a_png(x):
    a = ((x.permute(0, 2, 3, 1).numpy() + 1) / 2).clip(0, 1)
    al = (a[..., 3:] > 0.5)
    rgba = np.concatenate([a[..., :3] * al, al.astype(np.float32)], -1)
    return (rgba * 255).round().astype(np.uint8)
# lo que queremos: palabras para cada item nuestro
OBJ = json.load(open('ia/objetivos.json'))
for n, ts in OBJ.items(): print('palabras', n, [t for t in ts if t in vi], 'no conoce', [t for t in ts if t not in vi], flush=True)
def cond_de(ts): return torch.tensor([codifica(ts)])
def hoja(nombre, filas):
    S = 6; W = max(len(f[1]) for f in filas)
    o = Image.new('RGBA', (W * (16 * S + 4) + 4, len(filas) * (16 * S + 4) + 4), (139, 139, 139, 255))
    for y, (_, ims) in enumerate(filas):
        for x, a in enumerate(ims):
            o.alpha_composite(Image.fromarray(a, 'RGBA').resize((16 * S, 16 * S), Image.NEAREST), (4 + x * (16 * S + 4), 4 + y * (16 * S + 4)))
    o.save(f'{SAL}/{nombre}.png')
def semilla(n):
    f = f'ia/semillas/{n}.png'
    a = cargar(f); return torch.tensor(a).permute(2, 0, 1)[None] * 2 - 1
def pruebas(etq, rapido=True):
    # Mi dibujo -> boceto de colores planos -> la IA solo añade el sombreado de Minecraft.
    # La silueta queda fija (no se comen cordones, vapor ni cucharas) y se descartan copias de items del juego.
    from pulir import sombrear, a_rgba, fijar_forma, limpiar_sin_tocar_forma, puntuar_boceto
    ema.eval(); filas = []; os.makedirs(f'{SAL}/items', exist_ok=True)
    fz = torch.tensor([0.2, 0.25, 0.3, 0.35, 0.4, 0.45, 0.5, 0.55])
    for n, ts in OBJ.items():
        s = (semilla(n)[0].permute(1, 2, 0).numpy() + 1) / 2
        s8 = (s * 255).round().astype(np.uint8); s8[s8[..., 3] < 128] = 0; s8[..., 3] = (s8[..., 3] >= 128) * 255
        bs = [boceto(s, k, 0) for k in (5, 6, 8) for _ in range(8)]
        bt = torch.tensor(np.stack(bs)).permute(0, 3, 1, 2).float() * 2 - 1
        c = cond_de(ts).repeat(len(bs), 1)
        crudo = a_rgba(sombrear(ema, c, bt, fz.repeat(3), pasos=30 if rapido else 60, sem=7))
        limpio = [limpiar_sin_tocar_forma(fijar_forma(x, s8, (b * 255).round().astype(np.uint8))) for x, b in zip(crudo, bs)]
        sc = [puntuar_boceto(x, s8) for x in limpio]
        for j, x in enumerate(limpio):  # anti-copia
            xt = torch.tensor(x / 255.).permute(2, 0, 1).float() * 2 - 1
            if (X - xt[None]).abs().mean((1, 2, 3)).min().item() < 0.12: sc[j] -= 5
        orden = np.argsort(sc)[::-1][:8]
        Image.fromarray(limpio[orden[0]], 'RGBA').save(f'{SAL}/items/{n}.png')
        b8 = (bs[8] * 255).round().astype(np.uint8)
        filas.append((n, [s8, b8] + [limpio[i] for i in orden]))
    hoja(etq, filas)
def subir(msg):
    subprocess.run(['bash', 'ia/subir.sh', msg])
# ---------- entrenamiento ----------
t0 = time.time(); paso = paso0; ult = t0; BS = 96
print('vocabulario', len(voc), flush=True)
while True:
    i = torch.randint(0, len(X), (BS,)); x0 = X[i]; c = C[i].clone()
    b = BOC[torch.randint(0, len(KS), (BS,)), i]
    # aumentos que no rompen la luz de arriba-izquierda: desplazamiento de 0-1 px
    if random.random() < 0.5:
        sh = (random.randint(-1, 1), random.randint(-1, 1)); x0 = torch.roll(x0, sh, (2, 3)); b = torch.roll(b, sh, (2, 3))
    sinb = torch.rand(BS) < 0.15; b = b.clone(); b[sinb] = 0
    drop = torch.rand(BS) < 0.12; c[drop] = 0
    # a veces solo algunas palabras
    msk = torch.rand(c.shape) < 0.15; c[msk] = 0
    t = torch.rand(BS); a, s_ = mezcla(t); a = a[:, None, None, None]; s_ = s_[:, None, None, None]
    n = torch.randn_like(x0); xt = a * x0 + s_ * n; v = a * n - s_ * x0
    loss = F.mse_loss(net(xt, t, c, b), v)
    opt.zero_grad(); loss.backward(); torch.nn.utils.clip_grad_norm_(net.parameters(), 1.0); opt.step()
    with torch.no_grad():
        dk = min(0.999, (1 + paso - paso0) / (10 + paso - paso0))
        for pe, pn in zip(ema.parameters(), net.parameters()): pe.mul_(dk).add_(pn, alpha=1 - dk)
    paso += 1
    if paso % 200 == 0: print(f'paso {paso} perdida {loss.item():.4f} min {(time.time()-t0)/60:.1f}', flush=True)
    fin = (time.time() - t0) / 60 > MIN
    if time.time() - ult > 1200 or fin:
        ult = time.time()
        os.makedirs('modelo', exist_ok=True)
        torch.save({'net': net.state_dict(), 'ema': ema.state_dict(), 'voc': voc, 'paso': paso}, CK)
        pruebas('progreso', rapido=not fin)
        open(f'{SAL}/estado.txt', 'w').write(f'paso {paso}\nperdida {loss.item():.4f}\nminutos {(time.time()-t0)/60:.0f}\nimagenes {len(X)}\n')
        subir(f'paso {paso}')
    if fin: break
