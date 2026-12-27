package com.bejota.engrasaman;

import com.mojang.math.Axis;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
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

/** La rana con cel shade (shader propio) y contorno oscuro alrededor de la silueta. */
public class RanaRender extends GeoEntityRenderer<RanaEntity> {
    public RanaRender(EntityRendererProvider.Context ctx) {
        super(ctx, new RanaModelo());
        this.shadowRadius = 0.5f;
        addRenderLayer(new Manos(this));
        addRenderLayer(new GeoRenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, RanaEntity rana, BakedGeoModel modelo, RenderType tipo, MultiBufferSource buffers,
                               VertexConsumer buffer, float parcial, int luz, int overlay) {
                RenderType c = TiposToon.contorno(getTextureResource(rana));
                if (c == null) return;
                getRenderer().reRender(modelo, pose, buffers, rana, c, buffers.getBuffer(c), parcial, luz, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        });
    }

    /** Los objetos de las manos del que lleva la rana, en sus puños (huesos item_r / item_l). */
    private static final class Manos extends BlockAndItemGeoLayer<RanaEntity> {
        Manos(RanaRender r) { super(r); }

        private static boolean diestro(RanaEntity rana) {
            return rana.portador == null || rana.portador.getMainArm() == HumanoidArm.RIGHT;
        }

        @Override
        protected ItemStack getStackForBone(GeoBone hueso, RanaEntity rana) {
            if (rana.portador == null) return null;
            ItemStack principal = rana.portador.getMainHandItem(), otra = rana.portador.getOffhandItem();
            return switch (hueso.getName()) {
                case "item_r" -> diestro(rana) ? principal : otra;
                case "item_l" -> diestro(rana) ? otra : principal;
                default -> null;
            };
        }

        @Override
        protected ItemDisplayContext getTransformTypeForStack(GeoBone hueso, ItemStack stack, RanaEntity rana) {
            return hueso.getName().equals("item_l") ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        }

        @Override
        protected void renderStackForBone(PoseStack pose, GeoBone hueso, ItemStack stack, RanaEntity rana, MultiBufferSource buffers, float parcial, int luz, int overlay) {
            if (stack == null || stack.isEmpty()) return;
            pose.pushPose();
            // como el jugador de vanilla: el objeto sale del puño hacia delante
            pose.mulPose(Axis.XP.rotationDegrees(-90f));
            pose.translate(0, 0.05, -0.06);
            if (rana.portador != null) { float k = Portadores.de(rana.portador.getUUID()).objeto(); pose.scale(k, k, k); }   // /engrasaman objeto
            super.renderStackForBone(pose, hueso, stack, rana, buffers, parcial, luz, overlay);
            pose.popPose();
        }
    }

    @Override
    public RenderType getRenderType(RanaEntity rana, ResourceLocation textura, MultiBufferSource buffers, float parcial) {
        return TiposToon.toon(textura);
    }
}
