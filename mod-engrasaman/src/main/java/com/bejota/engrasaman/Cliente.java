package com.bejota.engrasaman;

import java.io.IOException;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

@EventBusSubscriber(modid = Engrasaman.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Cliente {
    private Cliente() {}

    @SubscribeEvent
    public static void renders(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Engrasaman.RANA.get(), RanaRender::new);
    }

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent e) throws IOException {
        e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "toon"),
                DefaultVertexFormat.NEW_ENTITY), s -> TiposToon.toon = s);
        e.registerShader(new ShaderInstance(e.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "contorno"),
                DefaultVertexFormat.NEW_ENTITY), s -> TiposToon.contorno = s);
    }
}
