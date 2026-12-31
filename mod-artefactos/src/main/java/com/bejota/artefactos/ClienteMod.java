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
        e.enqueueWork(() -> ItemProperties.register(Artefactos.ESPADA.get(), Artefactos.id("calor"), (s, nivel, quien, semilla) -> EspadaBrasas.fase(s) / 3f));
        e.enqueueWork(() -> ItemProperties.register(Artefactos.ESCUDO.get(), net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking"),
                (s, nivel, quien, semilla) -> quien != null && quien.isUsingItem() && quien.getUseItem() == s ? 1f : 0f));
        e.enqueueWork(() -> {
            top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(Artefactos.GUANTE.get(), RenderAccesorios.Guante::new);
            top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(Artefactos.CAPA.get(), RenderAccesorios.Capa::new);
            top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(Artefactos.BOTAS.get(), RenderAccesorios.Botas::new);
        });
    }

    @SubscribeEvent
    public static void extensiones(net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) {
        e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            private RenderEscudo r;
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (r == null) r = new RenderEscudo();
                return r;
            }
        }, Artefactos.ESCUDO.get());
    }

    @SubscribeEvent
    public static void capas(RegisterGuiLayersEvent e) {
        e.registerAbove(VanillaGuiLayers.CROSSHAIR, Artefactos.id("artefactos_hud"), ClienteArte::hud);
    }
}
