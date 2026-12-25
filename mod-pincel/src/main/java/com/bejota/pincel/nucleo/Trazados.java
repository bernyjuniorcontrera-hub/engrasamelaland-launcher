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
        switch (estilo) {
            case CERCA -> {
                for (int i = 0; i < lin.size(); i++) {
                    int[] c = lin.get(i);
                    int y = t.y(c[0], c[1]) + 1;
                    pon(m, c[0], y, c[1], "minecraft:spruce_fence");
                    if (i % 6 == 0 || i == lin.size() - 1) {
                        pon(m, c[0], y, c[1], "minecraft:spruce_log[axis=y]");
                        if (i % 12 == 0) pon(m, c[0], y + 1, c[1], "minecraft:lantern[hanging=false,waterlogged=false]");
                    }
                }
            }
            case SETO -> {
                for (int[] c : lin) {
                    int y = t.y(c[0], c[1]) + 1;
                    String hoja = Ruido.azar(c[0], c[1], 5) < 0.2 ? "minecraft:flowering_azalea_leaves" : "minecraft:oak_leaves";
                    pon(m, c[0], y, c[1], hoja + "[distance=1,persistent=true,waterlogged=false]");
                    pon(m, c[0], y + 1, c[1], "minecraft:oak_leaves[distance=1,persistent=true,waterlogged=false]");
                }
            }
            case EMPALIZADA -> {
                for (int[] c : lin) {
                    int y = t.y(c[0], c[1]) + 1;
                    int alto = 3 + (Ruido.azar(c[0], c[1], 9) < 0.5 ? 1 : 0);
                    for (int dy = -1; dy < alto; dy++) pon(m, c[0], y + dy, c[1], "minecraft:spruce_log[axis=y]");
                    pon(m, c[0], y + alto, c[1], "minecraft:spruce_fence");
                }
            }
            case MURALLA -> {
                // tres de ancho: la línea y sus vecinos
                Map<Long, int[]> cuerpo = new LinkedHashMap<>();
                for (int[] c : lin) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (Math.abs(a) + Math.abs(b) <= 1)
                    cuerpo.putIfAbsent(GeneradorCasas.clave(c[0] + a, c[1] + b), new int[]{c[0] + a, c[1] + b});
                // torres cada 16 bloques y en los extremos
                Map<Long, int[]> torre = new LinkedHashMap<>();
                for (int i = 0; i < lin.size(); i++) {
                    if (i % 16 != 0 && i != lin.size() - 1) continue;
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
                    boolean borde = false;
                    for (int d = 0; d < 4; d++) {
                        long kv = GeneradorCasas.clave(c[0] + GeneradorCasas.DX[d], c[1] + GeneradorCasas.DZ[d]);
                        if (esTorre ? !torre.containsKey(kv) : !todo.containsKey(kv)) borde = true;
                    }
                    for (int dy = -1; dy < alto; dy++) {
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
