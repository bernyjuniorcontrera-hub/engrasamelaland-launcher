package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Genera una casa medieval a partir de casillas pintadas (sin depender de Minecraft).
 *
 * Cada casilla mide {@link #LADO}x{@link #LADO} bloques y guarda cuántos pisos tiene. Las casillas
 * que se tocan forman una sola casa: las paredes solo salen donde la casilla vecina es más baja,
 * y el tejado se calcula como un campo de alturas (distancia al borde), así se adapta solo a
 * formas en L, en T o con torres.
 */
public final class GeneradorCasas {
    public static final int LADO = 5;
    public static final int ALTO_PISO = 4;
    public static final int MAX_PISOS = 4;

    /** Direcciones: 0 norte (-z), 1 este (+x), 2 sur (+z), 3 oeste (-x). */
    public static final String[] DIR = {"north", "east", "south", "west"};
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DZ = {-1, 0, 1, 0};

    public enum Tejado {
        PINO("Tejado de pino", "minecraft:spruce_stairs", "minecraft:spruce_planks"),
        TEJA("Tejado de teja roja", "minecraft:brick_stairs", "minecraft:bricks"),
        PIZARRA("Tejado de pizarra", "minecraft:deepslate_tile_stairs", "minecraft:deepslate_tiles"),
        ROBLE("Tejado de roble oscuro", "minecraft:dark_oak_stairs", "minecraft:dark_oak_planks");

        public final String nombre, escalera, bloque;

        Tejado(String nombre, String escalera, String bloque) {
            this.nombre = nombre;
            this.escalera = escalera;
            this.bloque = bloque;
        }
    }

    /** Piedra con algo de variación para que los muros no se vean planos. */
    static String piedra(int x, int y, int z) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
        int r = (int) Math.floorMod(h ^ (h >>> 13), 100L);
        if (r < 12) return "minecraft:mossy_cobblestone";
        if (r < 22) return "minecraft:andesite";
        if (r < 28) return "minecraft:stone";
        return "minecraft:cobblestone";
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

    /** Datos de una casa: casillas → pisos, altura del suelo, puerta y tejado. */
    public static final class Casa {
        public final Map<Long, Integer> pisos = new LinkedHashMap<>();
        public int base;
        public long casillaPuerta;
        public int dirPuerta = 0;
        public Tejado tejado = Tejado.PINO;

        int p(int mx, int mz) {
            Integer f = pisos.get(clave(mx, mz));
            return f == null ? 0 : f;
        }

        /** Pisos de la casilla que contiene la columna (x, z). */
        int pc(int x, int z) {
            return p(casilla(x), casilla(z));
        }
    }

    /** Resultado: los bloques y las columnas del suelo (para rellenar cimientos por debajo). */
    public static final class Resultado {
        public final List<Bloque> bloques = new ArrayList<>();
        public final List<int[]> cimientos = new ArrayList<>();
    }

    public static Resultado generar(Casa c) {
        Resultado r = new Resultado();
        Map<String, String> pos = new LinkedHashMap<>();
        java.util.function.BiConsumer<int[], String> pon = (p, s) -> pos.put(p[0] + "," + p[1] + "," + p[2], s);

        int[] puerta = colocarPuerta(c);
        int[] escalera = elegirEscalera(c, puerta);

        for (Map.Entry<Long, Integer> e : c.pisos.entrySet()) {
            int mx = cx(e.getKey()), mz = cz(e.getKey()), f = e.getValue();
            for (int k = 0; k < f; k++) {
                int y0 = c.base + k * ALTO_PISO;
                for (int lx = 0; lx < LADO; lx++) {
                    for (int lz = 0; lz < LADO; lz++) {
                        int x = mx * LADO + lx, z = mz * LADO + lz;
                        boolean[] ext = new boolean[4];
                        ext[0] = lz == 0 && c.p(mx, mz - 1) <= k;
                        ext[1] = lx == LADO - 1 && c.p(mx + 1, mz) <= k;
                        ext[2] = lz == LADO - 1 && c.p(mx, mz + 1) <= k;
                        ext[3] = lx == 0 && c.p(mx - 1, mz) <= k;
                        boolean exterior = ext[0] || ext[1] || ext[2] || ext[3];
                        boolean esquina = (lx == 0 || lx == LADO - 1) && (lz == 0 || lz == LADO - 1);
                        boolean centro = (ext[0] || ext[2]) ? lx == LADO / 2 : lz == LADO / 2;

                        // suelo / forjado
                        String suelo;
                        if (k == 0) suelo = exterior ? piedra(x, y0, z) : "minecraft:oak_planks";
                        else if (exterior) suelo = (ext[0] || ext[2]) && !(ext[1] || ext[3])
                                ? "minecraft:stripped_spruce_log[axis=x]"
                                : (ext[1] || ext[3]) && !(ext[0] || ext[2]) ? "minecraft:stripped_spruce_log[axis=z]"
                                : "minecraft:stripped_spruce_log[axis=y]";
                        else suelo = "minecraft:oak_planks";
                        if (k > 0 && escalera != null && escalera[0] == x && escalera[1] == z) suelo = "minecraft:air";
                        pon.accept(new int[]{x, y0, z}, suelo);
                        if (k == 0) r.cimientos.add(new int[]{x, z});

                        for (int dy = 1; dy <= 3; dy++) {
                            int y = y0 + dy;
                            String s;
                            if (exterior) {
                                if (esquina) s = k == 0 ? "minecraft:stone_bricks" : "minecraft:dark_oak_log[axis=y]";
                                else if (centro && dy == 2) s = "minecraft:glass_pane";
                                else s = k == 0 ? piedra(x, y, z) : "minecraft:white_terracotta";
                            } else {
                                s = "minecraft:air";
                            }
                            pon.accept(new int[]{x, y, z}, s);
                        }
                    }
                }
                // detalles por fuera de cada fachada exterior de esta casilla y piso
                for (int d = 0; d < 4; d++) {
                    int vx = mx + DX[d], vz = mz + DZ[d];
                    if (c.p(vx, vz) > k) continue;
                    boolean afuera = c.p(vx, vz) == 0;
                    for (int i = 0; i < LADO; i++) {
                        // columna del muro en esa fachada
                        int wx = d == 1 ? mx * LADO + LADO - 1 : d == 3 ? mx * LADO : mx * LADO + i;
                        int wz = d == 2 ? mz * LADO + LADO - 1 : d == 0 ? mz * LADO : mz * LADO + i;
                        int ox = wx + DX[d], oz = wz + DZ[d];
                        if (!afuera || c.pc(ox, oz) != 0) continue;
                        // contraventanas abiertas a los lados de la ventana central
                        if (i == LADO / 2 - 1 || i == LADO / 2 + 1) {
                            pon.accept(new int[]{ox, y0 + 2, oz}, "minecraft:spruce_trapdoor[facing=" + DIR[d] + ",half=bottom,open=true,powered=false,waterlogged=false]");
                        }
                        // jabalcón bajo la viga de cada piso alto: el piso parece volar sobre el de abajo
                        if (k > 0 && i > 0 && i < LADO - 1) {
                            pon.accept(new int[]{ox, y0, oz}, "minecraft:spruce_stairs[facing=" + DIR[(d + 2) % 4] + ",half=top,shape=straight,waterlogged=false]");
                        }
                    }
                }
                // farol colgado en el centro de la casilla
                pon.accept(new int[]{mx * LADO + LADO / 2, y0 + 3, mz * LADO + LADO / 2},
                        "minecraft:lantern[hanging=true,waterlogged=false]");
            }
        }

        if (puerta != null) {
            String d = DIR[puerta[2]];
            pon.accept(new int[]{puerta[0], c.base + 1, puerta[1]}, "minecraft:spruce_door[facing=" + d + ",half=lower,hinge=left,open=false,powered=false]");
            pon.accept(new int[]{puerta[0], c.base + 2, puerta[1]}, "minecraft:spruce_door[facing=" + d + ",half=upper,hinge=left,open=false,powered=false]");
            int pd = puerta[2];
            int lx2 = DZ[pd] != 0 ? 1 : 0, lz2 = DX[pd] != 0 ? 1 : 0;
            for (int lado = -1; lado <= 1; lado += 2) {
                int fx = puerta[0] + DX[pd] + lx2 * lado, fz = puerta[1] + DZ[pd] + lz2 * lado;
                if (c.pc(fx, fz) != 0) continue;
                pon.accept(new int[]{fx, c.base + 2, fz}, "minecraft:air");
                pon.accept(new int[]{fx, c.base + 3, fz}, "minecraft:spruce_stairs[facing=" + DIR[(pd + 2) % 4] + ",half=top,shape=straight,waterlogged=false]");
                pon.accept(new int[]{fx, c.base + 2, fz}, "minecraft:lantern[hanging=true,waterlogged=false]");
            }
            // tejadillo sobre la puerta
            int tx = puerta[0] + DX[pd], tz = puerta[1] + DZ[pd];
            if (c.pc(tx, tz) == 0) pon.accept(new int[]{tx, c.base + 3, tz}, "minecraft:spruce_slab[type=bottom,waterlogged=false]");
            int sx = puerta[0] + DX[puerta[2]], sz = puerta[1] + DZ[puerta[2]];
            if (c.pc(sx, sz) == 0) {
                pon.accept(new int[]{sx, c.base, sz}, "minecraft:cobblestone_stairs[facing=" + DIR[(puerta[2] + 2) % 4] + ",half=bottom,shape=straight,waterlogged=false]");
            }
        }
        if (escalera != null) {
            int fTope = c.p(casilla(escalera[0]), casilla(escalera[1]));
            for (int y = c.base + 1; y < c.base + (fTope - 1) * ALTO_PISO + 1; y++) {
                pon.accept(new int[]{escalera[0], y, escalera[1]}, "minecraft:ladder[facing=" + DIR[escalera[2]] + ",waterlogged=false]");
            }
        }

        tejado(c, pon);
        chimenea(c, pon, puerta, escalera);

        for (Map.Entry<String, String> e : pos.entrySet()) {
            String[] p = e.getKey().split(",");
            r.bloques.add(new Bloque(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), e.getValue()));
        }
        return r;
    }

    /** Pasos a lo largo de (dx,dz) hasta salir de la zona con al menos f pisos (1 = columna del borde). */
    private static int paso(Casa c, int x, int z, int dx, int dz, int f) {
        int n = 0;
        while (n < 32 && c.pc(x + dx * (n + 1), z + dz * (n + 1)) >= f) n++;
        return n + 1;
    }

    /**
     * Eje de la cumbrera de una casilla: true = a lo largo de z (los faldones caen hacia este y oeste).
     * Sigue a las casillas vecinas de su altura; en esquinas o casillas sueltas, el lado más largo.
     */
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

    private static void tejado(Casa c, java.util.function.BiConsumer<int[], String> pon) {
        Map<Long, Integer> alto = new LinkedHashMap<>();
        Map<Long, Integer> pisosCol = new LinkedHashMap<>();
        Map<Long, Boolean> ejeZ = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : c.pisos.entrySet()) {
            int mx = cx(e.getKey()), mz = cz(e.getKey()), f = e.getValue();
            boolean enZ = cumbreraEnZ(c, mx, mz, f);
            for (int lx = 0; lx < LADO; lx++) {
                for (int lz = 0; lz < LADO; lz++) {
                    int x = mx * LADO + lx, z = mz * LADO + lz;
                    int d = enZ ? Math.min(paso(c, x, z, -1, 0, f), paso(c, x, z, 1, 0, f))
                                : Math.min(paso(c, x, z, 0, -1, f), paso(c, x, z, 0, 1, f));
                    long k = clave(x, z);
                    alto.put(k, c.base + f * ALTO_PISO + d - 1);
                    pisosCol.put(k, f);
                    ejeZ.put(k, enZ);
                }
            }
        }

        // faldones, cumbrera, desván y hastiales
        for (Map.Entry<Long, Integer> e : alto.entrySet()) {
            long k = e.getKey();
            int x = cx(k), z = cz(k), y = e.getValue(), f = pisosCol.get(k);
            int techo = c.base + f * ALTO_PISO;
            boolean enZ = ejeZ.get(k);
            // ¿esta columna está en una fachada de hastial (extremo de la cumbrera) que da afuera?
            boolean hastial = enZ ? (c.pc(x, z - 1) < f || c.pc(x, z + 1) < f) : (c.pc(x - 1, z) < f || c.pc(x + 1, z) < f);
            boolean borde = enZ ? (c.pc(x - 1, z) < f || c.pc(x + 1, z) < f) : (c.pc(x, z - 1) < f || c.pc(x, z + 1) < f);
            for (int yy = techo; yy < y; yy++) {
                String s = "minecraft:air";
                if (hastial) s = borde ? "minecraft:dark_oak_log[axis=y]" : "minecraft:white_terracotta";
                if (hastial && yy == y - 1 && !borde && y - techo >= 3 && ((enZ ? x : z) % LADO == LADO / 2)) s = "minecraft:glass_pane";
                pon.accept(new int[]{x, yy, z}, s);
            }
            int mejor = -1, mejorAlto = y;
            for (int d = 0; d < 4; d++) {
                long vk = clave(x + DX[d], z + DZ[d]);
                Integer va = alto.get(vk);
                if (va != null && va > mejorAlto && pisosCol.get(vk) == f) { mejorAlto = va; mejor = d; }
            }
            if (mejor < 0) pon.accept(new int[]{x, y, z}, c.tejado.bloque);
            else pon.accept(new int[]{x, y, z}, c.tejado.escalera + "[facing=" + DIR[mejor] + ",half=bottom,shape=straight,waterlogged=false]");
        }

        // alero: un bloque de vuelo alrededor. En los laterales, escalón bajo; en los hastiales, sigue la pendiente.
        Map<Long, String[]> alero = new LinkedHashMap<>();
        for (Map.Entry<Long, Integer> e : alto.entrySet()) {
            long k = e.getKey();
            int x = cx(k), z = cz(k), f = pisosCol.get(k);
            boolean enZ = ejeZ.get(k);
            for (int d = 0; d < 4; d++) {
                int ox = x + DX[d], oz = z + DZ[d];
                if (c.pc(ox, oz) != 0) continue;
                boolean lateral = enZ ? DX[d] != 0 : DZ[d] != 0;
                long ok = clave(ox, oz);
                int y;
                String s;
                if (lateral) {
                    y = c.base + f * ALTO_PISO - 1;
                    s = c.tejado.escalera + "[facing=" + DIR[(d + 2) % 4] + ",half=bottom,shape=straight,waterlogged=false]";
                } else {
                    y = e.getValue();
                    int mejor = -1, mejorAlto = y;
                    for (int dd = 0; dd < 4; dd++) {
                        Integer va = alto.get(clave(x + DX[dd], z + DZ[dd]));
                        if (va != null && va > mejorAlto) { mejorAlto = va; mejor = dd; }
                    }
                    s = mejor < 0 ? c.tejado.bloque
                            : c.tejado.escalera + "[facing=" + DIR[mejor] + ",half=bottom,shape=straight,waterlogged=false]";
                }
                String[] prev = alero.get(ok);
                if (prev == null || Integer.parseInt(prev[0]) < y) alero.put(ok, new String[]{String.valueOf(y), s});
            }
        }
        for (Map.Entry<Long, String[]> e : alero.entrySet()) {
            int x = cx(e.getKey()), z = cz(e.getKey()), y = Integer.parseInt(e.getValue()[0]);
            String s = e.getValue()[1];
            pon.accept(new int[]{x, y, z}, s);
            int i = s.indexOf("facing=");
            if (i < 0) continue;
            String f = s.substring(i + 7, s.indexOf(',', i));
            int d = java.util.Arrays.asList(DIR).indexOf(f);
            // ¿la escalera mira hacia la casa (vuelo lateral) o sube en paralelo (vuelo del hastial)?
            boolean haciaCasa = c.pc(x + DX[d], z + DZ[d]) != 0;
            String bajo = c.tejado.escalera + "[facing=" + (haciaCasa ? f : DIR[(d + 2) % 4]) + ",half=top,shape=straight,waterlogged=false]";
            pon.accept(new int[]{x, y - 1, z}, bajo);
        }
    }

    private static void chimenea(Casa c, java.util.function.BiConsumer<int[], String> pon, int[] puerta, int[] escalera) {
        if (puerta == null) return;
        long lejos = -1;
        double maxD = -1;
        for (long k : c.pisos.keySet()) {
            double dd = Math.hypot(cx(k) * LADO + 2 - puerta[0], cz(k) * LADO + 2 - puerta[1]);
            if (dd > maxD) { maxD = dd; lejos = k; }
        }
        int mx = cx(lejos), mz = cz(lejos), f = c.p(mx, mz);
        int x = mx * LADO + 1, z = mz * LADO + LADO - 2;
        if (escalera != null && escalera[0] == x && escalera[1] == z) x = mx * LADO + LADO - 2;
        int techo = c.base + f * ALTO_PISO;
        int alto = techo + 2 + LADO / 2;
        for (int y = c.base + 1; y <= alto; y++) pon.accept(new int[]{x, y, z}, y < techo ? "minecraft:bricks" : "minecraft:stone_bricks");
        pon.accept(new int[]{x, c.base + 1, z}, "minecraft:furnace[facing=" + DIR[0] + ",lit=false]");
        pon.accept(new int[]{x, alto + 1, z}, "minecraft:campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]");
    }

    /** Puerta en la fachada pedida si es exterior; si no, en otra fachada exterior de esa casilla. */
    private static int[] colocarPuerta(Casa c) {
        if (c.pisos.isEmpty()) return null;
        long m = c.pisos.containsKey(c.casillaPuerta) ? c.casillaPuerta : c.pisos.keySet().iterator().next();
        int mx = cx(m), mz = cz(m);
        for (int i = 0; i < 4; i++) {
            int d = (c.dirPuerta + i) % 4;
            if (c.p(mx + DX[d], mz + DZ[d]) == 0) {
                int x = mx * LADO + LADO / 2 + DX[d] * (LADO / 2);
                int z = mz * LADO + LADO / 2 + DZ[d] * (LADO / 2);
                return new int[]{x, z, d};
            }
        }
        return null;
    }

    /** Escalera de mano pegada a una pared exterior de la casilla de la puerta (si hay más de un piso). */
    private static int[] elegirEscalera(Casa c, int[] puerta) {
        if (puerta == null) return null;
        int mx = casilla(puerta[0]), mz = casilla(puerta[1]);
        if (c.p(mx, mz) < 2) return null;
        for (int d = 0; d < 4; d++) {
            if (d == puerta[2] || c.p(mx + DX[d], mz + DZ[d]) != 0) continue;
            // columna junto a la pared d, un bloque al lado del centro (para no tapar la ventana)
            int ax = mx * LADO + LADO / 2 + DX[d] * (LADO / 2 - 1) + (DZ[d] != 0 ? 1 : 0);
            int az = mz * LADO + LADO / 2 + DZ[d] * (LADO / 2 - 1) + (DX[d] != 0 ? 1 : 0);
            return new int[]{ax, az, (d + 2) % 4};
        }
        return null;
    }

    /** Casillas conectadas (en cruz) a la casilla dada. */
    public static Set<Long> conectadas(Map<Long, Integer> pisos, long inicio) {
        Set<Long> vistas = new HashSet<>();
        if (!pisos.containsKey(inicio)) return vistas;
        java.util.ArrayDeque<Long> cola = new java.util.ArrayDeque<>();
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
