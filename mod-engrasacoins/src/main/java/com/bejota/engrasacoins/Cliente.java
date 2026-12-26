package com.bejota.engrasacoins;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = EngrasaCoins.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Cliente {
    private Cliente() {}

    @SubscribeEvent
    public static void capasHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "contador_monedas"),
                HudMonedas::dibujar);
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "waypoints"), Marcas::dibujar);
    }

    /** Eventos del juego en el cliente: cada tick mira si cambiaron tus monedas. */
    @EventBusSubscriber(modid = EngrasaCoins.MODID, value = Dist.CLIENT)
    public static final class Juego {
        private Juego() {}

        @SubscribeEvent
        static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
            HudMonedas.tick();
            Marcas.tick();
        }

        @SubscribeEvent
        static void mundo(net.neoforged.neoforge.client.event.RenderLevelStageEvent e) {
            Marcas.capturar(e);
        }
    }

    @SubscribeEvent
    public static void pantallas(RegisterMenuScreensEvent event) {
        event.register(Registro.MENU_BANCO.get(), PantallaBanco::new);
    }
}
