package com.bejota.pincel.nucleo;

/** Azar determinista por posición y ruido suave (manchas), para variar materiales sin que se vea a cuadros. */
public final class Ruido {
    private Ruido() {}

    public static long mezcla(long x, long z, long semilla) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ semilla * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    /** Número entre 0 y 1. */
    public static double azar(long x, long z, long semilla) {
        return Math.floorMod(mezcla(x, z, semilla), 1_000_000L) / 1_000_000.0;
    }

    /** Ruido suave interpolado con celdas de 'celda' bloques, entre 0 y 1. */
    public static double suave(int x, int z, int celda, long semilla) {
        double fx = x / (double) celda, fz = z / (double) celda;
        int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        double tx = fx - x0, tz = fz - z0;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = azar(x0, z0, semilla), b = azar(x0 + 1, z0, semilla);
        double c = azar(x0, z0 + 1, semilla), d = azar(x0 + 1, z0 + 1, semilla);
        double arriba = a + (b - a) * tx, abajo = c + (d - c) * tx;
        return arriba + (abajo - arriba) * tz;
    }
}
