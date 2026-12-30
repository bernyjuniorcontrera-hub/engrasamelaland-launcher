import math, torch, torch.nn as nn, torch.nn.functional as F
# ---------- modelo ----------
class Res(nn.Module):
    def __init__(s, a, b, e):
        super().__init__(); s.n1 = nn.GroupNorm(8, a); s.c1 = nn.Conv2d(a, b, 3, padding=1)
        s.e = nn.Linear(e, b * 2); s.n2 = nn.GroupNorm(8, b); s.c2 = nn.Conv2d(b, b, 3, padding=1)
        s.sk = nn.Conv2d(a, b, 1) if a != b else nn.Identity()
    def forward(s, x, e):
        h = s.c1(F.silu(s.n1(x))); g, b = s.e(e)[:, :, None, None].chunk(2, 1)
        h = s.n2(h) * (1 + g) + b; h = s.c2(F.silu(h)); return h + s.sk(x)
class Atn(nn.Module):
    def __init__(s, c):
        super().__init__(); s.n = nn.GroupNorm(8, c); s.a = nn.MultiheadAttention(c, 4, batch_first=True)
    def forward(s, x):
        B, Cc, H, W = x.shape; h = s.n(x).flatten(2).transpose(1, 2)
        return x + s.a(h, h, h)[0].transpose(1, 2).reshape(B, Cc, H, W)
class UNet(nn.Module):
    def __init__(s, nv, ch=(96, 192, 288), E=384, cin=8):
        super().__init__()
        s.tok = nn.Embedding(nv, E, padding_idx=0)
        s.t = nn.Sequential(nn.Linear(128, E), nn.SiLU(), nn.Linear(E, E))
        s.i = nn.Conv2d(cin, ch[0], 3, padding=1); s.cin = cin
        s.d1 = nn.ModuleList([Res(ch[0], ch[0], E), Res(ch[0], ch[0], E)])
        s.p1 = nn.Conv2d(ch[0], ch[1], 3, 2, 1)
        s.d2 = nn.ModuleList([Res(ch[1], ch[1], E), Res(ch[1], ch[1], E)]); s.a2 = Atn(ch[1])
        s.p2 = nn.Conv2d(ch[1], ch[2], 3, 2, 1)
        s.m = nn.ModuleList([Res(ch[2], ch[2], E), Res(ch[2], ch[2], E)]); s.am = Atn(ch[2])
        s.u2 = nn.ConvTranspose2d(ch[2], ch[1], 4, 2, 1)
        s.e2 = nn.ModuleList([Res(ch[1] * 2, ch[1], E), Res(ch[1], ch[1], E)]); s.ae = Atn(ch[1])
        s.u1 = nn.ConvTranspose2d(ch[1], ch[0], 4, 2, 1)
        s.e1 = nn.ModuleList([Res(ch[0] * 2, ch[0], E), Res(ch[0], ch[0], E)])
        s.o = nn.Sequential(nn.GroupNorm(8, ch[0]), nn.SiLU(), nn.Conv2d(ch[0], 4, 3, padding=1))
    def forward(s, x, t, c, b=None):
        if s.cin > 4:
            if b is None: b = torch.zeros_like(x)
            x = torch.cat([x, b], 1)
        f = torch.exp(-math.log(10000) * torch.arange(64) / 64)
        a = t[:, None].float() * 1000 * f[None]; te = s.t(torch.cat([a.sin(), a.cos()], 1))
        m = (c > 0).float(); ce = (s.tok(c) * m[..., None]).sum(1) / m.sum(1, keepdim=True).clamp(min=1)
        e = te + ce
        h = s.i(x)
        for r in s.d1: h = r(h, e)
        s1 = h; h = s.p1(h)
        for r in s.d2: h = r(h, e)
        h = s.a2(h); s2 = h; h = s.p2(h)
        for r in s.m: h = r(h, e)
        h = s.am(h); h = s.u2(h); h = torch.cat([h, s2], 1)
        for r in s.e2: h = r(h, e)
        h = s.ae(h); h = s.u1(h); h = torch.cat([h, s1], 1)
        for r in s.e1: h = r(h, e)
        return s.o(h)
# coseno, predicción v
def ab(t): return torch.cos((t + 0.008) / 1.008 * math.pi / 2) ** 2
def mezcla(t): a = ab(t).clamp(1e-5, 1); return a.sqrt(), (1 - a).sqrt()

def adaptar(sd):
    """Pesos viejos (sin boceto, 4 canales) -> modelo nuevo (8 canales): lo nuevo empieza en cero."""
    w = sd.get('i.weight')
    if w is not None and w.shape[1] == 4:
        sd = dict(sd); sd['i.weight'] = torch.cat([w, torch.zeros_like(w)], 1)
    return sd
