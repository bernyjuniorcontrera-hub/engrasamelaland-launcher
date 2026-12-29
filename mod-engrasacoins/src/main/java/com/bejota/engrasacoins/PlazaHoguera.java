package com.bejota.engrasacoins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * La plaza de la hoguera "terminada": círculo de tierra pisada y grava, anillo de piedra alrededor del fuego,
 * cuatro bancos de tronco tumbado, farolillos en postes, leña apilada y algo de vegetación en el borde.
 * Sigue el esquema típico de los campamentos de Minecraft (bancos de tronco en círculo alrededor de la fogata).
 */
public final class PlazaHoguera {
    private PlazaHoguera() {}

    /** c = el bloque del suelo bajo la hoguera (la hoguera va en c.above()). */
    public static void construir(ServerLevel n, BlockPos c) {
        RandomSource r = RandomSource.create(7);
        // suelo: hierba alrededor, círculo de radio 6 de camino, tierra gruesa y grava
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            double d = Math.sqrt(x * x + z * z);
            for (int y = 1; y <= 4; y++) n.setBlockAndUpdate(c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            n.setBlockAndUpdate(c.offset(x, -1, z), Blocks.DIRT.defaultBlockState());
            BlockState s;
            if (d <= 1.6) s = r.nextFloat() < 0.35f ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
            else if (d <= 2.4) s = r.nextFloat() < 0.5f ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
            else if (d <= 5.6) { float f = r.nextFloat(); s = f < 0.55f ? Blocks.DIRT_PATH.defaultBlockState() : f < 0.8f ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState(); }
            else if (d <= 6.4 && r.nextFloat() < 0.5f) s = Blocks.COARSE_DIRT.defaultBlockState();
            else s = Blocks.GRASS_BLOCK.defaultBlockState();
            n.setBlockAndUpdate(c.offset(x, 0, z), s);
        }
        // anillo de piedra bajo alrededor del fuego (losas)
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && z == 0) continue;
            BlockState losa = (r.nextFloat() < 0.4f ? Blocks.MOSSY_COBBLESTONE_SLAB : Blocks.COBBLESTONE_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            n.setBlockAndUpdate(c.offset(x, 1, z), losa);
        }
        n.setBlockAndUpdate(c.above(), Registro.HOGUERA.get().defaultBlockState());
        // cuatro bancos de tronco tumbado, de 3, a 3 bloques del fuego
        banco(n, c, Direction.NORTH); banco(n, c, Direction.SOUTH); banco(n, c, Direction.EAST); banco(n, c, Direction.WEST);
        // farolillos en postes en dos diagonales
        poste(n, c.offset(4, 1, -4)); poste(n, c.offset(-4, 1, 4));
        // leña apilada y un barril en las otras dos
        BlockState lena = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        n.setBlockAndUpdate(c.offset(4, 1, 4), lena); n.setBlockAndUpdate(c.offset(5, 1, 4), lena); n.setBlockAndUpdate(c.offset(4, 1, 5), lena);
        n.setBlockAndUpdate(c.offset(4, 2, 4), lena);
        n.setBlockAndUpdate(c.offset(-4, 1, -4), Blocks.BARREL.defaultBlockState());
        n.setBlockAndUpdate(c.offset(-5, 1, -4), Blocks.HAY_BLOCK.defaultBlockState());
        n.setBlockAndUpdate(c.offset(-4, 2, -4), Blocks.LANTERN.defaultBlockState());
        // borde: hierba alta, helechos y alguna flor
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d < 6.6 || d > 9.5) continue;
            if (!n.getBlockState(c.offset(x, 0, z)).is(Blocks.GRASS_BLOCK) || !n.getBlockState(c.offset(x, 1, z)).isAir()) continue;
            float f = r.nextFloat();
            BlockState p = f < 0.25f ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.35f ? Blocks.FERN.defaultBlockState() : f < 0.40f ? Blocks.DANDELION.defaultBlockState() : f < 0.43f ? Blocks.CORNFLOWER.defaultBlockState() : null;
            if (p != null) n.setBlockAndUpdate(c.offset(x, 1, z), p);
        }
    }

    private static void banco(ServerLevel n, BlockPos c, Direction lado) {
        Direction.Axis eje = lado.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
        BlockState tronco = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, eje);
        BlockPos medio = c.above().relative(lado, 3);
        Direction a = lado.getClockWise();
        for (int i = -1; i <= 1; i++) n.setBlockAndUpdate(medio.relative(a, i), tronco);
    }

    private static void poste(ServerLevel n, BlockPos p) {
        n.setBlockAndUpdate(p, Blocks.SPRUCE_FENCE.defaultBlockState());
        n.setBlockAndUpdate(p.above(), Blocks.SPRUCE_FENCE.defaultBlockState());
        n.setBlockAndUpdate(p.above(2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }
}
