package com.bejota.engrasacoins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Tronco tumbado junto a la hoguera: bajito, con el corte a la vista; con clic derecho te sientas mirando al fuego. */
public class TroncoAsiento extends Block {
    public static final EnumProperty<Direction.Axis> EJE = BlockStateProperties.HORIZONTAL_AXIS;
    /** Lo alto del asiento (10 de 16). */
    public static final double ALTO = 10 / 16.0;
    private static final VoxelShape X = Block.box(0, 0, 3, 16, 10, 13), Z = Block.box(3, 0, 0, 13, 10, 16);

    public TroncoAsiento(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(EJE, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(EJE); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(EJE, c.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(EJE) == Direction.Axis.X ? X : Z;
    }
}
