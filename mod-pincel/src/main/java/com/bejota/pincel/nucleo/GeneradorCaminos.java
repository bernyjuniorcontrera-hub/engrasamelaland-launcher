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

        /** false donde no se puede pisar (dentro de una casa del pincel). */
        default boolean libre(int x, int z) {
            return true;
        }

        /** ¿Hay agua en la superficie? (ahí el camino hace puente) */
        default boolean agua(int x, int z) {
            return false;
        }

        static Terreno con(Terreno alto, java.util.function.BiPredicate<Integer, Integer> libre) {
            return con(alto, libre, (x, z) -> false);
        }

        static Terreno con(Terreno alto, java.util.function.BiPredicate<Integer, Integer> libre, java.util.function.BiPredicate<Integer, Integer> agua) {
            return new Terreno() {
                public int alto(int x, int z) { return alto.alto(x, z); }
                public boolean libre(int x, int z) { return libre.test(x, z); }
                public boolean agua(int x, int z) { return agua.test(x, z); }
            };
        }
    }

    public enum Estilo {
        AZAR("Al azar", null, null, null, 0, null),
        TIERRA("Tierra", new String[]{"minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel", "minecraft:rooted_dirt", "minecraft:packed_mud"},
                new int[]{50, 20, 12, 8, 10}, new String[]{"minecraft:coarse_dirt", "minecraft:gravel"}, 3, null),
        PIEDRA("Piedra", new String[]{"minecraft:cobblestone", "minecraft:gravel", "minecraft:andesite", "minecraft:mossy_cobblestone", "minecraft:stone"},
                new int[]{40, 20, 15, 15, 10}, new String[]{"minecraft:mossy_cobblestone", "minecraft:cobblestone"}, 4, "minecraft:cobblestone_slab"),
        ADOQUIN("Adoquín", new String[]{"minecraft:stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cobblestone", "minecraft:andesite"},
                new int[]{45, 15, 15, 15, 10}, new String[]{"minecraft:polished_andesite", "minecraft:stone_bricks"}, 4, "minecraft:stone_brick_slab"),
        SILVESTRE("Silvestre", new String[]{"minecraft:dirt_path", "minecraft:moss_block", "minecraft:coarse_dirt", "minecraft:grass_block"},
                new int[]{45, 20, 15, 20}, new String[]{"minecraft:moss_block", "minecraft:grass_block"}, 3, null),
        /** Calzada: centro de andesita pulida, losas a los lados, bordillo y faroles siempre. */
        CALZADA("Calzada", new String[]{"minecraft:stone_bricks", "minecraft:polished_andesite", "minecraft:cracked_stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:andesite"},
                new int[]{40, 25, 12, 13, 10}, new String[]{"minecraft:polished_andesite", "minecraft:smooth_stone"}, 5, "minecraft:stone_brick_slab"),
        /** Sendero estrecho de piedras sueltas entre la hierba. */
        SENDERO("Sendero", new String[]{"minecraft:dirt_path", "minecraft:gravel", "minecraft:cobblestone", "minecraft:moss_block", "minecraft:coarse_dirt"},
                new int[]{40, 20, 15, 10, 15}, new String[]{"minecraft:moss_block", "minecraft:grass_block"}, 2, null),
        /** Calle de barro y ladrillo, como las aldeas acogedoras: tierra apisonada, ladrillo de barro y gravilla, con flores a los lados. */
        BARRO("Barro y ladrillo", new String[]{"minecraft:packed_mud", "minecraft:mud_bricks", "minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:rooted_dirt", "minecraft:gravel"},
                new int[]{30, 25, 15, 15, 10, 5}, new String[]{"minecraft:coarse_dirt", "minecraft:rooted_dirt"}, 4, "minecraft:mud_brick_slab"),
        // --- calles de Villa Engrasa (según "17 Must Know Tips For Building Pathways and Roads"): una por zona
        /** Centro del pueblo: piedra, andesita y ladrillo de piedra; adoquín musgoso en los bordes para fundirse con la hierba. */
        // empedrado medieval (referencias: adoquín con grava y musgo, piedra asomando, bordes que se comen la hierba a trozos)
        CALLE_CENTRO("Calle de piedra", new String[]{"minecraft:cobblestone", "minecraft:gravel", "minecraft:andesite", "minecraft:stone_bricks", "minecraft:mossy_cobblestone", "minecraft:cracked_stone_bricks", "minecraft:tuff"},
                new int[]{30, 18, 14, 14, 10, 8, 6}, new String[]{"minecraft:mossy_cobblestone", "minecraft:coarse_dirt"}, 3, "minecraft:cobblestone_slab"),
        /** Afueras y granjas: tierra gruesa, tierra enraizada y camino de tierra. */
        // camino de tierra (referencias: tierra gruesa con tierra enraizada, barro compactado y alguna piedra con musgo que asoma)
        CALLE_TIERRA("Calle de tierra", new String[]{"minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:rooted_dirt", "minecraft:packed_mud", "minecraft:gravel", "minecraft:mossy_cobblestone"},
                new int[]{34, 28, 14, 10, 8, 6}, new String[]{"minecraft:coarse_dirt", "minecraft:rooted_dirt"}, 2, null),
        /** Hacia lo importante (la iglesia): ladrillo con granito y granito pulido, bordeado de andesita pulida. */
        CALLE_REAL("Calle de ladrillo", new String[]{"minecraft:bricks", "minecraft:granite", "minecraft:polished_granite"},
                new int[]{45, 25, 30}, new String[]{"minecraft:polished_andesite", "minecraft:polished_andesite"}, 3, "minecraft:brick_slab");

        /** Cuántos estilos elige "Al azar" (los de calle del pueblo no). */
        static final int AL_AZAR = 8;

        public final String nombre;
        final String[] bloques, bordillo;
        final int[] pesos;
        final int ancho;
        /** Losa para suavizar las cuestas (null: el camino sube a escalones de bloque). */
        final String losa;

        Estilo(String nombre, String[] bloques, int[] pesos, String[] bordillo, int ancho, String losa) {
            this.losa = losa;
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
    /** puente: va sobre el agua (no se rellena por debajo); pilar: bloque del pilar que baja hasta el fondo, o null. */
    public record Columna(int x, int y, int z, String estado, boolean borde, String losa, int suelo, boolean puente, String pilar) {
        public Columna(int x, int y, int z, String estado, boolean borde) {
            this(x, y, z, estado, borde, null, y, false, null);
        }

        public Columna(int x, int y, int z, String estado, boolean borde, String losa, int suelo) {
            this(x, y, z, estado, borde, losa, suelo, false, null);
        }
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

    /** Como generar, pero con el ancho multiplicado por 'escala' (las calles del pueblo van más angostas). */
    public static Resultado generar(List<int[]> puntos, Estilo elegido, Terreno terreno, long semilla, double escala, boolean conEscala) {
        return generar(puntos, elegido, terreno, semilla, 0, escala, 0, 0);
    }

    /** Calle del pueblo: ancho fijo (sin ondular), bordes con hierba y piedritas, losas en las cuestas. */
    public static Resultado generarCalle(List<int[]> puntos, Estilo estilo, Terreno terreno, long semilla, double ancho) {
        return generar(puntos, estilo, terreno, semilla, 0, 1.0, ancho, 0);
    }

    private static Resultado generar(List<int[]> puntos, Estilo elegido, Terreno terreno, long semilla, double anchoFijo) {
        return generar(puntos, elegido, terreno, semilla, anchoFijo, 1.0, 0, 0);
    }

    private static Resultado generar(List<int[]> puntos, Estilo elegido, Terreno terreno, long semilla, double anchoFijo, double escala, double anchoCalle, int ladosCalle) {
        Resultado out = new Resultado();
        Random r = new Random(semilla * 1103515245L + 12345);
        Estilo estilo = elegido == null || elegido == Estilo.AZAR ? Estilo.values()[1 + r.nextInt(Estilo.AL_AZAR - 1)] : elegido;
        out.estilo = estilo;
        boolean fijo = anchoFijo > 0;
        // lo que cambia de un camino a otro
        double ancho = fijo ? anchoFijo : (estilo.ancho + (r.nextInt(3) - 1) * 0.8) * escala;   // ±1 bloque
        double onda = fijo ? 0 : 0.25 + r.nextDouble() * 0.7;                       // cuánto cambia el ancho
        double frec = 0.05 + r.nextDouble() * 0.12;
        int roto = 10 + r.nextInt(25);                                              // % de borde sin pisar
        boolean bordillo = !fijo && (estilo == Estilo.CALZADA || r.nextInt(100) < 35);
        int lados = fijo ? 0 : estilo == Estilo.CALZADA ? 2 : r.nextInt(4);        // 0 nada, 1 hierba y flores, 2 faroles, 3 arbustos y piedras
        if (estilo == Estilo.SENDERO) { roto = 35 + r.nextInt(20); bordillo = false; if (lados == 2) lados = 1; }
        if (estilo == Estilo.BARRO) { bordillo = false; roto = 25 + r.nextInt(15); lados = 1; }
        boolean calle = anchoCalle > 0;
        if (calle) {
            ancho = anchoCalle;
            onda = 0;
            bordillo = estilo != Estilo.CALLE_TIERRA;
            roto = estilo == Estilo.CALLE_TIERRA ? 22 : 12; // borde en zigzag irregular: la hierba entra a trozos
            lados = ladosCalle;
        }
        int celda = estilo == Estilo.BARRO ? 2 + r.nextInt(2) : 3 + r.nextInt(4);
        out.descripcion = estilo.nombre.toLowerCase() + ", " + Math.round(Math.max(2, ancho)) + " de ancho"
                + (bordillo ? ", con bordillo" : "") + (lados == 1 ? ", con flores a los lados" : lados == 2 ? ", con faroles" : lados == 3 ? ", con arbustos y piedras" : "");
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

        // altura suavizada a lo largo de la curva: el camino no copia cada bache del terreno
        double[] alto = new double[curva.size()];
        for (int i = 0; i < curva.size(); i++) alto[i] = terreno.alto((int) Math.floor(curva.get(i)[0]), (int) Math.floor(curva.get(i)[1]));
        for (int pasada = 0; pasada < 3; pasada++) {
            double[] s2 = new double[alto.length];
            int ventana = 10; // ~2,5 bloques a cada lado (la curva va a 4 puntos por bloque)
            for (int i = 0; i < alto.length; i++) {
                double suma = 0; int n = 0;
                for (int j = Math.max(0, i - ventana); j <= Math.min(alto.length - 1, i + ventana); j++) { suma += alto[j]; n++; }
                s2[i] = suma / n;
            }
            alto = s2;
        }
        // puentes: tramos de la curva sobre agua; el tablero sube en arco y las orillas hacen rampa
        int nC = curva.size();
        boolean[] sobreAgua = new boolean[nC];
        for (int i = 0; i < nC; i++) sobreAgua[i] = terreno.agua((int) Math.floor(curva.get(i)[0]), (int) Math.floor(curva.get(i)[1]));
        // unir huecos cortos (una piedra en medio del río no corta el puente)
        for (int i = 1; i < nC - 1; i++) if (!sobreAgua[i]) {
            int j = i;
            while (j < nC && !sobreAgua[j]) j++;
            if (j < nC && j - i <= 6 && i > 0 && sobreAgua[i - 1]) for (int k = i; k < j; k++) sobreAgua[k] = true;
            i = j;
        }
        int[] tramo = new int[nC];
        java.util.Arrays.fill(tramo, -1);
        List<int[]> puentes = new ArrayList<>();
        for (int i = 0; i < nC; i++) {
            if (!sobreAgua[i]) continue;
            int a = i;
            while (i + 1 < nC && sobreAgua[i + 1]) i++;
            int b = i;
            if (b - a < 2) continue;
            int agua = Integer.MIN_VALUE;
            for (int k = a; k <= b; k++) agua = Math.max(agua, terreno.alto((int) Math.floor(curva.get(k)[0]), (int) Math.floor(curva.get(k)[1])));
            double ha = a > 0 ? alto[a - 1] : agua + 1, hb = b + 1 < nC ? alto[b + 1] : agua + 1;
            double largo = (b - a) / 4.0;
            double arco = largo >= 10 ? 3 : largo >= 6 ? 2 : largo >= 3 ? 1 : 0.5;
            double[] tablero = new double[b - a + 1];
            for (int k = a; k <= b; k++) {
                double t = (k - a) / (double) Math.max(1, b - a);
                tablero[k - a] = Math.max(agua + 1, ha + (hb - ha) * t) + arco * Math.sin(Math.PI * t);
                alto[k] = tablero[k - a];
                tramo[k] = puentes.size();
            }
            // rampas de 3 bloques en cada orilla
            int R = 12;
            for (int k = Math.max(0, a - R); k < a; k++) {
                double t = (k - (a - R)) / (double) R;
                alto[k] = Math.max(alto[k], alto[k] + (tablero[0] - alto[k]) * t);
            }
            for (int k = b + 1; k <= Math.min(nC - 1, b + R); k++) {
                double t = 1 - (k - b) / (double) R;
                alto[k] = Math.max(alto[k], alto[k] + (tablero[tablero.length - 1] - alto[k]) * t);
            }
            puentes.add(new int[]{a, b});
        }
        boolean puenteMadera = estilo == Estilo.TIERRA || estilo == Estilo.SILVESTRE || estilo == Estilo.SENDERO || estilo == Estilo.BARRO;
        String tablaPuente = puenteMadera ? "minecraft:spruce_planks" : "minecraft:stone_bricks";
        String losaPuente = puenteMadera ? "minecraft:spruce_slab" : "minecraft:stone_brick_slab";
        String barandilla = puenteMadera ? "minecraft:spruce_fence" : "minecraft:stone_brick_wall";
        String postePuente = puenteMadera ? "minecraft:spruce_log[axis=y]" : "minecraft:chiseled_stone_bricks";
        String pilarPuente = puenteMadera ? "minecraft:spruce_log[axis=y]" : "minecraft:stone_bricks";

        // distancia de cada columna al borde del camino (negativa = dentro); el ancho ondula
        double radio = Math.max(0.6, ancho / 2.0);
        Map<Long, Double> dist = new LinkedHashMap<>();
        Map<Long, Integer> cerca = new java.util.HashMap<>();
        for (int i = 0; i < curva.size(); i++) {
            double[] c = curva.get(i);
            double rr = radio + onda * Math.sin(i * frec + (semilla % 13));
            int r0 = (int) Math.ceil(rr + 3);
            for (int dx = -r0; dx <= r0; dx++) {
                for (int dz = -r0; dz <= r0; dz++) {
                    int x = (int) Math.floor(c[0]) + dx, z = (int) Math.floor(c[1]) + dz;
                    double dd = Math.hypot(x + .5 - c[0], z + .5 - c[1]) - rr;
                    long k = GeneradorCasas.clave(x, z);
                    if (dd <= 2.5 && (!dist.containsKey(k) || dist.get(k) > dd)) { dist.put(k, dd); cerca.put(k, i); }
                }
            }
        }
        for (Map.Entry<Long, Double> e : dist.entrySet()) {
            int x = GeneradorCasas.cx(e.getKey()), z = GeneradorCasas.cz(e.getKey());
            double dd = e.getValue();
            if (!terreno.libre(x, z)) continue;
            double az = azar01(x, z, semilla);
            int ic = cerca.get(e.getKey());
            if (dd <= 0 && tramo[ic] >= 0) {
                // tablero del puente, barandilla en los bordes, postes con farol en las puntas y pilares cada 4 bloques
                boolean borde = dd > -0.9;
                int suelo = terreno.alto(x, z);
                double h = alto[ic];
                int y = (int) Math.floor(h);
                String losa = null;
                if (h - y >= 0.5) { if (borde) y++; else losa = losaPuente + "[type=bottom,waterlogged=false]"; }
                int[] pz = puentes.get(tramo[ic]);
                boolean punta = Math.abs(ic - pz[0]) <= 1 || Math.abs(ic - pz[1]) <= 1;
                String pilar = borde && (ic - pz[0]) % 16 == 8 && ic < pz[1] - 4 ? pilarPuente : null;
                out.columnas.add(new Columna(x, y, z, tablaPuente, borde, losa, suelo, true, pilar));
                if (borde) {
                    if (punta) {
                        out.adornos.add(new Adorno(x, y + 1, z, postePuente));
                        out.adornos.add(new Adorno(x, y + 2, z, "minecraft:lantern[hanging=false,waterlogged=false]"));
                    } else out.adornos.add(new Adorno(x, y + 1, z, barandilla));
                }
                continue;
            }
            if (dd <= 0) {
                boolean borde = dd > -0.9;
                if (borde && (!bordillo || calle) && az * 100 < roto) continue; // bordes irregulares: dejar el terreno
                String b;
                if (borde && bordillo) b = estilo.bordillo[az < 0.75 ? 0 : 1];
                else if (estilo == Estilo.CALZADA && dd < -radio + 1.1) b = "minecraft:polished_andesite"; // línea central
                else b = estilo.elegir(Math.min(0.999, ruido(x, z, celda, semilla) * 0.75 + az * 0.25));
                int suelo = terreno.alto(x, z);
                double h = fijo ? suelo : alto[cerca.get(e.getKey())];
                // sin terraplenes ni zanjas enormes: como mucho 3 bloques
                if (Math.abs(h - suelo) > 3) h = suelo;
                int y = (int) Math.floor(h);
                String losa = null;
                if (h - y >= 0.5) {
                    if (estilo.losa != null && !borde) losa = estilo.losa + "[type=bottom,waterlogged=false]";
                    else y++;
                }
                out.columnas.add(new Columna(x, y, z, b, borde, losa, suelo));
            } else if (terreno.agua(x, z)) {
                continue; // nada de flores flotando junto al puente
            } else if (lados == 1 && dd < 1.6) {
                double h = azar01(x, z, semilla + 99);
                boolean muchas = estilo == Estilo.BARRO;
                String planta = h < 0.20 ? "minecraft:short_grass" : h < 0.27 ? "minecraft:fern" : h < 0.31 ? "minecraft:oxeye_daisy"
                        : h < 0.35 ? "minecraft:cornflower" : h < 0.38 ? "minecraft:dandelion"
                        : muchas && h < 0.42 ? "minecraft:pink_tulip" : muchas && h < 0.46 ? "minecraft:allium" : muchas && h < 0.49 ? "minecraft:poppy" : null;
                int y = terreno.alto(x, z) + 1;
                String alta = muchas && h > 0.49 && h < 0.53 ? (h < 0.51 ? "minecraft:lilac" : "minecraft:rose_bush") : null;
                if (alta != null) { out.adornos.add(new Adorno(x, y, z, alta + "[half=lower]")); out.adornos.add(new Adorno(x, y + 1, z, alta + "[half=upper]")); }
                else if (planta != null) out.adornos.add(new Adorno(x, y, z, planta));
            } else if (lados == 3 && dd < 1.8) {
                double h = azar01(x, z, semilla + 77);
                int y = terreno.alto(x, z) + 1;
                if (h < 0.07) out.adornos.add(new Adorno(x, y, z, "minecraft:azalea_leaves[distance=1,persistent=true,waterlogged=false]"));
                else if (h < 0.10) out.adornos.add(new Adorno(x, y, z, "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]"));
                else if (h < 0.125) out.adornos.add(new Adorno(x, y, z, "minecraft:mossy_cobblestone"));
                else if (h < 0.14) out.adornos.add(new Adorno(x, y, z, "minecraft:cobblestone_slab[type=bottom,waterlogged=false]"));
                else if (h < 0.22) out.adornos.add(new Adorno(x, y, z, "minecraft:short_grass"));
            }
        }
        // calles del pueblo: bordes con vida (hierba, piedritas y algún arbusto), como en la referencia
        if (calle) for (Map.Entry<Long, Double> e : dist.entrySet()) {
            double dd = e.getValue();
            if (dd <= 0 || dd >= 1.6) continue;
            int x = GeneradorCasas.cx(e.getKey()), z = GeneradorCasas.cz(e.getKey());
            if (!terreno.libre(x, z) || terreno.agua(x, z)) continue;
            double h = azar01(x, z, semilla + 31);
            int y = terreno.alto(x, z) + 1;
            if (h < 0.16) out.adornos.add(new Adorno(x, y, z, "minecraft:short_grass"));
            else if (h < 0.20) out.adornos.add(new Adorno(x, y, z, "minecraft:stone_button[face=floor,facing=north,powered=false]"));
            else if (h < 0.215) out.adornos.add(new Adorno(x, y, z, "minecraft:azalea_leaves[distance=1,persistent=true,waterlogged=false]"));
            else if (h < 0.23) out.adornos.add(new Adorno(x, y, z, "minecraft:fern"));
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
                if (!terreno.libre(x, z)) continue;
                int y = terreno.alto(x, z) + 1;
                // poste con brazo hacia el camino y el farol colgado
                int ax = (int) Math.round(tz / l * lado), az2 = (int) Math.round(-tx / l * lado);
                if (Math.abs(ax) + Math.abs(az2) != 1) { ax = Math.abs(tx) > Math.abs(tz) ? 0 : 1; az2 = ax == 0 ? 1 : 0; }
                out.adornos.add(new Adorno(x, y, z, "minecraft:cobblestone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]"));
                for (int dy = 1; dy <= 3; dy++) out.adornos.add(new Adorno(x, y + dy, z, "minecraft:spruce_fence"));
                out.adornos.add(new Adorno(x + ax, y + 3, z + az2, "minecraft:spruce_fence"));
                out.adornos.add(new Adorno(x + ax, y + 2, z + az2, "minecraft:lantern[hanging=true,waterlogged=false]"));
            }
        }
        return out;
    }
}
