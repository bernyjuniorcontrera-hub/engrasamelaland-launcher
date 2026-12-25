package com.bejota.pincel.nucleo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Plano del pueblo, como lo hacen los constructores de mapas y como eran los pueblos medievales:
 * primero la plaza y las calles; la iglesia, la taberna, el banco y la posada dan a la plaza; las casas
 * van en fila a los dos lados de cada calle, mirando a la calle; los puestos alrededor de la fuente;
 * el almacén, el establo, el molino y los campos a las afueras; los árboles entre medias.
 * Nada se pisa: cada cosa reserva su sitio y las calles no atraviesan edificios.
 */
public final class PlanPueblo {
    private PlanPueblo() {}

    public interface Mundo {
        int alto(int x, int z);
        boolean agua(int x, int z);
    }

    /** Una construcción colocada: esquina noroeste (x0, z0) ya girada. */
    public record Pieza(Plantillas.Plantilla p, int x0, int z0, int giro, String rol) {
        public int x1() { return x0 + p.anchoGirado(giro) - 1; }
        public int z1() { return z0 + p.largoGirado(giro) - 1; }
        public int cx() { return (x0 + x1()) / 2; }
        public int cz() { return (z0 + z1()) / 2; }
    }

    /** Calle: puntos del eje y si es principal (más ancha). */
    public record Calle(List<int[]> puntos, boolean principal) {}

    public record Plan(int cx, int cz, int radioPlaza, List<Calle> calles, List<Pieza> piezas, List<int[]> faroles, int alcance) {}

    public static final int RADIO_PLAZA = 20;

    public static Plan planificar(int cx, int cz, long semilla, Mundo mundo) {
        Random r = new Random(semilla);
        Set<Long> ocupado = new HashSet<>();
        List<Pieza> piezas = new ArrayList<>();
        List<Calle> calles = new ArrayList<>();
        List<int[]> faroles = new ArrayList<>();
        int rp = RADIO_PLAZA;
        for (int a = -rp - 1; a <= rp + 1; a++) for (int b = -rp - 1; b <= rp + 1; b++)
            if (a * a + b * b <= (rp + 1) * (rp + 1)) ocupado.add(k(cx + a, cz + b));

        // fuente en el centro de la plaza
        Plantillas.Plantilla fuente = uno(Plantillas.conRol("fuente"), r);
        if (fuente != null) piezas.add(new Pieza(fuente, cx - fuente.ancho / 2, cz - fuente.largo / 2, 0, "fuente"));

        // calles: dos principales opuestas y dos secundarias, un poco torcidas (como las de verdad)
        // casi alineadas con los ejes: así las casas (que son rectángulos) quedan en fila con la calle
        double a0 = (r.nextDouble() - 0.5) * 0.12;
        int[] largos = {112, 86, 112, 86};
        double[] angulos = new double[4];
        for (int i = 0; i < 4; i++) {
            double ang = a0 + i * Math.PI / 2 + (r.nextDouble() - 0.5) * 0.14;
            angulos[i] = ang;
            boolean principal = i % 2 == 0;
            List<int[]> pts = new ArrayList<>();
            double dx = Math.cos(ang), dz = Math.sin(ang);
            double nx = -dz, nz = dx;
            double lateral = 0;
            int largo = largos[i];
            for (double t = rp - 3; t <= largo; t += 13) {
                lateral = Math.max(-4, Math.min(4, lateral + (r.nextDouble() - 0.5) * 4));
                double l = t < rp + 6 ? 0 : lateral;
                pts.add(new int[]{(int) Math.round(cx + dx * t + nx * l), (int) Math.round(cz + dz * t + nz * l)});
            }
            calles.add(new Calle(pts, principal));
            int hw = principal ? 3 : 2;
            for (int[] c : Trazados.linea(pts)) for (int a = -hw - 1; a <= hw + 1; a++) for (int b = -hw - 1; b <= hw + 1; b++) ocupado.add(k(c[0] + a, c[1] + b));
        }

        // edificios de la plaza, en las esquinas entre calles, mirando a la fuente
        String[] dePlaza = {"iglesia", "taberna", "banco", "posada"};
        for (int i = 0; i < 4; i++) {
            Plantillas.Plantilla p = uno(Plantillas.conRol(dePlaza[i]), r);
            if (p == null) continue;
            double ang = angulos[i] + Math.PI / 4;
            for (int extra = 0; extra < 24; extra += 2) {
                double d = rp + 3 + extra + Math.max(p.ancho, p.largo) / 2.0;
                int px = (int) Math.round(cx + Math.cos(ang) * d), pz = (int) Math.round(cz + Math.sin(ang) * d);
                Pieza pi = mirando(p, px, pz, cx - px, cz - pz, dePlaza[i]);
                if (cabe(pi, ocupado, mundo, 6)) { reservar(pi, ocupado, 1); piezas.add(pi); break; }
            }
        }

        // puestos del mercado alrededor de la fuente
        List<Plantillas.Plantilla> puestos = Plantillas.conRol("puesto");
        for (int i = 0; i < 4 && !puestos.isEmpty(); i++) {
            Plantillas.Plantilla p = puestos.get(i % puestos.size());
            double ang = angulos[i] + Math.PI / 4 + 0.35;
            int px = (int) Math.round(cx + Math.cos(ang) * 15.5), pz = (int) Math.round(cz + Math.sin(ang) * 15.5);
            piezas.add(mirando(p, px, pz, cx - px, cz - pz, "puesto"));
        }

        // casas en fila a los dos lados de cada calle (la panadería y la herrería, las primeras de las principales)
        List<Plantillas.Plantilla> casas = new ArrayList<>(Plantillas.conRol("casa"));
        java.util.Collections.shuffle(casas, r);
        int siguiente = 0;
        List<String> especiales = new ArrayList<>(List.of("herreria", "panaderia"));
        for (int i = 0; i < 4; i++) {
            Calle c = calles.get(i);
            List<int[]> eje = Trazados.linea(c.puntos);
            int hw = c.principal ? 3 : 2;
            for (int lado = -1; lado <= 1; lado += 2) {
                int j = 0;
                while (j < eje.size() && Math.hypot(eje.get(j)[0] - cx, eje.get(j)[1] - cz) < rp + 8) j++;
                while (j < eje.size() - 4) {
                    int[] q = eje.get(j), q2 = eje.get(Math.min(eje.size() - 1, j + 3)), q0 = eje.get(Math.max(0, j - 3));
                    double tx = q2[0] - q0[0], tz = q2[1] - q0[1], tl = Math.max(1e-6, Math.hypot(tx, tz));
                    tx /= tl; tz /= tl;
                    double nx = -tz * lado, nz = tx * lado;
                    Plantillas.Plantilla p;
                    String rol;
                    if (c.principal && !especiales.isEmpty() && j > 8) { rol = especiales.remove(0); p = uno(Plantillas.conRol(rol), r); }
                    else { rol = "casa"; p = casas.get(siguiente % casas.size()); }
                    boolean puesta = false;
                    if (p != null) {
                        int giro = Plantillas.giroPara(p, cardinal(-nx, -nz));
                        int w = p.anchoGirado(giro), l = p.largoGirado(giro);
                        // calles torcidas: el fondo de la casa medido en la dirección de la calle
                        double fondo = w * Math.abs(nx) + l * Math.abs(nz);
                        double d = hw + 4.5 + fondo / 2.0;
                        int px = (int) Math.round(q[0] + nx * d), pz = (int) Math.round(q[1] + nz * d);
                        Pieza pi = new Pieza(p, px - w / 2, pz - l / 2, giro, rol);
                        if (cabe(pi, ocupado, mundo, 5)) {
                            reservar(pi, ocupado, 1);
                            piezas.add(pi);
                            if (rol.equals("casa")) siguiente++;
                            double largoCalle = w * Math.abs(tx) + l * Math.abs(tz);
                            j += (int) largoCalle + 2 + r.nextInt(2);
                            puesta = true;
                        } else if (!rol.equals("casa")) especiales.add(0, rol);
                        else siguiente++;
                    }
                    if (!puesta) j += 3;
                }
            }
            // faroles a lo largo de la calle, a un lado y a otro
            for (int j = 4, s = 1; j < eje.size(); j += 11, s = -s) {
                int[] q = eje.get(j), q2 = eje.get(Math.min(eje.size() - 1, j + 2)), q0 = eje.get(Math.max(0, j - 2));
                double tx = q2[0] - q0[0], tz = q2[1] - q0[1], tl = Math.max(1e-6, Math.hypot(tx, tz));
                int fx = (int) Math.round(q[0] - tz / tl * s * (hw + 2)), fz = (int) Math.round(q[1] + tx / tl * s * (hw + 2));
                faroles.add(new int[]{fx, fz});
            }
        }

        // afueras: almacén, establo, molino, casa de campo y campos
        String[] afueras = {"almacen", "establo", "molino", "granja", "campo", "campo", "campo"};
        int alcance = 0;
        for (Calle c : calles) for (int[] q : c.puntos) alcance = Math.max(alcance, (int) Math.hypot(q[0] - cx, q[1] - cz));
        for (String rol : afueras) {
            Plantillas.Plantilla p = uno(Plantillas.conRol(rol), r);
            if (p == null) continue;
            for (int intento = 0; intento < 60; intento++) {
                double ang = r.nextDouble() * Math.PI * 2, d = alcance * 0.55 + r.nextDouble() * alcance * 0.5;
                int px = (int) Math.round(cx + Math.cos(ang) * d), pz = (int) Math.round(cz + Math.sin(ang) * d);
                Pieza pi = mirando(p, px, pz, cx - px, cz - pz, rol);
                if (cabe(pi, ocupado, mundo, rol.equals("campo") ? 3 : 6)) { reservar(pi, ocupado, 2); piezas.add(pi); break; }
            }
        }

        // árboles entre medias y alrededor
        List<Plantillas.Plantilla> arboles = Plantillas.conRol("arbol");
        int puestos2 = 0;
        for (int intento = 0; intento < 400 && puestos2 < 26 && !arboles.isEmpty(); intento++) {
            Plantillas.Plantilla p = arboles.get(r.nextInt(arboles.size()));
            double ang = r.nextDouble() * Math.PI * 2, d = rp + 10 + r.nextDouble() * (alcance + 10);
            int px = (int) Math.round(cx + Math.cos(ang) * d), pz = (int) Math.round(cz + Math.sin(ang) * d);
            int g = r.nextInt(4);
            Pieza pi = new Pieza(p, px - p.anchoGirado(g) / 2, pz - p.largoGirado(g) / 2, g, "arbol");
            // los árboles pueden tocarse un poco por las copas pero no pisar nada
            if (cabeCentro(pi, ocupado, mundo)) { reservar(pi, ocupado, -2); piezas.add(pi); puestos2++; }
        }
        return new Plan(cx, cz, rp, calles, piezas, faroles, alcance + 12);
    }

    // ----------------------------------------------------------------------------------- ayudas
    static long k(int x, int z) { return GeneradorCasas.clave(x, z); }

    private static Plantillas.Plantilla uno(List<Plantillas.Plantilla> l, Random r) {
        return l.isEmpty() ? null : l.get(r.nextInt(l.size()));
    }

    /** Dirección cardinal (0 N, 1 E, 2 S, 3 O) más cercana al vector. */
    static int cardinal(double dx, double dz) {
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? 1 : 3;
        return dz > 0 ? 2 : 0;
    }

    private static Pieza mirando(Plantillas.Plantilla p, int cxp, int czp, double vx, double vz, String rol) {
        int giro = Plantillas.giroPara(p, cardinal(vx, vz));
        return new Pieza(p, cxp - p.anchoGirado(giro) / 2, czp - p.largoGirado(giro) / 2, giro, rol);
    }

    public static int fallosOcupado, fallosTerreno;
    public static boolean DEBUG;
    private static boolean cabe(Pieza pi, Set<Long> ocupado, Mundo m, int desnivel) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int x = pi.x0 - 1; x <= pi.x1() + 1; x++) for (int z = pi.z0 - 1; z <= pi.z1() + 1; z++)
            if (ocupado.contains(k(x, z))) { fallosOcupado++; if (DEBUG && pi.rol.equals("casa")) System.out.println("casa en " + pi.x0 + "," + pi.z0 + " " + pi.p.anchoGirado(pi.giro) + "x" + pi.p.largoGirado(pi.giro) + " choca en " + x + "," + z); return false; }
        for (int x = pi.x0; x <= pi.x1(); x += 2) for (int z = pi.z0; z <= pi.z1(); z += 2) {
            if (m.agua(x, z)) return false;
            int h = m.alto(x, z);
            min = Math.min(min, h); max = Math.max(max, h);
        }
        return max - min <= desnivel;
    }

    /** Para árboles: basta con que el tronco y su alrededor estén libres y en tierra. */
    private static boolean cabeCentro(Pieza pi, Set<Long> ocupado, Mundo m) {
        int cx = pi.cx(), cz = pi.cz();
        int rx = Math.max(1, pi.p.anchoGirado(pi.giro) / 2 - 2), rz = Math.max(1, pi.p.largoGirado(pi.giro) / 2 - 2);
        for (int x = cx - rx; x <= cx + rx; x++) for (int z = cz - rz; z <= cz + rz; z++) if (ocupado.contains(k(x, z))) return false;
        return !m.agua(cx, cz);
    }

    private static void reservar(Pieza pi, Set<Long> ocupado, int margen) {
        for (int x = pi.x0 - margen; x <= pi.x1() + margen; x++) for (int z = pi.z0 - margen; z <= pi.z1() + margen; z++) ocupado.add(k(x, z));
    }
}
