package com.bejota.pincel;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Pincel Medieval: una sola herramienta (como Axiom) para pintar casas medievales y trazar caminos. */
@Mod(PincelMedieval.MODID)
public class PincelMedieval {
    public static final String MODID = "pincelmedieval";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredItem<ItemPincel> PINCEL = ITEMS.register("pincel", () -> new ItemPincel(new Item.Properties().stacksTo(1)));

    public PincelMedieval(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(PincelMedieval::pestana);
        modBus.addListener(Paquetes::registrar);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) Obras.enviarA(p);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) Obras.enviarA(p);
        });
    }

    private static void pestana(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PINCEL.get());
        }
    }
}
