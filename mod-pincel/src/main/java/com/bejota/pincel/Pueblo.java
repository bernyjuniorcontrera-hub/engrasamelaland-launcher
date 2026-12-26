package com.bejota.pincel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.bejota.pincel.nucleo.Bloque;
import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.bejota.pincel.nucleo.PlanPueblo;
import com.bejota.pincel.nucleo.Plantillas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Construye el pueblo con construcciones reales (plantillas). Orden de los constructores de mapas:
 * plaza, calles, edificios (cada uno sobre su terreno nivelado, sin tocar calles ni vecinos), faroles,
 * arcos de entrada y árboles. Todo es una sola obra: Ctrl+Z lo quita entero.
 */
public final class Pueblo {
    private Pueblo() {}

    static long k(int x, int z) {
        return GeneradorCasas.clave(x, z);
    }

    public static PlanPueblo.Mundo mundo(Level level) {
        return new PlanPueblo.Mundo() {
            public int alto(int x, int z) { return Terreno.superficie(level, x, z); }
            public boolean agua(int x, int z) { return Caminos.esAgua(level, x, z); }
        };
    }

    public static void crear(ServerLevel level, ServerPlayer p, BlockPos centro, long semilla) {
        if (!Bloques.permitido(p)) return;
        if (p != null && centro.distToCenterSqr(p.position()) > 220 * 220) return;
        long t0 = System.currentTimeMillis();
        PlanPueblo.Plan plan = PlanPueblo.planificar(centro.getX(), centro.getZ(), semilla, mundo(level));
        Random r = new Random(semilla ^ 0x5DEECE66DL);
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        Map<Integer, DatosObras.Casa> casasAntes = new LinkedHashMap<>(DatosObras.de(level).casas);
        Set<Long> protegido = new HashSet<>();
        int cx = plan.cx(), cz = plan.cz(), rp = plan.radioPlaza();

        // 0) el terreno se adapta: dentro de la muralla se quitan árboles y maleza, se suavizan las cuestas bruscas
        //    y se le dan niveles (lomas y hondonadas suaves), para que no sea una llanura
        // muralla de piezas de la referencia con la forma irregular del pueblo (todo dentro: casas, granjas, molinos y trigales)
        List<int[]> cajasM = new ArrayList<>();
        for (PlanPueblo.Pieza pi : plan.piezas()) if (!pi.rol().startsWith("arbol")) cajasM.add(new int[]{pi.x0(), pi.z0(), pi.x1(), pi.z1()});
        for (int[] tg : plan.trigales()) cajasM.add(new int[]{tg[0] - tg[2], tg[1] - tg[2], tg[0] + tg[2], tg[1] + tg[2]});
        com.bejota.pincel.nucleo.MurallaLye.Trazado traz = com.bejota.pincel.nucleo.MurallaLye.trazar(PlanPueblo.muralla(plan), cx, cz, cajasM);
        List<int[]> anillo = traz.vertices();
        int[] rect = traz.caja();
        double radioMuro = 0;
        for (int[] a : anillo) radioMuro = Math.max(radioMuro, Math.hypot(a[0] - cx, a[1] - cz));
        int rc = Math.max(rp + 62, (int) radioMuro + 30);
        long sem = semilla * 31 + 7;
        for (BlockPos q : Limpieza.zona(level, new BlockPos(cx, Terreno.superficie(level, cx, cz), cz), rc, (x, z) -> false)) {
            antes.putIfAbsent(q, level.getBlockState(q));
            level.setBlock(q, Blocks.AIR.defaultBlockState(), Bloques.FLAGS);
        }
        int lado = 2 * rc + 1;
        int[][] alt = new int[lado][lado];
        boolean[][] agua = new boolean[lado][lado];
        for (int a = 0; a < lado; a++) for (int b = 0; b < lado; b++) {
            alt[a][b] = Terreno.superficie(level, cx - rc + a, cz - rc + b);
            agua[a][b] = Caminos.esAgua(level, cx - rc + a, cz - rc + b);
        }
        double[][] liso = suavizar(alt, 9);
        liso = suavizar(liso, 9);
        for (int a = 0; a < lado; a++) for (int b = 0; b < lado; b++) {
            int da = a - rc, db = b - rc;
            double dist = Math.sqrt(da * da + db * db);
            if (dist > rc || agua[a][b]) continue;
            double peso = dist < rc - 20 ? 1 : (rc - dist) / 20.0; // borde que se funde con el monte
            int x = cx + da, z = cz + db;
            // niveles: lomas grandes (celdas de 56) y ondulación pequeña (celdas de 22); la plaza queda llana
            double relieve = (com.bejota.pincel.nucleo.Ruido.suave(x, z, 56, sem) * 2 - 1) * 7
                    + (com.bejota.pincel.nucleo.Ruido.suave(x, z, 22, sem + 1) * 2 - 1) * 2.5;
            double llano = Math.max(0, Math.min(1, (dist - rp - 6) / 18.0));
            int y = (int) Math.round(alt[a][b] + (liso[a][b] + relieve * llano - alt[a][b]) * peso);
            y = Math.max(alt[a][b] - 9, Math.min(alt[a][b] + 9, y));
            if (y != alt[a][b]) nivelar(level, cx + da, cz + db, y, 2, antes);
        }

        // 0b) bajo la muralla el suelo queda a una sola altura (la mediana del contorno): el camino de ronda es
        //     continuo y no hay saltos; 13 bloques a cada lado del eje llanos y 12 más de transición con el monte
        List<Integer> contorno = new ArrayList<>();
        for (int[] q : com.bejota.pincel.nucleo.Trazados.linea(anillo)) contorno.add(Terreno.superficie(level, q[0], q[1]));
        java.util.Collections.sort(contorno);
        int yMuro = contorno.get(contorno.size() / 2);
        for (int x = rect[0] - 22; x <= rect[2] + 22; x++) for (int z = rect[1] - 22; z <= rect[3] + 22; z++) {
            double dm = traz.distancia(x, z);
            if (dm > 21) continue;
            int h = Terreno.superficie(level, x, z);
            if (Caminos.esAgua(level, x, z) && dm > 11) continue;
            int y = dm <= 11 ? yMuro : (int) Math.round(yMuro + (h - yMuro) * (dm - 11) / 10.0);
            if (y != h || dm <= 11) nivelar(level, x, z, y, dm <= 11 ? 6 : 3, antes);
        }

        // 1) plaza: nivelada y empedrada a mano (mezcla de piedras, más gastada en el centro)
        int[] hs = new int[(2 * rp + 1) * (2 * rp + 1)];
        int n = 0;
        for (int a = -rp; a <= rp; a++) for (int b = -rp; b <= rp; b++) if (a * a + b * b <= rp * rp) hs[n++] = Terreno.superficie(level, cx + a, cz + b);
        int[] hh = Arrays.copyOf(hs, n);
        Arrays.sort(hh);
        int yPlaza = hh[n / 2];
        for (int a = -rp; a <= rp; a++) for (int b = -rp; b <= rp; b++) {
            if (a * a + b * b > rp * rp) continue;
            int x = cx + a, z = cz + b;
            nivelar(level, x, z, yPlaza, 12, antes);
            double q = com.bejota.pincel.nucleo.Ruido.azar(x, z, 41);
            String s = q < 0.38 ? "minecraft:cobblestone" : q < 0.56 ? "minecraft:stone_bricks" : q < 0.70 ? "minecraft:andesite"
                    : q < 0.80 ? "minecraft:mossy_cobblestone" : q < 0.90 ? "minecraft:gravel" : "minecraft:polished_andesite";
            Caminos.cambiar(level, antes, new BlockPos(x, yPlaza, z), Bloques.estado(level, s));
            protegido.add(k(x, z));
        }

        // huellas de los edificios: las calles no pasan por dentro de ninguno
        Set<Long> huellas = new HashSet<>();
        for (PlanPueblo.Pieza pi : plan.piezas()) if (!pi.rol().startsWith("arbol"))
            for (int x = pi.x0(); x <= pi.x1(); x++) for (int z = pi.z0(); z <= pi.z1(); z++) huellas.add(k(x, z));

        // 2) calles: la principal de piedra, las secundarias de tierra (con puentes si cruzan agua)
        List<GeneradorCaminos.Resultado> resCalles = new ArrayList<>();
        Set<Long> celdasCalle = new HashSet<>();
        GeneradorCaminos.Terreno terreno = Caminos.terreno(level);
        int nCalle = 0;
        for (PlanPueblo.Calle c : plan.calles()) {
            boolean eje = nCalle++ < 4; // las cuatro calles en cruz: salen por las cuatro puertas
            // un tipo de calle por zona: piedra en las principales (centro), tierra en las secundarias (afueras y granjas)
            GeneradorCaminos.Estilo e = c.principal() ? GeneradorCaminos.Estilo.CALLE_CENTRO : GeneradorCaminos.Estilo.CALLE_TIERRA;
            // calles angostas: la principal ~3 de ancho, las secundarias ~2
            // ancho fijo como en la referencia: 5 las principales (piedra), 3 las secundarias (tierra)
            // las principales salen por la muralla: se alargan hasta pasar el muro (ahí queda la puerta)
            List<int[]> pc = new ArrayList<>(c.puntos());
            if (eje && !pc.isEmpty()) {
                // en recto por el eje hasta pasar la puerta y 30 bloques más hacia fuera (camino a los alrededores)
                int[] fin = pc.get(pc.size() - 1);
                int dx = Integer.signum(fin[0] - cx), dz = Integer.signum(fin[1] - cz);
                if (Math.abs(fin[0] - cx) < Math.abs(fin[1] - cz)) dx = 0; else dz = 0;
                pc.removeIf(q -> Math.abs(q[0] - cx) > 0 && Math.abs(q[1] - cz) > 0);
                int muroEje = cruceMuro(anillo, cx, cz, dx, dz);
                int[] sale = dx != 0 ? new int[]{muroEje + dx * 30, cz} : new int[]{cx, muroEje + dz * 30};
                pc.add(sale);
            }
            GeneradorCaminos.Resultado res = GeneradorCaminos.generarCalle(pc, e, terreno, r.nextLong(), c.principal() ? 5.0 : 3.0);
            res.adornos.removeIf(a -> a.estado().contains("lantern") || a.estado().contains("fence") || a.estado().contains("wall"));
            // la calle llega hasta el borde de la plaza, sin meterse en el círculo empedrado
            final int rr = (rp + 1) * (rp + 1);
            res.columnas.removeIf(col -> (col.x() - cx) * (col.x() - cx) + (col.z() - cz) * (col.z() - cz) <= rr);
            res.adornos.removeIf(a -> (a.x() - cx) * (a.x() - cx) + (a.z() - cz) * (a.z() - cz) <= rr);
            res.columnas.removeIf(col -> huellas.contains(k(col.x(), col.z())));
            res.adornos.removeIf(a -> huellas.contains(k(a.x(), a.z())));
            Caminos.poner(level, res, antes);
            resCalles.add(res);
            for (GeneradorCaminos.Columna col : res.columnas) { protegido.add(k(col.x(), col.z())); if (c.principal()) celdasCalle.add(k(col.x(), col.z())); }
        }
        // tramo final hacia la iglesia en ladrillo y granito (lo importante del pueblo)
        for (PlanPueblo.Pieza pi : plan.piezas()) {
            if (!pi.rol().equals("iglesia")) continue;
            List<int[]> pts = List.of(new int[]{pi.cx(), pi.cz()}, new int[]{cx, cz});
            GeneradorCaminos.Resultado res = GeneradorCaminos.generarCalle(pts, GeneradorCaminos.Estilo.CALLE_REAL, terreno, r.nextLong(), 3.0);
            final int rr2 = (rp + 1) * (rp + 1);
            res.columnas.removeIf(col -> (col.x() - cx) * (col.x() - cx) + (col.z() - cz) * (col.z() - cz) <= rr2 || huellas.contains(k(col.x(), col.z())));
            res.adornos.removeIf(a -> (a.x() - cx) * (a.x() - cx) + (a.z() - cz) * (a.z() - cz) <= rr2 || huellas.contains(k(a.x(), a.z())));
            Caminos.poner(level, res, antes);
            for (GeneradorCaminos.Columna col : res.columnas) protegido.add(k(col.x(), col.z()));
        }

        // 3) edificios y elementos (los árboles al final)
        Set<Long> celdasPiezas = new HashSet<>();
        for (PlanPueblo.Pieza pi : plan.piezas()) if (!pi.rol().startsWith("arbol"))
            for (int x = pi.x0(); x <= pi.x1(); x++) for (int z = pi.z0(); z <= pi.z1(); z++) { protegido.add(k(x, z)); celdasPiezas.add(k(x, z)); }
        List<String> npcs = new ArrayList<>();
        List<BlockPos> ajustar = new ArrayList<>();
        int[] puntaFuente = null;
        for (PlanPueblo.Pieza pi : plan.piezas()) {
            if (pi.rol().startsWith("arbol")) continue;
            boolean dePlaza = pi.rol().equals("fuente") || pi.rol().equals("puesto");
            int base = colocar(level, pi, dePlaza ? yPlaza : null, protegido, antes, ajustar);
            npc(level, pi, base, npcs, antes);
            if (pi.rol().equals("fuente")) {
                // la punta de la fuente: el bloque más alto de su columna central (aquí va el waypoint dorado)
                int top = base;
                for (int yy = base + pi.p().alto + 2; yy >= base; yy--)
                    if (!level.getBlockState(new BlockPos(pi.cx(), yy, pi.cz())).isAir()) { top = yy; break; }
                puntaFuente = new int[]{pi.cx(), top + 1, pi.cz()};
            }
        }

        // 3b) trigales: alrededor de cada molino y granja, un campo de trigo seguido que sigue el terreno, sin vallas
        for (int[] tg : plan.trigales()) trigal(level, tg[0], tg[1], tg[2], protegido, celdasPiezas, antes, r);

        // 4) faroles a lo largo de las calles
        for (int[] f : plan.faroles()) {
            int x = f[0], z = f[1];
            if (celdasPiezas.contains(k(x, z))) continue;
            int y = Terreno.superficie(level, x, z) + 1;
            BlockState suelo = level.getBlockState(new BlockPos(x, y - 1, z));
            if (!level.getBlockState(new BlockPos(x, y, z)).canBeReplaced() || !suelo.getFluidState().isEmpty()) continue;
            String sueloId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(suelo.getBlock()).getPath();
            if (sueloId.contains("path") || sueloId.contains("cobble") || sueloId.contains("gravel") || sueloId.contains("andesite")) {
                // encima de la calle no: un paso hacia fuera
                continue;
            }
            Caminos.cambiar(level, antes, new BlockPos(x, y, z), Bloques.estado(level, "minecraft:cobblestone_wall"));
            Caminos.cambiar(level, antes, new BlockPos(x, y + 1, z), Bloques.estado(level, "minecraft:spruce_fence"));
            Caminos.cambiar(level, antes, new BlockPos(x, y + 2, z), Bloques.estado(level, "minecraft:spruce_fence"));
            Caminos.cambiar(level, antes, new BlockPos(x, y + 3, z), Bloques.estado(level, "minecraft:lantern[hanging=false,waterlogged=false]"));
            ajustar.add(new BlockPos(x, y, z));
            ajustar.add(new BlockPos(x, y + 1, z));
            ajustar.add(new BlockPos(x, y + 2, z));
        }

        // (sin arco de madera en las entradas: la puerta es la de la muralla)

        // 5b) muralla de la referencia: lados rectos, puerta en medio de cada lado, torres altas en las esquinas
        com.bejota.pincel.nucleo.MurallaLye.Resultado mr = com.bejota.pincel.nucleo.MurallaLye.generar(traz, cx, cz, yMuro);
        List<BlockPos> muroPuesto = new ArrayList<>();
        for (Bloque b : mr.bloques()) {
            BlockPos q = new BlockPos(b.x(), b.y(), b.z());
            BlockState st = level.getBlockState(q);
            if (b.estado().equals("minecraft:air")) {
                if (!st.isAir()) { antes.putIfAbsent(q, st); level.setBlock(q, Blocks.AIR.defaultBlockState(), Bloques.FLAGS); }
                continue;
            }
            antes.putIfAbsent(q, st);
            Bloques.poner(level, q, b.estado());
            muroPuesto.add(q);
            protegido.add(k(b.x(), b.z()));
        }
        for (BlockPos q : muroPuesto) Bloques.ajustarForma(level, q);
        com.mojang.logging.LogUtils.getLogger().info("Pincel: muralla con {} puertas y {} torres de vigía ({} altas en las esquinas, {} pequeñas), {}x{} a y={}",
                mr.puertas(), mr.torresAltas() + mr.torresPequenas(), mr.torresAltas(), mr.torresPequenas(), rect[2] - rect[0], rect[3] - rect[1], yMuro);

        // 6) árboles, sobre el terreno tal cual
        int arboles = 0;
        Set<Long> columnasMuro = new HashSet<>();
        for (BlockPos q : muroPuesto) columnasMuro.add(k(q.getX(), q.getZ()));
        for (PlanPueblo.Pieza pi : plan.piezas()) {
            if (!pi.rol().startsWith("arbol")) continue;
            if (cerca(columnasMuro, pi.cx(), pi.cz(), 9)) continue; // ningún árbol pegado a la muralla
            int y = Terreno.superficie(level, pi.cx(), pi.cz());
            if (!level.getBlockState(new BlockPos(pi.cx(), y, pi.cz())).is(BlockTags.DIRT)) continue;
            for (Bloque b : Plantillas.generar(pi.p(), pi.x0(), y, pi.z0(), pi.giro())) {
                BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
                BlockState st = level.getBlockState(pos);
                if (b.y() <= y && !b.estado().contains("log") && !b.estado().contains("wood")) continue; // raíces sí, hierba de la plantilla no
                if (!(st.isAir() || st.canBeReplaced() || st.is(BlockTags.LEAVES) || b.y() <= y)) continue;
                if (protegido.contains(k(b.x(), b.z())) && b.y() <= y + 3) continue;
                antes.putIfAbsent(pos, st);
                Bloques.poner(level, pos, b.estado());
            }
            arboles++;
        }

        for (BlockPos q : ajustar) Bloques.ajustarForma(level, q);
        // 6b) árboles dentro del pueblo (plazoletas verdes entre las casas) y decoración de verdad dentro y fuera:
        //     carros, pacas, leña, cajas de fruta, pilas de agua... junto a las casas; carretas, almiares y grúas por fuera
        int[] dec = decorar(level, traz, cx, cz, plan, protegido, celdasPiezas, columnasMuro, antes, r);
        com.mojang.logging.LogUtils.getLogger().info("Pincel: {} árboles dentro y {} adornos (dentro y fuera)", dec[0], dec[1]);
        // 7) plantas: flores y arbustos junto a las casas, hierba y matorral alrededor del pueblo
        int plantas = Follaje.plantar(level, cx, cz, (int) radioMuro, Math.min(260, Math.max((int) radioMuro + 40, plan.alcance())),
                protegido, celdasPiezas, antes, r);
        // zona: centro, alcance (aviso de entrada) y la muralla ensanchada 8 bloques (muro de 7 y torres de 9: protección de la aldea)
        List<int[]> zonaM = traz.octogono(); // el contorno de la muralla ensanchado 12 hacia fuera (torres incluidas)
        int[] zona = new int[4 + 2 * zonaM.size()];
        zona[0] = cx; zona[1] = cz; zona[2] = plan.alcance(); zona[3] = zonaM.size();
        for (int i = 0; i < zonaM.size(); i++) { zona[4 + 2 * i] = zonaM.get(i)[0]; zona[5 + 2 * i] = zonaM.get(i)[1]; }
        int id = Obras.registrarAldea(level, p, casasAntes, antes, zona);
        DatosObras d = DatosObras.de(level);
        d.npcsPueblo.put(id, npcs);
        if (puntaFuente != null) d.fuentes.put(id, puntaFuente);
        d.setDirty();
        Obras.sincronizar(level);
        com.mojang.logging.LogUtils.getLogger().info("Pincel: pueblo con {} piezas, {} trigales, muralla de {} bloques, {} plantas, {} bloques cambiados",
                plan.piezas().size(), plan.trigales().size(), muroPuesto.size(), plantas, antes.size());
        long cuenta = plan.piezas().stream().filter(x -> !x.rol().startsWith("arbol")).count();
        Bloques.aviso(p, "Pueblo hecho: " + cuenta + " construcciones, " + arboles + " árboles, " + antes.size() + " bloques en "
                + (System.currentTimeMillis() - t0) / 1000.0 + " s. Ctrl+Z lo quita entero · /npcs colocar pone a los aldeanos.", ChatFormatting.GOLD);
    }

    /**
     * Pone una plantilla sobre su terreno: allana la huella a la altura del medio (o 'fija'), quita lo que
     * estorbe encima, rellena debajo y suaviza 3 bloques alrededor sin tocar lo protegido. Devuelve la base.
     */
    static int colocar(ServerLevel level, PlanPueblo.Pieza pi, Integer fija, Set<Long> protegido, Map<BlockPos, BlockState> antes, List<BlockPos> ajustar) {
        Plantillas.Plantilla p = pi.p();
        int base;
        if (fija != null) base = fija;
        else {
            List<Integer> hs = new ArrayList<>();
            for (int x = pi.x0(); x <= pi.x1(); x++) for (int z = pi.z0(); z <= pi.z1(); z++) hs.add(Terreno.superficie(level, x, z));
            hs.sort(null);
            base = hs.get(hs.size() / 2);
        }
        List<Bloque> bloques = Plantillas.generar(p, pi.x0(), base, pi.z0(), pi.giro());
        // columnas con edificio (paredes, suelo): debajo van cimientos de piedra, nunca tierra
        Set<Long> edificio = new HashSet<>();
        for (Bloque b : bloques) {
            if (b.y() > base + 2) continue;
            String e = b.estado();
            if (e.contains("grass") || e.contains("flower") || e.contains("leaves") || e.contains("dirt") || e.contains("farmland") || e.contains("_crop")
                    || e.contains("wheat") || e.contains("carrot") || e.contains("potato") || e.contains("fern") || e.contains("tulip") || e.contains("poppy")) continue;
            edificio.add(k(b.x(), b.z()));
        }
        for (int x = pi.x0(); x <= pi.x1(); x++) for (int z = pi.z0(); z <= pi.z1(); z++)
            nivelar(level, x, z, base, p.alto + 3, antes, edificio.contains(k(x, z)));
        // borde suave: el terreno de alrededor baja o sube poco a poco hasta la base (pendiente ancha, sin muros de tierra contra las paredes)
        int m = 6;
        for (int x = pi.x0() - m; x <= pi.x1() + m; x++) for (int z = pi.z0() - m; z <= pi.z1() + m; z++) {
            if (x >= pi.x0() && x <= pi.x1() && z >= pi.z0() && z <= pi.z1()) continue;
            if (protegido.contains(k(x, z))) continue;
            int dx = Math.max(Math.max(pi.x0() - x, x - pi.x1()), 0), dz = Math.max(Math.max(pi.z0() - z, z - pi.z1()), 0);
            int d = Math.max(dx, dz);
            int h = Terreno.superficie(level, x, z);
            if (Caminos.esAgua(level, x, z)) continue;
            double f = Math.pow(d / (double) (m + 1), 1.6);
            int y = (int) Math.round(base + (h - base) * f);
            if (d <= 2 && y > base) y = base; // pegado a la casa, nunca más alto que su suelo
            if (y != h) nivelar(level, x, z, y, 6, antes);
        }
        for (Bloque b : bloques) {
            BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
            antes.putIfAbsent(pos, level.getBlockState(pos));
            Bloques.poner(level, pos, b.estado());
            String e = b.estado();
            if (e.contains("stairs") || e.contains("fence") || e.contains("pane") || e.contains("wall") || e.contains("bars") || e.contains("vine"))
                ajustar.add(pos);
        }
        return base;
    }

    /** Trigo maduro sobre tierra de cultivo en un círculo de borde irregular; deja libres calles y construcciones. */
    static void trigal(ServerLevel level, int cx, int cz, int radio, Set<Long> protegido, Set<Long> piezas, Map<BlockPos, BlockState> antes, Random r) {
        BlockState tierra = Bloques.estado(level, "minecraft:farmland[moisture=7]");
        BlockState trigo = Bloques.estado(level, "minecraft:wheat[age=7]");
        BlockState trigoJoven = Bloques.estado(level, "minecraft:wheat[age=6]");
        BlockState senda = Bloques.estado(level, "minecraft:dirt_path");
        // 1) dónde cabe el trigo
        Set<Long> sitio = new HashSet<>();
        for (int a = -radio - 4; a <= radio + 4; a++) for (int b = -radio - 4; b <= radio + 4; b++) {
            int x = cx + a, z = cz + b;
            double ang = Math.atan2(b, a);
            double borde = radio * (0.86 + 0.14 * Math.sin(ang * 3 + cx) + 0.08 * Math.sin(ang * 7 + cz));
            if (a * a + b * b > borde * borde) continue;
            long kk = k(x, z);
            if (protegido.contains(kk) || piezas.contains(kk) || cerca(piezas, x, z, 1)) continue;
            if (Caminos.esAgua(level, x, z)) continue;
            if (!level.getBlockState(new BlockPos(x, Terreno.superficie(level, x, z), z)).is(BlockTags.DIRT)) continue;
            sitio.add(kk);
        }
        // 2) sin trozos sueltos ni picos (que no se vea cortado): fuera lo que tenga pocos vecinos, rellenar huecos chicos
        for (int pasada = 0; pasada < 3; pasada++) {
            Set<Long> quitar = new HashSet<>();
            for (long kk : sitio) {
                int x = (int) (kk >> 32), z = (int) kk, v = 0;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if ((a != 0 || b != 0) && sitio.contains(k(x + a, z + b))) v++;
                if (v < 5) quitar.add(kk);
            }
            sitio.removeAll(quitar);
        }
        // 3) el campo con un borde de senda de tierra alrededor, como los campos de verdad
        for (long kk : sitio) {
            int x = (int) (kk >> 32), z = (int) kk;
            boolean orilla = false;
            for (int d = 0; d < 4 && !orilla; d++) if (!sitio.contains(k(x + (d == 0 ? 1 : d == 1 ? -1 : 0), z + (d == 2 ? 1 : d == 3 ? -1 : 0)))) orilla = true;
            int y = Terreno.superficie(level, x, z);
            BlockPos suelo = new BlockPos(x, y, z);
            for (int dy = 1; dy <= 3; dy++) {
                BlockPos q = suelo.above(dy);
                BlockState sq = level.getBlockState(q);
                if (!sq.isAir() && (sq.canBeReplaced() || sq.is(BlockTags.LEAVES) || sq.is(BlockTags.FLOWERS))) Caminos.cambiar(level, antes, q, Blocks.AIR.defaultBlockState());
            }
            if (!level.getBlockState(suelo.above()).isAir()) continue;
            if (orilla) Caminos.cambiar(level, antes, suelo, senda);
            else {
                Caminos.cambiar(level, antes, suelo, tierra);
                Caminos.cambiar(level, antes, suelo.above(), r.nextInt(9) == 0 ? trigoJoven : trigo);
            }
            protegido.add(kk);
        }
    }

    private static boolean cerca(Set<Long> s, int x, int z, int d) {
        for (int a = -d; a <= d; a++) for (int b = -d; b <= d; b++) if (s.contains(k(x + a, z + b))) return true;
        return false;
    }

    /** Media móvil cuadrada de radio r (dos pasadas = casi gaussiana). */
    static double[][] suavizar(int[][] a, int r) {
        double[][] d = new double[a.length][a[0].length];
        for (int i = 0; i < a.length; i++) for (int j = 0; j < a[0].length; j++) d[i][j] = a[i][j];
        return suavizar(d, r);
    }

    static double[][] suavizar(double[][] a, int r) {
        int n = a.length, m = a[0].length;
        double[][] t = new double[n][m], o = new double[n][m];
        for (int i = 0; i < n; i++) {
            double sum = 0; int c = 0;
            for (int j = -r; j < m + r; j++) {
                if (j + r < m && j + r >= 0) { sum += a[i][Math.min(m - 1, j + r)]; c++; }
                if (j - r - 1 >= 0) { sum -= a[i][j - r - 1]; c--; }
                if (j >= 0 && j < m) t[i][j] = sum / Math.max(1, c);
            }
        }
        for (int j = 0; j < m; j++) {
            double sum = 0; int c = 0;
            for (int i = -r; i < n + r; i++) {
                if (i + r < n && i + r >= 0) { sum += t[Math.min(n - 1, i + r)][j]; c++; }
                if (i - r - 1 >= 0) { sum -= t[i - r - 1][j]; c--; }
                if (i >= 0 && i < n) o[i][j] = sum / Math.max(1, c);
            }
        }
        return o;
    }

    private static boolean libre(ServerLevel level, Set<Long> ocupado, int x0, int z0, int x1, int z1, int margen, int[] alturas) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int x = x0 - margen; x <= x1 + margen; x++) for (int z = z0 - margen; z <= z1 + margen; z++) if (ocupado.contains(k(x, z))) return false;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (Caminos.esAgua(level, x, z)) return false;
            int h = Terreno.superficie(level, x, z);
            min = Math.min(min, h); max = Math.max(max, h);
        }
        if (max - min > 2) return false;
        alturas[0] = min; alturas[1] = max;
        return true;
    }

    /** Pone una plantilla pequeña (adorno) apoyada en el suelo; devuelve si la puso. */
    private static void ponerAdorno(ServerLevel level, Plantillas.Plantilla p, int x0, int z0, int giro, int ySuelo, Map<BlockPos, BlockState> antes, List<BlockPos> ajustar) {
        for (Bloque b : Plantillas.generar(p, x0, ySuelo + 1, z0, giro)) {
            BlockPos q = new BlockPos(b.x(), b.y(), b.z());
            BlockState st = level.getBlockState(q);
            if (!(st.isAir() || st.canBeReplaced())) continue;
            antes.putIfAbsent(q, st);
            Bloques.poner(level, q, b.estado());
            ajustar.add(q);
        }
        // que no quede flotando: bajo cada columna, tierra hasta el suelo
        for (int x = x0; x < x0 + p.anchoGirado(giro); x++) for (int z = z0; z < z0 + p.largoGirado(giro); z++) {
            int h = Terreno.superficie(level, x, z);
            if (h < ySuelo) for (int yy = h + 1; yy <= ySuelo; yy++) Caminos.cambiar(level, antes, new BlockPos(x, yy, z), Blocks.DIRT.defaultBlockState());
        }
    }

    private static int[] decorar(ServerLevel level, com.bejota.pincel.nucleo.MurallaLye.Trazado traz, int cx, int cz, PlanPueblo.Plan plan,
                                 Set<Long> protegido, Set<Long> celdasPiezas, Set<Long> columnasMuro, Map<BlockPos, BlockState> antes, Random r) {
        Set<Long> ocupado = new HashSet<>(protegido);
        ocupado.addAll(celdasPiezas);
        List<int[]> pol = traz.vertices();
        List<Plantillas.Plantilla> arboles = new ArrayList<>(Plantillas.conRol("arbol"));
        List<Plantillas.Plantilla> deco = Plantillas.conRol("deco"), fuera = new ArrayList<>(Plantillas.conRol("deco_fuera"));
        fuera.addAll(deco);
        List<BlockPos> ajustar = new ArrayList<>();
        int[] caja = traz.caja();
        int[] alt = new int[2];
        int arb = 0, ado = 0;
        // árboles: uno por cada ~900 bloques de pueblo, en sitios libres lejos de casas, calles y muralla
        long area = (long) (caja[2] - caja[0]) * (caja[3] - caja[1]);
        int objetivo = (int) Math.min(60, area / 900);
        for (int i = 0; i < objetivo * 30 && arb < objetivo && !arboles.isEmpty(); i++) {
            Plantillas.Plantilla p = arboles.get(r.nextInt(arboles.size()));
            int g = r.nextInt(4), w = p.anchoGirado(g), l = p.largoGirado(g);
            int x0 = caja[0] + r.nextInt(Math.max(1, caja[2] - caja[0] - w)), z0 = caja[1] + r.nextInt(Math.max(1, caja[3] - caja[1] - l));
            int mx = x0 + w / 2, mz = z0 + l / 2;
            if (!com.bejota.pincel.nucleo.MurallaLye.enPoligono(pol, mx, mz) || traz.distancia(mx, mz) < 16) continue;
            // el tronco necesita sitio libre alrededor; la copa puede pasar por encima de la hierba
            if (!libre(level, ocupado, mx - 2, mz - 2, mx + 2, mz + 2, 2, alt)) continue;
            int y = Terreno.superficie(level, mx, mz);
            if (!level.getBlockState(new BlockPos(mx, y, mz)).is(BlockTags.DIRT)) continue;
            for (Bloque b : Plantillas.generar(p, x0, y, z0, g)) {
                BlockPos pos = new BlockPos(b.x(), b.y(), b.z());
                BlockState st = level.getBlockState(pos);
                if (b.y() <= y && !b.estado().contains("log") && !b.estado().contains("wood")) continue;
                if (!(st.isAir() || st.canBeReplaced() || st.is(BlockTags.LEAVES) || b.y() <= y)) continue;
                if (ocupado.contains(k(b.x(), b.z())) && b.y() <= y + 4) continue;
                antes.putIfAbsent(pos, st);
                Bloques.poner(level, pos, b.estado());
            }
            for (int x = mx - 2; x <= mx + 2; x++) for (int z = mz - 2; z <= mz + 2; z++) { ocupado.add(k(x, z)); protegido.add(k(x, z)); }
            arb++;
        }
        // dentro: adornos pegados a las casas (a 1-3 bloques de la pared)
        List<PlanPueblo.Pieza> casas = new ArrayList<>();
        for (PlanPueblo.Pieza pi : plan.piezas()) if (!pi.rol().startsWith("arbol") && !pi.rol().equals("fuente") && !pi.rol().equals("puesto")) casas.add(pi);
        for (int i = 0; i < casas.size() * 6 && ado < casas.size() && !deco.isEmpty(); i++) {
            PlanPueblo.Pieza pi = casas.get(r.nextInt(casas.size()));
            Plantillas.Plantilla p = deco.get(r.nextInt(deco.size()));
            int g = r.nextInt(4), w = p.anchoGirado(g), l = p.largoGirado(g);
            int lado = r.nextInt(4), sep = 1 + r.nextInt(3);
            int x0, z0;
            switch (lado) {
                case 0 -> { x0 = pi.x1() + 1 + sep; z0 = pi.z0() + r.nextInt(Math.max(1, pi.z1() - pi.z0() - l + 1)); }
                case 1 -> { x0 = pi.x0() - sep - w; z0 = pi.z0() + r.nextInt(Math.max(1, pi.z1() - pi.z0() - l + 1)); }
                case 2 -> { z0 = pi.z1() + 1 + sep; x0 = pi.x0() + r.nextInt(Math.max(1, pi.x1() - pi.x0() - w + 1)); }
                default -> { z0 = pi.z0() - sep - l; x0 = pi.x0() + r.nextInt(Math.max(1, pi.x1() - pi.x0() - w + 1)); }
            }
            if (!libre(level, ocupado, x0, z0, x0 + w - 1, z0 + l - 1, 1, alt)) continue;
            if (!com.bejota.pincel.nucleo.MurallaLye.enPoligono(pol, x0, z0) || traz.distancia(x0, z0) < 14) continue;
            ponerAdorno(level, p, x0, z0, g, alt[1], antes, ajustar);
            for (int x = x0 - 1; x <= x0 + w; x++) for (int z = z0 - 1; z <= z0 + l; z++) { ocupado.add(k(x, z)); protegido.add(k(x, z)); }
            ado++;
        }
        // fuera: junto a los caminos que salen por las puertas y repartidos alrededor de la muralla
        int fueraPuestos = 0, objetivoFuera = 14 + pol.size();
        for (int i = 0; i < objetivoFuera * 25 && fueraPuestos < objetivoFuera && !fuera.isEmpty(); i++) {
            Plantillas.Plantilla p = fuera.get(r.nextInt(fuera.size()));
            int g = r.nextInt(4), w = p.anchoGirado(g), l = p.largoGirado(g);
            int x0, z0;
            if (i % 2 == 0) { // junto a un camino de salida
                int eje = r.nextInt(4), dx = eje == 0 ? 1 : eje == 2 ? -1 : 0, dz = eje == 1 ? 1 : eje == 3 ? -1 : 0;
                int muro = cruceMuro(pol, cx, cz, dx, dz), a = muro + (dx + dz) * (14 + r.nextInt(18)), lat = (r.nextBoolean() ? 1 : -1) * (5 + r.nextInt(5));
                if (dx != 0) { x0 = a - w / 2; z0 = cz + lat - l / 2; } else { x0 = cx + lat - w / 2; z0 = a - l / 2; }
            } else {
                double ang = r.nextDouble() * Math.PI * 2;
                int[] v = pol.get(r.nextInt(pol.size()));
                double d = 18 + r.nextDouble() * 22;
                x0 = (int) Math.round(v[0] + Math.cos(ang) * d); z0 = (int) Math.round(v[1] + Math.sin(ang) * d);
            }
            int mx = x0 + w / 2, mz = z0 + l / 2;
            if (com.bejota.pincel.nucleo.MurallaLye.enPoligono(pol, mx, mz) || traz.distancia(mx, mz) < 14) continue;
            if (!libre(level, ocupado, x0, z0, x0 + w - 1, z0 + l - 1, 2, alt)) continue;
            ponerAdorno(level, p, x0, z0, g, alt[1], antes, ajustar);
            for (int x = x0 - 2; x <= x0 + w + 1; x++) for (int z = z0 - 2; z <= z0 + l + 1; z++) { ocupado.add(k(x, z)); protegido.add(k(x, z)); }
            fueraPuestos++;
        }
        for (BlockPos q : ajustar) Bloques.ajustarForma(level, q);
        return new int[]{arb, ado + fueraPuestos};
    }

    /** Dónde cruza la muralla el eje que sale del centro en la dirección (dx, dz): la x (eje este-oeste) o la z. */
    static int cruceMuro(List<int[]> v, int cx, int cz, int dx, int dz) {
        int mejor = dx != 0 ? cx : cz;
        for (int i = 0; i + 1 < v.size(); i++) {
            int[] a = v.get(i), b = v.get(i + 1);
            if (dx != 0 && a[0] == b[0] && Math.min(a[1], b[1]) <= cz && Math.max(a[1], b[1]) >= cz && (a[0] - cx) * dx > 0)
                mejor = dx > 0 ? Math.max(mejor, a[0]) : Math.min(mejor, a[0]);
            if (dz != 0 && a[1] == b[1] && Math.min(a[0], b[0]) <= cx && Math.max(a[0], b[0]) >= cx && (a[1] - cz) * dz > 0)
                mejor = dz > 0 ? Math.max(mejor, a[1]) : Math.min(mejor, a[1]);
        }
        return mejor;
    }

    /** Distancia de (x, z) al contorno del rectángulo {x0, z0, x1, z1} (dentro o fuera). */
    static double distanciaBorde(int[] rc, int x, int z) {
        if (x >= rc[0] && x <= rc[2] && z >= rc[1] && z <= rc[3]) return Math.min(Math.min(x - rc[0], rc[2] - x), Math.min(z - rc[1], rc[3] - z));
        double dx = Math.max(Math.max(rc[0] - x, 0), x - rc[2]), dz = Math.max(Math.max(rc[1] - z, 0), z - rc[3]);
        return Math.hypot(dx, dz);
    }

    /** Deja la columna con el suelo a la altura y: quita lo de encima (hasta 'despeje') y rellena lo de debajo. */
    static void nivelar(ServerLevel level, int x, int z, int y, int despeje, Map<BlockPos, BlockState> antes) {
        nivelar(level, x, z, y, despeje, antes, false);
    }

    /** Deja la columna con su superficie en y. Con cimientos, el relleno es piedra (y la superficie también). */
    static void nivelar(ServerLevel level, int x, int z, int y, int despeje, Map<BlockPos, BlockState> antes, boolean cimientos) {
        int h = Terreno.superficie(level, x, z);
        int tope = Math.max(h, y) + despeje;
        for (int yy = y + 1; yy <= tope; yy++) {
            BlockPos q = new BlockPos(x, yy, z);
            BlockState st = level.getBlockState(q);
            if (!st.isAir() && st.getFluidState().isEmpty()) Caminos.cambiar(level, antes, q, Blocks.AIR.defaultBlockState());
        }
        if (cimientos) {
            // cimientos: piedra desde la superficie (o desde abajo si hay que rellenar), y la tierra de la base también se cambia
            int desde = Math.min(h, y) - 2;
            for (int yy = desde; yy <= y; yy++) {
                BlockPos q = new BlockPos(x, yy, z);
                BlockState st = level.getBlockState(q);
                if (yy > h || st.is(BlockTags.DIRT) || st.isAir() || st.canBeReplaced() || !st.getFluidState().isEmpty())
                    Caminos.cambiar(level, antes, q, ((x * 31 + z * 17 + yy) & 3) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
            }
            return;
        }
        for (int yy = h + 1; yy < y; yy++) Caminos.cambiar(level, antes, new BlockPos(x, yy, z), Blocks.DIRT.defaultBlockState());
        BlockPos top = new BlockPos(x, y, z);
        BlockState st = level.getBlockState(top);
        if (st.isAir() || st.is(BlockTags.DIRT) || !st.getFluidState().isEmpty() || st.canBeReplaced())
            Caminos.cambiar(level, antes, top, Blocks.GRASS_BLOCK.defaultBlockState());
    }

    /** Sitio del aldeano (y el mostrador del banco): dentro, a unos pasos de la puerta; si no hay hueco, delante. */
    private static void npc(ServerLevel level, PlanPueblo.Pieza pi, int base, List<String> npcs, Map<BlockPos, BlockState> antes) {
        String oficio = switch (pi.rol()) {
            case "banco" -> "banquero";
            case "taberna", "posada" -> "tabernero";
            case "herreria" -> "herrero";
            case "iglesia" -> "sacerdote";
            case "puesto", "panaderia" -> "comerciante";
            case "granja", "establo", "molino" -> "granjero";
            default -> null;
        };
        if (oficio == null) return;
        int f = Math.floorMod(pi.p().frente + pi.giro(), 4);
        int fx = GeneradorCasas.DX[f], fz = GeneradorCasas.DZ[f];
        int ex = pi.cx() + fx * (pi.p().anchoGirado(pi.giro()) / 2), ez = pi.cz() + fz * (pi.p().largoGirado(pi.giro()) / 2);
        String mira = Plantillas.DIRS[f];
        // hacia dentro, buscando suelo con dos de aire encima
        for (int paso = 2; paso <= 6; paso++) {
            int x = ex - fx * paso, z = ez - fz * paso;
            for (int dy = 0; dy <= 2; dy++) {
                BlockPos pie = new BlockPos(x, base + dy + 1, z);
                if (level.getBlockState(pie).isAir() && level.getBlockState(pie.above()).isAir() && level.getBlockState(pie.below()).isSolid()) {
                    if (pi.rol().equals("banco")) {
                        // mostrador del banco delante del banquero, de cara a la puerta
                        BlockPos mostrador = new BlockPos(x + fx, pie.getY(), z + fz);
                        if (level.getBlockState(mostrador).isAir()) {
                            antes.putIfAbsent(mostrador, level.getBlockState(mostrador));
                            Bloques.poner(level, mostrador, "engrasacoins:banco[facing=" + mira + "]");
                        }
                    }
                    npcs.add(oficio + ";" + pi.rol() + ";" + x + ";" + pie.getY() + ";" + z + ";" + mira);
                    return;
                }
            }
        }
        // delante de la puerta
        int x = ex + fx * 2, z = ez + fz * 2;
        npcs.add(oficio + ";" + pi.rol() + ";" + x + ";" + (Terreno.superficie(level, x, z) + 1) + ";" + z + ";" + mira);
    }
}
