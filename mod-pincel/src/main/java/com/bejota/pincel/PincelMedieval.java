package com.bejota.pincel;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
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
        modBus.addListener(PincelMedieval::paquetes);
    }

    private static void paquetes(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Seleccion.TYPE, Seleccion.CODEC, Seleccion::recibir);
    }

    private static void pestana(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PINCEL.get());
        }
    }
}
