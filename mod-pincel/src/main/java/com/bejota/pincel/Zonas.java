package com.bejota.pincel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.bejota.pincel.nucleo.Bloque;
import com.bejota.pincel.nucleo.Casillas;
import com.bejota.pincel.nucleo.GeneradorCasas;
import com.bejota.pincel.nucleo.Piezas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Pinceles de zona: allanar el terreno (con borde suave) y plantar un bosque. Se borran y deshacen como los caminos. */
public final class Zonas {
    private Zonas() {}

    public static final int ALLANAR = 0, BOSQUE = 1;

    private static Set<Long> casas(ServerLevel level) {
        Set<Long> s = new HashSet<>();
        for (DatosObras.Casa c : DatosObras.de(level).casas.values()) s.addAll(c.casillas.keySet());
        return s;
    }

    public static void usar(ServerLevel level, ServerPlayer p, int tipo, BlockPos centro, int radio, long semilla) {
        if (!Bloques.permitido(p)) return;
        if (p != null && centro.distToCenterSqr(p.position()) > 200 * 200) return;
        radio = Math.max(2, Math.min(24, radio));
        Map<BlockPos, BlockState> antes = new LinkedHashMap<>();
        Set<Long> casas = casas(level);
        if (tipo == ALLANAR) {
            int objetivo = centro.getY();
            int n = 0;
            for (int a = -radio; a <= radio; a++) for (int b = -radio; b <= radio; b++) {
                double d = Math.sqrt(a * a + b * b) / radio;
                if (d > 1) continue;
                int x = centro.getX() + a, z = centro.getZ() + b;
                if (casas.contains(GeneradorCasas.clave(Casillas.casilla(x), Casillas.casilla(z)))) continue;
                int suelo = Terreno.superficie(level, x, z);
                BlockPos top = new BlockPos(x, suelo, z);
                if (!level.getFluidState(top).isEmpty()) continue;
                // centro llano y borde que se funde con el terreno
                double w = d < 0.6 ? 1 : 1 - (d - 0.6) / 0.4;
                w = w * w * (3 - 2 * w);
                int y = (int) Math.round(suelo + (objetivo - suelo) * w);
                if (y == suelo) continue;
                BlockState capa = level.getBlockState(top);
                if (capa.isAir() || !capa.getFluidState().isEmpty()) capa = Blocks.GRASS_BLOCK.defaultBlockState();
                BlockState relleno = capa.is(Blocks.GRASS_BLOCK) || capa.is(Blocks.PODZOL) || capa.is(Blocks.MYCELIUM) ? Blocks.DIRT.defaultBlockState() : capa;
                if (y < suelo) {
                    for (int yy = suelo + 2; yy > y; yy--) {
                        BlockPos q = new BlockPos(x, yy, z);
                        if (!level.getBlockState(q).isAir()) Caminos.cambiar(level, antes, q, Blocks.AIR.defaultBlockState());
                    }
                } else {
                    for (int yy = suelo; yy < y; yy++) Caminos.cambiar(level, antes, new BlockPos(x, yy, z), relleno);
                    for (int dy = 1; dy <= 2; dy++) {
                        BlockPos q = new BlockPos(x, y + dy, z);
                        BlockState st = level.getBlockState(q);
                        if (!st.isAir() && st.canBeReplaced()) Caminos.cambiar(level, antes, q, Blocks.AIR.defaultBlockState());
                    }
                }
                Caminos.cambiar(level, antes, new BlockPos(x, y, z), capa);
                n++;
            }
            Obras.registrarCamino(level, p, antes);
            Bloques.aviso(p, "Terreno allanado (" + n + " columnas). Ctrl+Z para deshacer.", ChatFormatting.GOLD);
        } else {
            List<List<Bloque>> arboles = bosque(level, centro, radio, semilla, casas);
            for (List<Bloque> arbol : arboles) {
                Bloque base = arbol.get(0);
                Adornos.despejar(level, base.x() - 2, base.z() - 2, base.x() + 2, base.z() + 2, antes);
                Adornos.poner(level, arbol, antes);
            }
            Obras.registrarCamino(level, p, antes);
            Bloques.aviso(p, "Bosque plantado (" + arboles.size() + " árboles). Borrar lo quita · Ctrl+Z para deshacer.", ChatFormatting.GOLD);
        }
    }

    /** Copa aproximada de cada especie, para que no se monten unas sobre otras. */
    private static int copa(com.bejota.pincel.nucleo.Arboles.Especie e) {
        return switch (e) {
            case ROBLE_GRANDE -> 7;
            case CEREZO -> 6;
            case ROBLE, SAUCE, AZALEA -> 4;
            case ABEDUL, ABETO -> 3;
            case CIPRES -> 1;
        };
    }

    /**
     * Árboles del pincel de bosque (los mismos en la vista previa y en el servidor).
     * Cada clic es un tipo de bosque coherente (robledal, abetal, abedular o mixto) y los árboles
     * se separan según el tamaño de su copa, con claros entre ellos.
     */
    static List<List<Bloque>> bosque(Level level, BlockPos centro, int radio, long semilla, Set<Long> casas) {
        Random r = new Random(semilla);
        com.bejota.pincel.nucleo.Arboles.Especie ROBLE = com.bejota.pincel.nucleo.Arboles.Especie.ROBLE,
                ROBLE_G = com.bejota.pincel.nucleo.Arboles.Especie.ROBLE_GRANDE, ABEDUL = com.bejota.pincel.nucleo.Arboles.Especie.ABEDUL,
                CEREZO = com.bejota.pincel.nucleo.Arboles.Especie.CEREZO, SAUCE = com.bejota.pincel.nucleo.Arboles.Especie.SAUCE,
                ABETO = com.bejota.pincel.nucleo.Arboles.Especie.ABETO, CIPRES = com.bejota.pincel.nucleo.Arboles.Especie.CIPRES,
                AZALEA = com.bejota.pincel.nucleo.Arboles.Especie.AZALEA;
        Object[][] tipos = {
                {new com.bejota.pincel.nucleo.Arboles.Especie[]{ROBLE, ABEDUL, AZALEA, ROBLE_G}, new int[]{55, 25, 10, 10}},   // robledal
                {new com.bejota.pincel.nucleo.Arboles.Especie[]{ABETO, CIPRES, ABEDUL}, new int[]{70, 15, 15}},               // abetal
                {new com.bejota.pincel.nucleo.Arboles.Especie[]{ABEDUL, ROBLE, AZALEA}, new int[]{65, 25, 10}},               // abedular
                {new com.bejota.pincel.nucleo.Arboles.Especie[]{ROBLE, ABEDUL, ABETO, AZALEA, CEREZO, SAUCE}, new int[]{35, 25, 20, 12, 4, 4}}, // mixto
        };
        Object[] tipo = tipos[r.nextInt(tipos.length)];
        com.bejota.pincel.nucleo.Arboles.Especie[] especies = (com.bejota.pincel.nucleo.Arboles.Especie[]) tipo[0];
        int[] pesos = (int[]) tipo[1];
        List<int[]> puestos = new ArrayList<>(); // {x, z, copa}
        List<List<Bloque>> out = new ArrayList<>();
        int objetivo = Math.max(1, (int) (Math.PI * radio * radio / 60));
        for (int i = 0; i < objetivo * 30 && puestos.size() < objetivo; i++) {
            int q = r.nextInt(100), k = 0;
            while (k < pesos.length - 1 && q >= pesos[k]) q -= pesos[k++];
            com.bejota.pincel.nucleo.Arboles.Especie e = especies[k];
            int c = copa(e);
            double ang = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * Math.max(0, radio - c);
            int x = centro.getX() + (int) Math.round(Math.cos(ang) * d), z = centro.getZ() + (int) Math.round(Math.sin(ang) * d);
            boolean ok = true;
            for (int[] o : puestos) {
                double min = (o[2] + c) * 0.85 + 1; // las copas apenas se rozan
                if ((o[0] - x) * (o[0] - x) + (o[1] - z) * (o[1] - z) < min * min) { ok = false; break; }
            }
            if (!ok || casas.contains(GeneradorCasas.clave(Casillas.casilla(x), Casillas.casilla(z)))) continue;
            int y = Terreno.superficie(level, x, z);
            BlockState suelo = level.getBlockState(new BlockPos(x, y, z));
            if (!level.getFluidState(new BlockPos(x, y, z)).isEmpty()) continue;
            // no plantar encima de otro árbol ni de una casa
            if (suelo.is(net.minecraft.tags.BlockTags.LEAVES) || suelo.is(net.minecraft.tags.BlockTags.LOGS) || !level.getBlockState(new BlockPos(x, y + 1, z)).canBeReplaced()) continue;
            puestos.add(new int[]{x, z, c});
            List<Bloque> arbol = new ArrayList<>();
            arbol.add(new Bloque(x, y, z, suelo.is(Blocks.GRASS_BLOCK) ? "minecraft:grass_block[snowy=false]" : "minecraft:dirt"));
            arbol.addAll(com.bejota.pincel.nucleo.Arboles.generar(e, x, y + 1, z, r.nextLong()));
            // monte bajo alrededor
            for (int m = 0; m < 3; m++) {
                int bx = x + r.nextInt(5) - 2, bz = z + r.nextInt(5) - 2;
                if (bx == x && bz == z) continue;
                int by = Terreno.superficie(level, bx, bz) + 1;
                if (!level.getBlockState(new BlockPos(bx, by, bz)).isAir()) continue;
                String[] bajo = {"minecraft:fern", "minecraft:short_grass", "minecraft:azalea_leaves[distance=1,persistent=true,waterlogged=false]", "minecraft:fern"};
                arbol.add(new Bloque(bx, by, bz, bajo[r.nextInt(bajo.length)]));
            }
            out.add(arbol);
        }
        return out;
    }
}
