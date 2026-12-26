package com.bejota.dedsafio;

/** Curva del golpe: sube rápido, aguanta un momento y baja (igual que en el original). */
public final class Golpe {
    private Golpe() {}

    public static float curva(float t) {
        if (t < 0.13f) { float u = t / 0.13f; return 1f - (1f - u) * (1f - u); }
        if (t < 0.18f) return 1f;
        if (t < 0.58f) { float u = (t - 0.18f) / 0.39999998f; return 1f - u * u; }
        return 0f;
    }
}
