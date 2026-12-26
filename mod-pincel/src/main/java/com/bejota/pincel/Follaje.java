package com.bejota.pincel;

import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.bejota.pincel.nucleo.Ruido;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plantas del pueblo: hierba, helechos, flores y arbustos sobre la hierba que queda libre.
 * Junto a las casas hay más flores (arriates); en las afueras, matorral en manchas, como en el campo.
 */
final class Follaje {
    private Follaje() {}

    private static final String[] FLORES = {"poppy", "dandelion", "cornflower", "oxeye_daisy", "azure_bluet", "allium",
            "white_tulip", "pink_tulip", "orange_tulip", "lily_of_the_valley"};
    private static final String[] ALTAS = {"rose_bush", "lilac", "peony"};
    private static final String HOJAS = "[distance=1,persistent=true,waterlogged=false]";

    /**
     * @param dentro   radio del casco (dentro de la muralla): flores de jardín
     * @param fuera    radio hasta donde llegan las plantas
     * @param ocupado  calles, plaza, muralla y construcciones: ahí no se planta
     * @param piezas   huellas de las construcciones (para los arriates junto a las paredes)
     */
    static int plantar(ServerLevel level, int cx, int cz, int dentro, int fuera, Set<Long> ocupado, Set<Long> piezas,
                       Map<BlockPos, BlockState> antes, Random r) {
        int puestas = 0;
        for (int x = cx - fuera; x <= cx + fuera; x++) for (int z = cz - fuera; z <= cz + fuera; z++) {
            double d = Math.hypot(x - cx, z - cz);
            if (d > fuera) continue;
            long k = Pueblo.k(x, z);
            if (ocupado.contains(k)) continue;
            int y = Terreno.superficie(level, x, z);
            BlockPos suelo = new BlockPos(x, y, z), arriba = suelo.above();
            if (!level.getBlockState(suelo).is(Blocks.GRASS_BLOCK) || !level.getBlockState(arriba).isAir()) continue;
            boolean junto = cerca(piezas, x, z, 2);
            double mancha = Ruido.azar(x >> 3, z >> 3, 77);          // manchas de unos 8 bloques
            double q = r.nextDouble();
            String planta = null;
            if (d <= dentro) {
                if (junto) {           // arriates pegados a las casas
                    if (q < 0.16) planta = flor(r);
                    else if (q < 0.21) planta = arbusto(r);
                    else if (q < 0.30) planta = "minecraft:short_grass";
                } else {
                    if (q < 0.035) planta = flor(r);
                    else if (q < 0.045) planta = arbusto(r);
                    else if (q < 0.20) planta = "minecraft:short_grass";
                    else if (q < 0.22) planta = "minecraft:fern";
                }
            } else {
                double dens = mancha > 0.55 ? 1.0 : 0.35;              // en las manchas, matorral espeso
                if (q < 0.03 * dens) planta = arbusto(r);
                else if (q < 0.07 * dens) planta = r.nextInt(5) == 0 ? "minecraft:sweet_berry_bush[age=3]" : flor(r);
                else if (q < 0.10 * dens) planta = "minecraft:fern";
                else if (q < 0.15 * dens) planta = "alta:minecraft:tall_grass";
                else if (q < 0.42 * dens) planta = "minecraft:short_grass";
            }
            if (planta == null) continue;
            puestas += poner(level, arriba, planta, antes, r);
        }
        return puestas;
    }

    private static String flor(Random r) {
        if (r.nextInt(6) == 0) return "alta:minecraft:" + ALTAS[r.nextInt(ALTAS.length)];
        return "minecraft:" + FLORES[r.nextInt(FLORES.length)];
    }

    private static String arbusto(Random r) {
        String hoja = switch (r.nextInt(4)) {
            case 0 -> "minecraft:azalea_leaves";
            case 1 -> "minecraft:flowering_azalea_leaves";
            case 2 -> "minecraft:spruce_leaves";
            default -> "minecraft:oak_leaves";
        };
        return "arbusto:" + hoja + HOJAS;
    }

    private static int poner(ServerLevel level, BlockPos pos, String planta, Map<BlockPos, BlockState> antes, Random r) {
        if (planta.startsWith("alta:")) {
            String id = planta.substring(5);
            if (!level.getBlockState(pos.above()).isAir()) return 0;
            Caminos.cambiar(level, antes, pos, Bloques.estado(level, id + "[half=lower]"));
            Caminos.cambiar(level, antes, pos.above(), Bloques.estado(level, id + "[half=upper]"));
            return 1;
        }
        if (planta.startsWith("arbusto:")) {
            String id = planta.substring(8);
            Caminos.cambiar(level, antes, pos, Bloques.estado(level, id));
            if (r.nextInt(3) == 0 && level.getBlockState(pos.above()).isAir()) Caminos.cambiar(level, antes, pos.above(), Bloques.estado(level, id));
            return 1;
        }
        Caminos.cambiar(level, antes, pos, Bloques.estado(level, planta));
        return 1;
    }

    private static boolean cerca(Set<Long> piezas, int x, int z, int r) {
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (piezas.contains(Pueblo.k(x + a, z + b))) return true;
        return false;
    }
}
