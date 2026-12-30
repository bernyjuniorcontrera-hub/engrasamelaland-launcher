package com.bejota.artefactos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** El guantelete en la mano y la capa en la espalda, hechos con los mismos colores y partes que sus items. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class RenderAccesorios {
    private RenderAccesorios() {}

    static final ResourceLocation GUANTE = Artefactos.id("textures/entity/guante_brazo.png");
    static final ResourceLocation GUANTE_BRILLO = Artefactos.id("textures/entity/guante_brazo_brillo.png");
    static final ResourceLocation CAPA = Artefactos.id("textures/entity/capa_ceniza.png");

    private static HumanoidModel<LivingEntity> brazo;

    static HumanoidModel<LivingEntity> brazo() {
        if (brazo == null) brazo = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        return brazo;
    }

    static boolean puesto(LivingEntity e, net.minecraft.world.item.Item item) {
        return CuriosApi.getCuriosInventory(e).map(h -> h.isEquipped(item)).orElse(false);
    }

    /** Guantelete sobre el brazo derecho (tercera persona). */
    public static class Guante implements ICurioRenderer {
        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack ps,
                RenderLayerParent<T, M> padre, MultiBufferSource buf, int luz, float limbSwing, float limbSwingAmount,
                float pt, float edad, float yawCabeza, float pitchCabeza) {
            HumanoidModel<LivingEntity> b = brazo();
            if (padre.getModel() instanceof HumanoidModel h) h.copyPropertiesTo(b);
            b.setAllVisible(false);
            b.rightArm.visible = true;
            b.renderToBuffer(ps, buf.getBuffer(RenderType.armorCutoutNoCull(GUANTE)), luz, OverlayTexture.NO_OVERLAY);
            b.renderToBuffer(ps, buf.getBuffer(RenderType.eyes(GUANTE_BRILLO)), 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }

    /** El guantelete también en la mano de primera persona. */
    @SubscribeEvent
    public static void manoPrimeraPersona(RenderArmEvent e) {
        if (e.getArm() != HumanoidArm.RIGHT || !puesto(e.getPlayer(), Artefactos.GUANTE.get())) return;
        HumanoidModel<LivingEntity> b = brazo();
        b.attackTime = 0; b.crouching = false; b.swimAmount = 0;
        b.setupAnim(e.getPlayer(), 0, 0, 0, 0, 0);
        b.rightArm.xRot = 0;
        b.rightArm.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.armorCutoutNoCull(GUANTE)), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        b.rightArm.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.eyes(GUANTE_BRILLO)), 0xF000F0, OverlayTexture.NO_OVERLAY);
    }

    /** Capa de ceniza con capucha caída sobre los hombros, que ondea como la capa de Minecraft. */
    public static class Capa implements ICurioRenderer {
        private ModelPart modelo;

        private ModelPart modelo() {
            if (modelo != null) return modelo;
            MeshDefinition md = new MeshDefinition();
            PartDefinition r = md.getRoot();
            r.addOrReplaceChild("capa", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 16.0F, 1.0F), PartPose.ZERO);
            r.addOrReplaceChild("capucha", CubeListBuilder.create().texOffs(24, 0).addBox(-4.5F, -1.0F, -2.6F, 9.0F, 3.0F, 3.0F), PartPose.ZERO);
            modelo = LayerDefinition.create(md, 64, 32).bakeRoot();
            return modelo;
        }

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack ps,
                RenderLayerParent<T, M> padre, MultiBufferSource buf, int luz, float limbSwing, float limbSwingAmount,
                float pt, float edad, float yawCabeza, float pitchCabeza) {
            if (!(ctx.entity() instanceof Player p) || p.isInvisible()) return;
            ps.pushPose();
            if (!p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) ps.translate(0.0F, -0.053125F, 0.06875F);
            ps.translate(0.0F, 0.0F, 0.125F);
            double d0 = Mth.lerp(pt, p.xCloakO, p.xCloak) - Mth.lerp(pt, p.xo, p.getX());
            double d1 = Mth.lerp(pt, p.yCloakO, p.yCloak) - Mth.lerp(pt, p.yo, p.getY());
            double d2 = Mth.lerp(pt, p.zCloakO, p.zCloak) - Mth.lerp(pt, p.zo, p.getZ());
            float f = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
            double d3 = Mth.sin(f * ((float) Math.PI / 180F)), d4 = -Mth.cos(f * ((float) Math.PI / 180F));
            float f1 = Mth.clamp((float) d1 * 10.0F, -6.0F, 32.0F);
            float f2 = Mth.clamp((float) (d0 * d3 + d2 * d4) * 100.0F, 0.0F, 150.0F);
            float f3 = Mth.clamp((float) (d0 * d4 - d2 * d3) * 100.0F, -20.0F, 20.0F);
            float bob = Mth.lerp(pt, p.oBob, p.bob);
            f1 += Mth.sin(Mth.lerp(pt, p.walkDistO, p.walkDist) * 6.0F) * 32.0F * bob;
            if (p.isCrouching()) f1 += 25.0F;
            if (p == Minecraft.getInstance().player && ClienteArte.planeando)    // planeando: la capa se abre con el viento
                f2 = Math.max(f2, 70.0F + Mth.sin((p.tickCount + pt) * 0.9F) * 8.0F);
            ps.mulPose(Axis.XP.rotationDegrees(6.0F + f2 / 2.0F + f1));
            ps.mulPose(Axis.ZP.rotationDegrees(f3 / 2.0F));
            ps.mulPose(Axis.YP.rotationDegrees(180.0F - f3 / 2.0F));
            modelo().render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(CAPA)), luz, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
    }
}
