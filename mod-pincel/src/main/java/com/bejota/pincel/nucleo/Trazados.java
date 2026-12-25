package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Trazados con puntos (como los caminos): muralla de piedra con almenas y torres, empalizada de troncos,
 * cerca de madera y seto. Cada columna sigue el terreno.
 */
public final class Trazados {
    private Trazados() {}

    public enum Estilo {
        MURALLA("Muralla", "Piedra con almenas, adarve y torres"),
        EMPALIZADA("Empalizada", "Troncos afilados"),
        CERCA("Cerca", "Valla de madera con postes"),
        SETO("Seto", "Arbustos recortados");

        public final String nombre, descripcion;

        Estilo(String nombre, String descripcion) {
            this.nombre = nombre;
            this.descripcion = descripcion;
        }
    }

    public interface Terreno {
        /** Altura del bloque de suelo en (x, z). */
        int y(int x, int z);

        /** Si en (x, z) hay un camino (o un puente). Donde el trazado lo cruza, deja una puerta. */
        default boolean camino(int x, int z) {
            return false;
        }

        static Terreno con(Terreno alto, java.util.function.BiPredicate<Integer, Integer> camino) {
            return new Terreno() {
                public int y(int x, int z) { return alto.y(x, z); }
                public boolean camino(int x, int z) { return camino.test(x, z); }
            };
        }
    }

    /** Huecos de puerta a lo largo de la línea: pares {desde, hasta} en índices de la línea, ya con margen. */
    public static List<int[]> puertas(List<int[]> lin, Terreno t) {
        int n = lin.size();
        boolean[] cam = new boolean[n];
        for (int i = 0; i < n; i++) cam[i] = t.camino(lin.get(i)[0], lin.get(i)[1]);
        List<int[]> out = new ArrayList<>();
        int i = 0;
        while (i < n) {
            if (!cam[i]) { i++; continue; }
            int s = i, e = i, hueco = 0;
            for (int j = i + 1; j < n; j++) {
                if (cam[j]) { e = j; hueco = 0; }
                else if (++hueco > 2) break;
            }
            int largo = e - s + 1;
            // 1 bloque suelto: ruido; más de 10: el camino va pegado al muro, no lo cruza
            if (largo >= 2 && largo <= 10) out.add(new int[]{Math.max(0, s - 1), Math.min(n - 1, e + 1)});
            i = e + 1;
        }
        return out;
    }

    private static int enPuerta(List<int[]> ps, int i) {
        for (int k = 0; k < ps.size(); k++) if (i >= ps.get(k)[0] && i <= ps.get(k)[1]) return k;
        return -1;
    }

    private static boolean cercaDePuerta(List<int[]> ps, int i, int margen) {
        for (int[] p : ps) if (i >= p[0] - margen && i <= p[1] + margen) return true;
        return false;
    }

    /** Las columnas de la línea entre los puntos, sin huecos en diagonal. */
    public static List<int[]> linea(List<int[]> puntos) {
        Set<Long> vistos = new LinkedHashSet<>();
        List<int[]> out = new ArrayList<>();
        for (int i = 1; i < puntos.size(); i++) {
            int x0 = puntos.get(i - 1)[0], z0 = puntos.get(i - 1)[1], x1 = puntos.get(i)[0], z1 = puntos.get(i)[1];
            int dx = Math.abs(x1 - x0), dz = Math.abs(z1 - z0), sx = x0 < x1 ? 1 : -1, sz = z0 < z1 ? 1 : -1;
            int x = x0, z = z0;
            if (vistos.add(GeneradorCasas.clave(x, z))) out.add(new int[]{x, z});
            // un paso cada vez (4-conectado) para que el muro no tenga rendijas en diagonal
            for (int ix = 0, iz = 0; ix < dx || iz < dz; ) {
                if (iz >= dz || (ix < dx && (0.5 + ix) * dz < (0.5 + iz) * dx)) { x += sx; ix++; }
                else { z += sz; iz++; }
                if (vistos.add(GeneradorCasas.clave(x, z))) out.add(new int[]{x, z});
            }
        }
        return out;
    }

    public static List<Bloque> generar(List<int[]> puntos, Estilo estilo, Terreno t, long semilla) {
        Map<Long, String> m = new LinkedHashMap<>();
        List<int[]> lin = linea(puntos);
        List<int[]> ps = puertas(lin, t);
        switch (estilo) {
            case CERCA -> {
                for (int i = 0; i < lin.size(); i++) {
                    int[] c = lin.get(i);
                    int y = t.y(c[0], c[1]) + 1;
                    if (enPuerta(ps, i) >= 0) continue;
                    boolean lado = enPuerta(ps, i + 1) >= 0 || enPuerta(ps, i - 1) >= 0;
                    if (lado) { // postes a los lados de la entrada, con farol
                        pon(m, c[0], y, c[1], "minecraft:spruce_log[axis=y]");
                        pon(m, c[0], y + 1, c[1], "minecraft:spruce_log[axis=y]");
                        pon(m, c[0], y + 2, c[1], "minecraft:lantern[hanging=false,waterlogged=false]");
                        continue;
                    }
                    pon(m, c[0], y, c[1], "minecraft:spruce_fence");
                    if (i % 6 == 0 || i == lin.size() - 1) {
                        pon(m, c[0], y, c[1], "minecraft:spruce_log[axis=y]");
                        if (i % 12 == 0) pon(m, c[0], y + 1, c[1], "minecraft:lantern[hanging=false,waterlogged=false]");
                    }
                }
            }
            case SETO -> {
                for (int i = 0; i < lin.size(); i++) {
                    int[] c = lin.get(i);
                    int y = t.y(c[0], c[1]) + 1;
                    if (enPuerta(ps, i) >= 0) continue;
                    if (enPuerta(ps, i + 1) >= 0 || enPuerta(ps, i - 1) >= 0) { // columnas floridas a la entrada
                        for (int dy = 0; dy < 3; dy++) pon(m, c[0], y + dy, c[1], "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]");
                        continue;
                    }
                    String hoja = Ruido.azar(c[0], c[1], 5) < 0.2 ? "minecraft:flowering_azalea_leaves" : "minecraft:oak_leaves";
                    pon(m, c[0], y, c[1], hoja + "[distance=1,persistent=true,waterlogged=false]");
                    pon(m, c[0], y + 1, c[1], "minecraft:oak_leaves[distance=1,persistent=true,waterlogged=false]");
                }
            }
            case EMPALIZADA -> {
                for (int i = 0; i < lin.size(); i++) {
                    int[] c = lin.get(i);
                    int y = t.y(c[0], c[1]) + 1;
                    if (enPuerta(ps, i) >= 0) continue;
                    boolean lado = enPuerta(ps, i + 1) >= 0 || enPuerta(ps, i - 1) >= 0;
                    int alto = lado ? 5 : 3 + (Ruido.azar(c[0], c[1], 9) < 0.5 ? 1 : 0);
                    for (int dy = -1; dy < alto; dy++) pon(m, c[0], y + dy, c[1], "minecraft:spruce_log[axis=y]");
                    pon(m, c[0], y + alto, c[1], lado ? "minecraft:lantern[hanging=false,waterlogged=false]" : "minecraft:spruce_fence");
                }
                // viga sobre cada entrada
                for (int[] p : ps) {
                    int a = Math.max(0, p[0] - 1), b = Math.min(lin.size() - 1, p[1] + 1);
                    int top = Integer.MIN_VALUE;
                    for (int i = a; i <= b; i++) top = Math.max(top, t.y(lin.get(i)[0], lin.get(i)[1]) + 1);
                    String eje = Math.abs(lin.get(b)[0] - lin.get(a)[0]) >= Math.abs(lin.get(b)[1] - lin.get(a)[1]) ? "x" : "z";
                    for (int i = a; i <= b; i++) pon(m, lin.get(i)[0], top + 4, lin.get(i)[1], "minecraft:spruce_log[axis=" + eje + "]");
                    int[] mid = lin.get((p[0] + p[1]) / 2);
                    pon(m, mid[0], top + 3, mid[1], "minecraft:lantern[hanging=true,waterlogged=false]");
                }
            }
            case MURALLA -> {
                // tres de ancho: la línea y sus vecinos
                Map<Long, int[]> cuerpo = new LinkedHashMap<>();
                Map<Long, Integer> indice = new java.util.HashMap<>();
                for (int i = 0; i < lin.size(); i++) {
                    int[] c = lin.get(i);
                    for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (Math.abs(a) + Math.abs(b) <= 1) {
                        long kk = GeneradorCasas.clave(c[0] + a, c[1] + b);
                        cuerpo.putIfAbsent(kk, new int[]{c[0] + a, c[1] + b});
                        // si una casilla toca la puerta, cuenta como puerta
                        Integer prev = indice.get(kk);
                        if (prev == null || (enPuerta(ps, prev) < 0 && enPuerta(ps, i) >= 0)) indice.put(kk, i);
                    }
                }
                // cada casilla de la propia línea usa su índice (para que el arco quede centrado)
                for (int i = 0; i < lin.size(); i++) {
                    long kk = GeneradorCasas.clave(lin.get(i)[0], lin.get(i)[1]);
                    Integer prev = indice.get(kk);
                    if (enPuerta(ps, i) >= 0 || prev == null || enPuerta(ps, prev) < 0) indice.put(kk, i);
                }
                // torres cada 16 bloques y en los extremos
                Map<Long, int[]> torre = new LinkedHashMap<>();
                java.util.Set<Integer> torres = new java.util.TreeSet<>();
                for (int i = 0; i < lin.size(); i++) if ((i % 16 == 0 || i == lin.size() - 1) && !cercaDePuerta(ps, i, 3)) torres.add(i);
                for (int[] p : ps) { // torreones a los dos lados de cada puerta
                    if (p[0] - 3 >= 0) torres.add(p[0] - 3);
                    if (p[1] + 3 < lin.size()) torres.add(p[1] + 3);
                }
                for (int i : torres) {
                    int[] c = lin.get(i);
                    for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) torre.put(GeneradorCasas.clave(c[0] + a, c[1] + b), new int[]{c[0] + a, c[1] + b});
                }
                Map<Long, int[]> todo = new LinkedHashMap<>(cuerpo);
                todo.putAll(torre);
                for (int[] c : todo.values()) {
                    long k = GeneradorCasas.clave(c[0], c[1]);
                    boolean esTorre = torre.containsKey(k);
                    int y = t.y(c[0], c[1]) + 1;
                    int alto = esTorre ? 9 : 6;
                    Integer idx = indice.get(k);
                    int pu = esTorre || idx == null ? -1 : enPuerta(ps, idx);
                    boolean esquina = pu >= 0 && (idx == ps.get(pu)[0] || idx == ps.get(pu)[1]);
                    boolean borde = false;
                    for (int d = 0; d < 4; d++) {
                        long kv = GeneradorCasas.clave(c[0] + GeneradorCasas.DX[d], c[1] + GeneradorCasas.DZ[d]);
                        if (esTorre ? !torre.containsKey(kv) : !todo.containsKey(kv)) borde = true;
                    }
                    for (int dy = -1; dy < alto; dy++) {
                        // arco de la puerta: hueco de 4 de alto, esquinas de arriba redondeadas
                        if (pu >= 0 && dy <= 3 && !(esquina && dy == 3)) {
                            if (dy == 3 && idx == (ps.get(pu)[0] + ps.get(pu)[1]) / 2 && lin.get(idx)[0] == c[0] && lin.get(idx)[1] == c[1])
                                pon(m, c[0], y + dy, c[1], "minecraft:lantern[hanging=true,waterlogged=false]");
                            continue;
                        }
                        double q = Ruido.azar(c[0] * 7 + dy, c[1], 3);
                        String piedra = q < 0.15 ? "minecraft:mossy_stone_bricks" : q < 0.27 ? "minecraft:cracked_stone_bricks" : q < 0.35 ? "minecraft:cobblestone" : "minecraft:stone_bricks";
                        // las torres son huecas con aspilleras
                        if (esTorre && !borde && dy >= 0 && dy < alto - 1) piedra = dy == 0 ? "minecraft:spruce_planks" : "minecraft:air";
                        if (esTorre && borde && (dy == 3 || dy == 6) && Math.floorMod(c[0] + c[1], 4) == 0) piedra = "minecraft:air";
                        pon(m, c[0], y + dy, c[1], piedra);
                    }
                    if (borde) {
                        boolean almena = Math.floorMod(c[0] + c[1], 2) == 0;
                        pon(m, c[0], y + alto, c[1], almena ? "minecraft:stone_bricks" : "minecraft:stone_brick_slab[type=bottom,waterlogged=false]");
                        if (esTorre && almena && Math.floorMod(c[0] * 3 + c[1], 7) == 0) pon(m, c[0], y + alto + 1, c[1], "minecraft:lantern[hanging=false,waterlogged=false]");
                    } else if (!esTorre) {
                        pon(m, c[0], y + alto - 1, c[1], "minecraft:stone_brick_slab[type=top,waterlogged=false]");
                    }
                }
            }
        }
        List<Bloque> out = new ArrayList<>(m.size());
        for (Map.Entry<Long, String> e : m.entrySet()) {
            long v = e.getKey();
            out.add(new Bloque(desX(v), desY(v), desZ(v), e.getValue()));
        }
        return out;
    }

    private static long k(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | ((y + 2048) & 0xFFF);
    }

    private static int desX(long v) { int x = (int) (v >> 38); return (x << 6) >> 6; }
    private static int desZ(long v) { int z = (int) ((v >> 12) & 0x3FFFFFF); return (z << 6) >> 6; }
    private static int desY(long v) { return (int) (v & 0xFFF) - 2048; }

    private static void pon(Map<Long, String> m, int x, int y, int z, String s) {
        m.put(k(x, y, z), s);
    }
}
