package com.bejota.artefactos;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.theillusivec4.curios.api.CuriosApi;

/** Artefactos de la Hoguera: botas del salto de chispa, capa de ceniza, guantelete del tizón y escudo de brasas. */
@Mod(Artefactos.MODID)
public class Artefactos {
    public static final String MODID = "artefactos";
    public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(MODID);

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredItem<EspadaBrasas> ESPADA = ITEMS.register("espada_brasas", () -> new EspadaBrasas(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final DeferredRegister.Blocks BLOQUES = DeferredRegister.createBlocks(MODID);
    /** Roca agrietada: no se rompe con nada salvo la embestida del Escudo de brasas (puzzle de las mazmorras). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.Block> ROCA = BLOQUES.register("roca_agrietada",
            () -> new net.minecraft.world.level.block.Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS)
                    .strength(-1.0F, 3600000.0F).lightLevel(st -> 4).noLootTable()));
    /** Caja pesada: no se rompe; solo se mueve a puñetazos con el Guantelete del tizón (puzzle del Barco). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.Block> CAJA = BLOQUES.register("caja_pesada",
            () -> new net.minecraft.world.level.block.Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BARREL)
                    .strength(-1.0F, 3600000.0F).noLootTable()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CAJA_ITEM = ITEMS.registerSimpleBlockItem("caja_pesada", CAJA);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> ROCA_ITEM = ITEMS.registerSimpleBlockItem("roca_agrietada", ROCA);
    /** Hierro de brasas: sale bajo la capa 0, suelta pepitas y 9 hacen un lingote (esquinas de la Espada de brasas). */
    public static final net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.Block> MENA = mena("mena_hierro_brasas", net.minecraft.world.level.block.Blocks.DIAMOND_ORE);
    public static final net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.Block> MENA_PROFUNDA = mena("mena_profunda_hierro_brasas", net.minecraft.world.level.block.Blocks.DEEPSLATE_DIAMOND_ORE);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> MENA_ITEM = ITEMS.registerSimpleBlockItem("mena_hierro_brasas", MENA);
    public static final DeferredItem<net.minecraft.world.item.BlockItem> MENA_PROFUNDA_ITEM = ITEMS.registerSimpleBlockItem("mena_profunda_hierro_brasas", MENA_PROFUNDA);
    public static final DeferredItem<Item> PEPITA = ITEMS.registerSimpleItem("pepita_hierro_brasas");
    public static final DeferredItem<Item> LINGOTE = ITEMS.registerSimpleItem("lingote_hierro_brasas", new Item.Properties().rarity(Rarity.UNCOMMON));
    private static net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.Block> mena(String n, net.minecraft.world.level.block.Block como) {
        return BLOQUES.register(n, () -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(2, 5),
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(como)));
    }
    public static final DeferredRegister<CreativeModeTab> PESTANAS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<Accesorio> BOTAS = ITEMS.register("botas_chispa",
            () -> new Accesorio(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), "botas_chispa"));
    public static final DeferredItem<Accesorio> CAPA = ITEMS.register("capa_ceniza",
            () -> new Accesorio(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), "capa_ceniza"));
    public static final DeferredItem<Accesorio> GUANTE = ITEMS.register("guantelete_tizon",
            () -> new Accesorio(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), "guantelete_tizon"));
    public static final DeferredItem<EscudoBrasas> ESCUDO = ITEMS.register("escudo_brasas",
            () -> new EscudoBrasas(new Item.Properties().durability(420).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PESTANA = PESTANAS.register("artefactos",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.artefactos"))
                    .icon(() -> new ItemStack(ESCUDO.get()))
                    .displayItems((p, o) -> { o.accept(BOTAS.get()); o.accept(CAPA.get()); o.accept(GUANTE.get()); o.accept(ESCUDO.get()); o.accept(ESPADA.get()); o.accept(MENA_ITEM.get()); o.accept(MENA_PROFUNDA_ITEM.get()); o.accept(PEPITA.get()); o.accept(LINGOTE.get()); o.accept(ROCA_ITEM.get()); o.accept(CAJA_ITEM.get()); })
                    .build());

    public Artefactos(IEventBus bus) {
        BLOQUES.register(bus);
        ITEMS.register(bus);
        Particulas.TIPOS.register(bus);
        Sonidos.SONIDOS.register(bus);
        PESTANAS.register(bus);
        bus.addListener(Red::registrar);
    }

    public static ResourceLocation id(String n) { return ResourceLocation.fromNamespaceAndPath(MODID, n); }

    /** ¿Lleva puesto este accesorio en un hueco de Curios? */
    public static boolean lleva(LivingEntity e, Item item) {
        if (e == null) return false;
        if (e.getMainHandItem().is(item) || e.getOffhandItem().is(item)) return true;   // también en la mano
        return CuriosApi.getCuriosInventory(e).map(h -> h.isEquipped(item)).orElse(false);
    }
}
