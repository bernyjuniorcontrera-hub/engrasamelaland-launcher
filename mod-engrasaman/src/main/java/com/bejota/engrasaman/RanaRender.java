package com.bejota.engrasaman;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RanaRender extends GeoEntityRenderer<RanaEntity> {
    public RanaRender(EntityRendererProvider.Context ctx) {
        super(ctx, new RanaModelo());
        this.shadowRadius = 0.5f;
    }
}
