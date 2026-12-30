package com.bejota.engrasacoins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La hoguera terminada en su claro: tierra alrededor del fuego, cuatro troncos tumbados para sentarse, leña apilada
 * y hierba, helechos y abetos en el borde (como la imagen de referencia del usuario).
 */
public final class PlazaHoguera {
    private PlazaHoguera() {}

    /** c = el bloque del suelo bajo la hoguera (la hoguera va en c.above()). */
    public static void construir(ServerLevel n, BlockPos c) {
        RandomSource r = RandomSource.create(7);
        // suelo: claro de tierra (tierra gruesa, tierra pisada y algo de grava) con hierba alrededor
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            double d = Math.sqrt(x * x + z * z) + r.nextFloat() * 0.8;
            for (int y = 1; y <= 6; y++) n.setBlockAndUpdate(c.offset(x, y, z), Blocks.AIR.defaultBlockState());
            n.setBlockAndUpdate(c.offset(x, -1, z), Blocks.DIRT.defaultBlockState());
            BlockState s;
            if (d <= 2.2) s = Blocks.COARSE_DIRT.defaultBlockState();
            else if (d <= 4.6) { float f = r.nextFloat(); s = f < 0.7f ? Blocks.COARSE_DIRT.defaultBlockState() : f < 0.9f ? Blocks.PACKED_MUD.defaultBlockState() : Blocks.GRAVEL.defaultBlockState(); }
            else if (d <= 5.6 && r.nextFloat() < 0.5f) s = Blocks.COARSE_DIRT.defaultBlockState();
            else s = Blocks.GRASS_BLOCK.defaultBlockState();
            n.setBlockAndUpdate(c.offset(x, 0, z), s);
        }
        n.setBlockAndUpdate(c.above(), Registro.HOGUERA.get().defaultBlockState());
        Cuentos.Hogueras.de(n.getServer()).poner(n, c.above());   // cuenta como hoguera de los cuentos (asientos, ritual y humo)
        // cuatro troncos tumbados para sentarse, uno por lado, a 3 bloques del fuego
        for (Direction lado : Direction.Plane.HORIZONTAL) {
            Direction.Axis eje = lado.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z;
            n.setBlockAndUpdate(c.above().relative(lado, 3), Registro.TRONCO.get().defaultBlockState().setValue(TroncoAsiento.EJE, eje));
        }
        // leña apilada a un lado
        BlockState lena = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        n.setBlockAndUpdate(c.offset(4, 1, 4), lena); n.setBlockAndUpdate(c.offset(5, 1, 4), lena); n.setBlockAndUpdate(c.offset(4, 2, 4), lena);
        // borde: hierba alta, helechos, arbustos y abetos detrás, como un claro del bosque
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d < 5.8 || d > 9.5) continue;
            if (!n.getBlockState(c.offset(x, 0, z)).is(Blocks.GRASS_BLOCK) || !n.getBlockState(c.offset(x, 1, z)).isAir()) continue;
            float f = r.nextFloat();
            BlockState p = f < 0.3f ? Blocks.SHORT_GRASS.defaultBlockState() : f < 0.42f ? Blocks.FERN.defaultBlockState() : f < 0.47f ? Blocks.SWEET_BERRY_BUSH.defaultBlockState() : null;
            if (p != null) n.setBlockAndUpdate(c.offset(x, 1, z), p);
        }
        for (int[] a : new int[][]{{-8, -6}, {-3, -9}, {3, -9}, {8, -5}, {-9, 1}}) abeto(n, c.offset(a[0], 1, a[1]), r);
    }

    private static void abeto(ServerLevel n, BlockPos p, RandomSource r) {
        int alto = 6 + r.nextInt(3);
        BlockState hoja = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        for (int y = 0; y < alto; y++) n.setBlockAndUpdate(p.above(y), Blocks.SPRUCE_LOG.defaultBlockState());
        for (int y = 2; y <= alto; y++) {
            int rad = y == alto ? 0 : (alto - y) % 2 == 0 ? 1 : 2;
            if (y > alto - 2) rad = Math.min(rad, 1);
            for (int x = -rad; x <= rad; x++) for (int z = -rad; z <= rad; z++) {
                if (Math.abs(x) + Math.abs(z) > rad + 1 || (x == 0 && z == 0 && y < alto)) continue;
                BlockPos q = p.offset(x, y, z);
                if (n.getBlockState(q).isAir()) n.setBlockAndUpdate(q, hoja);
            }
        }
        n.setBlockAndUpdate(p.above(alto), hoja);
        n.setBlockAndUpdate(p.above(alto + 1), hoja);
    }

}
