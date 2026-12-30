package com.bejota.engrasacoins;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Bloque del banco, su menú y la cuenta de cada jugador. */
public final class Registro {
    private Registro() {}

    public static final DeferredRegister.Blocks BLOQUES = DeferredRegister.createBlocks(EngrasaCoins.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EngrasaCoins.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, EngrasaCoins.MODID);
    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTIDADES = DeferredRegister.create(Registries.ENTITY_TYPE, EngrasaCoins.MODID);
    public static final DeferredRegister<AttachmentType<?>> ADJUNTOS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EngrasaCoins.MODID);

    /** Irrompible en supervivencia (como la roca madre): solo se quita en creativo. */
    public static final DeferredBlock<BloqueBanco> BANCO = BLOQUES.register("banco",
            () -> new BloqueBanco(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1f, 3600000f).sound(SoundType.STONE)));
    public static final DeferredBlock<HogueraCuentos> HOGUERA = BLOQUES.register("hoguera_cuentos",
            () -> new HogueraCuentos(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.PODZOL).strength(2.0f).noOcclusion()
                    .sound(net.minecraft.world.level.block.SoundType.WOOD)
                    .lightLevel(s -> s.getValue(HogueraCuentos.BRILLO))));
    public static final DeferredBlock<TroncoAsiento> TRONCO = BLOQUES.register("tronco_asiento",
            () -> new TroncoAsiento(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).noOcclusion().sound(SoundType.WOOD)));
    public static final DeferredBlock<AtrilCuento> ATRIL = BLOQUES.register("atril_cuento",
            () -> new AtrilCuento(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1f, 3600000f).noOcclusion()
                    .sound(SoundType.STONE).lightLevel(s -> 7)));
    public static final DeferredItem<BlockItem> ATRIL_ITEM = ITEMS.register("atril_cuento", () -> new BlockItem(ATRIL.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> HOGUERA_ITEM = ITEMS.register("hoguera_cuentos", () -> new BlockItem(HOGUERA.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> TRONCO_ITEM = ITEMS.register("tronco_asiento", () -> new BlockItem(TRONCO.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> BANCO_ITEM = ITEMS.register("banco", () -> new BlockItem(BANCO.get(), new Item.Properties()));

    /** Hoguera de los cuentos: el asiento invisible y el libro. */
    public static final Supplier<net.minecraft.world.entity.EntityType<Asiento>> ASIENTO = ENTIDADES.register("asiento",
            () -> net.minecraft.world.entity.EntityType.Builder.<Asiento>of(Asiento::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.01f, 0.01f).noSummon().clientTrackingRange(8).build("asiento"));
    public static final DeferredItem<LibroCuentos> LIBRO = ITEMS.register("libro_cuentos",
            () -> new LibroCuentos(new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    public static final DeferredItem<UltimaHoja> HOJA = ITEMS.register("ultima_hoja",
            () -> new UltimaHoja(new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    /** Objetos de la cadena de cuentos: cada uno sale al acabar un cuento y abre el atril del siguiente. */
    public static final DeferredItem<ObjetoCuento> CORONA = ITEMS.register("corona_rey",
            () -> new ObjetoCuento(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON), "cripta", "bosque"));
    public static final DeferredItem<ObjetoCuento> SEMILLA = ITEMS.register("semilla_susurro",
            () -> new ObjetoCuento(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON), "bosque", "barco"));
    public static final DeferredItem<ObjetoCuento> BRUJULA = ITEMS.register("brujula_negra",
            () -> new ObjetoCuento(new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON), "barco", "volcan"));

    public static final DeferredItem<BrasaRegreso> BRASA = ITEMS.register("brasa_regreso",
            () -> new BrasaRegreso(new Item.Properties().stacksTo(1).component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));

    public static final Supplier<MenuType<MenuMonedero>> MENU_MONEDERO = MENUS.register("monedero",
            () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(MenuMonedero::new));

    public static final Supplier<MenuType<MenuBanco>> MENU_BANCO = MENUS.register("banco", () -> new MenuType<>(MenuBanco::new, FeatureFlags.DEFAULT_FLAGS));

    /** Se guarda con el jugador y no se pierde al morir. */
    public static final Supplier<AttachmentType<Cuenta>> CUENTA = ADJUNTOS.register("cuenta",
            () -> AttachmentType.builder(() -> Cuenta.VACIA).serialize(Cuenta.CODEC).copyOnDeath().build());

    public static void registrar(IEventBus bus) {
        BLOQUES.register(bus);
        ITEMS.register(bus);
        MENUS.register(bus);
        ENTIDADES.register(bus);
        ADJUNTOS.register(bus);
        bus.addListener(Registro::pestana);
        bus.addListener(Registro::nombreMonedero);
    }

    /** La bolsa de Treasure2 se llama Monedero Engrasacoins en todas partes. */
    private static void nombreMonedero(net.neoforged.neoforge.event.ModifyDefaultComponentsEvent e) {
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("treasure2", "pouch");
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) return;
        e.modify(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id),
                b -> b.set(net.minecraft.core.component.DataComponents.ITEM_NAME, net.minecraft.network.chat.Component.translatable("item.engrasacoins.monedero")));
    }

    private static void pestana(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) { e.accept(BANCO_ITEM.get()); e.accept(HOGUERA_ITEM.get()); e.accept(TRONCO_ITEM.get()); e.accept(ATRIL_ITEM.get()); }
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) { e.accept(CORONA.get()); e.accept(SEMILLA.get()); e.accept(BRUJULA.get()); }
    }
}
