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
        event.registerAboveAll(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "aviso_region"), AvisoRegion::dibujar);
    }

    @SubscribeEvent
    public static void pantallas(RegisterMenuScreensEvent event) {
        event.register(Registro.MENU_BANCO.get(), PantallaBanco::new);
    }
}
