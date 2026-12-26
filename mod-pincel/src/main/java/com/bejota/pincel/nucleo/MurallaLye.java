package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Muralla de piezas reales (Lyeris, "Free City Walls") con contorno redondeado: cuatro lados rectos (norte, sur, este
 * y oeste) con la puerta de la referencia en medio de cada uno, para que las calles lleguen en recto, y las cuatro
 * esquinas cortadas en escalones (piezas de esquina de la referencia) que siguen la forma del pueblo. En el medio de
 * cada esquina va una torre alta sobre la muralla; torres pequeñas a lo largo y una escalera recta por dentro junto a
 * cada puerta para subir al camino de ronda.
 *
 * Las piezas se colocan tal cual, a una sola altura (el terreno bajo la muralla se allana antes), así el camino de
 * ronda es continuo alrededor de todo el pueblo.
 */
public final class MurallaLye {
    private MurallaLye() {}

    /** Lo que ocupa a lo largo de cada lado una torre alta de esquina, desde el cruce de ejes (torre 13 + transición 9). */
    public static final int ESQUINA = 16;
    /** Lo mismo para la pieza de esquina normal de la referencia (lyewallcorner2). */
    public static final int ESQUINA_P = 10;
    /** Media puerta (la pieza mide 39 a lo largo; el paso está en el medio). */
    public static final int MEDIA_PUERTA = 19;
    /** Altura del camino de ronda sobre la base (losas de abajo a y=10). */
    public static final int RONDA = 10;
    /** Hueco mínimo entre una puerta y la esquina más cercana (cabe la escalera de dentro). */
    static final int HUECO_PUERTA = MEDIA_PUERTA + 22 + ESQUINA;

    public record Resultado(List<Bloque> bloques, int puertas, int torresAltas, int torresPequenas) {}

    /**
     * El trazado: vértices del contorno (en el sentido de las agujas del reloj, cerrado: el último repite el primero),
     * cuáles llevan torre alta, y el octógono que lo envuelve (para la zona protegida).
     */
    public record Trazado(List<int[]> vertices, List<Boolean> alta, List<int[]> octogono) {
        public int[] caja() {
            int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (int[] v : vertices) { x0 = Math.min(x0, v[0]); z0 = Math.min(z0, v[1]); x1 = Math.max(x1, v[0]); z1 = Math.max(z1, v[1]); }
            return new int[]{x0, z0, x1, z1};
        }
        /** Distancia de (x, z) a la línea de la muralla. */
        public double distancia(int x, int z) {
            double m = Double.MAX_VALUE;
            for (int i = 0; i + 1 < vertices.size(); i++) {
                int[] a = vertices.get(i), b = vertices.get(i + 1);
                double cx = Math.max(Math.min(a[0], b[0]), Math.min(Math.max(a[0], b[0]), x));
                double cz = Math.max(Math.min(a[1], b[1]), Math.min(Math.max(a[1], b[1]), z));
                m = Math.min(m, Math.hypot(x - cx, z - cz));
            }
            return m;
        }
    }

    /** Piezas (largos) para un hueco de n bloques (0, 3 o más de 4): muro, muro, torre pequeña... y lo que sobre. */
    static List<Integer> relleno(int n) {
        List<Integer> l = new ArrayList<>();
        int r = n;
        while (r >= 31 + 5) { l.add(11); l.add(11); l.add(-9); r -= 31; } // -9: torre pequeña (9 de largo)
        while (r > 14) { int t = (r - 11 == 1 || r - 11 == 2 || r - 11 == 4) ? 9 : 11; l.add(t); r -= t; }
        int[][] tabla = {{}, null, null, {3}, null, {5}, {3, 3}, {7}, {3, 5}, {9}, {5, 5}, {11}, {5, 7}, {3, 3, 7}, {7, 7}};
        int[] fin = r >= 0 && r < tabla.length ? tabla[r] : null;
        if (fin == null) return l; // hueco imposible (1, 2 o 4): se deja (no debería pasar, los tramos miden 5 o más)
        for (int v : fin) l.add(v);
        return l;
    }

    private static String muro(int largo) {
        return switch (largo) { case 3 -> "lye-muro-1"; case 5 -> "lye-muro-2"; case 7 -> "lye-muro-3"; case 9 -> "lye-muro-4"; default -> "lye-muro-5"; };
    }

    /** Lado de la cuadrícula del trazado: cada tramo entre dos esquinas mide al menos esto. */
    static final int CELDA = 34;

    /**
     * Traza la muralla siguiendo la forma irregular del pueblo: se cubre el anillo (y las construcciones con holgura)
     * con casillas de 34 y el borde de esa mancha es la muralla, toda en tramos rectos con esquinas en ángulo recto.
     * Donde salen las cuatro calles en cruz el borde se endereza (4 casillas seguidas) para que la puerta quede en un
     * tramo recto y la calle llegue derecha. Las torres altas van en las cuatro esquinas más salientes (NO, NE, SE, SO).
     * 'cajas' son las huellas {x0, z0, x1, z1} de las construcciones.
     */
    public static Trazado trazar(List<int[]> anillo, int cx, int cz, List<int[]> cajas) {
        int R = 2;
        for (int[] p : anillo) R = Math.max(R, (int) Math.ceil(Math.max(Math.abs(p[0] - cx), Math.abs(p[1] - cz)) / (double) CELDA) + 2);
        for (int[] c : cajas) R = Math.max(R, (int) Math.ceil(Math.max(Math.max(Math.abs(c[0] - cx), Math.abs(c[2] - cx)), Math.max(Math.abs(c[1] - cz), Math.abs(c[3] - cz))) / (double) CELDA) + 3);
        int n = 2 * R; // casillas i, j en [-R, R): x de cx + CELDA*i a cx + CELDA*(i+1)
        boolean[][] dentro = new boolean[n][n];
        for (int i = -R; i < R; i++) for (int j = -R; j < R; j++) {
            int x0 = cx + CELDA * i, z0 = cz + CELDA * j, x1 = x0 + CELDA, z1 = z0 + CELDA;
            boolean d = false;
            int[][] pts = {{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}, {(x0 + x1) / 2, (z0 + z1) / 2}};
            for (int[] q : pts) if (enPoligono(anillo, q[0], q[1])) { d = true; break; }
            if (!d) for (int[] c : cajas) // a menos de 14 de una construcción: dentro (la muralla queda lejos)
                if (c[0] - 14 < x1 && c[2] + 14 > x0 && c[1] - 14 < z1 && c[3] + 14 > z0) { d = true; break; }
            dentro[i + R][j + R] = d;
        }
        dentro[R][R] = dentro[R - 1][R] = dentro[R][R - 1] = dentro[R - 1][R - 1] = true;
        // cada calle en cruz: 4 casillas seguidas hasta el borde, todas igual de largas (tramo recto para la puerta)
        for (int eje = 0; eje < 4; eje++) {
            int max = 1;
            for (int b = -3; b <= 2; b++) for (int k = 0; k < R; k++) if (celda(dentro, R, eje, b, k)) max = Math.max(max, k + 1);
            for (int b = -2; b <= 1; b++) for (int k = 0; k < max; k++) poner(dentro, R, eje, b, k);
            for (int b : new int[]{-3, 2}) for (int k = max; k < R; k++) quitar(dentro, R, eje, b, k);
        }
        rellenarHuecos(dentro);
        // sin esquinas que se toquen solo en diagonal (la muralla se cruzaría)
        for (boolean cambio = true; cambio; ) {
            cambio = false;
            for (int i = 0; i + 1 < n; i++) for (int j = 0; j + 1 < n; j++) {
                boolean a = dentro[i][j], b = dentro[i + 1][j], c = dentro[i][j + 1], d = dentro[i + 1][j + 1];
                if ((a && d && !b && !c) || (b && c && !a && !d)) { dentro[i][j] = dentro[i + 1][j] = dentro[i][j + 1] = dentro[i + 1][j + 1] = true; cambio = true; }
            }
            if (cambio) rellenarHuecos(dentro);
        }
        soloCentro(dentro, R);
        List<int[]> v = contorno(dentro, R, cx, cz);
        // torres altas: la esquina saliente más lejana en cada diagonal
        List<Boolean> alta = new ArrayList<>();
        for (int i = 0; i < v.size(); i++) alta.add(false);
        int[][] sg = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        int m = v.size() - 1;
        for (int[] g : sg) {
            int mejor = -1; long mv = Long.MIN_VALUE;
            for (int i = 0; i < m; i++) {
                int[] p = v.get(i), prev = v.get(i == 0 ? m - 1 : i - 1), next = v.get(i + 1);
                if (!saliente(prev, p, next)) continue;
                long val = (long) g[0] * (p[0] - cx) + (long) g[1] * (p[1] - cz);
                if (val > mv) { mv = val; mejor = i; }
            }
            if (mejor >= 0) alta.set(mejor, true);
        }
        alta.set(m, alta.get(0));
        // zona protegida: el contorno ensanchado 12 hacia fuera
        List<int[]> zona = new ArrayList<>();
        for (int i = 0; i < m; i++) {
            int[] p = v.get(i), prev = v.get(i == 0 ? m - 1 : i - 1), next = v.get(i + 1);
            int[] d1 = dir(prev, p), d2 = dir(p, next);
            // fuera = a la izquierda al ir en el sentido de las agujas del reloj: (dz, -dx)
            zona.add(new int[]{p[0] + 12 * (d1[1] + d2[1]), p[1] + 12 * (-d1[0] - d2[0])});
        }
        zona.add(zona.get(0));
        return new Trazado(v, alta, zona);
    }

    /** Casilla del brazo 'eje' (0 este, 1 sur, 2 oeste, 3 norte): b de través (-2..1 es la franja de la calle), k hacia fuera. */
    private static int[] casilla(int R, int eje, int b, int k) {
        return switch (eje) { case 0 -> new int[]{R + k, R + b}; case 1 -> new int[]{R + b, R + k}; case 2 -> new int[]{R - 1 - k, R + b}; default -> new int[]{R + b, R - 1 - k}; };
    }
    private static boolean celda(boolean[][] d, int R, int eje, int b, int k) { int[] c = casilla(R, eje, b, k); return c[0] >= 0 && c[1] >= 0 && c[0] < d.length && c[1] < d.length && d[c[0]][c[1]]; }
    private static void poner(boolean[][] d, int R, int eje, int b, int k) { int[] c = casilla(R, eje, b, k); if (c[0] >= 0 && c[1] >= 0 && c[0] < d.length && c[1] < d.length) d[c[0]][c[1]] = true; }
    private static void quitar(boolean[][] d, int R, int eje, int b, int k) { int[] c = casilla(R, eje, b, k); if (c[0] >= 0 && c[1] >= 0 && c[0] < d.length && c[1] < d.length) d[c[0]][c[1]] = false; }

    /** Lo que no se alcanza desde fuera queda dentro (sin huecos en medio del pueblo). */
    private static void rellenarHuecos(boolean[][] d) {
        int n = d.length;
        boolean[][] fuera = new boolean[n + 2][n + 2];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{0, 0}); fuera[0][0] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] dd : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = c[0] + dd[0], b = c[1] + dd[1];
                if (a < 0 || b < 0 || a > n + 1 || b > n + 1 || fuera[a][b]) continue;
                if (a >= 1 && b >= 1 && a <= n && b <= n && d[a - 1][b - 1]) continue;
                fuera[a][b] = true; q.add(new int[]{a, b});
            }
        }
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) if (!fuera[i + 1][j + 1]) d[i][j] = true;
        // y solo la mancha que contiene el centro (sueltas fuera no)
    }

    /** Solo la mancha que contiene el centro. */
    private static void soloCentro(boolean[][] d, int R) {
        int n = d.length;
        boolean[][] vis = new boolean[n][n];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{R, R}); vis[R][R] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] dd : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = c[0] + dd[0], b = c[1] + dd[1];
                if (a < 0 || b < 0 || a >= n || b >= n || vis[a][b] || !d[a][b]) continue;
                vis[a][b] = true; q.add(new int[]{a, b});
            }
        }
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) d[i][j] = vis[i][j];
    }

    /** El borde de la mancha, en el sentido de las agujas del reloj, con los tramos rectos unidos. Cerrado. */
    private static List<int[]> contorno(boolean[][] d, int R, int cx, int cz) {
        int n = d.length;
        // aristas con el dentro a la derecha (sentido de las agujas del reloj en pantalla: x derecha, z abajo)
        Map<Long, int[]> sale = new HashMap<>();
        java.util.function.BiFunction<Integer, Integer, Boolean> in = (i, j) -> i >= 0 && j >= 0 && i < n && j < n && d[i][j];
        int[] primero = null;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            if (!d[i][j]) continue;
            // esquinas de la casilla en coordenadas de rejilla (i, j)
            if (!in.apply(i, j - 1)) { sale.put(k2(i, j), new int[]{i + 1, j}); if (primero == null) primero = new int[]{i, j}; } // arriba: hacia el este
            if (!in.apply(i + 1, j)) sale.put(k2(i + 1, j), new int[]{i + 1, j + 1});   // derecha: hacia el sur
            if (!in.apply(i, j + 1)) sale.put(k2(i + 1, j + 1), new int[]{i, j + 1});   // abajo: hacia el oeste
            if (!in.apply(i - 1, j)) sale.put(k2(i, j + 1), new int[]{i, j});           // izquierda: hacia el norte
        }
        List<int[]> pts = new ArrayList<>();
        int[] p = primero;
        for (int guard = 0; guard < 100000; guard++) {
            pts.add(p);
            p = sale.get(k2(p[0], p[1]));
            if (p == null || (p[0] == primero[0] && p[1] == primero[1])) break;
        }
        // quitar los puntos en medio de un tramo recto
        List<int[]> v = new ArrayList<>();
        int m = pts.size();
        for (int i = 0; i < m; i++) {
            int[] a = pts.get((i + m - 1) % m), b = pts.get(i), c = pts.get((i + 1) % m);
            boolean recto = (a[0] == b[0] && b[0] == c[0]) || (a[1] == b[1] && b[1] == c[1]);
            if (!recto) v.add(new int[]{cx + CELDA * (b[0] - R), cz + CELDA * (b[1] - R)});
        }
        v.add(v.get(0));
        return v;
    }

    private static long k2(int a, int b) { return ((long) a << 32) ^ (b & 0xFFFFFFFFL); }

    /** Esquina saliente (convexa): al ir en el sentido de las agujas del reloj se gira a la derecha. */
    private static boolean saliente(int[] a, int[] b, int[] c) {
        long cr = (long) (b[0] - a[0]) * (c[1] - b[1]) - (long) (b[1] - a[1]) * (c[0] - b[0]);
        return cr > 0;
    }

    public static boolean enPoligono(List<int[]> pol, int x, int z) {
        boolean in = false;
        for (int i = 0, j = pol.size() - 1; i < pol.size(); j = i++) {
            int[] a = pol.get(i), b = pol.get(j);
            if ((a[1] > z) != (b[1] > z) && x < (double) (b[0] - a[0]) * (z - a[1]) / (b[1] - a[1]) + a[0]) in = !in;
        }
        return in;
    }

    /** Un tramo recto: eje fijo 'e', a lo largo de x o z de 'a' a 'b' (a < b); 's' es el lado de dentro (+1 o -1). */
    private static final class Lado {
        final boolean largoZ; final int e, a, b, s;
        Lado(boolean largoZ, int e, int a, int b, int s) { this.largoZ = largoZ; this.e = e; this.a = a; this.b = b; this.s = s; }
        /** Giro de las piezas: su +x local mira hacia dentro del pueblo. */
        int giro() { return largoZ ? (s > 0 ? 0 : 2) : (s > 0 ? 1 : 3); }
        boolean aLoLargoDeZ() { return largoZ; }
        /** Del sistema del tramo (u hacia dentro desde el eje, t a lo largo) al mundo {x, z}. */
        int[] mundo(int u, int t) { return largoZ ? new int[]{e + s * u, t} : new int[]{t, e + s * u}; }
        /** Sentido de subida de la escalera (hacia -t), como 'facing'. */
        String subida() { return largoZ ? "north" : "west"; }
    }

    private static int[] dir(int[] a, int[] b) { return new int[]{Integer.signum(b[0] - a[0]), Integer.signum(b[1] - a[1])}; }

    /** Giro de la esquina según hacia dónde salen sus dos brazos: (N,E) 0, (E,S) 1, (S,O) 2, (O,N) 3. */
    private static int giroEsquina(int[] b1, int[] b2) {
        int[][] g = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}; // N E S O
        int i1 = -1, i2 = -1;
        for (int i = 0; i < 4; i++) { if (g[i][0] == b1[0] && g[i][1] == b1[1]) i1 = i; if (g[i][0] == b2[0] && g[i][1] == b2[1]) i2 = i; }
        if (Math.floorMod(i2 - i1, 4) == 1) return i1;
        return i2; // (i1 - i2) == 1
    }

    public static Resultado generar(Trazado tr, int cx, int cz, int y) {
        Map<Long, Bloque> out = new LinkedHashMap<>();
        int pequenas = 0, puertas = 0, altas = 0;
        List<int[]> v = tr.vertices();
        int n = v.size() - 1;
        for (int i = 0; i < n; i++) {
            int[] p = v.get(i), q = v.get(i + 1);
            if (p[0] == q[0] && p[1] == q[1]) continue;
            int[] d = dir(p, q);
            boolean largoZ = d[0] == 0;
            // dentro = a la derecha al ir en el sentido de las agujas del reloj: (-dz, dx)
            int s = largoZ ? (d[1] > 0 ? -1 : 1) : (d[0] > 0 ? 1 : -1);
            int e = largoZ ? p[0] : p[1];
            int ta = largoZ ? p[1] : p[0], tb = largoZ ? q[1] : q[0];
            int rp = tr.alta().get(i) ? ESQUINA : ESQUINA_P, rq = tr.alta().get(i + 1) ? ESQUINA : ESQUINA_P;
            int lo, hi;
            if (ta < tb) { lo = ta + rp; hi = tb - rq; } else { lo = tb + rq; hi = ta - rp; }
            Lado L = new Lado(largoZ, e, Math.min(ta, tb), Math.max(ta, tb), s);
            int centro = largoZ ? cz : cx;
            boolean puerta = centro - MEDIA_PUERTA >= lo + 3 && centro + MEDIA_PUERTA <= hi - 3 && hi - lo > 80;
            if (puerta) {
                int p0 = centro - MEDIA_PUERTA, p1 = centro + MEDIA_PUERTA;
                List<Integer> antes = relleno(p0 - lo);
                java.util.Collections.reverse(antes);
                int t = lo;
                for (int w : antes) { pequenas += pieza(out, L, w, t, y); t += Math.abs(w); }
                pieza(out, L, 39, p0, y);
                t = p1 + 1;
                for (int w : relleno(hi - p1)) { pequenas += pieza(out, L, w, t, y); t += Math.abs(w); }
                escalera(out, L, p1, y);
                puertas++;
            } else {
                int t = lo;
                for (int w : relleno(hi - lo + 1)) { pequenas += pieza(out, L, w, t, y); t += Math.abs(w); }
            }
        }
        for (int i = 0; i < n; i++) {
            int[] p = v.get(i), prev = v.get(i == 0 ? n - 1 : i - 1), next = v.get(i + 1);
            int g = giroEsquina(dir(p, prev), dir(p, next));
            if (tr.alta().get(i)) { esquina(out, p[0], p[1], y, g); altas++; }
            else esquinaPequena(out, p[0], p[1], y, g);
        }
        return new Resultado(new ArrayList<>(out.values()), puertas, altas, pequenas);
    }

    /** La pieza de esquina de la referencia (lyewallcorner2), girada, con el cruce de ejes en (jx, jz). */
    private static void esquinaPequena(Map<Long, Bloque> out, int jx, int jz, int y, int giro) {
        Plantillas.Plantilla p = Plantillas.de("lye-esquina");
        if (p == null) return;
        // el cruce de ejes de la pieza sin girar está en (6, 9); girada como en Plantillas.generar
        int jxl = 6, jzl = 9, rx, rz;
        switch (giro) {
            case 1 -> { rx = p.largo - 1 - jzl; rz = jxl; }
            case 2 -> { rx = p.ancho - 1 - jxl; rz = p.largo - 1 - jzl; }
            case 3 -> { rx = jzl; rz = p.ancho - 1 - jxl; }
            default -> { rx = jxl; rz = jzl; }
        }
        for (Bloque b : Plantillas.generar(p, jx - rx, y, jz - rz, giro)) poner(out, b);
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
     * Escalera de madera por dentro, justo después de la puerta, como el entramado de la propia muralla: peldaños de
     * abeto sobre postes de roble (abierta por debajo), baranda de valla, un rellano de tablones pegado al muro y la
     * pared de dentro del camino de ronda abierta en ese tramo. Solo el arranque lleva un poco de piedra.
     */
    private static void escalera(Map<Long, Bloque> out, Lado L, int p1, int y) {
        String tablon = "minecraft:spruce_planks", poste = "minecraft:oak_log[axis=y]";
        String valla = "minecraft:spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]";
        String peldano = "minecraft:spruce_stairs[facing=" + L.subida() + ",half=bottom,shape=straight,waterlogged=false]";
        // rellano (3 de largo) a la altura del camino de ronda, del muro hasta la escalera
        for (int t = p1 + 1; t <= p1 + 3; t++) {
            for (int u = 3; u <= 9; u++) for (int yy = RONDA; yy <= RONDA + 2; yy++) quitar(out, L, u, t, y + yy);
            for (int u = 4; u <= 9; u++) { int[] w = L.mundo(u, t); poner(out, new Bloque(w[0], y + RONDA - 1, w[1], tablon)); }
            int[] w = L.mundo(9, t);
            poner(out, new Bloque(w[0], y + RONDA, w[1], valla));
        }
        // postes del rellano hasta el suelo
        for (int[] q : new int[][]{{9, p1 + 1}, {9, p1 + 3}, {6, p1 + 3}}) {
            int[] w = L.mundo(q[0], q[1]);
            for (int yy = 0; yy < RONDA - 1; yy++) poner(out, new Bloque(w[0], y + yy, w[1], poste));
        }
        // peldaños: el más alto pegado al rellano; baranda en el borde de fuera
        for (int h = RONDA - 1; h >= 0; h--) {
            int t = p1 + 4 + (RONDA - 1 - h);
            for (int u = 7; u <= 9; u++) {
                int[] w = L.mundo(u, t);
                for (int yy = h + 1; yy <= h + 3; yy++) quitar(out, L, u, t, y + yy);
                poner(out, new Bloque(w[0], y + h, w[1], peldano));
                if (h <= 1) for (int yy = 0; yy < h; yy++) poner(out, new Bloque(w[0], y + yy, w[1], piedraVieja(w[0], y + yy, w[1])));
            }
            int[] w = L.mundo(9, t);
            poner(out, new Bloque(w[0], y + h + 1, w[1], valla));
            // postes cada 3 peldaños, por debajo, en los dos bordes
            if ((RONDA - 1 - h) % 3 == 2 && h >= 2) for (int u : new int[]{7, 9}) {
                int[] q = L.mundo(u, t);
                for (int yy = 0; yy < h; yy++) poner(out, new Bloque(q[0], y + yy, q[1], poste));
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
