package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pinceladas por casillas, como en VoxelDreamer: el mundo está dividido en casillas de {@link #LADO}x{@link #LADO}
 * bloques. Cada casilla de una casa es edificio (con sus pisos), porche o marquesina. Para generar, las casillas
 * de edificio se juntan en los rectángulos más grandes posibles por altura, así dos casillas seguidas dan un
 * solo tejado largo y una casilla más alta sale como un cuerpo con su propio tejado cruzado.
 */
public final class Casillas {
    private Casillas() {}

    public static final int LADO = 7;
    public static final int EDIFICIO = 0, PORCHE = 1, MARQUESINA = 2;

    public static int casilla(int bloque) {
        return Math.floorDiv(bloque, LADO);
    }

    /** casillas: clave(cx, cz) → {pisos, tipo}. */
    public static GeneradorCasas.Plano plano(Map<Long, int[]> casillas, int base, int puerta, long semilla, GeneradorCasas.Tejado tejado) {
        return plano(casillas, base, puerta, semilla, tejado, GeneradorCasas.TipoEdificio.AZAR);
    }

    public static GeneradorCasas.Plano plano(Map<Long, int[]> casillas, int base, int puerta, long semilla, GeneradorCasas.Tejado tejado, GeneradorCasas.TipoEdificio tipo) {
        GeneradorCasas.Plano p = new GeneradorCasas.Plano();
        p.base = base;
        p.puerta = puerta;
        p.semilla = semilla;
        p.tejado = tejado;
        p.tipo = tipo;
        int max = 0;
        for (int[] v : casillas.values()) if (v[1] == EDIFICIO) max = Math.max(max, v[0]);
        for (int nivel = 1; nivel <= max; nivel++) {
            // casillas de edificio con al menos 'nivel' pisos, ordenadas por fila y columna
            Set<Long> set = new HashSet<>();
            for (Map.Entry<Long, int[]> e : casillas.entrySet()) {
                if (e.getValue()[1] != EDIFICIO || e.getValue()[0] < nivel) continue;
                set.add(e.getKey());
            }
            Set<Long> cubiertas = new HashSet<>();
            List<int[]> orden = new ArrayList<>();
            for (long k : set) orden.add(new int[]{GeneradorCasas.cx(k), GeneradorCasas.cz(k)});
            orden.sort((a, b) -> a[1] != b[1] ? Integer.compare(a[1], b[1]) : Integer.compare(a[0], b[0]));
            for (int[] c : orden) {
                if (cubiertas.contains(GeneradorCasas.clave(c[0], c[1]))) continue;
                int w = 1;
                while (set.contains(GeneradorCasas.clave(c[0] + w, c[1])) && !cubiertas.contains(GeneradorCasas.clave(c[0] + w, c[1]))) w++;
                int h = 1;
                filas:
                while (true) {
                    for (int i = 0; i < w; i++) {
                        long k = GeneradorCasas.clave(c[0] + i, c[1] + h);
                        if (!set.contains(k) || cubiertas.contains(k)) break filas;
                    }
                    h++;
                }
                for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) cubiertas.add(GeneradorCasas.clave(c[0] + i, c[1] + j));
                p.rects.add(GeneradorCasas.Rect.de(c[0] * LADO, c[1] * LADO, (c[0] + w) * LADO - 1, (c[1] + h) * LADO - 1, nivel));
            }
        }
        for (Map.Entry<Long, int[]> e : casillas.entrySet()) {
            int cx = GeneradorCasas.cx(e.getKey()), cz = GeneradorCasas.cz(e.getKey());
            GeneradorCasas.Rect r = GeneradorCasas.Rect.de(cx * LADO, cz * LADO, cx * LADO + LADO - 1, cz * LADO + LADO - 1, 1);
            if (e.getValue()[1] == PORCHE) p.porches.add(r);
            if (e.getValue()[1] == MARQUESINA) p.marquesinas.add(r);
        }
        return p;
    }

    /** Grupos de casillas conectadas (en cruz). */
    public static List<Set<Long>> grupos(Set<Long> casillas) {
        List<Set<Long>> out = new ArrayList<>();
        Set<Long> vistas = new HashSet<>();
        for (long k : casillas) {
            if (vistas.contains(k)) continue;
            Set<Long> g = new HashSet<>();
            java.util.ArrayDeque<Long> cola = new java.util.ArrayDeque<>();
            cola.add(k);
            vistas.add(k);
            while (!cola.isEmpty()) {
                long c = cola.poll();
                g.add(c);
                for (int d = 0; d < 4; d++) {
                    long v = GeneradorCasas.clave(GeneradorCasas.cx(c) + GeneradorCasas.DX[d], GeneradorCasas.cz(c) + GeneradorCasas.DZ[d]);
                    if (casillas.contains(v) && vistas.add(v)) cola.add(v);
                }
            }
            out.add(g);
        }
        return out;
    }
}
