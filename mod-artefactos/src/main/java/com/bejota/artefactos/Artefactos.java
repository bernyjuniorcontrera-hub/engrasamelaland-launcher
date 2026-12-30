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
                    .displayItems((p, o) -> { o.accept(BOTAS.get()); o.accept(CAPA.get()); o.accept(GUANTE.get()); o.accept(ESCUDO.get()); })
                    .build());

    public Artefactos(IEventBus bus) {
        ITEMS.register(bus);
        Particulas.TIPOS.register(bus);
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

    /** Bloque de piedra (o algo que se pica con pico: ladrillo, menas, pizarra...) pegado al jugador, a la altura de los pies o del pecho. */
    public static net.minecraft.core.BlockPos paredEscalable(net.minecraft.world.entity.player.Player p) {
        double r = p.getBbWidth() / 2 + 0.12;
        for (double y : new double[]{0.2, 1.1})
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(p.getX() + d.getStepX() * r, p.getY() + y, p.getZ() + d.getStepZ() * r);
                if (b.equals(p.blockPosition().above(y > 1 ? 1 : 0))) continue;
                net.minecraft.world.level.block.state.BlockState st = p.level().getBlockState(b);
                if (st.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE) && st.isCollisionShapeFullBlock(p.level(), b)) return b;
            }
        return null;
    }
}
