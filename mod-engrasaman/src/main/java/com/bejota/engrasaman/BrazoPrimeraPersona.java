package com.bejota.engrasaman;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** En primera persona, con la rana puesta, se ve su brazo (manga azul, puño dorado, mano de sapo amarilla) en vez del tuyo. */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class BrazoPrimeraPersona {
    private BrazoPrimeraPersona() {}

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "textures/entity/brazo.png");
    private static final ResourceLocation TEX_MALO = ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "textures/entity/brazo_embarraman.png");
    private static ModelPart derecho, izquierdo;

    private static ModelPart hacer(boolean der) {
        MeshDefinition malla = new MeshDefinition();
        float x0 = der ? -2.5f : -0.5f;     // mismo punto de giro que el brazo del jugador (hombro en ±5, 2)
        malla.getRoot().addOrReplaceChild("brazo", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(x0, -2, -1.5f, 3, 7, 3)                         // manga
                        .texOffs(0, 10).addBox(x0 - 0.5f, 4.5f, -2, 4, 1, 4, new CubeDeformation(0))  // puño dorado
                        .texOffs(12, 0).addBox(x0, 5.5f, -1.5f, 3, 3, 3, new CubeDeformation(0.25f)),  // mano de sapo
                PartPose.offset(der ? -5 : 5, 2, 0));
        return LayerDefinition.create(malla, 32, 16).bakeRoot().getChild("brazo");
    }

    @SubscribeEvent
    public static void brazo(RenderArmEvent e) {
        if (!Portadores.PUESTOS.contains(e.getPlayer().getUUID())) return;
        if (derecho == null) { derecho = hacer(true); izquierdo = hacer(false); }
        ModelPart m = e.getArm() == HumanoidArm.RIGHT ? derecho : izquierdo;
        m.xRot = 0; m.yRot = 0; m.zRot = e.getArm() == HumanoidArm.RIGHT ? 0.1f : -0.1f;
        RenderType tipo = RenderType.entityCutoutNoCull(Portadores.de(e.getPlayer().getUUID()).malo() ? TEX_MALO : TEX);   // sin cel shade
        m.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(tipo), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        e.setCanceled(true);
    }
}
