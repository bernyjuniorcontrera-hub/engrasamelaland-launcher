package com.bejota.engrasacoins;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La hoguera de los cuentos: troncos, piedras y fuego propios. Con CUENTO el fuego se vuelve blanco y plata.
 * BRILLO es la luz que da (el ritual la hace parpadear).
 */
public class HogueraCuentos extends Block {
    public static final BooleanProperty CUENTO = BooleanProperty.create("cuento");
    public static final IntegerProperty BRILLO = IntegerProperty.create("brillo", 8, 15);
    /** Lo alto de las llamas del cuento: 0 normal, 1 y 2 crecen con la historia, 3 el estallido del viaje. */
    public static final IntegerProperty ALTURA = IntegerProperty.create("altura", 0, 3);
    /** El color del fuego del cuento (el de la tapa de su grimorio: CatalogoCuentos.Cuento.indice). */
    public static final IntegerProperty TONO = IntegerProperty.create("tono", 0, 3);
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 7, 16);

    public HogueraCuentos(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(CUENTO, false).setValue(BRILLO, 14).setValue(ALTURA, 0).setValue(TONO, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CUENTO, BRILLO, ALTURA, TONO);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORMA;
    }

    /** Se apunta dónde está cada hoguera del pueblo (el amuleto de la hoguera te lleva a la más cercana). */
    @Override
    protected void onPlace(BlockState s, Level l, BlockPos p, BlockState antes, boolean movido) {
        super.onPlace(s, l, p, antes, movido);
        if (l instanceof net.minecraft.server.level.ServerLevel sl && sl.dimension() == Level.OVERWORLD) ObjetosDiarios.Hogueras.de(sl.getServer()).poner(p);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos p, BlockState nuevo, boolean movido) {
        // durante el ritual una fogata normal se cambia por la hoguera y luego se devuelve: esa sigue siendo la hoguera del pueblo
        if (l instanceof net.minecraft.server.level.ServerLevel sl && !(nuevo.getBlock() instanceof HogueraCuentos) && !(nuevo.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock))
            ObjetosDiarios.Hogueras.de(sl.getServer()).quitar(p);
        super.onRemove(s, l, p, nuevo, movido);
    }

    /** Chispas, humo y crepitar propios mientras arde. */
    @Override
    public void animateTick(BlockState s, Level nivel, BlockPos p, RandomSource r) {
        double x = p.getX() + 0.5, y = p.getY() + 0.5, z = p.getZ() + 0.5;
        if (r.nextInt(3) == 0) nivel.addParticle(Particulas.HUMO.get(), x + r.nextGaussian() * 0.15, y + 0.4, z + r.nextGaussian() * 0.15, 0, 0.03, 0);
        if (r.nextInt(s.getValue(CUENTO) ? 1 : 3) == 0)
            nivel.addParticle(Particulas.CHISPA.get(), x + r.nextGaussian() * 0.2, y + 0.2, z + r.nextGaussian() * 0.2, r.nextGaussian() * 0.01, 0.05 + r.nextFloat() * 0.05, r.nextGaussian() * 0.01);
        if (r.nextInt(45) == 0)   // trozos de 3 s del crepitar, cada ~2 s de media
            nivel.playLocalSound(x, y, z, Sonidos.HOGUERA_CREPITAR.get(), SoundSource.BLOCKS, 0.5f + r.nextFloat() * 0.2f, 0.95f + r.nextFloat() * 0.1f, false);
    }
}
