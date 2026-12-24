package com.bejota.pincel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Eliminador de maleza y árboles: dentro de un círculo quita hierba alta, flores, arbustos, setas y los árboles
 * enteros (tronco y hojas, aunque la copa se salga del círculo). Lo mismo calcula la vista previa del cliente y
 * lo que borra el servidor. Nunca toca lo que esté dentro de una casa hecha con el pincel.
 */
public final class Limpieza {
    private Limpieza() {}

    public static final int MAX_BLOQUES = 8000;

    public static boolean maleza(BlockState st) {
        if (st.isAir() || !st.getFluidState().isEmpty()) return false;
        return st.is(BlockTags.REPLACEABLE_BY_TREES) || st.is(BlockTags.FLOWERS) || st.is(BlockTags.SAPLINGS)
                || st.is(Blocks.SWEET_BERRY_BUSH) || st.is(Blocks.DEAD_BUSH) || st.is(Blocks.BROWN_MUSHROOM) || st.is(Blocks.RED_MUSHROOM)
                || st.is(Blocks.SHORT_GRASS) || st.is(Blocks.TALL_GRASS) || st.is(Blocks.FERN) || st.is(Blocks.LARGE_FERN)
                || st.is(Blocks.SUGAR_CANE) || st.is(Blocks.PUMPKIN) || st.is(Blocks.MELON) || st.canBeReplaced();
    }

    public static boolean arbol(BlockState st) {
        return st.is(BlockTags.LOGS) || st.is(BlockTags.LEAVES) || st.is(Blocks.VINE) || st.is(Blocks.COCOA)
                || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK) || st.is(Blocks.MUSHROOM_STEM)
                || st.is(Blocks.BAMBOO) || st.is(Blocks.BEE_NEST) || st.is(Blocks.MOSS_CARPET) || st.is(Blocks.HANGING_ROOTS)
                || st.is(Blocks.MANGROVE_ROOTS) || st.is(Blocks.SPORE_BLOSSOM);
    }

    /**
     * Bloques a quitar en el círculo de radio 'radio' alrededor de 'centro', de arriba abajo.
     * 'protegido' (x, z) dice qué columnas no se tocan (las casas del pincel).
     */
    public static List<BlockPos> zona(Level level, BlockPos centro, int radio, BiPredicate<Integer, Integer> protegido) {
        Set<BlockPos> quitar = new HashSet<>();
        ArrayDeque<BlockPos> arboles = new ArrayDeque<>();
        int r2 = radio * radio;
        for (int dx = -radio; dx <= radio; dx++) {
            for (int dz = -radio; dz <= radio; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                int x = centro.getX() + dx, z = centro.getZ() + dz;
                if (protegido.test(x, z)) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
                int fondo = Math.max(level.getMinBuildHeight(), centro.getY() - 24);
                for (; y > fondo; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState st = level.getBlockState(p);
                    if (st.isAir()) continue;
                    if (arbol(st)) { if (quitar.add(p)) arboles.add(p); continue; }
                    if (maleza(st)) { quitar.add(p); continue; }
                    break; // suelo
                }
            }
        }
        // el resto de cada árbol tocado: tronco y hojas conectados, aunque se salgan del círculo
        int lim = radio + 8;
        while (!arboles.isEmpty() && quitar.size() < MAX_BLOQUES) {
            BlockPos p = arboles.poll();
            for (int ox = -1; ox <= 1; ox++) for (int oy = -1; oy <= 1; oy++) for (int oz = -1; oz <= 1; oz++) {
                BlockPos v = p.offset(ox, oy, oz);
                if (quitar.contains(v)) continue;
                if (Math.abs(v.getX() - centro.getX()) > lim || Math.abs(v.getZ() - centro.getZ()) > lim || Math.abs(v.getY() - centro.getY()) > 48) continue;
                if (protegido.test(v.getX(), v.getZ())) continue;
                BlockState st = level.getBlockState(v);
                if (arbol(st) || (st.is(Blocks.SNOW) && oy > 0)) { quitar.add(v); arboles.add(v); }
            }
        }
        List<BlockPos> lista = new ArrayList<>(quitar);
        lista.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
        return lista.size() > MAX_BLOQUES ? lista.subList(0, MAX_BLOQUES) : lista;
    }
}
