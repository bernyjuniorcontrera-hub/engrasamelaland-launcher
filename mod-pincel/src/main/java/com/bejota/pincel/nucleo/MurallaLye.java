package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Muralla de piezas reales (Lyeris, "Free City Walls"): lados rectos con la puerta de la referencia en medio
 * de cada lado (las calles llegan en recto), una torre alta en cada esquina sobre la propia muralla, torres
 * pequeñas a lo largo y una escalera recta por dentro junto a cada puerta para subir al camino de ronda.
 *
 * Las piezas se colocan tal cual, a una sola altura (el terreno bajo la muralla se allana antes), así el
 * camino de ronda es continuo alrededor de todo el pueblo.
 *
 * Rectángulo: (x0, z0)-(x1, z1) son los ejes de la muralla (donde se cruzan los ejes de dos lados está el
 * centro de la torre de esquina). Las puertas van centradas en x=cx (lados norte y sur) y z=cz (este y oeste).
 */
public final class MurallaLye {
    private MurallaLye() {}

    /** Lo que ocupa una torre de esquina a lo largo de cada lado, desde el cruce de ejes (torre 13 + transición 9). */
    public static final int ESQUINA = 16;
    /** Media puerta (la pieza mide 39 a lo largo; el paso está en el medio). */
    public static final int MEDIA_PUERTA = 19;
    /** Altura del camino de ronda sobre la base (losas de abajo a y=10). */
    public static final int RONDA = 10;

    public record Resultado(List<Bloque> bloques, int puertas, int torresAltas, int torresPequenas) {}

    /** Hueco libre entre esquina y puerta: 0 o al menos 3 y distinto de 4 (se rellena con piezas de 3, 5, 7, 9 y 11). */
    static boolean valido(int n) { return n == 0 || (n >= 3 && n != 4); }

    /** Ajusta el rectángulo hacia fuera para que entre esquina y puerta quepan piezas enteras. Devuelve {x0, z0, x1, z1}. */
    public static int[] ajustar(int x0, int z0, int x1, int z1, int cx, int cz) {
        int min = ESQUINA + MEDIA_PUERTA + 3;
        x0 = Math.min(x0, cx - min); x1 = Math.max(x1, cx + min);
        z0 = Math.min(z0, cz - min); z1 = Math.max(z1, cz + min);
        while (!valido(cx - MEDIA_PUERTA - (x0 + ESQUINA))) x0--;
        while (!valido((x1 - ESQUINA) - (cx + MEDIA_PUERTA))) x1++;
        while (!valido(cz - MEDIA_PUERTA - (z0 + ESQUINA))) z0--;
        while (!valido((z1 - ESQUINA) - (cz + MEDIA_PUERTA))) z1++;
        return new int[]{x0, z0, x1, z1};
    }

    /** Piezas (largos) para un hueco de n bloques: muro, muro, torre pequeña... y lo que sobre en muros más cortos. */
    static List<Integer> relleno(int n) {
        List<Integer> l = new ArrayList<>();
        int r = n;
        while (r >= 31 + 5) { l.add(11); l.add(11); l.add(-9); r -= 31; } // -9: torre pequeña (9 de largo)
        while (r > 14) { int t = (r - 11 == 1 || r - 11 == 2 || r - 11 == 4) ? 9 : 11; l.add(t); r -= t; }
        int[][] tabla = {{}, null, null, {3}, null, {5}, {3, 3}, {7}, {3, 5}, {9}, {5, 5}, {11}, {5, 7}, {3, 3, 7}, {7, 7}};
        int[] fin = tabla[r];
        if (fin == null) throw new IllegalArgumentException("hueco imposible " + n);
        for (int v : fin) l.add(v);
        return l;
    }

    private static String muro(int largo) {
        return switch (largo) { case 3 -> "lye-muro-1"; case 5 -> "lye-muro-2"; case 7 -> "lye-muro-3"; case 9 -> "lye-muro-4"; default -> "lye-muro-5"; };
    }

    /** Un lado: eje fijo 'e' (x en oeste/este, z en norte/sur), de 'a' a 'b' a lo largo; lado 0 oeste, 1 norte, 2 este, 3 sur. */
    private static final class Lado {
        final int lado, e, a, b, centro;
        Lado(int lado, int e, int a, int b, int centro) { this.lado = lado; this.e = e; this.a = a; this.b = b; this.centro = centro; }
        /** Giro de las piezas: el x local +x de cada pieza mira hacia dentro del pueblo. */
        int giro() { return switch (lado) { case 0 -> 0; case 1 -> 1; case 2 -> 2; default -> 3; }; }
        boolean aLoLargoDeZ() { return lado == 0 || lado == 2; }
        /** Del sistema del lado (u hacia dentro desde el eje, t a lo largo) al mundo {x, z}. */
        int[] mundo(int u, int t) {
            return switch (lado) {
                case 0 -> new int[]{e + u, t};
                case 2 -> new int[]{e - u, t};
                case 1 -> new int[]{t, e + u};
                default -> new int[]{t, e - u};
            };
        }
        /** Sentido de subida de la escalera (hacia -t), como 'facing'. */
        String subida() { return aLoLargoDeZ() ? "north" : "west"; }
    }

    public static Resultado generar(int x0, int z0, int x1, int z1, int cx, int cz, int y) {
        Map<Long, Bloque> out = new LinkedHashMap<>();
        int pequenas = 0;
        Lado[] lados = {new Lado(0, x0, z0, z1, cz), new Lado(1, z0, x0, x1, cx), new Lado(2, x1, z0, z1, cz), new Lado(3, z1, x0, x1, cx)};
        for (Lado L : lados) {
            int ini = L.a + ESQUINA, fin = L.b - ESQUINA; // tramo libre [ini, fin]
            int p0 = L.centro - MEDIA_PUERTA, p1 = L.centro + MEDIA_PUERTA;
            // antes de la puerta: de la esquina hacia la puerta, con el patrón empezando junto a la puerta
            List<Integer> antes = relleno(p0 - ini);
            java.util.Collections.reverse(antes);
            int t = ini;
            for (int v : antes) { pequenas += pieza(out, L, v, t, y); t += Math.abs(v); }
            pieza(out, L, 39, p0, y);
            t = p1 + 1;
            for (int v : relleno(fin - p1)) { pequenas += pieza(out, L, v, t, y); t += Math.abs(v); }
            escalera(out, L, p1, y);
        }
        // torres altas en las cuatro esquinas: SO (giro 0), NO (1), NE (2), SE (3)
        int[][] esq = {{x0, z1}, {x0, z0}, {x1, z0}, {x1, z1}};
        for (int g = 0; g < 4; g++) esquina(out, esq[g][0], esq[g][1], y, g);
        return new Resultado(new ArrayList<>(out.values()), 4, 4, pequenas);
    }

    /** Pone una pieza de largo |v| (v negativo = torre pequeña, 39 = puerta) desde t. Devuelve 1 si es torre pequeña. */
    private static int pieza(Map<Long, Bloque> out, Lado L, int v, int t, int y) {
        String slug = v == 39 ? "lye-puerta" : v < 0 ? "lye-torre-pequena" : muro(v);
        Plantillas.Plantilla p = Plantillas.de(slug);
        if (p == null) return 0;
        int c = p.ancho / 2; // eje de la pieza (6 en las de 13, 8 en las de 17)
        int bx, bz;
        if (L.aLoLargoDeZ()) { bx = L.e - c; bz = t; } else { bx = t; bz = L.e - c; }
        for (Bloque b : Plantillas.generar(p, bx, y, bz, L.giro())) poner(out, b);
        return v < 0 ? 1 : 0;
    }

    /**
     * Escalera recta por dentro, justo después de la puerta: 3 de ancho, 10 peldaños bajando en dirección contraria a
     * la puerta, un rellano arriba pegado al muro y la pared de dentro del camino de ronda abierta en ese tramo.
     */
    private static void escalera(Map<Long, Bloque> out, Lado L, int p1, int y) {
        String piedra = "minecraft:stone_bricks";
        String peldano = "minecraft:stone_brick_stairs[facing=" + L.subida() + ",half=bottom,shape=straight,waterlogged=false]";
        // rellano (3 de largo) a la altura del camino de ronda, del muro hasta la escalera
        for (int t = p1 + 1; t <= p1 + 3; t++) {
            for (int u = 3; u <= 9; u++) {
                for (int yy = RONDA; yy <= RONDA + 2; yy++) quitar(out, L, u, t, y + yy);
                if (u >= 4) {
                    int[] w = L.mundo(u, t);
                    for (int yy = 0; yy < RONDA; yy++) poner(out, new Bloque(w[0], y + yy, w[1], yy == RONDA - 1 ? piedra : piedraVieja(w[0], y + yy, w[1])));
                }
            }
        }
        // peldaños: el más alto pegado al rellano
        for (int h = RONDA - 1; h >= 0; h--) {
            int t = p1 + 4 + (RONDA - 1 - h);
            for (int u = 7; u <= 9; u++) {
                int[] w = L.mundo(u, t);
                for (int yy = 0; yy < h; yy++) poner(out, new Bloque(w[0], y + yy, w[1], piedraVieja(w[0], y + yy, w[1])));
                poner(out, new Bloque(w[0], y + h, w[1], peldano));
                for (int yy = h + 1; yy <= h + 3; yy++) quitar(out, L, u, t, y + yy);
            }
        }
    }

    /** Piedra gastada como la de la muralla: ladrillo de piedra con algo de adoquín, musgo y grietas. */
    private static String piedraVieja(int x, int y, int z) {
        int h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791);
        return switch (Math.floorMod(h, 10)) {
            case 0, 1 -> "minecraft:cobblestone";
            case 2 -> "minecraft:mossy_stone_bricks";
            case 3 -> "minecraft:cracked_stone_bricks";
            case 4 -> "minecraft:andesite";
            default -> "minecraft:stone_bricks";
        };
    }

    private static void quitar(Map<Long, Bloque> out, Lado L, int u, int t, int yy) {
        int[] w = L.mundo(u, t);
        poner(out, new Bloque(w[0], yy, w[1], "minecraft:air"));
    }

    // ---- torre alta de esquina ----

    private static Map<Long, String> torre;

    private static synchronized Map<Long, String> torre() {
        if (torre == null) {
            Map<Long, String> m = new HashMap<>();
            Plantillas.Plantilla p = Plantillas.de("lye-torre-alta");
            if (p != null) for (Bloque b : Plantillas.generar(p, 0, 0, 0, 0)) m.put(clave(b.x(), b.y(), b.z()), b.estado());
            torre = m;
        }
        return torre;
    }

    /**
     * La torre alta de la referencia está pensada para un muro recto (abierta delante y detrás). En la esquina se
     * compone: la torre con su tramo de muro hacia un lado, la misma torre girada para el otro lado (su tramo de
     * muro y su cara abierta), y por fuera las caras cerradas, así no queda ningún hueco al vacío.
     * En el sistema de la torre (giro 0): un brazo hacia -z (norte) y otro hacia +x (este); es la esquina suroeste.
     */
    private static void esquina(Map<Long, Bloque> out, int jx, int jz, int y, int giro) {
        Map<Long, String> T = torre();
        if (T.isEmpty()) return;
        for (int dx = -8; dx <= 15; dx++) for (int dz = -15; dz <= 8; dz++) for (int yy = 0; yy < 42; yy++) {
            boolean caja = Math.abs(dx) <= 6 && Math.abs(dz) <= 6;
            boolean girada; // usar la torre girada (T'(dx,dz) = T(-dz, dx))
            if (dx >= 7) girada = true;
            else if (dz >= 7) { if (dx < -6 || dx > 6) continue; girada = true; }
            else if (dz < -15 || dx < -8) continue;
            else girada = caja && yy <= 14 && (dz >= 5 || dx >= 5);
            String s;
            if (girada) {
                int tx = 8 - dz, tz = 15 + dx;
                if (tx < 0 || tx > 16 || tz < 0 || tz > 30) continue;
                s = T.get(clave(tx, yy, tz));
                if (s != null) s = Plantillas.girarEstado(s, 3);
            } else {
                s = T.get(clave(8 + dx, yy, 15 + dz));
            }
            if (s == null) continue;
            int rx = dx, rz = dz;
            for (int k = 0; k < giro; k++) { int q = rx; rx = -rz; rz = q; } // giro a la derecha (como las plantillas)
            poner(out, new Bloque(jx + rx, y + yy, jz + rz, Plantillas.girarEstado(s, giro)));
        }
    }

    private static long clave(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF); }

    private static void poner(Map<Long, Bloque> out, Bloque b) {
        long k = clave(b.x(), b.y(), b.z());
        out.remove(k); // lo último manda (y conserva el orden de colocación)
        out.put(k, b);
    }
}
