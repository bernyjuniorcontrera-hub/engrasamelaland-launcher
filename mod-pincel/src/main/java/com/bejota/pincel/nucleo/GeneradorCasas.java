package com.bejota.pincel.nucleo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Genera una casa medieval a partir de casillas pintadas (sin depender de Minecraft).
 *
 * Cada casilla mide {@link #LADO}x{@link #LADO} bloques y guarda cuántos pisos tiene. Las casillas que
 * se tocan forman una sola casa. Lo que no decide el jugador sale de la semilla de la casa, así que
 * cada casa es distinta: maderas, relleno, piedra, ventanas por planta, color del tejado, si las partes
 * bajas son balcones o tejadillos, porche, buhardillas y chimenea.
 *
 * Reglas (guías de construcción medieval y VoxelDreamer): planta baja de piedra y pisos altos de
 * entramado con el relleno un bloque por detrás (da profundidad y huecos para macetas y faroles);
 * un tipo de ventana por planta (baja, alta, hastial); tejado a dos aguas 1:1 con alero rematado por
 * debajo; las partes bajas junto a un cuerpo más alto pueden ser balcón o tejadillo de losas.
 */
public final class GeneradorCasas {
    public static final int LADO = 7;
    public static final int ALTO_PISO = 5;
    public static final int MAX_PISOS = 4;

    /** Direcciones: 0 norte (-z), 1 este (+x), 2 sur (+z), 3 oeste (-x). */
    public static final String[] DIR = {"north", "east", "south", "west"};
    static final int[] DX = {0, 1, 0, -1};
    static final int[] DZ = {-1, 0, 1, 0};

    public enum Tejado {
        AZAR("Al azar", null),
        PINO("Pino", "spruce"),
        ROBLE("Roble oscuro", "dark_oak"),
        PIZARRA("Pizarra", "deepslate_tile"),
        TEJA("Teja", "brick"),
        NARANJA("Naranja", "acacia"),
        COBRE("Cobre verde", "waxed_oxidized_cut_copper"),
        BAMBU("Bambú", "bamboo_mosaic"),
        PIEDRA("Piedra", "stone_brick"),
        AZUL("Azul", "warped");

        public final String nombre;
        final String base;

        Tejado(String nombre, String base) {
            this.nombre = nombre;
            this.base = base;
        }

        String escalera() {
            return "minecraft:" + base + "_stairs";
        }

        String losa() {
            return "minecraft:" + base + "_slab";
        }

        String bloque() {
            return switch (this) {
                case PIZARRA -> "minecraft:deepslate_tiles";
                case TEJA -> "minecraft:bricks";
                case COBRE -> "minecraft:waxed_oxidized_cut_copper";
                case BAMBU -> "minecraft:bamboo_mosaic";
                case PIEDRA -> "minecraft:stone_bricks";
                default -> "minecraft:" + base + "_planks";
            };
        }
    }

    /** Qué se hace con una casilla baja pegada a un cuerpo más alto. */
    static final int EXT_TEJADO = 0, EXT_BALCON = 1, EXT_LOSAS = 2;

    /** Todo lo que varía de una casa a otra, elegido con su semilla. */
    static final class Estilo {
        String poste, viga, madera, relleno, piedraBase, esquinaBase;
        Tejado tejado;
        int ventanaBaja, ventanaAlta, ventanaHastial, extension;
        boolean porche, flores, buhardillas;

        // poste, viga tumbada, madera de los detalles (escaleras, trampillas, vallas, puerta)
        static final String[][] MADERAS = {
                {"minecraft:dark_oak_log", "minecraft:stripped_dark_oak_log", "dark_oak"},
                {"minecraft:spruce_log", "minecraft:stripped_spruce_log", "spruce"},
                {"minecraft:dark_oak_log", "minecraft:stripped_spruce_log", "spruce"},
                {"minecraft:stripped_dark_oak_log", "minecraft:dark_oak_log", "dark_oak"},
                {"minecraft:mangrove_log", "minecraft:stripped_mangrove_log", "mangrove"},
                {"minecraft:oak_log", "minecraft:stripped_oak_log", "spruce"},
        };
        static final String[] RELLENOS = {"minecraft:white_terracotta", "minecraft:white_terracotta", "minecraft:white_concrete",
                "minecraft:calcite", "minecraft:mushroom_stem", "minecraft:smooth_sandstone", "minecraft:birch_planks",
                "minecraft:white_terracotta", "minecraft:light_gray_terracotta"};
        static final String[][] BASES = {
                {"piedra", "minecraft:stone_bricks"}, {"adoquin", "minecraft:stone_bricks"},
                {"toba", "minecraft:polished_tuff"}, {"pizarra", "minecraft:polished_deepslate"},
                {"piedra", "minecraft:stone_bricks"}};

        static Estilo de(long semilla, Tejado elegido) {
            Random r = new Random(semilla ^ 0x5DEECE66DL);
            Estilo e = new Estilo();
            String[] m = MADERAS[r.nextInt(MADERAS.length)];
            e.poste = m[0];
            e.viga = m[1];
            e.madera = m[2];
            e.relleno = RELLENOS[r.nextInt(RELLENOS.length)];
            String[] b = BASES[r.nextInt(BASES.length)];
            e.piedraBase = b[0];
            e.esquinaBase = b[1];
            Tejado[] ts = Tejado.values();
            Tejado azar = ts[1 + r.nextInt(ts.length - 1)];
            e.tejado = elegido == null || elegido == Tejado.AZAR ? azar : elegido;
            e.ventanaBaja = r.nextInt(4);
            e.ventanaAlta = r.nextInt(4);
            e.ventanaHastial = r.nextInt(3);
            e.extension = r.nextInt(3);
            e.porche = r.nextInt(100) < 50;
            e.flores = r.nextInt(100) < 70;
            e.buhardillas = r.nextInt(100) < 55;
            return e;
        }

        /** Bloque de la planta baja: piedra con variación (no muros planos), más musgo abajo. */
        String piedra(int x, int y, int z, int base) {
            long hh = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
            int h = (int) Math.floorMod(hh ^ (hh >>> 13), 100L);
            boolean abajo = y <= base + 1;
            return switch (piedraBase) {
                case "adoquin" -> h < (abajo ? 25 : 10) ? "minecraft:mossy_cobblestone" : h < 30 ? "minecraft:andesite" : "minecraft:cobblestone";
                case "toba" -> h < 25 ? "minecraft:tuff_bricks" : h < 35 ? "minecraft:tuff" : "minecraft:polished_tuff";
                case "pizarra" -> h < 20 ? "minecraft:cracked_deepslate_bricks" : h < 35 ? "minecraft:cobbled_deepslate" : "minecraft:deepslate_bricks";
                default -> h < (abajo ? 28 : 8) ? "minecraft:mossy_stone_bricks" : h < 40 ? "minecraft:cracked_stone_bricks" : "minecraft:stone_bricks";
            };
        }

        String esc(int dir, boolean arriba) {
            return "minecraft:" + madera + "_stairs[facing=" + DIR[dir] + ",half=" + (arriba ? "top" : "bottom") + ",shape=straight,waterlogged=false]";
        }

        String trampilla(int dir) {
            return "minecraft:" + madera + "_trapdoor[facing=" + DIR[dir] + ",half=bottom,open=true,powered=false,waterlogged=false]";
        }

        String puerta(int dir, boolean arriba) {
            return "minecraft:" + madera + "_door[facing=" + DIR[dir] + ",half=" + (arriba ? "upper" : "lower") + ",hinge=left,open=false,powered=false]";
        }

        String valla() {
            return "minecraft:" + madera + "_fence";
        }

        String tablas() {
            return "minecraft:" + madera + "_planks";
        }

        String posteY() {
            return poste + "[axis=y]";
        }

        /** Viga tumbada a lo largo de la fachada que mira en la dirección d. */
        String viga(int d) {
            return viga + "[axis=" + (DX[d] != 0 ? "z" : "x") + "]";
        }
    }

    public static long clave(int mx, int mz) {
        return ((long) mx << 32) ^ (mz & 0xffffffffL);
    }

    public static int cx(long clave) {
        return (int) (clave >> 32);
    }

    public static int cz(long clave) {
        return (int) clave;
    }

    /** Casilla que contiene la columna de bloques (x, z). */
    public static int casilla(int bloque) {
        return Math.floorDiv(bloque, LADO);
    }

    /** Datos de una casa: casillas → pisos, altura del suelo, puerta, tejado elegido y semilla de estilo. */
    public static final class Casa {
        public final Map<Long, Integer> pisos = new LinkedHashMap<>();
        public int base;
        public long casillaPuerta;
        public int dirPuerta = 0;
        public Tejado tejado = Tejado.AZAR;
        public long semilla = 1;
        /** Qué es cada casilla baja (calculado en generar). */
        final Map<Long, Integer> extension = new LinkedHashMap<>();

        int p(int mx, int mz) {
            Integer f = pisos.get(clave(mx, mz));
            return f == null ? 0 : f;
        }

        /** Pisos de la casilla que contiene la columna (x, z). */
        int pc(int x, int z) {
            return p(casilla(x), casilla(z));
        }

        boolean balcon(int mx, int mz) {
            Integer e = extension.get(clave(mx, mz));
            return e != null && e == EXT_BALCON;
        }

        int ext(long k) {
            Integer e = extension.get(k);
            return e == null ? EXT_TEJADO : e;
        }
    }

    /** Resultado: los bloques y las columnas del suelo (para rellenar cimientos por debajo). */
    public static final class Resultado {
        public final List<Bloque> bloques = new ArrayList<>();
        public final List<int[]> cimientos = new ArrayList<>();
    }

    private static int hash(int a, int b, int c) {
        long h = a * 0x9E3779B1L ^ b * 0x85EBCA77L ^ c * 0xC2B2AE3DL;
        h ^= h >>> 15;
        return (int) Math.floorMod(h, 1000L);
    }

    /** Columna (x, z) de la posición i a lo largo de la fachada d de la casilla (prof = bloques hacia dentro). */
    private static int fx(int mx, int d, int i, int prof) {
        return (d == 1 ? mx * LADO + LADO - 1 : d == 3 ? mx * LADO : mx * LADO + i) - DX[d] * prof;
    }

    private static int fz(int mz, int d, int i, int prof) {
        return (d == 2 ? mz * LADO + LADO - 1 : d == 0 ? mz * LADO : mz * LADO + i) - DZ[d] * prof;
    }

    public static Resultado generar(Casa c) {
        Resultado r = new Resultado();
        Estilo e = Estilo.de(c.semilla, c.tejado);
        Map<String, String> pos = new LinkedHashMap<>();
        BiConsumer<int[], String> pon = (p, s) -> pos.put(p[0] + "," + p[1] + "," + p[2], s);
        Random rnd = new Random(c.semilla * 31 + 7);

        // casillas bajas pegadas a una más alta y sin vecinas de su altura: balcón, tejadillo o tejado normal
        c.extension.clear();
        for (Map.Entry<Long, Integer> en : c.pisos.entrySet()) {
            int mx = cx(en.getKey()), mz = cz(en.getKey()), f = en.getValue();
            boolean masAlta = false, igual = false;
            for (int d = 0; d < 4; d++) {
                int v = c.p(mx + DX[d], mz + DZ[d]);
                if (v > f) masAlta = true;
                if (v == f) igual = true;
            }
            if (masAlta && !igual) c.extension.put(en.getKey(), e.extension);
        }

        int[] puerta = colocarPuerta(c);
        int[] escalera = elegirEscalera(c, puerta);

        for (Map.Entry<Long, Integer> en : c.pisos.entrySet()) {
            int mx = cx(en.getKey()), mz = cz(en.getKey()), f = en.getValue();
            for (int k = 0; k < f; k++) {
                int y0 = c.base + k * ALTO_PISO;
                for (int lx = 0; lx < LADO; lx++) {
                    for (int lz = 0; lz < LADO; lz++) {
                        int x = mx * LADO + lx, z = mz * LADO + lz;
                        boolean[] ext = exterior(c, mx, mz, lx, lz, k);
                        boolean exterior = ext[0] || ext[1] || ext[2] || ext[3];
                        boolean esquina = (lx == 0 || lx == LADO - 1) && (lz == 0 || lz == LADO - 1);
                        if (esquina) {
                            // poste en las esquinas de verdad; en la unión de dos casillas, solo uno (no dos pegados)
                            int n = (ext[0] ? 1 : 0) + (ext[1] ? 1 : 0) + (ext[2] ? 1 : 0) + (ext[3] ? 1 : 0);
                            esquina = n >= 2 || (n == 1 && ((ext[0] || ext[2]) ? lx == 0 : lz == 0));
                        }
                        // ¿alguna de sus fachadas va lisa (da sobre un tejado vecino) en vez de retranqueada?
                        boolean lisa = false;
                        for (int d = 0; d < 4; d++) if (ext[d] && !retranqueada(c, mx, mz, d, k)) lisa = true;

                        String suelo;
                        if (k == 0) suelo = exterior ? e.piedra(x, y0, z, c.base) : e.tablas();
                        else if (esquina && exterior) suelo = e.posteY();
                        else if (ext[0] || ext[2]) suelo = e.viga(0);
                        else if (ext[1] || ext[3]) suelo = e.viga(1);
                        else suelo = e.tablas();
                        if (k > 0 && escalera != null && escalera[0] == x && escalera[1] == z) suelo = "minecraft:air";
                        pon.accept(new int[]{x, y0, z}, suelo);
                        if (k == 0) r.cimientos.add(new int[]{x, z});

                        for (int dy = 1; dy < ALTO_PISO; dy++) {
                            int y = y0 + dy;
                            String s = "minecraft:air";
                            if (exterior) {
                                if (k == 0) s = esquina ? e.esquinaBase : e.piedra(x, y, z, c.base);
                                else if (esquina) s = e.posteY();
                                else if (dy == ALTO_PISO - 1) s = (ext[0] || ext[2]) ? e.viga(0) : e.viga(1);
                                else s = lisa ? e.relleno : "minecraft:air";
                            } else if (k > 0 && junto(c, mx, mz, lx, lz, k)) {
                                s = e.relleno; // relleno un bloque por detrás del entramado
                            }
                            pon.accept(new int[]{x, y, z}, s);
                        }
                    }
                }
                fachadas(c, e, pon, mx, mz, k, y0, puerta);
                pon.accept(new int[]{mx * LADO + LADO / 2, y0 + ALTO_PISO - 1, mz * LADO + LADO / 2}, "minecraft:lantern[hanging=true,waterlogged=false]");
            }
            if (c.balcon(mx, mz)) balcon(c, e, pon, mx, mz, f);
        }

        if (puerta != null) puerta(c, e, pon, puerta);
        if (escalera != null) {
            int fTope = c.p(casilla(escalera[0]), casilla(escalera[1]));
            for (int y = c.base + 1; y < c.base + (fTope - 1) * ALTO_PISO + 1; y++) {
                pon.accept(new int[]{escalera[0], y, escalera[1]}, "minecraft:ladder[facing=" + DIR[escalera[2]] + ",waterlogged=false]");
            }
            // en la planta baja la pared está más afuera: un poste para que la escalera tenga dónde apoyarse
            int d = (escalera[2] + 2) % 4;
            for (int dy = 1; dy < ALTO_PISO; dy++) pon.accept(new int[]{escalera[0] + DX[d], c.base + dy, escalera[1] + DZ[d]}, e.posteY());
        }

        tejado(c, e, pon);
        losas(c, e, pon);
        if (e.buhardillas) buhardillas(c, e, pon);
        chimenea(c, e, pon, escalera, rnd);

        for (Map.Entry<String, String> en : pos.entrySet()) {
            String[] p = en.getKey().split(",");
            r.bloques.add(new Bloque(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), en.getValue()));
        }
        return r;
    }

    /** Qué caras de la columna (lx, lz) de la casilla dan afuera en el piso k. */
    static boolean[] exterior(Casa c, int mx, int mz, int lx, int lz, int k) {
        boolean[] ext = new boolean[4];
        ext[0] = lz == 0 && c.p(mx, mz - 1) <= k;
        ext[1] = lx == LADO - 1 && c.p(mx + 1, mz) <= k;
        ext[2] = lz == LADO - 1 && c.p(mx, mz + 1) <= k;
        ext[3] = lx == 0 && c.p(mx - 1, mz) <= k;
        return ext;
    }

    /** La fachada d del piso k va retranqueada si da al aire libre o a un balcón. */
    static boolean retranqueada(Casa c, int mx, int mz, int d, int k) {
        if (k == 0) return false;
        int v = c.p(mx + DX[d], mz + DZ[d]);
        return v == 0 || (v == k && c.balcon(mx + DX[d], mz + DZ[d]));
    }

    /** ¿La columna está justo detrás de una fachada retranqueada? Ahí va el relleno. */
    static boolean junto(Casa c, int mx, int mz, int lx, int lz, int k) {
        for (int d = 0; d < 4; d++) {
            int ox = lx + DX[d], oz = lz + DZ[d];
            if (ox < 0 || oz < 0 || ox >= LADO || oz >= LADO) continue;
            boolean[] ext = exterior(c, mx, mz, ox, oz, k);
            if (ext[d] && retranqueada(c, mx, mz, d, k)) return true;
        }
        return false;
    }

    /** Ventanas, contraventanas, jardineras, faroles y macetas de cada fachada exterior. */
    private static void fachadas(Casa c, Estilo e, BiConsumer<int[], String> pon, int mx, int mz, int k, int y0, int[] puerta) {
        for (int d = 0; d < 4; d++) {
            int vecina = c.p(mx + DX[d], mz + DZ[d]);
            if (vecina > k) continue;
            boolean afuera = vecina == 0;
            boolean balcon = vecina == k && k > 0 && c.balcon(mx + DX[d], mz + DZ[d]);
            boolean hueco = retranqueada(c, mx, mz, d, k);
            int prof = hueco ? 1 : 0; // dónde está el muro de verdad
            boolean conPuerta = puerta != null && k == 0 && casilla(puerta[0]) == mx && casilla(puerta[1]) == mz && puerta[2] == d;
            int centro = LADO / 2;

            if (k > 0 && afuera) {
                // poste central del entramado y ménsulas bajo la viga: el piso parece volar
                for (int dy = 1; dy < ALTO_PISO - 1; dy++) pon.accept(new int[]{fx(mx, d, centro, 0), y0 + dy, fz(mz, d, centro, 0)}, e.posteY());
                for (int i = 1; i < LADO - 1; i += (k == 1 ? 2 : LADO - 3)) {
                    int ox = fx(mx, d, i, -1), oz = fz(mz, d, i, -1);
                    if (c.pc(ox, oz) == 0) pon.accept(new int[]{ox, y0, oz}, e.esc((d + 2) % 4, true));
                }
            }
            if (balcon) {
                // puerta al balcón en el centro
                int px = fx(mx, d, centro, prof), pz = fz(mz, d, centro, prof);
                pon.accept(new int[]{px, y0 + 1, pz}, e.puerta(d, false));
                pon.accept(new int[]{px, y0 + 2, pz}, e.puerta(d, true));
                pon.accept(new int[]{fx(mx, d, centro, 0), y0 + 3, fz(mz, d, centro, 0)}, "minecraft:lantern[hanging=true,waterlogged=false]");
            }

            if (k == 0) {
                if (conPuerta || !afuera && vecina > 0) continue;
                // planta baja: una ventana centrada con alféizar y contraventanas
                int wx = fx(mx, d, centro, 0), wz = fz(mz, d, centro, 0);
                switch (e.ventanaBaja) {
                    case 0 -> pon.accept(new int[]{wx, y0 + 2, wz}, "minecraft:glass_pane");
                    case 1 -> {
                        pon.accept(new int[]{wx, y0 + 2, wz}, "minecraft:glass_pane");
                        pon.accept(new int[]{wx, y0 + 3, wz}, "minecraft:glass_pane");
                    }
                    case 2 -> pon.accept(new int[]{wx, y0 + 2, wz}, "minecraft:iron_bars");
                    default -> { // ventana ancha de tres con vallas de madera
                        for (int i = centro - 1; i <= centro + 1; i++) pon.accept(new int[]{fx(mx, d, i, 0), y0 + 2, fz(mz, d, i, 0)}, e.valla());
                    }
                }
                if (!afuera) continue;
                int ox = fx(mx, d, centro, -1), oz = fz(mz, d, centro, -1);
                if (c.pc(ox, oz) != 0) continue;
                pon.accept(new int[]{ox, y0 + 1, oz}, e.esc((d + 2) % 4, true)); // alféizar
                if (e.ventanaBaja != 3) {
                    for (int i = centro - 1; i <= centro + 1; i += 2) {
                        int sx = fx(mx, d, i, -1), sz = fz(mz, d, i, -1);
                        if (c.pc(sx, sz) == 0) pon.accept(new int[]{sx, y0 + 2, sz}, e.trampilla(d));
                    }
                }
                continue;
            }

            // pisos altos: dos ventanas a los lados del poste central, en el muro retranqueado
            if (!afuera && !balcon && !hueco) {
                if (vecina < k) pon.accept(new int[]{fx(mx, d, centro, 0), y0 + 2, fz(mz, d, centro, 0)}, "minecraft:glass_pane");
                continue;
            }
            for (int i = 1; i < LADO - 1; i++) {
                int wx = fx(mx, d, i, prof), wz = fz(mz, d, i, prof);
                int nx = fx(mx, d, i, 0), nz = fz(mz, d, i, 0); // hueco delante del muro
                boolean ventana = i == centro - 1 || i == centro + 1;
                if (balcon && Math.abs(i - centro) <= 1) continue;
                if (ventana) {
                    switch (e.ventanaAlta) {
                        case 0 -> pon.accept(new int[]{wx, y0 + 2, wz}, "minecraft:glass_pane");
                        case 1 -> {
                            pon.accept(new int[]{wx, y0 + 2, wz}, "minecraft:glass_pane");
                            pon.accept(new int[]{wx, y0 + 3, wz}, "minecraft:glass_pane");
                        }
                        case 2 -> {
                            pon.accept(new int[]{wx, y0 + 2, wz}, "minecraft:glass_pane");
                            pon.accept(new int[]{nx, y0 + 3, nz}, e.trampilla((d + 2) % 4).replace("half=bottom", "half=top").replace("open=true", "open=false"));
                        }
                        default -> pon.accept(new int[]{wx, y0 + 2, wz}, e.valla());
                    }
                    if (e.flores && afuera && hash(nx, y0, nz) < 550) pon.accept(new int[]{nx, y0 + 1, nz}, "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]");
                } else if (i != centro && afuera) {
                    // en los huecos de las esquinas: faroles bajo la viga o macetas, con mesura
                    int h = hash(nx, y0, nz);
                    if (h < 300) pon.accept(new int[]{nx, y0 + 3, nz}, "minecraft:lantern[hanging=true,waterlogged=false]");
                    else if (h < 650) pon.accept(new int[]{nx, y0 + 1, nz}, "minecraft:potted_" + (h % 3 == 0 ? "red_tulip" : h % 3 == 1 ? "azure_bluet" : "fern"));
                }
            }
        }
    }

    /** Terraza con barandilla de madera y plantas encima de una casilla baja. */
    private static void balcon(Casa c, Estilo e, BiConsumer<int[], String> pon, int mx, int mz, int f) {
        int y = c.base + f * ALTO_PISO;
        boolean farol = false;
        for (int lx = 0; lx < LADO; lx++) {
            for (int lz = 0; lz < LADO; lz++) {
                int x = mx * LADO + lx, z = mz * LADO + lz;
                pon.accept(new int[]{x, y, z}, e.tablas());
                boolean borde = false;
                for (int d = 0; d < 4; d++) {
                    boolean cara = (d == 0 && lz == 0) || (d == 1 && lx == LADO - 1) || (d == 2 && lz == LADO - 1) || (d == 3 && lx == 0);
                    if (cara && c.p(mx + DX[d], mz + DZ[d]) <= f && !c.balcon(mx + DX[d], mz + DZ[d])) borde = true;
                }
                if (!borde) continue;
                boolean esquina = (lx == 0 || lx == LADO - 1) && (lz == 0 || lz == LADO - 1);
                if (esquina) {
                    pon.accept(new int[]{x, y + 1, z}, e.posteY());
                    if (!farol) {
                        pon.accept(new int[]{x, y + 2, z}, "minecraft:lantern[hanging=false,waterlogged=false]");
                        farol = true;
                    }
                } else if (e.flores && hash(x, y, z) < 300) {
                    pon.accept(new int[]{x, y + 1, z}, "minecraft:flowering_azalea_leaves[distance=1,persistent=true,waterlogged=false]");
                } else {
                    pon.accept(new int[]{x, y + 1, z}, e.valla());
                }
            }
        }
        // ménsulas bajo el borde
        for (int d = 0; d < 4; d++) {
            if (c.p(mx + DX[d], mz + DZ[d]) != 0) continue;
            for (int i = 1; i < LADO - 1; i += 2) {
                int ox = fx(mx, d, i, -1), oz = fz(mz, d, i, -1);
                pon.accept(new int[]{ox, y - 1, oz}, e.esc((d + 2) % 4, true));
            }
        }
    }

    private static void puerta(Casa c, Estilo e, BiConsumer<int[], String> pon, int[] puerta) {
        int d = puerta[2];
        pon.accept(new int[]{puerta[0], c.base + 1, puerta[1]}, e.puerta(d, false));
        pon.accept(new int[]{puerta[0], c.base + 2, puerta[1]}, e.puerta(d, true));
        int sx = puerta[0] + DX[d], sz = puerta[1] + DZ[d];
        if (c.pc(sx, sz) == 0) {
            pon.accept(new int[]{sx, c.base, sz}, "minecraft:stone_brick_stairs[facing=" + DIR[(d + 2) % 4] + ",half=bottom,shape=straight,waterlogged=false]");
        }
        int mx = casilla(puerta[0]), mz = casilla(puerta[1]);
        if (e.porche) {
            // porche cubierto de losas a todo lo ancho, con postes en las esquinas, jabalcones y viga
            for (int i = 0; i < LADO; i++) {
                for (int prof = 1; prof <= 2; prof++) {
                    int x = fx(mx, d, i, -prof), z = fz(mz, d, i, -prof);
                    if (c.pc(x, z) != 0) continue;
                    pon.accept(new int[]{x, c.base + 4, z}, e.tejado.losa() + "[type=bottom,waterlogged=false]");
                    if (prof != 2) continue;
                    if (i == 0 || i == LADO - 1) {
                        for (int y = c.base + 1; y <= c.base + 3; y++) pon.accept(new int[]{x, y, z}, e.posteY());
                        pon.accept(new int[]{x, c.base, z}, e.esquinaBase);
                    } else if (i == 1 || i == LADO - 2) {
                        int haciaMas = DZ[d] != 0 ? 1 : 2;
                        pon.accept(new int[]{x, c.base + 3, z}, e.esc(i == 1 ? (haciaMas + 2) % 4 : haciaMas, true));
                    } else {
                        pon.accept(new int[]{x, c.base + 3, z}, e.viga(d));
                    }
                }
            }
            pon.accept(new int[]{sx, c.base + 3, sz}, "minecraft:lantern[hanging=true,waterlogged=false]");
        } else {
            int lx = DZ[d] != 0 ? 1 : 0, lz = DX[d] != 0 ? 1 : 0;
            for (int lado = -1; lado <= 1; lado += 2) {
                int x = sx + lx * lado, z = sz + lz * lado;
                if (c.pc(x, z) != 0) continue;
                pon.accept(new int[]{x, c.base + 3, z}, e.esc((d + 2) % 4, true));
                pon.accept(new int[]{x, c.base + 2, z}, "minecraft:lantern[hanging=true,waterlogged=false]");
            }
            pon.accept(new int[]{sx, c.base + 3, sz}, e.tejado.losa() + "[type=bottom,waterlogged=false]");
        }
    }

    /** Pasos a lo largo de (dx,dz) hasta salir de la zona con al menos f pisos (1 = columna del borde). */
    private static int paso(Casa c, int x, int z, int dx, int dz, int f) {
        int n = 0;
        while (n < 40 && c.pc(x + dx * (n + 1), z + dz * (n + 1)) >= f) n++;
        return n + 1;
    }

    /** Eje de la cumbrera de una casilla: true = a lo largo de z. Sigue a las vecinas de su altura. */
    private static boolean cumbreraEnZ(Casa c, int mx, int mz, int f) {
        boolean nz = c.p(mx, mz - 1) >= f || c.p(mx, mz + 1) >= f;
        boolean nx = c.p(mx - 1, mz) >= f || c.p(mx + 1, mz) >= f;
        if (nz && !nx) return true;
        if (nx && !nz) return false;
        int x = mx * LADO + LADO / 2, z = mz * LADO + LADO / 2;
        int largoX = paso(c, x, z, -1, 0, f) + paso(c, x, z, 1, 0, f);
        int largoZ = paso(c, x, z, 0, -1, f) + paso(c, x, z, 0, 1, f);
        return largoZ >= largoX;
    }

    /** Altura de cada columna del tejado a dos aguas (solo casillas con tejado normal). */
    private static final class Campo {
        final Map<Long, Integer> alto = new LinkedHashMap<>(), pisos = new LinkedHashMap<>();
        final Map<Long, Boolean> ejeZ = new LinkedHashMap<>();
    }

    private static Campo campo(Casa c) {
        Campo t = new Campo();
        for (Map.Entry<Long, Integer> en : c.pisos.entrySet()) {
            if (c.ext(en.getKey()) != EXT_TEJADO) continue;
            int mx = cx(en.getKey()), mz = cz(en.getKey()), f = en.getValue();
            boolean enZ = cumbreraEnZ(c, mx, mz, f);
            for (int lx = 0; lx < LADO; lx++) {
                for (int lz = 0; lz < LADO; lz++) {
                    int x = mx * LADO + lx, z = mz * LADO + lz;
                    int d = enZ ? Math.min(paso(c, x, z, -1, 0, f), paso(c, x, z, 1, 0, f))
                                : Math.min(paso(c, x, z, 0, -1, f), paso(c, x, z, 0, 1, f));
                    long k = clave(x, z);
                    t.alto.put(k, c.base + f * ALTO_PISO + d - 1);
                    t.pisos.put(k, f);
                    t.ejeZ.put(k, enZ);
                }
            }
        }
        return t;
    }

    private static void tejado(Casa c, Estilo e, BiConsumer<int[], String> pon) {
        Campo t = campo(c);
        String esc = e.tejado.escalera();
        for (Map.Entry<Long, Integer> en : t.alto.entrySet()) {
            long k = en.getKey();
            int x = cx(k), z = cz(k), y = en.getValue(), f = t.pisos.get(k);
            int techo = c.base + f * ALTO_PISO;
            boolean enZ = t.ejeZ.get(k);
            boolean hastial = enZ ? (c.pc(x, z - 1) < f || c.pc(x, z + 1) < f) : (c.pc(x - 1, z) < f || c.pc(x + 1, z) < f);
            boolean borde = enZ ? (c.pc(x - 1, z) < f || c.pc(x + 1, z) < f) : (c.pc(x, z - 1) < f || c.pc(x, z + 1) < f);
            int along = Math.floorMod(enZ ? x : z, LADO);
            for (int yy = techo; yy < y; yy++) {
                String s = yy == techo ? e.tablas() : "minecraft:air"; // suelo del desván (sostiene los faroles)
                if (hastial) {
                    s = borde || along == 0 || along == LADO - 1 ? e.posteY() : e.relleno;
                    int arriba = y - yy; // bloques hasta el tejado
                    boolean centro = along == LADO / 2;
                    switch (e.ventanaHastial) {
                        case 0 -> { if (centro && arriba == 2 && y - techo >= 3) s = "minecraft:glass_pane"; }
                        case 1 -> { if (centro && (arriba == 2 || arriba == 3) && y - techo >= 4) s = "minecraft:glass_pane"; }
                        default -> {
                            if (centro && yy == techo + 1) s = "minecraft:glass_pane";
                            if (Math.abs(along - LADO / 2) == 1 && yy == techo + 1) s = "minecraft:glass_pane";
                        }
                    }
                    if (yy == techo && !borde && along != 0 && along != LADO - 1) s = enZ ? e.viga(1) : e.viga(0);
                }
                pon.accept(new int[]{x, yy, z}, s);
            }
            int mejor = -1, mejorAlto = y;
            for (int d = 0; d < 4; d++) {
                long vk = clave(x + DX[d], z + DZ[d]);
                Integer va = t.alto.get(vk);
                if (va != null && va > mejorAlto && t.pisos.get(vk) == f) { mejorAlto = va; mejor = d; }
            }
            if (mejor < 0) pon.accept(new int[]{x, y, z}, e.tejado.bloque());
            else pon.accept(new int[]{x, y, z}, esc + "[facing=" + DIR[mejor] + ",half=bottom,shape=straight,waterlogged=false]");
        }

        // alero: un bloque de vuelo. En los laterales, escalón bajo; en los hastiales, sigue la pendiente.
        Map<Long, String[]> alero = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> en : t.alto.entrySet()) {
            long k = en.getKey();
            int x = cx(k), z = cz(k), f = t.pisos.get(k);
            boolean enZ = t.ejeZ.get(k);
            for (int d = 0; d < 4; d++) {
                int ox = x + DX[d], oz = z + DZ[d];
                if (c.pc(ox, oz) != 0) continue;
                boolean lateral = enZ ? DX[d] != 0 : DZ[d] != 0;
                long ok = clave(ox, oz);
                int y;
                String s;
                if (lateral) {
                    y = c.base + f * ALTO_PISO - 1;
                    s = esc + "[facing=" + DIR[(d + 2) % 4] + ",half=bottom,shape=straight,waterlogged=false]";
                } else {
                    y = en.getValue();
                    int mejor = -1, mejorAlto = y;
                    for (int dd = 0; dd < 4; dd++) {
                        Integer va = t.alto.get(clave(x + DX[dd], z + DZ[dd]));
                        if (va != null && va > mejorAlto) { mejorAlto = va; mejor = dd; }
                    }
                    s = mejor < 0 ? e.tejado.bloque() : esc + "[facing=" + DIR[mejor] + ",half=bottom,shape=straight,waterlogged=false]";
                }
                String[] prev = alero.get(ok);
                if (prev == null || Integer.parseInt(prev[0]) < y) alero.put(ok, new String[]{String.valueOf(y), s});
            }
        }
        for (Map.Entry<Long, String[]> en : alero.entrySet()) {
            int x = cx(en.getKey()), z = cz(en.getKey()), y = Integer.parseInt(en.getValue()[0]);
            String s = en.getValue()[1];
            pon.accept(new int[]{x, y, z}, s);
            int i = s.indexOf("facing=");
            if (i < 0) continue;
            String f = s.substring(i + 7, s.indexOf(',', i));
            int d = java.util.Arrays.asList(DIR).indexOf(f);
            boolean haciaCasa = c.pc(x + DX[d], z + DZ[d]) != 0;
            pon.accept(new int[]{x, y - 1, z}, esc + "[facing=" + (haciaCasa ? f : DIR[(d + 2) % 4]) + ",half=top,shape=straight,waterlogged=false]");
        }
    }

    /** Tejadillo de losas (a un agua) sobre las casillas bajas pegadas a un cuerpo más alto. */
    private static void losas(Casa c, Estilo e, BiConsumer<int[], String> pon) {
        String losa = e.tejado.losa();
        for (Map.Entry<Long, Integer> en : c.pisos.entrySet()) {
            if (c.ext(en.getKey()) != EXT_LOSAS) continue;
            int mx = cx(en.getKey()), mz = cz(en.getKey()), f = en.getValue();
            int alta = 0;
            for (int d = 0; d < 4; d++) if (c.p(mx + DX[d], mz + DZ[d]) > f) { alta = d; break; }
            int techo = c.base + f * ALTO_PISO;
            for (int s = 0; s <= LADO; s++) { // s = distancia a la pared alta; s == LADO es el vuelo
                for (int i = 0; i < LADO; i++) {
                    int x = fx(mx, alta, i, s), z = fz(mz, alta, i, s);
                    if (s == LADO && c.pc(x, z) != 0) continue;
                    int h = LADO - s; // altura en medios bloques sobre el techo
                    int y = h <= 0 ? techo - 1 : techo + (h - 1) / 2;
                    String tipo = h <= 0 || h % 2 == 0 ? "top" : "bottom";
                    pon.accept(new int[]{x, y, z}, losa + "[type=" + tipo + ",waterlogged=false]");
                    if (s == LADO) continue;
                    boolean lateral = i == 0 || i == LADO - 1;
                    for (int yy = techo; yy < y; yy++) {
                        String b = yy == techo ? e.tablas() : "minecraft:air";
                        if (lateral) b = s == 0 || s == LADO - 1 ? e.posteY() : e.relleno;
                        pon.accept(new int[]{x, yy, z}, b);
                    }
                }
            }
        }
    }

    /** Buhardillas: pequeñas ventanas con su tejadito en los faldones laterales. */
    private static void buhardillas(Casa c, Estilo e, BiConsumer<int[], String> pon) {
        Campo t = campo(c);
        String esc = e.tejado.escalera(), losa = e.tejado.losa() + "[type=bottom,waterlogged=false]";
        int centro = LADO / 2;
        for (Map.Entry<Long, Integer> en : c.pisos.entrySet()) {
            if (c.ext(en.getKey()) != EXT_TEJADO) continue;
            int mx = cx(en.getKey()), mz = cz(en.getKey()), f = en.getValue();
            Boolean enZ = t.ejeZ.get(clave(mx * LADO + centro, mz * LADO + centro));
            if (enZ == null) continue;
            int techo = c.base + f * ALTO_PISO;
            for (int d = 0; d < 4; d++) {
                boolean lateral = enZ ? DX[d] != 0 : DZ[d] != 0;
                if (!lateral || c.p(mx + DX[d], mz + DZ[d]) != 0 || hash(mx, mz, d) % 3 == 0) continue;
                Integer fondo = t.alto.get(clave(fx(mx, d, centro, 2), fz(mz, d, centro, 2)));
                if (fondo == null || fondo < techo + 2) continue;
                int haciaMas = DZ[d] != 0 ? 1 : 2; // dirección en que crece la posición i a lo largo de la fachada
                for (int prof = -1; prof <= 1; prof++) {
                    for (int lado = -1; lado <= 1; lado++) {
                        int bx = fx(mx, d, centro + lado, prof), bz = fz(mz, d, centro + lado, prof);
                        if (lado == 0) {
                            if (prof >= 0) for (int yy = techo; yy <= techo + 1; yy++)
                                pon.accept(new int[]{bx, yy, bz}, prof == 0 ? "minecraft:glass_pane" : "minecraft:air");
                            pon.accept(new int[]{bx, techo + 2, bz}, losa);
                        } else {
                            if (prof == 0) {
                                pon.accept(new int[]{bx, techo, bz}, e.posteY());
                                pon.accept(new int[]{bx, techo + 1, bz}, e.posteY());
                            } else if (prof == 1) {
                                pon.accept(new int[]{bx, techo, bz}, e.relleno);
                            }
                            int mira = lado < 0 ? haciaMas : (haciaMas + 2) % 4;
                            pon.accept(new int[]{bx, techo + 2, bz}, esc + "[facing=" + DIR[mira] + ",half=bottom,shape=straight,waterlogged=false]");
                        }
                    }
                }
            }
        }
    }

    private static void chimenea(Casa c, Estilo e, BiConsumer<int[], String> pon, int[] escalera, Random rnd) {
        List<Long> sitios = new ArrayList<>();
        for (long k : c.pisos.keySet()) if (c.ext(k) == EXT_TEJADO) sitios.add(k);
        if (sitios.isEmpty()) return;
        long sitio = sitios.get(rnd.nextInt(sitios.size()));
        int mx = cx(sitio), mz = cz(sitio), f = c.p(mx, mz);
        int x = mx * LADO + 2, z = mz * LADO + LADO - 3;
        if (rnd.nextBoolean()) x = mx * LADO + LADO - 3;
        if (escalera != null && escalera[0] == x && escalera[1] == z) x = mx * LADO + 2 + (LADO - 5) - (x - mx * LADO - 2);
        int techo = c.base + f * ALTO_PISO;
        int alto = techo + LADO / 2 + 3;
        for (int y = c.base + 1; y <= alto; y++) pon.accept(new int[]{x, y, z}, y < techo ? "minecraft:bricks" : e.esquinaBase);
        pon.accept(new int[]{x, c.base + 1, z}, "minecraft:furnace[facing=north,lit=false]");
        pon.accept(new int[]{x, alto + 1, z}, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
    }

    /** Puerta en la fachada pedida si es exterior; si no, en otra fachada exterior de esa casilla. */
    private static int[] colocarPuerta(Casa c) {
        if (c.pisos.isEmpty()) return null;
        List<Long> orden = new ArrayList<>();
        if (c.pisos.containsKey(c.casillaPuerta)) orden.add(c.casillaPuerta);
        orden.addAll(c.pisos.keySet());
        for (long m : orden) {
            int mx = cx(m), mz = cz(m);
            for (int i = 0; i < 4; i++) {
                int d = (c.dirPuerta + i) % 4;
                if (c.p(mx + DX[d], mz + DZ[d]) == 0) {
                    return new int[]{mx * LADO + LADO / 2 + DX[d] * (LADO / 2), mz * LADO + LADO / 2 + DZ[d] * (LADO / 2), d};
                }
            }
        }
        return null;
    }

    /** Escalera de mano: dos bloques hacia dentro desde una pared exterior de la casilla de la puerta. */
    private static int[] elegirEscalera(Casa c, int[] puerta) {
        if (puerta == null) return null;
        int mx = casilla(puerta[0]), mz = casilla(puerta[1]);
        if (c.p(mx, mz) < 2) return null;
        for (int d = 0; d < 4; d++) {
            if (d == puerta[2] || c.p(mx + DX[d], mz + DZ[d]) != 0) continue;
            return new int[]{fx(mx, d, LADO / 2, 2), fz(mz, d, LADO / 2, 2), (d + 2) % 4};
        }
        // sin pared libre: junto a la de la puerta, a un lado
        int d = puerta[2];
        return new int[]{fx(mx, d, 1, 2), fz(mz, d, 1, 2), (d + 2) % 4};
    }

    /** Casillas conectadas (en cruz) a la casilla dada. */
    public static Set<Long> conectadas(Map<Long, Integer> pisos, long inicio) {
        Set<Long> vistas = new HashSet<>();
        if (!pisos.containsKey(inicio)) return vistas;
        ArrayDeque<Long> cola = new ArrayDeque<>();
        cola.add(inicio);
        vistas.add(inicio);
        while (!cola.isEmpty()) {
            long k = cola.poll();
            for (int d = 0; d < 4; d++) {
                long v = clave(cx(k) + DX[d], cz(k) + DZ[d]);
                if (pisos.containsKey(v) && vistas.add(v)) cola.add(v);
            }
        }
        return vistas;
    }
}
