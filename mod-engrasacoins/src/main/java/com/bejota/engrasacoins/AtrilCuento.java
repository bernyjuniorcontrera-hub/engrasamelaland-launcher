package com.bejota.engrasacoins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * El atril del cuento: pedestal de piedra con escalón, columna y atril inclinado con el grimorio abierto,
 * y dos velas con llama de cuento (como los pedestales con libro de los juegos de fantasía).
 * Al final de cada mazmorra guarda la última hoja del cuento.
 */
public class AtrilCuento extends HorizontalDirectionalBlock {
    public static final com.mojang.serialization.MapCodec<AtrilCuento> CODEC = simpleCodec(AtrilCuento::new);
    private static final VoxelShape FORMA = Shapes.or(Block.box(1, 0, 1, 15, 2, 15), Block.box(6, 2, 6, 10, 11, 10), Block.box(1, 11, 3, 15, 14.5, 13.5));

    public AtrilCuento(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }

    /** Motas de luz que salen de las páginas. */
    @Override
    public void animateTick(BlockState s, Level n, BlockPos p, RandomSource r) {
        if (r.nextInt(3) == 0)
            n.addParticle(Particulas.MOTA.get(), p.getX() + 0.5 + r.nextGaussian() * 0.15, p.getY() + 0.95, p.getZ() + 0.5 + r.nextGaussian() * 0.15, 0, 0.02, 0);
    }
}
