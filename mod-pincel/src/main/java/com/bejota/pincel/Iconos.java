package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Iconos (bloques de Minecraft) para las herramientas, tejados y caminos del menú y del modo construcción. */
final class Iconos {
    private Iconos() {}

    static ItemStack herramienta(Modo m) {
        return new ItemStack(switch (m) {
            case CASA -> Items.SPRUCE_DOOR;
            case PORCHE -> Items.SPRUCE_FENCE;
            case MARQUESINA -> Items.SPRUCE_SLAB;
            case BORRADOR -> Items.SHEARS;
            case TEJADO -> Items.DEEPSLATE_TILE_STAIRS;
            case CAMINO -> Items.DIRT_PATH;
            case DECORAR -> Items.LANTERN;
            case TRAZADO -> Items.STONE_BRICK_WALL;
            case ALDEA -> Items.BELL;
            case TERRENO -> Items.IRON_SHOVEL;
            case BOSQUE -> Items.OAK_SAPLING;
        });
    }

    static ItemStack tejado(GeneradorCasas.Tejado t) {
        String base = t.principal();
        if (base == null) return new ItemStack(Items.BRUSH);
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(base + "_stairs"));
        return new ItemStack(item == Items.AIR ? Items.OAK_STAIRS : item);
    }

    static ItemStack camino(GeneradorCaminos.Estilo e) {
        return switch (e) {
            case AZAR -> new ItemStack(Items.BRUSH);
            case TIERRA -> new ItemStack(Items.DIRT_PATH);
            case PIEDRA -> new ItemStack(Items.COBBLESTONE);
            case ADOQUIN -> new ItemStack(Items.STONE_BRICKS);
            case SILVESTRE -> new ItemStack(Items.MOSS_BLOCK);
            case CALZADA -> new ItemStack(Items.POLISHED_ANDESITE);
            case SENDERO -> new ItemStack(Items.GRAVEL);
            case BARRO -> new ItemStack(Items.MUD_BRICKS);
            case CALLE_CENTRO -> new ItemStack(Items.ANDESITE);
            case CALLE_TIERRA -> new ItemStack(Items.COARSE_DIRT);
            case CALLE_REAL -> new ItemStack(Items.BRICKS);
        };
    }

    static ItemStack edificio(com.bejota.pincel.nucleo.GeneradorCasas.TipoEdificio t) {
        return switch (t) {
            case AZAR -> new ItemStack(Items.BRUSH);
            case CASA -> new ItemStack(Items.WHITE_BED);
            case TABERNA -> new ItemStack(Items.BARREL);
            case HERRERIA -> new ItemStack(Items.ANVIL);
            case GRANERO -> new ItemStack(Items.HAY_BLOCK);
            case TORRE -> new ItemStack(Items.STONE_BRICKS);
            case CAPILLA -> new ItemStack(Items.BELL);
            case MERCADO -> new ItemStack(Items.PUMPKIN);
            case BANCO -> new ItemStack(Items.GOLD_BLOCK);
        };
    }

    static ItemStack pieza(com.bejota.pincel.nucleo.Piezas.Pieza p) {
        return new ItemStack(switch (p) {
            case POZO -> Items.CAULDRON;
            case FUENTE -> Items.WATER_BUCKET;
            case FAROLA -> Items.LANTERN;
            case BANCO -> Items.SPRUCE_STAIRS;
            case CARRETA -> Items.HAY_BLOCK;
            case HUERTO -> Items.WHEAT;
            case CORRAL -> Items.SPRUCE_FENCE_GATE;
            case LENA -> Items.SPRUCE_LOG;
            case ESPANTAPAJAROS -> Items.CARVED_PUMPKIN;
            case PUESTO -> Items.YELLOW_WOOL;
            case ARBOL -> Items.OAK_SAPLING;
            case CEMENTERIO -> Items.CANDLE;
            case MACIZO -> Items.POPPY;
            case MESA -> Items.OAK_PRESSURE_PLATE;
            case MOLINO -> Items.WHITE_WOOL;
            case MUELLE -> Items.OAK_BOAT;
            case TENDEDERO -> Items.CHAIN;
            case ARBOL_GRANDE -> Items.CHERRY_SAPLING;
            case FLORES -> Items.LILAC;
            case MANTA -> Items.WHITE_CARPET;
            case CAMPO -> Items.WHEAT_SEEDS;
            case ESTANQUE -> Items.LILY_PAD;
        });
    }

    static ItemStack trazado(com.bejota.pincel.nucleo.Trazados.Estilo e) {
        return new ItemStack(switch (e) {
            case MURALLA -> Items.STONE_BRICK_WALL;
            case EMPALIZADA -> Items.SPRUCE_LOG;
            case CERCA -> Items.SPRUCE_FENCE;
            case SETO -> Items.OAK_LEAVES;
        });
    }

    static ItemStack tamano(com.bejota.pincel.nucleo.PlanAldea.Tamano t) {
        return new ItemStack(switch (t) {
            case PEQUENA -> Items.OAK_SAPLING;
            case MEDIANA -> Items.SPRUCE_DOOR;
            case GRANDE -> Items.BELL;
            case PUEBLO -> Items.STONE_BRICKS;
        });
    }

    static final int[] RADIOS = {4, 8, 12, 16};

    static ItemStack radio(int r) {
        return new ItemStack(r <= 4 ? Items.SHORT_GRASS : r <= 8 ? Items.FERN : r <= 12 ? Items.OAK_SAPLING : Items.OAK_LOG);
    }

    static String descripcionTejado(GeneradorCasas.Tejado t) {
        return t == GeneradorCasas.Tejado.AZAR ? "Al azar: cada casa sale con su propio estilo (maderas, paredes, ventanas y tejado)"
                : "Tejado de " + t.nombre.toLowerCase() + ", con varias tejas mezcladas y el borde de madera";
    }

    static String descripcionCamino(GeneradorCaminos.Estilo e) {
        return e == GeneradorCaminos.Estilo.AZAR ? "Al azar: cada camino sale con su material, ancho y adornos"
                : "Camino de " + e.nombre.toLowerCase() + " (el ancho, el bordillo y los adornos cambian cada vez)";
    }
}
