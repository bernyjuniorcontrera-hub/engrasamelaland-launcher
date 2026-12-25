package com.bejota.pincel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.bejota.pincel.nucleo.Casillas;
import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.bejota.pincel.nucleo.PlanAldea;
import com.bejota.pincel.nucleo.Piezas;
import com.bejota.pincel.nucleo.Ruido;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.bejota.pincel.nucleo.GeneradorCasas.clave;

/** Herramienta Aldea: una aldea entera de una vez (plaza, edificios con su entorno, calles hasta cada puerta y árboles). */
public final class Aldeas {
    private Aldeas() {}

    /** El mundo tal como lo ve el plano (igual en el cliente para la vista previa). */
    static PlanAldea.Mundo mundo(net.minecraft.world.level.Level level, Set<Long> casas) {
        return new PlanAldea.Mundo() {
            public int alto(int x, int z) { return Terreno.superficie(level, x, z); }
            public boolean agua(int x, int z) { return !level.getFluidState(new BlockPos(x, Terreno.superficie(level, x, z), z)).isEmpty(); }
            public boolean ocupada(int mx, int mz) { return casas.contains(clave(mx, mz)); }
        };
    }

    /** opciones: bit 0 = rodearla de muralla (empalizada en las pequeñas). */
    public static final int MURALLA = 1;

    public static void crear(ServerLevel level, ServerPlayer p, BlockPos centro, int tamanoN, int estiloN, int tejadoN, long semilla, int opciones) {
        if (!Bloques.permitido(p)) return;
        if (centro.distToCenterSqr(p.position()) > 220 * 220) return;
        DatosObras d = DatosObras.de(level);
        PlanAldea.Tamano tamano = PlanAldea.Tamano.values()[Math.floorMod(tamanoN, PlanAldea.Tamano.values().length)];
        Set<Long> ocupadas = new HashSet<>();
        for (DatosObras.Casa c : d.casas.values()) ocupadas.addAll(c.casillas.keySet());
        PlanAldea.Plan plan = PlanAldea.planificar(centro.getX(), centro.getZ(), tamano, semilla, mundo(level, ocupadas));
        if (plan.edificios().isEmpty()) {
            Bloques.aviso(p, "No hay sitio llano para la aldea aquí.", ChatFormatting.GRAY);
            return;
        }
        Random r = new Random(semilla ^ 0xA1DEAL);
        GeneradorCasas.Tejado tejado = GeneradorCasas.Tejado.values()[Math.floorMod(tejadoN, GeneradorCasas.Tejado.values().length)];
        GeneradorCaminos.Estilo estilo = GeneradorCaminos.Estilo.values()[Math.floorMod(estiloN, GeneradorCaminos.Estilo.values().length)];
        if (estilo == GeneradorCaminos.Estilo.AZAR) {
            GeneradorCaminos.Estilo[] op = {GeneradorCaminos.Estilo.TIERRA, GeneradorCaminos.Estilo.PIEDRA, GeneradorCaminos.Estilo.ADOQUIN, GeneradorCaminos.Estilo.TIERRA};
            estilo = op[r.nextInt(op.length)];
        }

        // 1) los edificios (primero se apuntan todos, para que el entorno de cada uno respete a los demás)
        Map<Integer, DatosObras.Casa> casasAntes = new LinkedHashMap<>();
        List<DatosObras.Casa> nuevas = new ArrayList<>();
        for (PlanAldea.Edificio e : plan.edificios()) {
            DatosObras.Casa c = new DatosObras.Casa();
            int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (Map.Entry<Long, int[]> k : e.casillas().entrySet()) {
                if (k.getValue()[1] != Casillas.EDIFICIO) continue;
                int mx = GeneradorCasas.cx(k.getKey()), mz = GeneradorCasas.cz(k.getKey());
                x0 = Math.min(x0, mx * Casillas.LADO); z0 = Math.min(z0, mz * Casillas.LADO);
                x1 = Math.max(x1, mx * Casillas.LADO + Casillas.LADO - 1); z1 = Math.max(z1, mz * Casillas.LADO + Casillas.LADO - 1);
            }
            c.base = Terreno.baseCasa(level, x0, z0, x1, z1);
            c.puerta = e.puerta();
            c.semilla = e.semilla();
            // barrios: el núcleo con el tejado elegido; las afueras, rústicas (paja o madera)
            if (e.suelta()) {
                GeneradorCasas.Tejado[] rust = {GeneradorCasas.Tejado.BAMBU, GeneradorCasas.Tejado.PINO, GeneradorCasas.Tejado.ROBLE, GeneradorCasas.Tejado.BAMBU};
                c.tejado = rust[r.nextInt(rust.length)];
            } else c.tejado = tejado;
            c.tipo = e.tipo();
            for (Map.Entry<Long, int[]> k : e.casillas().entrySet()) c.casillas.put(k.getKey(), k.getValue().clone());
            int id = d.siguiente++;
            d.casas.put(id, c);
            casasAntes.put(id, null);
            nuevas.add(c);
        }
        Set<Long> pisadas = new HashSet<>();   // columnas que los caminos no deben pisar (piezas del entorno)
        List<int[]> puertas = new ArrayList<>();
        for (DatosObras.Casa c : nuevas) {
            GeneradorCasas.Resultado res = Obras.construir(level, d, c);
            if (res.puerta != null) puertas.add(res.puerta);
            for (GeneradorCasas.Entorno en : res.entorno) {
                int[] h = en.huella();
                for (int x = h[0]; x <= h[2]; x++) for (int z = h[1]; z <= h[3]; z++) pisadas.add(clave(x, z));
            }
        }
        d.setDirty();

        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        Set<Long> casasYa = new HashSet<>();
        for (DatosObras.Casa c : d.casas.values()) casasYa.addAll(c.casillas.keySet());

        // 2) la plaza: allanada a la altura mediana, empedrada, con fuente o pozo
        int R = plan.radioPlaza(), pcx = plan.cx(), pcz = plan.cz();
        int[] alturas = new int[(2 * R + 1) * (2 * R + 1)];
        int n = 0;
        for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) if (a * a + b * b <= R * R) alturas[n++] = Terreno.superficie(level, pcx + a, pcz + b);
        java.util.Arrays.sort(alturas, 0, n);
        int py = alturas[n / 2];
        Set<Long> plaza = new HashSet<>();
        for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) {
            double dd = Math.sqrt(a * a + b * b);
            if (dd > R + 0.3) continue;
            int x = pcx + a, z = pcz + b;
            if (casasYa.contains(clave(Casillas.casilla(x), Casillas.casilla(z)))) continue;
            int suelo = Terreno.superficie(level, x, z);
            if (Math.abs(suelo - py) > 4) continue;
            for (int y = py + 1; y <= suelo + 2; y++) Caminos.cambiar(level, antes, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
            for (int y = suelo + 1; y < py; y++) Caminos.cambiar(level, antes, new BlockPos(x, y, z), Blocks.COBBLESTONE.defaultBlockState());
            double q = Ruido.azar(x, z, semilla) * 0.4 + Ruido.suave(x, z, 4, semilla) * 0.6;
            String s = dd > R - 0.8 ? "minecraft:polished_andesite"
                    : ((int) Math.floor(dd)) % 4 == 0 ? "minecraft:smooth_stone"
                    : q < 0.25 ? "minecraft:mossy_stone_bricks" : q < 0.4 ? "minecraft:cracked_stone_bricks" : q < 0.55 ? "minecraft:cobblestone" : "minecraft:stone_bricks";
            Caminos.cambiar(level, antes, new BlockPos(x, py, z), Bloques.estado(level, s));
            plaza.add(clave(x, z));
        }
        Piezas.Pieza centroP = plan.fuente() ? Piezas.Pieza.FUENTE : Piezas.Pieza.POZO;
        Adornos.poner(level, Piezas.generar(centroP, pcx, py + 1, pcz, 0, r.nextLong()), antes);
        for (int i = 0; i < 4; i++) {
            double ang = Math.PI / 4 + i * Math.PI / 2;
            int fx = pcx + (int) Math.round(Math.cos(ang) * (R - 1)), fz = pcz + (int) Math.round(Math.sin(ang) * (R - 1));
            if (plaza.contains(clave(fx, fz))) Adornos.poner(level, Piezas.generar(Piezas.Pieza.FAROLA, fx, py + 1, fz, i, r.nextLong()), antes);
            int bx = pcx + (int) Math.round(Math.cos(ang) * (R - 3.5)), bz = pcz + (int) Math.round(Math.sin(ang) * (R - 3.5));
            // banco mirando a la fuente
            double vx = pcx - bx, vz = pcz - bz;
            int giro = Math.abs(vx) > Math.abs(vz) ? (vx > 0 ? 1 : 3) : (vz > 0 ? 2 : 0);
            if (plaza.contains(clave(bx, bz))) Adornos.poner(level, Piezas.generar(Piezas.Pieza.BANCO, bx, py + 1, bz, giro, r.nextLong()), antes);
        }
        for (int a = -R - 1; a <= R + 1; a++) for (int b = -R - 1; b <= R + 1; b++) pisadas.add(clave(pcx + a, pcz + b));

        // 3) calles: de la plaza a cada puerta, con una curva suave
        Set<Long> calles = new HashSet<>();
        GeneradorCaminos.Terreno terreno = GeneradorCaminos.Terreno.con((x, z) -> Terreno.superficie(level, x, z),
                (x, z) -> !casasYa.contains(clave(Casillas.casilla(x), Casillas.casilla(z))) && (!pisadas.contains(clave(x, z)) || near(x, z, pcx, pcz, R + 1)) && !plaza.contains(clave(x, z)));
        for (int[] pu : puertas) {
            int ex = pu[0] + GeneradorCasas.DX[pu[2]] * 2, ez = pu[1] + GeneradorCasas.DZ[pu[2]] * 2;
            double vx = ex - pcx, vz = ez - pcz, l = Math.max(1, Math.hypot(vx, vz));
            int sx = pcx + (int) Math.round(vx / l * (R - 1)), sz = pcz + (int) Math.round(vz / l * (R - 1));
            double j = (r.nextDouble() - 0.5) * l * 0.25;
            int mx = (sx + ex) / 2 + (int) Math.round(-vz / l * j), mz = (sz + ez) / 2 + (int) Math.round(vx / l * j);
            GeneradorCaminos.Resultado res = GeneradorCaminos.generar(List.of(new int[]{sx, sz}, new int[]{mx, mz}, new int[]{ex, ez}), estilo, terreno, r.nextLong());
            res.adornos.removeIf(a -> a.estado().contains("lantern") || a.estado().contains("fence") || a.estado().contains("wall"));
            Caminos.poner(level, res, antes);
            for (GeneradorCaminos.Columna c : res.columnas) calles.add(clave(c.x(), c.z()));
            // un farol junto a cada puerta, al lado de la calle
            int lx = pu[0] + GeneradorCasas.DX[pu[2]] * 2 + GeneradorCasas.DZ[pu[2]] * 3, lz = pu[1] + GeneradorCasas.DZ[pu[2]] * 2 + GeneradorCasas.DX[pu[2]] * 3;
            if (!casasYa.contains(clave(Casillas.casilla(lx), Casillas.casilla(lz))) && !pisadas.contains(clave(lx, lz)) && !calles.contains(clave(lx, lz)))
                Adornos.poner(level, Piezas.generar(Piezas.Pieza.FAROLA, lx, Terreno.superficie(level, lx, lz) + 1, lz, (pu[2] + 1) % 4, r.nextLong()), antes);
        }

        // 3b) calles entre vecinos: cada puerta se une con la más cercana (sin repetir)
        Set<Long> unidas = new HashSet<>();
        for (int i = 0; i < puertas.size(); i++) {
            int[] a = puertas.get(i);
            int ax = a[0] + GeneradorCasas.DX[a[2]] * 2, az = a[1] + GeneradorCasas.DZ[a[2]] * 2;
            int mejor = -1;
            double mejorD = 46;
            for (int j = 0; j < puertas.size(); j++) {
                if (j == i) continue;
                int[] b = puertas.get(j);
                double dd = Math.hypot(b[0] - a[0], b[1] - a[1]);
                if (dd > 8 && dd < mejorD) { mejorD = dd; mejor = j; }
            }
            if (mejor < 0 || !unidas.add((long) Math.min(i, mejor) * 1000 + Math.max(i, mejor))) continue;
            int[] b = puertas.get(mejor);
            int bx = b[0] + GeneradorCasas.DX[b[2]] * 2, bz = b[1] + GeneradorCasas.DZ[b[2]] * 2;
            double l = Math.max(1, Math.hypot(bx - ax, bz - az)), j = (r.nextDouble() - 0.5) * l * 0.3;
            int mx2 = (ax + bx) / 2 + (int) Math.round(-(bz - az) / l * j), mz2 = (az + bz) / 2 + (int) Math.round((bx - ax) / l * j);
            GeneradorCaminos.Resultado res = GeneradorCaminos.generar(List.of(new int[]{ax, az}, new int[]{mx2, mz2}, new int[]{bx, bz}),
                    estilo == GeneradorCaminos.Estilo.CALZADA ? GeneradorCaminos.Estilo.ADOQUIN : estilo, terreno, r.nextLong());
            res.adornos.removeIf(x -> x.estado().contains("lantern") || x.estado().contains("fence") || x.estado().contains("wall"));
            Caminos.poner(level, res, antes);
            for (GeneradorCaminos.Columna c : res.columnas) calles.add(clave(c.x(), c.z()));
        }
        // 3c) calles principales: salen de la plaza hacia el campo, con faroles
        Set<Long> principales = new HashSet<>();
        GeneradorCaminos.Estilo estiloPrincipal = estilo == GeneradorCaminos.Estilo.TIERRA || estilo == GeneradorCaminos.Estilo.SILVESTRE || estilo == GeneradorCaminos.Estilo.SENDERO ? estilo : GeneradorCaminos.Estilo.CALZADA;
        for (int[] sa : plan.salidas()) {
            double vx = sa[0] - pcx, vz = sa[1] - pcz, l = Math.max(1, Math.hypot(vx, vz));
            int sx = pcx + (int) Math.round(vx / l * (R - 1)), sz = pcz + (int) Math.round(vz / l * (R - 1));
            int mx2 = (sx + sa[0]) / 2 + (int) Math.round(-vz / l * (r.nextDouble() - 0.5) * 14), mz2 = (sz + sa[1]) / 2 + (int) Math.round(vx / l * (r.nextDouble() - 0.5) * 14);
            GeneradorCaminos.Resultado res = GeneradorCaminos.generar(List.of(new int[]{sx, sz}, new int[]{mx2, mz2}, new int[]{sa[0], sa[1]}), estiloPrincipal, terreno, r.nextLong());
            Caminos.poner(level, res, antes);
            for (GeneradorCaminos.Columna c : res.columnas) { calles.add(clave(c.x(), c.z())); principales.add(clave(c.x(), c.z())); }
        }
        // 3d) molino junto a las granjas (aldeas medianas o más)
        if (tamano.ordinal() >= 1) {
            for (PlanAldea.Edificio e : plan.edificios()) {
                if (e.tipo() != GeneradorCasas.TipoEdificio.GRANERO) continue;
                long k0 = e.casillas().keySet().iterator().next();
                int gx = GeneradorCasas.cx(k0) * Casillas.LADO + 3, gz = GeneradorCasas.cz(k0) * Casillas.LADO + 3;
                double vx = gx - pcx, vz = gz - pcz, l = Math.max(1, Math.hypot(vx, vz));
                boolean puesto = false;
                for (int intento = 0; intento < 12 && !puesto; intento++) {
                    double ang = Math.atan2(vz, vx) + (intento - 6) * 0.35;
                    int mx3 = gx + (int) (Math.cos(ang) * 18), mz3 = gz + (int) (Math.sin(ang) * 18);
                    boolean ok = true;
                    for (int a = -6; a <= 6 && ok; a++) for (int b = -6; b <= 6 && ok; b++) {
                        long kk = clave(mx3 + a, mz3 + b);
                        if (calles.contains(kk) || pisadas.contains(kk) || casasYa.contains(clave(Casillas.casilla(mx3 + a), Casillas.casilla(mz3 + b)))) ok = false;
                    }
                    if (!ok || !level.getFluidState(new BlockPos(mx3, Terreno.superficie(level, mx3, mz3), mz3)).isEmpty()) continue;
                    int giro = Math.abs(vx) > Math.abs(vz) ? (vx > 0 ? 1 : 3) : (vz > 0 ? 2 : 0);
                    Adornos.despejar(level, mx3 - 5, mz3 - 5, mx3 + 5, mz3 + 5, antes);
                    Adornos.poner(level, Piezas.generar(Piezas.Pieza.MOLINO, mx3, Terreno.superficie(level, mx3, mz3) + 1, mz3, giro, r.nextLong()), antes);
                    for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++) pisadas.add(clave(mx3 + a, mz3 + b));
                    puesto = true;
                }
                break;
            }
        }
        // 3e) muralla alrededor, con puertas donde pasan las calles principales
        if ((opciones & MURALLA) != 0) {
            int rm = plan.alcance() + 8;
            List<int[]> anillo = new ArrayList<>();
            int lados = 18;
            for (int i = 0; i <= lados; i++) {
                double ang = i * Math.PI * 2 / lados;
                double ondula = 1 + 0.06 * Math.sin(ang * 3 + semilla % 7);
                anillo.add(new int[]{pcx + (int) Math.round(Math.cos(ang) * rm * ondula), pcz + (int) Math.round(Math.sin(ang) * rm * ondula)});
            }
            com.bejota.pincel.nucleo.Trazados.Estilo em = tamano.ordinal() >= 2 ? com.bejota.pincel.nucleo.Trazados.Estilo.MURALLA : com.bejota.pincel.nucleo.Trazados.Estilo.EMPALIZADA;
            List<com.bejota.pincel.nucleo.Bloque> muro = new ArrayList<>();
            for (com.bejota.pincel.nucleo.Bloque b : com.bejota.pincel.nucleo.Trazados.generar(anillo, em, (x, z) -> Terreno.superficie(level, x, z), semilla)) {
                if (casasYa.contains(clave(Casillas.casilla(b.x()), Casillas.casilla(b.z())))) continue;
                boolean puerta = false;
                for (int a = -2; a <= 2 && !puerta; a++) for (int c = -2; c <= 2 && !puerta; c++) if (principales.contains(clave(b.x() + a, b.z() + c))) puerta = true;
                if (puerta) continue;
                muro.add(b);
            }
            Adornos.poner(level, muro, antes);
        }

        // 4) árboles sueltos, lejos de las calles
        int arboles = 0;
        for (int[] a : plan.arboles()) {
            boolean ok = true;
            for (int dx = -3; dx <= 3 && ok; dx++) for (int dz = -3; dz <= 3 && ok; dz++) {
                long k = clave(a[0] + dx, a[1] + dz);
                if (calles.contains(k) || pisadas.contains(k) || plaza.contains(k)) ok = false;
            }
            if (!ok) continue;
            Adornos.despejar(level, a[0] - 2, a[1] - 2, a[0] + 2, a[1] + 2, antes);
            Adornos.poner(level, Piezas.generar(Piezas.Pieza.ARBOL, a[0], Terreno.superficie(level, a[0], a[1]) + 1, a[1], 0, a[2]), antes);
            arboles++;
        }

        Obras.registrarAldea(level, p, casasAntes, antes);
        Bloques.aviso(p, "Aldea " + tamano.nombre.toLowerCase() + ((opciones & MURALLA) != 0 ? " amurallada" : "") + ": " + nuevas.size() + " edificios, plaza, calles y " + arboles + " árboles. Ctrl+Z la quita entera.", ChatFormatting.GOLD);
    }

    private static boolean near(int x, int z, int cx, int cz, int r) {
        return (x - cx) * (x - cx) + (z - cz) * (z - cz) <= r * r;
    }
}
