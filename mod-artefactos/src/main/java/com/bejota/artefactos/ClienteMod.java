package com.bejota.artefactos;

import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Registros del cliente: el calor del escudo en su textura y la capa del HUD. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClienteMod {
    private ClienteMod() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> ItemProperties.register(Artefactos.ESCUDO.get(), Artefactos.id("calor"), (s, nivel, quien, semilla) -> {
            int c = EscudoBrasas.calor(s);
            return c >= EscudoBrasas.MAX ? 1f : c >= 1 ? 0.5f : 0f;
        }));
    }

    @SubscribeEvent
    public static void capas(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.CROSSHAIR, Artefactos.id("artefactos_hud"), ClienteArte::hud);
    }
}
