package com.bejota.engrasacoins;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BundleItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = EngrasaCoins.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Cliente {
    private Cliente() {}

    @SubscribeEvent
    public static void alIniciar(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(EngrasaCoins.MONEDERO.get(),
                ResourceLocation.withDefaultNamespace("filled"),
                (stack, level, entity, seed) -> BundleItem.getFullnessDisplay(stack)));
    }

    @SubscribeEvent
    public static void capasHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "contador_monedas"),
                HudMonedas::dibujar);
    }
}
