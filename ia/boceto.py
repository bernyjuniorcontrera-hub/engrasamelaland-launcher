# Boceto de colores planos: lo que yo dibujo (zonas de color) -> la IA pone el sombreado de Minecraft
import numpy as np
def boceto(a, k, sem=0):
    """a: HxWx4 en 0..1 (alfa 0/1). Devuelve lo mismo con solo k colores planos."""
    al = a[..., 3] > 0.5; px = a[al][:, :3]
    out = np.zeros_like(a)
    if len(px) == 0: return out
    k = min(k, len(np.unique(px.round(3), axis=0)))
    rng = np.random.default_rng(sem)
    C = px[rng.choice(len(px), k, replace=False)]
    for _ in range(12):
        l = ((px[:, None] - C[None]) ** 2).sum(-1).argmin(1)
        C = np.array([px[l == i].mean(0) if (l == i).any() else C[i] for i in range(k)])
    l = ((px[:, None] - C[None]) ** 2).sum(-1).argmin(1)
    out[al, :3] = C[l]; out[al, 3] = 1
    return out
