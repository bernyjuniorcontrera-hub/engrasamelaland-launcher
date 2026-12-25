package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Árboles hechos a mano, como los de los constructores: tronco que se inclina un poco, raíces en la base,
 * ramas que se abren hacia arriba y una copa hecha de varios racimos irregulares (no una bola), más alta que baja.
 * Especies: roble, roble grande, abedul, cerezo, sauce llorón, abeto, ciprés y azalea en flor.
 */
public final class Arboles {
    private Arboles() {}

    public enum Especie { ROBLE, ROBLE_GRANDE, ABEDUL, CEREZO, SAUCE, ABETO, CIPRES, AZALEA }

    /** Elige especie: 'grande' para plazas y cruces. */
    public static Especie elegir(boolean grande, Random r) {
        int q = r.nextInt(100);
        if (grande) return q < 40 ? Especie.ROBLE_GRANDE : q < 70 ? Especie.CEREZO : Especie.SAUCE;
        return q < 28 ? Especie.ROBLE : q < 43 ? Especie.ABEDUL : q < 56 ? Especie.CEREZO : q < 70 ? Especie.ABETO : q < 80 ? Especie.CIPRES : q < 92 ? Especie.AZALEA : Especie.SAUCE;
    }

    private static final class Lienzo {
        final Map<Long, Bloque> m = new LinkedHashMap<>();

        static long k(int x, int y, int z) {
            return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0x1FFFFF) << 21) | (z & 0x1FFFFF);
        }

        void madera(int x, int y, int z, String s) {
            m.put(k(x, y, z), new Bloque(x, y, z, s));
        }

        /** Las hojas no tapan la madera. */
        void hoja(int x, int y, int z, String s) {
            m.putIfAbsent(k(x, y, z), new Bloque(x, y, z, s));
        }

        boolean hay(int x, int y, int z) {
            return m.containsKey(k(x, y, z));
        }
    }

    private static String hoja(String nombre) {
        return "minecraft:" + nombre + "[distance=1,persistent=true,waterlogged=false]";
    }

    /** Rama de madera de (x0,y0,z0) a (x1,y1,z1), con el eje según hacia dónde va cada tramo. */
    private static void rama(Lienzo L, String tronco, double x0, double y0, double z0, double x1, double y1, double z1) {
        int pasos = (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0)))) * 2 + 1;
        int px = Integer.MIN_VALUE, py = 0, pz = 0;
        for (int i = 0; i <= pasos; i++) {
            double t = i / (double) pasos;
            int x = (int) Math.round(x0 + (x1 - x0) * t), y = (int) Math.round(y0 + (y1 - y0) * t), z = (int) Math.round(z0 + (z1 - z0) * t);
            if (x == px && y == py && z == pz) continue;
            String eje = px == Integer.MIN_VALUE || y != py ? "y" : x != px ? "x" : "z";
            L.madera(x, y, z, "minecraft:" + tronco + "[axis=" + eje + "]");
            px = x; py = y; pz = z;
        }
    }

    /** Racimo de hojas: elipsoide con borde roto, más plano por abajo (como crecen las hojas de verdad). */
    private static void racimo(Lienzo L, Random r, double cx, double cy, double cz, double rx, double ry, String[] hojas, int[] pesos, double hueco) {
        int ax = (int) Math.ceil(rx), ay = (int) Math.ceil(ry);
        for (int a = -ax; a <= ax; a++) for (int b = -ay; b <= ay; b++) for (int c = -ax; c <= ax; c++) {
            double fy = b < 0 ? ry * 0.65 : ry;
            double d = (a * a) / (rx * rx) + (b * b) / (fy * fy) + (c * c) / (rx * rx);
            if (d > 1.05) continue;
            if (d > 0.62 && r.nextDouble() < hueco) continue;
            int q = r.nextInt(100), i = 0;
            while (i < pesos.length - 1 && q >= pesos[i]) { q -= pesos[i]; i++; }
            L.hoja((int) Math.round(cx) + a, (int) Math.round(cy) + b, (int) Math.round(cz) + c, hoja(hojas[i]));
        }
    }

    private static void raices(Lienzo L, Random r, String madera, int n, int largo) {
        for (int k = 0; k < 4; k++) {
            if (k >= n && r.nextBoolean()) continue;
            int dx = k == 1 ? 1 : k == 3 ? -1 : 0, dz = k == 0 ? -1 : k == 2 ? 1 : 0;
            int l = 1 + r.nextInt(largo);
            for (int i = 1; i <= l; i++) L.madera(dx * i, i == l ? -1 : 0, dz * i, "minecraft:" + madera + "[axis=" + (dx != 0 ? "x" : "z") + "]");
            if (r.nextBoolean()) L.madera(dx + dz, 0, dz + dx, "minecraft:" + madera.replace("_log", "_wood").replace("_wood_wood", "_wood") + "[axis=y]");
        }
    }

    /** Bloques del árbol con el pie del tronco en (x, y, z). */
    public static List<Bloque> generar(Especie e, int x, int y, int z, long semilla) {
        Random r = new Random(semilla * 31 + e.ordinal());
        Lienzo L = new Lienzo();
        switch (e) {
            case ROBLE, ROBLE_GRANDE, AZALEA -> {
                boolean grande = e == Especie.ROBLE_GRANDE;
                String tronco = e == Especie.AZALEA ? "oak_log" : (r.nextInt(4) == 0 ? "dark_oak_log" : "oak_log");
                String[] hojas = e == Especie.AZALEA ? new String[]{"flowering_azalea_leaves", "azalea_leaves", "oak_leaves"} : new String[]{"oak_leaves", "azalea_leaves", "flowering_azalea_leaves"};
                int[] pesos = e == Especie.AZALEA ? new int[]{55, 35, 10} : new int[]{82, 14, 4};
                int alto = grande ? 8 + r.nextInt(3) : 5 + r.nextInt(2);
                // tronco algo inclinado
                double lx = (r.nextDouble() - 0.5) * (grande ? 2 : 1.2), lz = (r.nextDouble() - 0.5) * (grande ? 2 : 1.2);
                rama(L, tronco, 0, 0, 0, lx, alto, lz);
                if (grande) {
                    // base más gruesa
                    for (int[] o : new int[][]{{1, 0}, {0, 1}, {1, 1}}) for (int dy = 0; dy < 3 + r.nextInt(2); dy++) L.madera(o[0], dy, o[1], "minecraft:" + tronco + "[axis=y]");
                    raices(L, r, tronco, 4, 3);
                } else raices(L, r, tronco, 2, 1);
                int ramas = grande ? 4 + r.nextInt(2) : 2 + r.nextInt(2);
                double ang0 = r.nextDouble() * Math.PI * 2;
                for (int i = 0; i < ramas; i++) {
                    double ang = ang0 + i * Math.PI * 2 / ramas + (r.nextDouble() - 0.5) * 0.7;
                    double h0 = alto * (0.5 + r.nextDouble() * 0.3);
                    double largo = grande ? 3.5 + r.nextDouble() * 2 : 2 + r.nextDouble();
                    double bx = lx * h0 / alto, bz = lz * h0 / alto;
                    double ex = bx + Math.cos(ang) * largo, ez = bz + Math.sin(ang) * largo, ey = h0 + (grande ? 2 + r.nextDouble() * 2 : 1.5);
                    rama(L, tronco, bx, h0, bz, ex, ey, ez);
                    racimo(L, r, ex, ey + 0.5, ez, grande ? 2.6 + r.nextDouble() * 0.8 : 2.0 + r.nextDouble() * 0.5, grande ? 2.0 : 1.6, hojas, pesos, 0.35);
                    // ramitas de valla que asoman bajo la copa
                    if (grande && r.nextBoolean()) L.madera((int) Math.round(ex + Math.cos(ang)), (int) Math.round(ey) - 1, (int) Math.round(ez + Math.sin(ang)), "minecraft:oak_fence");
                }
                racimo(L, r, lx, alto + 1, lz, grande ? 3.4 : 2.4, grande ? 2.3 : 1.8, hojas, pesos, 0.3);
                if (grande) racimo(L, r, lx + (r.nextDouble() - 0.5) * 3, alto - 1, lz + (r.nextDouble() - 0.5) * 3, 3.0, 1.8, hojas, pesos, 0.4);
            }
            case ABEDUL -> {
                int alto = 7 + r.nextInt(4);
                rama(L, "birch_log", 0, 0, 0, 0, alto, 0);
                raices(L, r, "birch_log", 1, 1);
                // racimos ligeros alrededor del tronco, alternando lados
                for (int i = 0; i < 4; i++) {
                    double h = alto * 0.45 + i * alto * 0.15;
                    double ang = i * 2.2 + r.nextDouble();
                    double ox = Math.cos(ang) * 1.2, oz = Math.sin(ang) * 1.2;
                    if (i < 3) rama(L, "birch_log", 0, h - 1, 0, ox, h, oz);
                    racimo(L, r, ox, h + 0.5, oz, 1.6 + r.nextDouble() * 0.6, 1.4, new String[]{"birch_leaves"}, new int[]{100}, 0.45);
                }
                racimo(L, r, 0, alto + 0.5, 0, 1.6, 1.6, new String[]{"birch_leaves"}, new int[]{100}, 0.3);
            }
            case CEREZO -> {
                int alto = 4 + r.nextInt(2);
                rama(L, "cherry_log", 0, 0, 0, 0, alto, 0);
                raices(L, r, "cherry_log", 3, 2);
                int ramas = 3 + r.nextInt(2);
                double ang0 = r.nextDouble() * Math.PI * 2;
                for (int i = 0; i < ramas; i++) {
                    double ang = ang0 + i * Math.PI * 2 / ramas + (r.nextDouble() - 0.5) * 0.5;
                    double largo = 3.5 + r.nextDouble() * 1.5;
                    double ex = Math.cos(ang) * largo, ez = Math.sin(ang) * largo, ey = alto + 1 + r.nextDouble() * 1.5;
                    rama(L, "cherry_log", 0, alto - 1, 0, ex, ey, ez);
                    // copa en paraguas: racimos anchos y planos
                    racimo(L, r, ex, ey + 0.8, ez, 2.8 + r.nextDouble() * 0.6, 1.5, new String[]{"cherry_leaves"}, new int[]{100}, 0.3);
                }
                racimo(L, r, 0, alto + 2, 0, 2.5, 1.4, new String[]{"cherry_leaves"}, new int[]{100}, 0.3);
                for (int k = 0; k < 16; k++) {
                    int a = r.nextInt(11) - 5, b = r.nextInt(11) - 5;
                    if (Math.abs(a) + Math.abs(b) > 1 && !L.hay(a, 0, b)) L.hoja(a, 0, b, "minecraft:pink_petals[facing=" + GeneradorCasas.DIR[r.nextInt(4)] + ",flower_amount=" + (1 + r.nextInt(4)) + "]");
                }
            }
            case SAUCE -> {
                int alto = 5 + r.nextInt(2);
                rama(L, "oak_log", 0, 0, 0, 0, alto, 0);
                raices(L, r, "oak_log", 4, 2);
                String[] hojas = {"azalea_leaves", "oak_leaves"};
                int[] pesos = {60, 40};
                for (int i = 0; i < 4; i++) {
                    double ang = i * Math.PI / 2 + r.nextDouble() * 0.6;
                    rama(L, "oak_log", 0, alto - 2, 0, Math.cos(ang) * 2.5, alto + 0.5, Math.sin(ang) * 2.5);
                }
                racimo(L, r, 0, alto + 1.2, 0, 3.4, 1.5, hojas, pesos, 0.35);
                // cortina en mechones que cuelgan del borde de la copa, de largos distintos y con huecos
                for (int k = 0; k < 22; k++) {
                    double ang = r.nextDouble() * Math.PI * 2, d = 2.6 + r.nextDouble() * 1.2;
                    int a = (int) Math.round(Math.cos(ang) * d), b = (int) Math.round(Math.sin(ang) * d);
                    int largo = 2 + r.nextInt(Math.max(1, alto - 2));
                    for (int dy = 0; dy < largo; dy++) L.hoja(a, alto + 1 - dy, b, hoja(hojas[r.nextInt(2)]));
                    if (r.nextBoolean()) L.hoja(a, alto + 1 - largo, b, "minecraft:vine[east=false,north=false,south=false,up=true,west=false]");
                }
            }
            case ABETO -> {
                int alto = 9 + r.nextInt(4);
                rama(L, "spruce_log", 0, 0, 0, 0, alto - 1, 0);
                raices(L, r, "spruce_log", 3, 1);
                // pisos de ramas que se van achicando, alternando anchos
                for (int dy = 2; dy <= alto + 1; dy++) {
                    double t = (dy - 2) / (double) (alto - 1);
                    double rad = (1 - t) * 3.6 + 0.3 + ((dy % 2 == 0) ? 0.7 : -0.2);
                    for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) {
                        double d = Math.sqrt(a * a + b * b);
                        if (d > rad || (a == 0 && b == 0 && dy < alto)) continue;
                        if (d > rad - 0.8 && r.nextInt(100) < 30) continue;
                        L.hoja(a, dy, b, hoja("spruce_leaves"));
                    }
                }
                L.hoja(0, alto + 2, 0, hoja("spruce_leaves"));
            }
            case CIPRES -> {
                int alto = 8 + r.nextInt(4);
                rama(L, "spruce_log", 0, 0, 0, 0, alto - 2, 0);
                for (int dy = 1; dy <= alto; dy++) {
                    double rad = dy < 2 ? 0.5 : dy > alto - 2 ? 0.6 : 1.3 + (dy > alto * 0.3 && dy < alto * 0.7 ? 0.4 : 0);
                    for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                        if (Math.sqrt(a * a + b * b) > rad) continue;
                        if (Math.abs(a) + Math.abs(b) == 2 && r.nextInt(100) < 40) continue;
                        L.hoja(a, dy, b, hoja(r.nextInt(5) == 0 ? "dark_oak_leaves" : "spruce_leaves"));
                    }
                }
                L.hoja(0, alto + 1, 0, hoja("spruce_leaves"));
            }
        }
        List<Bloque> out = new ArrayList<>(L.m.size());
        for (Bloque b : L.m.values()) out.add(new Bloque(x + b.x(), y + b.y(), z + b.z(), b.estado()));
        return out;
    }
}
