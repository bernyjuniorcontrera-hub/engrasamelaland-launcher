package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Traza un camino curvo que pasa por los puntos marcados (curva Catmull-Rom) y elige un bloque
 * por columna mezclando varios materiales, con los bordes más irregulares para que se vea natural.
 */
public final class GeneradorCaminos {

    /** Altura del bloque de la superficie en (x, z). */
    public interface Terreno {
        int alto(int x, int z);
    }

    public enum Estilo {
        TIERRA("Camino de tierra", new String[]{"minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel", "minecraft:rooted_dirt", "minecraft:packed_mud"},
                new int[]{50, 20, 12, 8, 10}),
        PIEDRA("Camino de piedra", new String[]{"minecraft:cobblestone", "minecraft:gravel", "minecraft:andesite", "minecraft:mossy_cobblestone", "minecraft:stone"},
                new int[]{40, 20, 15, 15, 10}),
        ADOQUIN("Calle de adoquín", new String[]{"minecraft:stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cobblestone", "minecraft:andesite"},
                new int[]{45, 15, 15, 15, 10}),
        SILVESTRE("Sendero silvestre", new String[]{"minecraft:dirt_path", "minecraft:moss_block", "minecraft:coarse_dirt", "minecraft:grass_block"},
                new int[]{45, 20, 15, 20});

        public final String nombre;
        final String[] bloques;
        final int[] pesos;

        Estilo(String nombre, String[] bloques, int[] pesos) {
            this.nombre = nombre;
            this.bloques = bloques;
            this.pesos = pesos;
        }

        String elegir(long h) {
            int total = 0;
            for (int p : pesos) total += p;
            int r = (int) Math.floorMod(h, (long) total);
            for (int i = 0; i < pesos.length; i++) {
                if (r < pesos[i]) return bloques[i];
                r -= pesos[i];
            }
            return bloques[0];
        }
    }

    /** Columna del camino: el bloque nuevo va en (x, y, z), con y = superficie del terreno. */
    public record Columna(int x, int y, int z, String estado, boolean borde) {
    }

    private static long mezcla(long x, long z, long semilla) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ semilla;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    public static List<Columna> generar(List<int[]> puntos, double ancho, Estilo estilo, Terreno terreno, long semilla) {
        List<Columna> out = new ArrayList<>();
        if (puntos.size() < 2) return out;
        // curva por los puntos (repite los extremos para que pase por todos)
        List<double[]> p = new ArrayList<>();
        p.add(new double[]{puntos.get(0)[0] + .5, puntos.get(0)[1] + .5});
        for (int[] q : puntos) p.add(new double[]{q[0] + .5, q[1] + .5});
        p.add(new double[]{puntos.get(puntos.size() - 1)[0] + .5, puntos.get(puntos.size() - 1)[1] + .5});
        List<double[]> curva = new ArrayList<>();
        for (int i = 1; i < p.size() - 2; i++) {
            double[] a = p.get(i - 1), b = p.get(i), c = p.get(i + 1), d = p.get(i + 2);
            double largo = Math.hypot(c[0] - b[0], c[1] - b[1]);
            int pasos = Math.max(2, (int) (largo * 4));
            for (int s = 0; s < pasos; s++) {
                double t = s / (double) pasos, t2 = t * t, t3 = t2 * t;
                double x = 0.5 * (2 * b[0] + (-a[0] + c[0]) * t + (2 * a[0] - 5 * b[0] + 4 * c[0] - d[0]) * t2 + (-a[0] + 3 * b[0] - 3 * c[0] + d[0]) * t3);
                double z = 0.5 * (2 * b[1] + (-a[1] + c[1]) * t + (2 * a[1] - 5 * b[1] + 4 * c[1] - d[1]) * t2 + (-a[1] + 3 * b[1] - 3 * c[1] + d[1]) * t3);
                curva.add(new double[]{x, z});
            }
        }
        curva.add(p.get(p.size() - 2));

        // distancia mínima de cada columna a la curva; el ancho oscila un poco a lo largo del camino
        double radio = ancho / 2.0;
        Map<Long, Double> dist = new LinkedHashMap<>();
        for (int i = 0; i < curva.size(); i++) {
            double[] c = curva.get(i);
            double r = radio + 0.45 * Math.sin(i * 0.11 + semilla % 7);
            int r0 = (int) Math.ceil(r + 1);
            for (int dx = -r0; dx <= r0; dx++) {
                for (int dz = -r0; dz <= r0; dz++) {
                    int x = (int) Math.floor(c[0]) + dx, z = (int) Math.floor(c[1]) + dz;
                    double dd = Math.hypot(x + .5 - c[0], z + .5 - c[1]) - (r - radio);
                    long k = GeneradorCasas.clave(x, z);
                    if (dd <= radio && (!dist.containsKey(k) || dist.get(k) > dd)) dist.put(k, dd);
                }
            }
        }
        for (Map.Entry<Long, Double> e : dist.entrySet()) {
            int x = GeneradorCasas.cx(e.getKey()), z = GeneradorCasas.cz(e.getKey());
            boolean borde = e.getValue() > radio - 0.9;
            long h = mezcla(x, z, semilla);
            if (borde && Math.floorMod(h >>> 8, 100) < 22) continue; // bordes irregulares: dejar el terreno
            out.add(new Columna(x, terreno.alto(x, z), z, estilo.elegir(h), borde));
        }
        return out;
    }
}
