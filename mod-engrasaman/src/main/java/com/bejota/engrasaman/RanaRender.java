package com.bejota.engrasaman;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** La rana con cel shade (shader propio: luz en bandas duras). */
public class RanaRender extends GeoEntityRenderer<RanaEntity> {
    public RanaRender(EntityRendererProvider.Context ctx) {
        super(ctx, new RanaModelo());
        this.shadowRadius = 0.5f;
    }

    @Override
    public RenderType getRenderType(RanaEntity rana, ResourceLocation textura, MultiBufferSource buffers, float parcial) {
        return TiposToon.toon(textura);
    }
}
