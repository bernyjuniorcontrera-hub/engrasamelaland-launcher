package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Plano de una aldea entera alrededor de un punto: plaza con fuente o pozo, edificios de todos los tipos
 * (los especiales cerca de la plaza, los graneros en las afueras), cada uno con su puerta mirando a la plaza,
 * y árboles sueltos. Lo usan igual la vista previa y el servidor, así que sale lo mismo.
 */
public final class PlanAldea {
    private PlanAldea() {}

    public enum Tamano {
        PEQUENA("Pequeña", 6, 4), MEDIANA("Mediana", 10, 5), GRANDE("Grande", 16, 7), PUEBLO("Pueblo", 24, 9);

        public final String nombre;
        public final int casas, anillos;

        Tamano(String nombre, int casas, int anillos) {
            this.nombre = nombre;
            this.casas = casas;
            this.anillos = anillos;
        }

        /** Radio aproximado en bloques. */
        public int radio() {
            return (int) ((anillos * 1.7 + 1) * Casillas.LADO);
        }
    }

    public interface Mundo {
        int alto(int x, int z);

        boolean agua(int x, int z);

        /** ¿Hay ya una casa del pincel en la casilla? */
        boolean ocupada(int mx, int mz);
    }

    /** suelta: está en las afueras (barrio rústico, tejados de paja o madera). */
    public record Edificio(Map<Long, int[]> casillas, int puerta, GeneradorCasas.TipoEdificio tipo, long semilla, boolean suelta) {
    }

    /** salidas: calles principales que salen de la plaza hacia fuera {x, z}. alcance: radio que ocupa de verdad. */
    public record Plan(int cx, int cz, int radioPlaza, boolean fuente, List<Edificio> edificios, List<int[]> arboles, List<int[]> salidas, int alcance) {
    }

    public static Plan planificar(int x, int z, Tamano t, long semilla, Mundo mundo) {
        Random r = new Random(semilla);
        int cmx = Casillas.casilla(x), cmz = Casillas.casilla(z);
        // la plaza ocupa la casilla central y sus vecinas
        Set<Long> reservado = new HashSet<>();
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) reservado.add(GeneradorCasas.clave(cmx + a, cmz + b));
        int pcx = cmx * Casillas.LADO + Casillas.LADO / 2, pcz = cmz * Casillas.LADO + Casillas.LADO / 2;

        // qué se construye: primero lo especial
        List<GeneradorCasas.TipoEdificio> tipos = new ArrayList<>();
        tipos.add(GeneradorCasas.TipoEdificio.BANCO);
        tipos.add(GeneradorCasas.TipoEdificio.TABERNA);
        if (t.ordinal() >= 1) tipos.add(GeneradorCasas.TipoEdificio.CAPILLA);
        tipos.add(GeneradorCasas.TipoEdificio.HERRERIA);
        if (t.ordinal() >= 2) tipos.add(GeneradorCasas.TipoEdificio.MERCADO);
        if (t.ordinal() >= 2) tipos.add(GeneradorCasas.TipoEdificio.TORRE);
        tipos.add(GeneradorCasas.TipoEdificio.GRANERO);
        if (t.ordinal() >= 1) tipos.add(GeneradorCasas.TipoEdificio.GRANERO);
        if (t.ordinal() >= 3) { tipos.add(GeneradorCasas.TipoEdificio.TABERNA); tipos.add(GeneradorCasas.TipoEdificio.HERRERIA); tipos.add(GeneradorCasas.TipoEdificio.GRANERO); }
        while (tipos.size() < t.casas) tipos.add(GeneradorCasas.TipoEdificio.CASA);

        Set<Long> usado = new HashSet<>();
        List<Edificio> out = new ArrayList<>();
        int nCasa = 0;
        for (GeneradorCasas.TipoEdificio tipo : tipos) {
            boolean granja = tipo == GeneradorCasas.TipoEdificio.GRANERO;
            boolean centro = tipo == GeneradorCasas.TipoEdificio.TABERNA || tipo == GeneradorCasas.TipoEdificio.CAPILLA || tipo == GeneradorCasas.TipoEdificio.MERCADO || tipo == GeneradorCasas.TipoEdificio.BANCO;
            // no todo junto: un núcleo apretado junto a la plaza y casas sueltas y granjas por las afueras
            boolean suelta = granja || (tipo == GeneradorCasas.TipoEdificio.CASA && (nCasa++ % 5 >= 3)) || (tipo == GeneradorCasas.TipoEdificio.TORRE && r.nextBoolean());
            double dMin = suelta ? t.anillos * 0.9 : 2;
            double dMax = centro ? Math.min(t.anillos * 0.6, 3) : suelta ? t.anillos * 1.7 : Math.max(3, t.anillos * 0.7);
            int sep = suelta ? 2 : 1;
            List<int[]> forma = forma(tipo, r);
            Edificio hecho = null;
            for (int intento = 0; intento < 400 && hecho == null; intento++) {
                double ang = r.nextDouble() * Math.PI * 2;
                double d = dMin + r.nextDouble() * (dMax - dMin);
                int ox = cmx + (int) Math.round(Math.cos(ang) * d), oz = cmz + (int) Math.round(Math.sin(ang) * d);
                // girar la forma al azar
                int giro = r.nextInt(4);
                List<int[]> celdas = new ArrayList<>();
                for (int[] f : forma) {
                    int fx = f[0], fz = f[1];
                    for (int g = 0; g < giro; g++) { int tt = fx; fx = -fz; fz = tt; }
                    celdas.add(new int[]{ox + fx, oz + fz, f[2], f[3]});
                }
                if (!cabe(celdas, reservado, usado, mundo, sep)) continue;
                Map<Long, int[]> cs = new LinkedHashMap<>();
                double sx = 0, sz = 0;
                for (int[] c : celdas) { cs.put(GeneradorCasas.clave(c[0], c[1]), new int[]{c[2], c[3]}); sx += c[0]; sz += c[1]; }
                sx /= celdas.size(); sz /= celdas.size();
                double dx = cmx - sx, dz = cmz - sz;
                int puerta = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
                // porche delante de la puerta en algunas casas
                if (tipo == GeneradorCasas.TipoEdificio.CASA && r.nextInt(100) < 30) {
                    int[] c0 = celdas.get(0);
                    int px = c0[0] + GeneradorCasas.DX[puerta], pz = c0[1] + GeneradorCasas.DZ[puerta];
                    long kp = GeneradorCasas.clave(px, pz);
                    if (!cs.containsKey(kp) && !reservado.contains(kp) && !usado.contains(kp) && !mundo.ocupada(px, pz) && llano(px, pz, mundo))
                        cs.put(kp, new int[]{1, Casillas.PORCHE});
                }
                for (long k : cs.keySet()) usado.add(k);
                hecho = new Edificio(cs, puerta, tipo, r.nextLong(), suelta);
            }
            if (hecho == null && forma.size() > 1) {
                // no cupo con su forma: probar con una sola casilla antes de rendirse
                List<int[]> una = List.of(new int[]{0, 0, Math.max(2, forma.get(0)[2]), Casillas.EDIFICIO});
                for (int intento = 0; intento < 200 && hecho == null; intento++) {
                    double ang = r.nextDouble() * Math.PI * 2, d = dMin + r.nextDouble() * (dMax - dMin);
                    int ox = cmx + (int) Math.round(Math.cos(ang) * d), oz = cmz + (int) Math.round(Math.sin(ang) * d);
                    List<int[]> celdas = List.of(new int[]{ox, oz, una.get(0)[2], una.get(0)[3]});
                    if (!cabe(celdas, reservado, usado, mundo, sep)) continue;
                    Map<Long, int[]> cs = new LinkedHashMap<>();
                    cs.put(GeneradorCasas.clave(ox, oz), new int[]{una.get(0)[2], una.get(0)[3]});
                    double dx = cmx - ox, dz = cmz - oz;
                    int puerta = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0);
                    usado.add(GeneradorCasas.clave(ox, oz));
                    hecho = new Edificio(cs, puerta, tipo, r.nextLong(), suelta);
                }
            }
            if (hecho != null) out.add(hecho);
        }

        // árboles sueltos entre las casas y en el borde
        List<int[]> arboles = new ArrayList<>();
        int rb = t.radio();
        for (int i = 0; i < t.casas * 2; i++) {
            double ang = r.nextDouble() * Math.PI * 2, d = 14 + r.nextDouble() * (rb - 10);
            int ax = pcx + (int) (Math.cos(ang) * d), az = pcz + (int) (Math.sin(ang) * d);
            boolean ok = !mundo.agua(ax, az);
            for (int a = -1; a <= 1 && ok; a++) for (int b = -1; b <= 1 && ok; b++) {
                long k = GeneradorCasas.clave(Casillas.casilla(ax + a * 4), Casillas.casilla(az + b * 4));
                if (usado.contains(k) || reservado.contains(k) || mundo.ocupada(Casillas.casilla(ax + a * 4), Casillas.casilla(az + b * 4))) ok = false;
            }
            if (ok) arboles.add(new int[]{ax, az, r.nextInt(1 << 20)});
        }
        // alcance real (para la muralla y las salidas)
        int alcance = 20;
        for (Edificio e : out) for (long k : e.casillas().keySet()) {
            int bx = GeneradorCasas.cx(k) * Casillas.LADO + 3, bz = GeneradorCasas.cz(k) * Casillas.LADO + 3;
            alcance = Math.max(alcance, (int) Math.hypot(bx - pcx, bz - pcz) + 6);
        }
        List<int[]> salidas = new ArrayList<>();
        int ns = t.ordinal() >= 2 ? 3 : 2;
        double a0 = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < ns; i++) {
            double ang = a0 + i * Math.PI * 2 / ns + (r.nextDouble() - 0.5) * 0.6;
            salidas.add(new int[]{pcx + (int) (Math.cos(ang) * (alcance + 16)), pcz + (int) (Math.sin(ang) * (alcance + 16))});
        }
        return new Plan(pcx, pcz, t.ordinal() >= 2 ? 9 : 7, t.ordinal() >= 1, out, arboles, salidas, alcance);
    }

    /** Casillas de cada tipo {dx, dz, pisos, tipo}: así no salen todas cuadradas. */
    private static List<int[]> forma(GeneradorCasas.TipoEdificio tipo, Random r) {
        int E = Casillas.EDIFICIO;
        return switch (tipo) {
            case TABERNA -> switch (r.nextInt(3)) {
                case 0 -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 2, E}, new int[]{0, 1, 1, E});
                case 1 -> List.of(new int[]{0, 0, 3, E}, new int[]{1, 0, 2, E});
                default -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 2, E}, new int[]{2, 0, 2, E}, new int[]{0, 1, 2, E}, new int[]{2, 1, 2, E}); // posada con patio
            };
            case CAPILLA -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 2, E}, new int[]{2, 0, 2, E});
            case BANCO -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 2, E});
            case HERRERIA -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 1, E});
            case MERCADO -> List.of(new int[]{0, 0, 1, E}, new int[]{1, 0, 1, E}, new int[]{0, 1, 1, Casillas.MARQUESINA});
            case TORRE -> List.of(new int[]{0, 0, 3 + r.nextInt(2), E});
            case GRANERO -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 1, E});
            default -> switch (r.nextInt(9)) {
                case 0 -> List.of(new int[]{0, 0, 2, E});
                case 1 -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 1, E});
                case 2 -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 2, E});
                case 3 -> List.of(new int[]{0, 0, 3, E}, new int[]{1, 0, 2, E}, new int[]{0, 1, 1, E});
                case 4 -> List.of(new int[]{0, 0, 1, E}, new int[]{1, 0, 2, E});
                case 5 -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 1, E}, new int[]{2, 0, 2, E});                                  // dos alas unidas
                case 6 -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 1, E}, new int[]{2, 0, 2, E}, new int[]{0, 1, 2, E}, new int[]{2, 1, 2, E}); // en U con patio
                case 7 -> List.of(new int[]{0, 0, 2, E}, new int[]{1, 0, 2, E}, new int[]{1, 1, 1, E});                                  // en L
                default -> List.of(new int[]{0, 0, 3, E});
            };
        };
    }

    private static boolean llano(int mx, int mz, Mundo m) {
        int x0 = mx * Casillas.LADO, z0 = mz * Casillas.LADO, L = Casillas.LADO - 1;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int[] p : new int[][]{{0, 0}, {L, 0}, {0, L}, {L, L}, {L / 2, L / 2}}) {
            if (m.agua(x0 + p[0], z0 + p[1])) return false;
            int h = m.alto(x0 + p[0], z0 + p[1]);
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        return max - min <= 5;
    }

    private static boolean cabe(List<int[]> celdas, Set<Long> reservado, Set<Long> usado, Mundo m, int sep) {
        for (int[] c : celdas) {
            long k = GeneradorCasas.clave(c[0], c[1]);
            if (reservado.contains(k) || m.ocupada(c[0], c[1]) || !llano(c[0], c[1], m)) return false;
            // una casilla de separación con lo ya planeado (deja sitio al entorno y a los caminos)
            for (int a = -sep; a <= sep; a++) for (int b = -sep; b <= sep; b++) {
                long kv = GeneradorCasas.clave(c[0] + a, c[1] + b);
                if (usado.contains(kv) || m.ocupada(c[0] + a, c[1] + b)) return false;
            }
        }
        return true;
    }
}
