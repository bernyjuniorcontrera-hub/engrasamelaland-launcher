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
        return generar(puntos, estilo, t, semilla, java.util.Set.of());
    }

    /** Altura del camino de ronda de la última muralla generada (por índice de la línea), y su línea. */
    public static int[] ultimaBase = new int[0];

    /**
     * sinTorre: índices de torres donde no se pone la torre del kit (ahí va otra construcción pegada al muro,
     * p. ej. la torre de vigía); el muro sigue entero.
     */
    public static List<Bloque> generar(List<int[]> puntos, Estilo estilo, Terreno t, long semilla, java.util.Set<Integer> sinTorre) {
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
            case MURALLA -> muralla(m, lin, ps, t, sinTorre);
        }
        List<Bloque> out = new ArrayList<>(m.size());
        for (Map.Entry<Long, String> e : m.entrySet()) {
            long v = e.getKey();
            out.add(new Bloque(desX(v), desY(v), desZ(v), e.getValue()));
        }
        return out;
    }


    // ------------------------------------------------------------------------------------------------ muralla
    /*
     * Adaptación de "Castle Style Wall Kit - Modular" (planetminecraft, 2026): el corte del muro, las torres
     * octogonales de 9x9 y los faroles son los del kit; como la muralla del pueblo es curva, el corte se repite
     * siguiendo la línea. Se añaden escaleras para subir al camino de ronda (el kit no trae acceso desde el suelo)
     * y puertas en las torres para seguir andando por arriba.
     *
     * Corte (dy desde el suelo; o = distancia a la línea, + hacia fuera):
     *   dy -1      cimiento de 7 de ancho
     *   dy 0       zócalo: escalones en o=±3, piedra en |o|<=2
     *   dy 0..6    cuerpo de 5 de ancho (|o|<=2)
     *   dy 7       suelo del camino de ronda (|o|<=2)
     *   dy 8       parapetos en o=±2; camino de 3 de ancho (|o|<=1) libre
     *   dy 9       almenas (losas) en o=±2, dos sí y dos no
     */
    private static final int SUELO_RONDA = 7;

    private static String piedra(int x, int y, int z) {
        double q = Ruido.azar(x * 7 + y, z * 3 - y, 11);
        return q < 0.12 ? "minecraft:mossy_stone_bricks" : q < 0.22 ? "minecraft:cracked_stone_bricks"
                : q < 0.28 ? "minecraft:andesite" : q < 0.33 ? "minecraft:stone" : q < 0.36 ? "minecraft:cobblestone" : "minecraft:stone_bricks";
    }

    private static String haciaNombre(int dx, int dz) {
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0 ? "east" : "west";
        return dz >= 0 ? "south" : "north";
    }

    /** Índices (en la línea) de las torres de la muralla: cada 32 bloques, en los extremos y junto a cada puerta. */
    public static List<Integer> indicesTorres(List<int[]> lin, List<int[]> ps) {
        int n = lin.size();
        java.util.TreeSet<Integer> torres = new java.util.TreeSet<>();
        for (int i = 0; i < n; i += 32) if (!cercaDePuerta(ps, i, 6)) torres.add(i);
        if (!cercaDePuerta(ps, n - 1, 6)) torres.add(n - 1);
        for (int[] p : ps) {
            if (p[0] - 6 >= 0) torres.add(p[0] - 6);
            if (p[1] + 6 < n) torres.add(p[1] + 6);
        }
        List<Integer> lt = new ArrayList<>();
        for (int i : torres) if (lt.isEmpty() || i - lt.get(lt.size() - 1) >= 12) lt.add(i);
        return lt;
    }

    private static void muralla(Map<Long, String> m, List<int[]> lin, List<int[]> ps, Terreno t, java.util.Set<Integer> sinTorre) {
        int n = lin.size();
        if (n < 4) return;
        // centro de la figura: el lado de dentro es el que mira hacia él
        double cx = 0, cz = 0;
        for (int[] c : lin) { cx += c[0]; cz += c[1]; }
        cx /= n; cz /= n;
        // dirección y normal (hacia fuera) en cada punto, suavizadas
        double[][] nor = new double[n][2], tan = new double[n][2];
        for (int i = 0; i < n; i++) {
            int[] a = lin.get(Math.max(0, i - 3)), b = lin.get(Math.min(n - 1, i + 3));
            double tx = b[0] - a[0], tz = b[1] - a[1], l = Math.max(1e-6, Math.hypot(tx, tz));
            tx /= l; tz /= l;
            double nx = -tz, nz = tx;
            int[] c = lin.get(i);
            if ((c[0] - cx) * nx + (c[1] - cz) * nz < 0) { nx = -nx; nz = -nz; }
            tan[i][0] = tx; tan[i][1] = tz; nor[i][0] = nx; nor[i][1] = nz;
        }
        // altura del camino de ronda: el suelo de la línea, suavizado para que el adarve no dé saltos
        int[] suelo = new int[n];
        for (int i = 0; i < n; i++) suelo[i] = t.y(lin.get(i)[0], lin.get(i)[1]) + 1;
        int[] base = new int[n];
        for (int i = 0; i < n; i++) {
            double sum = 0; int c = 0;
            for (int d = -8; d <= 8; d++) { int j = i + d; if (j < 0 || j >= n) continue; sum += suelo[j]; c++; }
            base[i] = (int) Math.round(sum / c);
        }
        List<Integer> lt0 = indicesTorres(lin, ps);
        for (int ti : lt0) for (int d = -6; d <= 6; d++) { int j = ti + d; if (j >= 0 && j < n) base[j] = base[ti]; }
        // que el camino de ronda nunca suba o baje más de 1 de un bloque al siguiente (con escalón en cada subida)
        for (int pasada = 0; pasada < 4; pasada++) {
            for (int i = 1; i < n; i++) base[i] = Math.max(base[i - 1] - 1, Math.min(base[i - 1] + 1, base[i]));
            for (int i = n - 2; i >= 0; i--) base[i] = Math.max(base[i + 1] - 1, Math.min(base[i + 1] + 1, base[i]));
        }

        List<Integer> lt = indicesTorres(lin, ps);
        ultimaBase = base.clone();
        Map<Long, int[]> torreDe = new java.util.HashMap<>(); // celda -> {índice de la torre, a, b}
        for (int ti : lt) {
            if (sinTorre.contains(ti)) continue; // ahí el muro sigue entero (la torre de vigía va pegada por fuera)
            int[] c = lin.get(ti);
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++)
                if (Math.abs(a) + Math.abs(b) <= 6) torreDe.put(GeneradorCasas.clave(c[0] + a, c[1] + b), new int[]{ti, a, b});
        }

        // celdas del muro: para cada una, el punto de la línea más cercano y su distancia con signo
        Map<Long, int[]> celda = new LinkedHashMap<>(); // clave -> {x, z, índice, o (con signo, en medios)}
        for (int i = 0; i < n; i++) {
            int[] c = lin.get(i);
            for (int h = -6; h <= 6; h++) {
                double o = h / 2.0;
                int x = (int) Math.round(c[0] + nor[i][0] * o), z = (int) Math.round(c[1] + nor[i][1] * o);
                long k = GeneradorCasas.clave(x, z);
                int oi = (int) Math.round(o);
                int[] prev = celda.get(k);
                if (prev == null || Math.abs(oi) < Math.abs(prev[3])) celda.put(k, new int[]{x, z, i, oi});
            }
        }

        // escaleras para subir: en medio de cada tramo entre torres (uno sí y uno no, y siempre junto a las puertas)
        Map<Long, int[]> escalon = new java.util.HashMap<>(); // celda -> {altura del escalón, índice de subida}
        java.util.Set<Integer> rellanos = new java.util.HashSet<>(); // índices donde se abre el parapeto interior
        Map<Long, Integer> puente = new java.util.HashMap<>(); // celdas del rellano -> altura del suelo
        List<Integer> subidas = new ArrayList<>();
        for (int q = 0; q + 1 < lt.size(); q++) {
            int ta = lt.get(q), tb = lt.get(q + 1);
            if (tb - ta < 22 || cercaDePuerta(ps, (ta + tb) / 2, 6)) continue;
            boolean juntoAPuerta = false;
            for (int[] p : ps) if (Math.abs(p[0] - 6 - tb) <= 1 || Math.abs(p[1] + 6 - ta) <= 1) juntoAPuerta = true;
            if (q % 2 == 0 || juntoAPuerta) subidas.add((ta + tb) / 2 - 4);
        }
        // tramo de escalera de piedra pegado a la cara de dentro: 2 de ancho, con murete de barandilla del lado
        // del pueblo y macizo por debajo; arriba un rellano y un puentecito hasta el camino de ronda
        Map<Long, String> obra = new LinkedHashMap<>(); // celda+altura -> bloque (se pone después del muro)
        java.util.Set<Long> abrirParapeto = new java.util.HashSet<>();
        for (int s0 : subidas) {
            if (s0 < 0 || s0 + 11 >= n) continue;
            int im = s0 + 4;
            int dx = (int) Math.round(tan[im][0]), dz = (int) Math.round(tan[im][1]);
            if (dx != 0 && dz != 0) { if (Math.abs(tan[im][0]) >= Math.abs(tan[im][1])) dz = 0; else dx = 0; }
            int px = (int) Math.round(-nor[im][0]), pz = (int) Math.round(-nor[im][1]);
            if (px != 0 && pz != 0) { if (Math.abs(nor[im][0]) >= Math.abs(nor[im][1])) pz = 0; else px = 0; }
            int[] c0 = lin.get(s0);
            int sx0 = (int) Math.round(c0[0] + px * 4.0), sz0 = (int) Math.round(c0[1] + pz * 4.0);
            int y0 = base[s0];
            String cara = haciaNombre(dx, dz);
            for (int k = 0; k <= SUELO_RONDA + 2; k++) {
                boolean rellano = k > SUELO_RONDA;
                int yTop = rellano ? y0 + SUELO_RONDA : y0 + k;
                for (int w = 0; w <= 2; w++) {
                    int x = sx0 + dx * k + px * w, z = sz0 + dz * k + pz * w;
                    long kk = GeneradorCasas.clave(x, z);
                    escalon.put(kk, new int[]{yTop});
                    for (int y = Math.min(t.y(x, z), yTop) ; y < yTop; y++) obra.put(k(x, y, z), piedra(x, y, z));
                    if (w == 2) { // barandilla
                        obra.put(k(x, yTop, z), piedra(x, yTop, z));
                        obra.put(k(x, yTop + 1, z), "minecraft:stone_brick_wall");
                        obra.put(k(x, yTop + 2, z), "minecraft:air");
                    } else {
                        obra.put(k(x, yTop, z), rellano ? piedra(x, yTop, z)
                                : "minecraft:stone_brick_stairs[facing=" + cara + ",half=bottom,shape=straight,waterlogged=false]");
                        for (int y = yTop + 1; y <= yTop + 3; y++) obra.put(k(x, y, z), "minecraft:air");
                    }
                }
                if (rellano) for (int w = 1; w <= 3; w++) { // puentecito hacia el muro y hueco en el parapeto
                    int x = sx0 + dx * k - px * w, z = sz0 + dz * k - pz * w;
                    long kk = GeneradorCasas.clave(x, z);
                    int[] cw = celda.get(kk);
                    if (cw != null && Math.abs(cw[3]) <= 1) break; // ya llegó al camino de ronda
                    if (cw != null && Math.abs(cw[3]) == 2) abrirParapeto.add(kk);
                    for (int y = Math.min(t.y(x, z) + 1, yTop); y <= yTop; y++) obra.put(k(x, y, z), piedra(x, y, z));
                    obra.put(k(x, yTop + 1, z), "minecraft:air");
                    obra.put(k(x, yTop + 2, z), "minecraft:air");
                }
            }
        }

        // ---- cuerpo del muro
        for (int[] q : celda.values()) {
            int x = q[0], z = q[1], i = q[2], o = q[3];
            long k = GeneradorCasas.clave(x, z);
            if (torreDe.containsKey(k)) continue;
            int pu = enPuerta(ps, i);
            int y0 = base[i];
            int abajo = Math.min(t.y(x, z) + 1, y0) - 1;
            int ao = Math.abs(o);
            if (ao == 3) { // zócalo con escalón hacia fuera del muro
                for (int y = abajo; y < y0; y++) pon(m, x, y, z, piedra(x, y, z));
                if (pu < 0) {
                    int dx = (int) Math.signum(Math.round(nor[i][0] * Math.signum(o))), dz = (int) Math.signum(Math.round(nor[i][1] * Math.signum(o)));
                    pon(m, x, y0, z, "minecraft:stone_brick_stairs[facing=" + haciaNombre(-dx, -dz) + ",half=bottom,shape=straight,waterlogged=false]");
                }
                continue;
            }
            for (int y = abajo; y <= y0 + SUELO_RONDA; y++) {
                int dy = y - y0;
                if (pu >= 0 && dy >= 0 && dy <= 4) { // paso de la puerta: 5 de alto, arco arriba
                    boolean borde = i == ps.get(pu)[0] || i == ps.get(pu)[1];
                    if (!(borde && dy == 4)) continue;
                }
                pon(m, x, y, z, piedra(x, y, z));
            }
            if (pu >= 0 && i == (ps.get(pu)[0] + ps.get(pu)[1]) / 2 && o == 0)
                pon(m, x, y0 + 4, z, "minecraft:lantern[hanging=true,waterlogged=false]");
            if (ao == 2) { // parapeto y almenas
                boolean abrir = o < 0 && abrirParapeto.contains(k);
                if (!abrir) {
                    pon(m, x, y0 + SUELO_RONDA + 1, z, piedra(x, y0 + 8, z));
                    if (Math.floorMod(i, 4) < 2) pon(m, x, y0 + SUELO_RONDA + 2, z, "minecraft:stone_brick_slab[type=bottom,waterlogged=false]");
                }
                // farol del kit: poste sobre el parapeto de dentro con el farol colgando sobre el camino
                if (o < 0 && Math.floorMod(i, 8) == 1 && !abrir && pu < 0) {
                    pon(m, x, y0 + 9, z, "minecraft:spruce_fence");
                    pon(m, x, y0 + 10, z, "minecraft:spruce_fence");
                    pon(m, x, y0 + 11, z, "minecraft:spruce_fence");
                    int lx = (int) Math.round(x + nor[i][0]), lz = (int) Math.round(z + nor[i][1]);
                    pon(m, lx, y0 + 11, lz, "minecraft:spruce_fence");
                    pon(m, lx, y0 + 10, lz, "minecraft:lantern[hanging=true,waterlogged=false]");
                }
            } else {
                // camino de ronda libre (2 de alto)
                pon(m, x, y0 + SUELO_RONDA + 1, z, "minecraft:air");
                pon(m, x, y0 + SUELO_RONDA + 2, z, "minecraft:air");
            }
        }

        // ---- escalones del camino de ronda donde sube un bloque (para andar sin saltar)
        for (int[] q : celda.values()) {
            int x = q[0], z = q[1], i = q[2], o = q[3];
            if (Math.abs(o) > 1 || torreDe.containsKey(GeneradorCasas.clave(x, z))) continue;
            for (int d = -1; d <= 1; d += 2) {
                int j = i + d;
                if (j < 0 || j >= n || base[j] != base[i] + 1) continue;
                int sx = (int) Math.round(tan[i][0] * d), sz = (int) Math.round(tan[i][1] * d);
                if (sx != 0 && sz != 0) { if (Math.abs(tan[i][0]) >= Math.abs(tan[i][1])) sz = 0; else sx = 0; }
                pon(m, x, base[i] + SUELO_RONDA + 1, z, "minecraft:stone_brick_stairs[facing=" + haciaNombre(sx, sz) + ",half=bottom,shape=straight,waterlogged=false]");
                pon(m, x, base[i] + SUELO_RONDA + 2, z, "minecraft:air");
                pon(m, x, base[i] + SUELO_RONDA + 3, z, "minecraft:air");
                break;
            }
        }

        // ---- escaleras (después del muro, para que manden sobre él)
        m.putAll(obra);

        // ---- torres (octógono de 9x9 del kit)
        for (int ti : lt) {
            if (sinTorre.contains(ti)) continue; // hueco para la torre de vigía
            int[] c = lin.get(ti);
            int y0 = base[ti];
            int ox = (int) Math.round(-nor[ti][0]), oz = (int) Math.round(-nor[ti][1]); // hacia dentro
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) {
                if (Math.abs(a) + Math.abs(b) > 6) continue;
                int x = c[0] + a, z = c[1] + b;
                boolean anillo = Math.abs(a) == 4 || Math.abs(b) == 4 || Math.abs(a) + Math.abs(b) == 6;
                int abajo = Math.min(t.y(x, z) + 1, y0) - 1;
                int[] cw = celda.get(GeneradorCasas.clave(x, z));
                boolean puertaRonda = anillo && cw != null && Math.abs(cw[3]) <= 1 && enPuerta(ps, cw[2]) < 0;
                for (int y = abajo; y <= y0 + 13; y++) {
                    int dy = y - y0;
                    String st;
                    if (anillo) {
                        if (dy <= 12) st = piedra(x, y, z);
                        else st = Math.floorMod(a + b, 2) == 0 ? "minecraft:stone_brick_slab[type=bottom,waterlogged=false]" : null;
                        if (puertaRonda && (dy >= 8 && dy <= 10)) st = "minecraft:air";
                        // aspilleras en los cuatro lados
                        if (!puertaRonda && dy == 9 && ((a == 0 && Math.abs(b) == 4) || (b == 0 && Math.abs(a) == 4))) st = "minecraft:air";
                    } else {
                        if (dy < SUELO_RONDA) st = dy < 0 ? piedra(x, y, z) : "minecraft:air";
                        else if (dy == SUELO_RONDA) st = "minecraft:spruce_planks";
                        else if (dy == 11) st = "minecraft:dark_oak_planks";
                        else if (dy == 12 || dy == 13) st = "minecraft:air";
                        else st = "minecraft:air";
                    }
                    if (st != null) pon(m, x, y, z, st);
                }
            }
            // escalera de mano al techo (pegada a la pared de dentro) y faroles
            int lx = c[0] + ox * 3, lz = c[1] + oz * 3;
            String cara = haciaNombre(-ox, -oz); // la escalera mira al centro de la torre
            for (int dy = 8; dy <= 11; dy++) pon(m, lx, y0 + dy, lz, "minecraft:ladder[facing=" + cara + ",waterlogged=false]");
            pon(m, lx, y0 + 12, lz, "minecraft:air");
            pon(m, c[0], y0 + 10, c[1], "minecraft:lantern[hanging=true,waterlogged=false]");
            pon(m, c[0] + 2, y0 + 12, c[1] + 2, "minecraft:lantern[hanging=false,waterlogged=false]");
            pon(m, c[0] - 2, y0 + 12, c[1] - 2, "minecraft:lantern[hanging=false,waterlogged=false]");
        }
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
