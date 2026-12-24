package com.bejota.pincel;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Altura del suelo, igual en el cliente (vista previa) y en el servidor (construcción). */
public final class Terreno {
    private Terreno() {}

    /** Bloque de la superficie en (x, z), sin contar plantas, hierba alta ni hojas. */
    public static int superficie(Level level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
        while (y > level.getMinBuildHeight()) {
            BlockState st = level.getBlockState(new BlockPos(x, y, z));
            boolean planta = st.canBeReplaced() && st.getFluidState().isEmpty();
            if (planta || st.is(BlockTags.LEAVES) || st.isAir()) y--;
            else break;
        }
        return y;
    }

    /** Altura del suelo de una casa: la mediana del terreno bajo el rectángulo (no se hunde ni flota por un bache). */
    public static int baseCasa(Level level, int x0, int z0, int x1, int z1) {
        int n = 0;
        int[] alturas = new int[(x1 - x0 + 1) * (z1 - z0 + 1)];
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) alturas[n++] = superficie(level, x, z);
        java.util.Arrays.sort(alturas, 0, n);
        return alturas[n / 2];
    }
}
