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

    public record Plan(int cx, int cz, int radioPlaza, List<Calle> calles, List<Pieza> piezas, List<int[]> faroles, int alcance, List<int[]> trigales) {}

    public static final int RADIO_PLAZA = 20;

    public static Plan planificar(int cx, int cz, long semilla, Mundo mundo) {
        Random r = new Random(semilla);
        Set<Long> ocupado = new HashSet<>();
        List<Pieza> piezas = new ArrayList<>();
        List<Calle> calles = new ArrayList<>();
        List<int[]> faroles = new ArrayList<>();
        List<int[]> trigales = new ArrayList<>();
        int rp = RADIO_PLAZA;
        for (int a = -rp - 1; a <= rp + 1; a++) for (int b = -rp - 1; b <= rp + 1; b++)
            if (a * a + b * b <= (rp + 1) * (rp + 1)) ocupado.add(k(cx + a, cz + b));

        // fuente en el centro de la plaza
        Plantillas.Plantilla fuente = uno(Plantillas.conRol("fuente"), r);
        if (fuente != null) piezas.add(new Pieza(fuente, cx - fuente.ancho / 2, cz - fuente.largo / 2, 0, "fuente"));

        // calles: dos principales opuestas y dos secundarias, un poco torcidas (como las de verdad)
        // casi alineadas con los ejes: así las casas (que son rectángulos) quedan en fila con la calle
        double a0 = 0; // calles en recto (norte, sur, este y oeste): llegan derechas a las puertas de la muralla
        r.nextDouble();
        int[] largos = {180, 140, 180, 140};
        double[] angulos = new double[4];
        for (int i = 0; i < 4; i++) {
            double ang = a0 + i * Math.PI / 2; r.nextDouble();
            angulos[i] = ang;
            boolean principal = i % 2 == 0;
            List<int[]> pts = new ArrayList<>();
            double dx = Math.cos(ang), dz = Math.sin(ang);
            double nx = -dz, nz = dx;
            double lateral = 0;
            int largo = largos[i];
            for (double t = rp - 3; t <= largo; t += 13) {
                lateral = Math.max(-4, Math.min(4, lateral + (r.nextDouble() - 0.5) * 4));
                double l = 0; // sin quiebros: derechas hasta la puerta
                pts.add(new int[]{(int) Math.round(cx + dx * t + nx * l), (int) Math.round(cz + dz * t + nz * l)});
            }
            calles.add(new Calle(pts, principal));
            int hw = principal ? 3 : 2;
            for (int[] c : Trazados.linea(pts)) for (int a = -hw - 1; a <= hw + 1; a++) for (int b = -hw - 1; b <= hw + 1; b++) ocupado.add(k(c[0] + a, c[1] + b));
        }

        // callejones: cada ~46 bloques sale una calle más estrecha a un lado y a otro (como en los pueblos que crecen)
        int nCalles = calles.size();
        for (int i = 0; i < nCalles; i++) {
            Calle c = calles.get(i);
            List<int[]> eje = Trazados.linea(c.puntos);
            int lado = r.nextBoolean() ? 1 : -1;
            for (int j = 0; j < eje.size(); j++) {
                int[] q = eje.get(j);
                double dc = Math.hypot(q[0] - cx, q[1] - cz);
                if (dc < rp + 26 || j % 30 != 0 || j > eje.size() - 16) continue;
                int[] q2 = eje.get(Math.min(eje.size() - 1, j + 4)), q0 = eje.get(Math.max(0, j - 4));
                double tx = q2[0] - q0[0], tz = q2[1] - q0[1], tl = Math.max(1e-6, Math.hypot(tx, tz));
                tx /= tl; tz /= tl;
                for (int ld = -1; ld <= 1; ld += 2) {
                    if (ld != lado && r.nextInt(3) == 0) continue;
                    double nx = -tz * ld, nz = tx * ld;
                    int largo = 52 + r.nextInt(30);
                    List<int[]> pts = new ArrayList<>();
                    double lat = 0;
                    for (double t = 4; t <= largo; t += 12) {
                        lat = Math.max(-3, Math.min(3, lat + (r.nextDouble() - 0.5) * 3));
                        pts.add(new int[]{(int) Math.round(q[0] + nx * t + tx * lat), (int) Math.round(q[1] + nz * t + tz * lat)});
                    }
                    // que no se meta en otra calle ya hecha
                    boolean choca = false;
                    for (int[] e : Trazados.linea(pts.subList(1, pts.size()))) if (ocupado.contains(k(e[0], e[1]))) { choca = true; break; }
                    if (choca) continue;
                    calles.add(new Calle(pts, false));
                    for (int[] e : Trazados.linea(pts)) for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) ocupado.add(k(e[0] + a, e[1] + b));
                }
                lado = -lado;
            }
        }

        // edificios de la plaza, en las esquinas entre calles, mirando a la fuente
        String[] dePlaza = {"iglesia", "taberna", "banco", "torre"};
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
        List<Plantillas.Plantilla> especiales = new ArrayList<>(Plantillas.conRol("herreria"));
        especiales.addAll(Plantillas.conRol("panaderia"));
        for (int i = 0; i < calles.size(); i++) {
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
                    if (c.principal && !especiales.isEmpty() && j > 8) { p = especiales.remove(0); rol = p.rol; }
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
                        } else if (!rol.equals("casa")) especiales.add(0, p);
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

        int alcance = 0;
        for (Calle c : calles) for (int[] q : c.puntos) alcance = Math.max(alcance, (int) Math.hypot(q[0] - cx, q[1] - cz));
        // almacén junto a la entrada de una calle principal
        Plantillas.Plantilla almacen = uno(Plantillas.conRol("almacen"), r);
        if (almacen != null) colocarCerca(piezas, ocupado, mundo, r, almacen, "almacen", cx, cz, alcance * 0.75, alcance * 0.95, 6, 2);
        // torres de vigía al final de las calles principales, junto a la entrada
        Plantillas.Plantilla atalaya = uno(Plantillas.conRol("atalaya"), r);
        if (atalaya != null && false) for (Calle c : calles) { // ahora van pegadas a la muralla (Pueblo, tras hacerla)
            if (!c.principal) continue;
            int[] fin = c.puntos.get(c.puntos.size() - 1);
            colocarCerca(piezas, ocupado, mundo, r, atalaya, "atalaya", fin[0], fin[1], 7, 16, 4, 1);
        }
        // molinos y granjas, cada uno con su trigal, en las cuñas que quedan entre las calles principales
        // (dentro del pueblo: así no quedan huecos vacíos y todo cabe dentro de la muralla)
        Plantillas.Plantilla molino = uno(Plantillas.conRol("molino"), r);
        Plantillas.Plantilla granja = uno(Plantillas.conRol("granja"), r), establo = uno(Plantillas.conRol("establo"), r);
        List<double[]> cunas = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double a1 = angulos[i], a2 = angulos[(i + 1) % 4];
            if (a2 < a1) a2 += Math.PI * 2;
            cunas.add(new double[]{(a1 + a2) / 2, a2 - a1});
        }
        for (int i = 0; i < 4; i++) {
            boolean esMolino = i % 2 == 0;
            Plantillas.Plantilla tp = esMolino ? molino : granja;
            if (tp == null) continue;
            int radioT = esMolino ? TRIGAL_MOLINO : TRIGAL_GRANJA;
            Pieza elegida = null;
            for (double d = rp + 30; d <= alcance + 25 && elegida == null; d += 4) {
                for (double desv = 0; desv <= 0.5 && elegida == null; desv += 0.1) for (int sg = -1; sg <= 1 && elegida == null; sg += 2) {
                    double ang = cunas.get(i)[0] + sg * desv * cunas.get(i)[1] * 0.5;
                    int px = (int) Math.round(cx + Math.cos(ang) * d), pz = (int) Math.round(cz + Math.sin(ang) * d);
                    Pieza p0 = mirando(tp, px, pz, cx - px, cz - pz, esMolino ? "molino" : "granja");
                    if (cabe(p0, ocupado, mundo, 6) && discoLibre(p0.cx(), p0.cz(), radioT, ocupado)) elegida = p0;
                    if (desv == 0) break;
                }
            }
            if (elegida == null) continue;
            reservar(elegida, ocupado, 2);
            piezas.add(elegida);
            if (!esMolino && establo != null) colocarCerca(piezas, ocupado, mundo, r, establo, "establo", elegida.cx(), elegida.cz(), 13, 20, 6, 2);
            trigales.add(new int[]{elegida.cx(), elegida.cz(), radioT});
            reservarDisco(elegida.cx(), elegida.cz(), radioT, ocupado);
        }
        // senderos de tierra desde cada molino, granja y establo hasta la calle más cercana
        List<int[]> ejes = new ArrayList<>();
        for (Calle c : new ArrayList<>(calles)) ejes.addAll(Trazados.linea(c.puntos));
        for (Pieza pz : new ArrayList<>(piezas)) {
            if (!(pz.rol().equals("molino") || pz.rol().equals("granja") || pz.rol().equals("almacen"))) continue;
            int f = Math.floorMod(pz.p().frente + pz.giro(), 4);
            int sx = pz.cx() + GeneradorCasas.DX[f] * (pz.p().anchoGirado(pz.giro()) / 2 + 2), sz = pz.cz() + GeneradorCasas.DZ[f] * (pz.p().largoGirado(pz.giro()) / 2 + 2);
            int[] mejor = null;
            double md = 1e18;
            for (int[] e : ejes) { double dd = (e[0] - sx) * (double) (e[0] - sx) + (e[1] - sz) * (double) (e[1] - sz); if (dd < md) { md = dd; mejor = e; } }
            if (mejor == null || md > 140 * 140) continue;
            int mx = (sx + mejor[0]) / 2 + r.nextInt(7) - 3, mz = (sz + mejor[1]) / 2 + r.nextInt(7) - 3;
            calles.add(new Calle(List.of(new int[]{sx, sz}, new int[]{mx, mz}, new int[]{mejor[0], mejor[1]}), false));
        }

        // bosque alrededor del pueblo (los árboles pueden rozarse por las copas, nunca pisar nada)
        List<Plantillas.Plantilla> arboles = Plantillas.conRol("arbol");
        int puestosA = 0;
        for (int intento = 0; intento < 1400 && puestosA < 90 && !arboles.isEmpty(); intento++) {
            Plantillas.Plantilla p = arboles.get(r.nextInt(arboles.size()));
            double ang = r.nextDouble() * Math.PI * 2;
            double d = intento % 4 == 0 ? rp + 14 + r.nextDouble() * alcance : alcance + 20 + r.nextDouble() * 70;
            int px = (int) Math.round(cx + Math.cos(ang) * d), pz = (int) Math.round(cz + Math.sin(ang) * d);
            int g = r.nextInt(4);
            Pieza pi = new Pieza(p, px - p.anchoGirado(g) / 2, pz - p.largoGirado(g) / 2, g, "arbol");
            if (cabeCentro(pi, ocupado, mundo)) { reservar(pi, ocupado, -2); piezas.add(pi); puestosA++; }
        }
        alcance += 90;
        return new Plan(cx, cz, rp, calles, piezas, faroles, alcance, trigales);
    }

    /** Pone una plantilla a una distancia entre dmin y dmax de (ox, oz), mirando hacia allí; true si cupo. */
    private static boolean colocarCerca(List<Pieza> piezas, Set<Long> ocupado, Mundo mundo, Random r, Plantillas.Plantilla p, String rol,
                                        int ox, int oz, double dmin, double dmax, int desnivel, int margen) {
        for (int intento = 0; intento < 40; intento++) {
            double ang = r.nextDouble() * Math.PI * 2, d = dmin + r.nextDouble() * (dmax - dmin);
            int px = (int) Math.round(ox + Math.cos(ang) * d), pz = (int) Math.round(oz + Math.sin(ang) * d);
            Pieza pi = rol.equals("campo") ? new Pieza(p, px - p.anchoGirado(intento & 1) / 2, pz - p.largoGirado(intento & 1) / 2, intento & 1, rol)
                    : mirando(p, px, pz, ox - px, oz - pz, rol);
            if (cabe(pi, ocupado, mundo, desnivel)) { reservar(pi, ocupado, margen); piezas.add(pi); return true; }
        }
        return false;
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

    public static Pieza mirando(Plantillas.Plantilla p, int cxp, int czp, double vx, double vz, String rol) {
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

    public static final int TRIGAL_MOLINO = 26, TRIGAL_GRANJA = 18;

    private static boolean discoLibre(int x, int z, int r, Set<Long> ocupado) {
        int total = 0, ocup = 0;
        for (int a = -r; a <= r; a += 2) for (int b = -r; b <= r; b += 2) {
            if (a * a + b * b > r * r) continue;
            total++;
            if (ocupado.contains(k(x + a, z + b))) ocup++;
        }
        return ocup <= total * 0.12;
    }

    private static void reservarDisco(int x, int z, int r, Set<Long> ocupado) {
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (a * a + b * b <= r * r) ocupado.add(k(x + a, z + b));
    }

    private static void reservar(Pieza pi, Set<Long> ocupado, int margen) {
        for (int x = pi.x0 - margen; x <= pi.x1() + margen; x++) for (int z = pi.z0 - margen; z <= pi.z1() + margen; z++) ocupado.add(k(x, z));
    }

    /** Lo que va fuera de la muralla, en los alrededores: molinos, granjas, invernaderos, canteras y sus trigales. */
    static boolean deFuera(Pieza e) {
        return switch (e.rol()) { case "molino", "granja", "establo", "almacen" -> true; default -> e.rol().startsWith("arbol"); };
    }

    /**
     * Rectángulo de la muralla (ejes de sus lados) alrededor del casco: casas, plaza, iglesia, taberna, herrerías... con
     * holgura para el muro (17 de ancho en las puertas), las escaleras de dentro y un paso. Los molinos, granjas y sus
     * trigales quedan fuera (como en los pueblos de verdad); si alguno cae sobre la línea del muro, el muro se aparta y
     * lo deja dentro. Devuelve {x0, z0, x1, z1}, ya ajustado a piezas enteras.
     */
    public static int[] rectangulo(Plan pl) {
        int cx = pl.cx(), cz = pl.cz(), rp = pl.radioPlaza();
        int x0 = cx - rp, x1 = cx + rp, z0 = cz - rp, z1 = cz + rp;
        for (Pieza e : pl.piezas()) {
            if (deFuera(e)) continue;
            x0 = Math.min(x0, e.x0()); x1 = Math.max(x1, e.x1()); z0 = Math.min(z0, e.z0()); z1 = Math.max(z1, e.z1());
        }
        int m = 22;
        int[] r = MurallaLye.ajustar(x0 - m, z0 - m, x1 + m, z1 + m, cx, cz);
        List<int[]> cajas = new ArrayList<>();
        for (Pieza e : pl.piezas()) if (deFuera(e) && !e.rol().startsWith("arbol")) cajas.add(new int[]{e.x0(), e.z0(), e.x1(), e.z1()});
        for (int[] tg : pl.trigales()) cajas.add(new int[]{tg[0] - tg[2], tg[1] - tg[2], tg[0] + tg[2], tg[1] + tg[2]});
        for (int vuelta = 0; vuelta < 12; vuelta++) {
            boolean cambio = false;
            for (int[] c : cajas) {
                // ¿toca la franja del muro (14 a cada lado del eje)?
                boolean fueraDeTodo = c[2] < r[0] - 14 || c[0] > r[2] + 14 || c[3] < r[1] - 14 || c[1] > r[3] + 14;
                boolean dentroDeTodo = c[0] > r[0] + 14 && c[2] < r[2] - 14 && c[1] > r[1] + 14 && c[3] < r[3] - 14;
                if (fueraDeTodo || dentroDeTodo) continue;
                r = MurallaLye.ajustar(Math.min(r[0], c[0] - 18), Math.min(r[1], c[1] - 18), Math.max(r[2], c[2] + 18), Math.max(r[3], c[3] + 18), cx, cz);
                cambio = true;
            }
            if (!cambio) break;
        }
        return r;
    }

    /** Zona protegida: el rectángulo de la muralla con sus torres y todo lo de los alrededores (molinos, granjas, trigales). */
    public static int[] zonaProtegida(Plan pl, int[] muro) {
        int x0 = muro[0] - 12, z0 = muro[1] - 12, x1 = muro[2] + 12, z1 = muro[3] + 12;
        for (Pieza e : pl.piezas()) {
            if (e.rol().startsWith("arbol")) continue;
            x0 = Math.min(x0, e.x0() - 8); x1 = Math.max(x1, e.x1() + 8); z0 = Math.min(z0, e.z0() - 8); z1 = Math.max(z1, e.z1() + 8);
        }
        for (int[] tg : pl.trigales()) {
            x0 = Math.min(x0, tg[0] - tg[2] - 4); x1 = Math.max(x1, tg[0] + tg[2] + 4);
            z0 = Math.min(z0, tg[1] - tg[2] - 4); z1 = Math.max(z1, tg[1] + tg[2] + 4);
        }
        return new int[]{x0, z0, x1, z1};
    }

    /**
     * Muralla alrededor de todo el pueblo: casas, plaza, herrerías, molinos, granjas y sus trigales. Devuelve el anillo cerrado de puntos (x, z).
     */
    public static List<int[]> muralla(Plan pl) {
        int n = 40;
        double[] rad = new double[n];
        for (Pieza e : pl.piezas()) {
            String rol = e.rol();
            if (rol.startsWith("arbol")) continue;
            int[][] esq = {{e.x0(), e.z0()}, {e.x1(), e.z0()}, {e.x0(), e.z1()}, {e.x1(), e.z1()}};
            for (int[] q : esq) {
                double dx = q[0] - pl.cx(), dz = q[1] - pl.cz();
                int s = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (2 * Math.PI) * n) % n;
                rad[s] = Math.max(rad[s], Math.hypot(dx, dz));
            }
        }
        for (int[] tg : pl.trigales()) for (int t = 0; t < 16; t++) {
            double a = t * Math.PI / 8, dx = tg[0] + Math.cos(a) * tg[2] - pl.cx(), dz = tg[1] + Math.sin(a) * tg[2] - pl.cz();
            int s = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (2 * Math.PI) * n) % n;
            rad[s] = Math.max(rad[s], Math.hypot(dx, dz));
        }
        double base = pl.radioPlaza() + 30;
        for (int i = 0; i < n; i++) rad[i] = Math.max(rad[i], base);
        // suavizar: cada lado al menos casi tan lejos como sus vecinos (sin entrantes bruscos)
        for (int pasada = 0; pasada < 3; pasada++) {
            double[] t = rad.clone();
            for (int i = 0; i < n; i++) t[i] = Math.max(rad[i], 0.92 * Math.max(rad[(i + 1) % n], rad[(i + n - 1) % n]));
            rad = t;
        }
        for (int i = 0; i < n; i++) rad[i] += 14; // la muralla mide 7 de ancho, las torres 9 y las escaleras salen hacia dentro
        // que no atraviese ninguna construcción de fuera
        for (int intento = 0; intento < 12; intento++) {
            boolean choca = false;
            for (int i = 0; i < n; i++) {
                int[] a = punto(pl, rad, i, n), b = punto(pl, rad, (i + 1) % n, n);
                for (int[] c : Trazados.linea(List.of(a, b))) {
                    for (Pieza e : pl.piezas()) {
                        if (e.rol().startsWith("arbol")) continue;
                        if (c[0] >= e.x0() - 6 && c[0] <= e.x1() + 6 && c[1] >= e.z0() - 6 && c[1] <= e.z1() + 6) {
                            rad[i] += 4; rad[(i + 1) % n] += 4; choca = true; break;
                        }
                    }
                    if (choca) break;
                }
            }
            if (!choca) break;
        }
        List<int[]> anillo = new ArrayList<>();
        for (int i = 0; i <= n; i++) anillo.add(punto(pl, rad, i % n, n));
        return anillo;
    }

    private static int[] punto(Plan pl, double[] rad, int i, int n) {
        double ang = (i + 0.5) / n * 2 * Math.PI - Math.PI;
        return new int[]{(int) Math.round(pl.cx() + Math.cos(ang) * rad[i]), (int) Math.round(pl.cz() + Math.sin(ang) * rad[i])};
    }
}
