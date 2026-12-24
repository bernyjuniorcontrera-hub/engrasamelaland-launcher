package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Traza un camino curvo que pasa por los puntos marcados (curva Catmull-Rom).
 *
 * Cada camino sale distinto: la semilla decide el ancho, cuánto ondula, lo irregular de los bordes,
 * las manchas de material (ruido suave, no bloques sueltos al azar), si lleva bordillo y qué hay a los
 * lados (hierba alta y flores, o faroles sobre postes cada pocos bloques).
 */
public final class GeneradorCaminos {

    /** Altura del bloque de la superficie en (x, z). */
    public interface Terreno {
        int alto(int x, int z);
    }

    public enum Estilo {
        AZAR("Al azar", null, null, null, 0),
        TIERRA("Tierra", new String[]{"minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel", "minecraft:rooted_dirt", "minecraft:packed_mud"},
                new int[]{50, 20, 12, 8, 10}, new String[]{"minecraft:coarse_dirt", "minecraft:gravel"}, 3),
        PIEDRA("Piedra", new String[]{"minecraft:cobblestone", "minecraft:gravel", "minecraft:andesite", "minecraft:mossy_cobblestone", "minecraft:stone"},
                new int[]{40, 20, 15, 15, 10}, new String[]{"minecraft:mossy_cobblestone", "minecraft:cobblestone"}, 4),
        ADOQUIN("Adoquín", new String[]{"minecraft:stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cobblestone", "minecraft:andesite"},
                new int[]{45, 15, 15, 15, 10}, new String[]{"minecraft:polished_andesite", "minecraft:stone_bricks"}, 4),
        SILVESTRE("Silvestre", new String[]{"minecraft:dirt_path", "minecraft:moss_block", "minecraft:coarse_dirt", "minecraft:grass_block"},
                new int[]{45, 20, 15, 20}, new String[]{"minecraft:moss_block", "minecraft:grass_block"}, 3);

        public final String nombre;
        final String[] bloques, bordillo;
        final int[] pesos;
        final int ancho;

        Estilo(String nombre, String[] bloques, int[] pesos, String[] bordillo, int ancho) {
            this.nombre = nombre;
            this.bloques = bloques;
            this.pesos = pesos;
            this.bordillo = bordillo;
            this.ancho = ancho;
        }

        /** Elige material: r (0..1) mezcla el ruido suave de la zona con un poco de azar por bloque. */
        String elegir(double r) {
            int total = 0;
            for (int p : pesos) total += p;
            int v = (int) Math.min(total - 1, Math.max(0, r * total));
            for (int i = 0; i < pesos.length; i++) {
                if (v < pesos[i]) return bloques[i];
                v -= pesos[i];
            }
            return bloques[0];
        }
    }

    /** Columna del camino: el bloque nuevo va en (x, y, z), con y = superficie del terreno. */
    public record Columna(int x, int y, int z, String estado, boolean borde) {
    }

    /** Adorno sobre el terreno (en y = superficie + 1 o más): hierba, flores, postes y faroles. */
    public record Adorno(int x, int y, int z, String estado) {
    }

    public static final class Resultado {
        public final List<Columna> columnas = new ArrayList<>();
        public final List<Adorno> adornos = new ArrayList<>();
        public Estilo estilo;
        public String descripcion = "";
    }

    private static long mezcla(long x, long z, long semilla) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ semilla;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    private static double azar01(long x, long z, long semilla) {
        return Math.floorMod(mezcla(x, z, semilla), 1_000_000L) / 1_000_000.0;
    }

    /** Ruido suave (interpolado) con celdas de 'celda' bloques: hace manchas en vez de puntitos. */
    private static double ruido(int x, int z, int celda, long semilla) {
        double fx = x / (double) celda, fz = z / (double) celda;
        int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        double tx = fx - x0, tz = fz - z0;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = azar01(x0, z0, semilla), b = azar01(x0 + 1, z0, semilla);
        double c = azar01(x0, z0 + 1, semilla), d = azar01(x0 + 1, z0 + 1, semilla);
        double arriba = a + (b - a) * tx, abajo = c + (d - c) * tx;
        return arriba + (abajo - arriba) * tz;
    }

    /** Versión con ancho fijo y sin adornos (para la vista previa con partículas). */
    public static List<Columna> generar(List<int[]> puntos, double ancho, Estilo estilo, Terreno terreno, long semilla) {
        return generar(puntos, estilo, terreno, semilla, ancho).columnas;
    }

    public static Resultado generar(List<int[]> puntos, Estilo elegido, Terreno terreno, long semilla) {
        return generar(puntos, elegido, terreno, semilla, -1);
    }

    private static Resultado generar(List<int[]> puntos, Estilo elegido, Terreno terreno, long semilla, double anchoFijo) {
        Resultado out = new Resultado();
        Random r = new Random(semilla * 1103515245L + 12345);
        Estilo estilo = elegido == null || elegido == Estilo.AZAR ? Estilo.values()[1 + r.nextInt(Estilo.values().length - 1)] : elegido;
        out.estilo = estilo;
        boolean fijo = anchoFijo > 0;
        // lo que cambia de un camino a otro
        double ancho = fijo ? anchoFijo : estilo.ancho + (r.nextInt(3) - 1) * 0.8;   // ±1 bloque
        double onda = fijo ? 0 : 0.25 + r.nextDouble() * 0.7;                       // cuánto cambia el ancho
        double frec = 0.05 + r.nextDouble() * 0.12;
        int roto = 10 + r.nextInt(25);                                              // % de borde sin pisar
        boolean bordillo = !fijo && r.nextInt(100) < 35;
        int lados = fijo ? 0 : r.nextInt(3);                                        // 0 nada, 1 hierba y flores, 2 faroles
        int celda = 3 + r.nextInt(4);
        out.descripcion = estilo.nombre.toLowerCase() + ", " + Math.round(Math.max(2, ancho)) + " de ancho"
                + (bordillo ? ", con bordillo" : "") + (lados == 1 ? ", con flores a los lados" : lados == 2 ? ", con faroles" : "");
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

        // distancia de cada columna al borde del camino (negativa = dentro); el ancho ondula
        double radio = Math.max(0.6, ancho / 2.0);
        Map<Long, Double> dist = new LinkedHashMap<>();
        for (int i = 0; i < curva.size(); i++) {
            double[] c = curva.get(i);
            double rr = radio + onda * Math.sin(i * frec + (semilla % 13));
            int r0 = (int) Math.ceil(rr + 3);
            for (int dx = -r0; dx <= r0; dx++) {
                for (int dz = -r0; dz <= r0; dz++) {
                    int x = (int) Math.floor(c[0]) + dx, z = (int) Math.floor(c[1]) + dz;
                    double dd = Math.hypot(x + .5 - c[0], z + .5 - c[1]) - rr;
                    long k = GeneradorCasas.clave(x, z);
                    if (dd <= 2.5 && (!dist.containsKey(k) || dist.get(k) > dd)) dist.put(k, dd);
                }
            }
        }
        for (Map.Entry<Long, Double> e : dist.entrySet()) {
            int x = GeneradorCasas.cx(e.getKey()), z = GeneradorCasas.cz(e.getKey());
            double dd = e.getValue();
            double az = azar01(x, z, semilla);
            if (dd <= 0) {
                boolean borde = dd > -0.9;
                if (borde && !bordillo && az * 100 < roto) continue; // bordes irregulares: dejar el terreno
                String b;
                if (borde && bordillo) b = estilo.bordillo[az < 0.75 ? 0 : 1];
                else b = estilo.elegir(Math.min(0.999, ruido(x, z, celda, semilla) * 0.75 + az * 0.25));
                out.columnas.add(new Columna(x, terreno.alto(x, z), z, b, borde));
            } else if (lados == 1 && dd < 1.6) {
                double h = azar01(x, z, semilla + 99);
                String planta = h < 0.20 ? "minecraft:short_grass" : h < 0.27 ? "minecraft:fern" : h < 0.31 ? "minecraft:oxeye_daisy"
                        : h < 0.35 ? "minecraft:cornflower" : h < 0.38 ? "minecraft:dandelion" : null;
                if (planta != null) out.adornos.add(new Adorno(x, terreno.alto(x, z) + 1, z, planta));
            }
        }
        // faroles sobre postes, alternando el lado, cada ~10 bloques
        if (lados == 2) {
            int cada = 36 + r.nextInt(12);
            for (int i = cada / 2, n = 0; i < curva.size() - 1; i += cada, n++) {
                double[] a = curva.get(i), b = curva.get(i + 1);
                double tx = b[0] - a[0], tz = b[1] - a[1], l = Math.hypot(tx, tz);
                if (l == 0) continue;
                double lado = n % 2 == 0 ? 1 : -1, sep = radio + onda + 1.3;
                int x = (int) Math.floor(a[0] - tz / l * sep * lado), z = (int) Math.floor(a[1] + tx / l * sep * lado);
                Double dd = dist.get(GeneradorCasas.clave(x, z));
                if (dd != null && dd <= 0) continue;
                int y = terreno.alto(x, z) + 1;
                out.adornos.add(new Adorno(x, y, z, "minecraft:spruce_fence"));
                out.adornos.add(new Adorno(x, y + 1, z, "minecraft:spruce_fence"));
                out.adornos.add(new Adorno(x, y + 2, z, "minecraft:lantern[hanging=false,waterlogged=false]"));
            }
        }
        return out;
    }
}
