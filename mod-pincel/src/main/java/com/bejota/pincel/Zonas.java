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

    /**
     * Árboles del pincel de bosque (los mismos en la vista previa y en el servidor): árboles reales
     * (plantillas), separados según el tamaño de su copa para que no se monten.
     */
    static List<List<Bloque>> bosque(Level level, BlockPos centro, int radio, long semilla, Set<Long> casas) {
        Random r = new Random(semilla);
        List<com.bejota.pincel.nucleo.Plantillas.Plantilla> tipos = com.bejota.pincel.nucleo.Plantillas.conRol("arbol");
        List<int[]> puestos = new ArrayList<>(); // {x, z, copa}
        List<List<Bloque>> out = new ArrayList<>();
        if (tipos.isEmpty()) return out;
        int objetivo = Math.max(1, (int) (Math.PI * radio * radio / 70));
        for (int i = 0; i < objetivo * 30 && puestos.size() < objetivo; i++) {
            var pl = tipos.get(r.nextInt(tipos.size()));
            int g = r.nextInt(4);
            int c = Math.max(2, Math.min(pl.ancho, pl.largo) / 2 - 1);
            double ang = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()) * Math.max(0, radio - c);
            int x = centro.getX() + (int) Math.round(Math.cos(ang) * d), z = centro.getZ() + (int) Math.round(Math.sin(ang) * d);
            boolean ok = true;
            for (int[] o : puestos) {
                double min = (o[2] + c) * 0.8 + 1;
                if ((o[0] - x) * (o[0] - x) + (o[1] - z) * (o[1] - z) < min * min) { ok = false; break; }
            }
            if (!ok || casas.contains(GeneradorCasas.clave(Casillas.casilla(x), Casillas.casilla(z)))) continue;
            int y = Terreno.superficie(level, x, z);
            BlockState suelo = level.getBlockState(new BlockPos(x, y, z));
            if (!level.getFluidState(new BlockPos(x, y, z)).isEmpty()) continue;
            if (!suelo.is(net.minecraft.tags.BlockTags.DIRT)) continue;
            puestos.add(new int[]{x, z, c});
            List<Bloque> arbol = new ArrayList<>();
            arbol.add(new Bloque(x, y, z, suelo.is(Blocks.GRASS_BLOCK) ? "minecraft:grass_block[snowy=false]" : "minecraft:dirt"));
            for (Bloque b : com.bejota.pincel.nucleo.Plantillas.generar(pl, x - pl.anchoGirado(g) / 2, y, z - pl.largoGirado(g) / 2, g)) {
                if (b.y() <= y && !b.estado().contains("log") && !b.estado().contains("wood")) continue;
                arbol.add(b);
            }
            out.add(arbol);
        }
        return out;
    }
}
