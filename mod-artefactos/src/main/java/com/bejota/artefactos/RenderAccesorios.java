package com.bejota.artefactos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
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
    static final ResourceLocation BOTAS = Artefactos.id("textures/entity/botas_puestas.png");

    private static HumanoidModel<LivingEntity> brazo, piernas, pose;

    /** Un HumanoidModel vacío donde solo una parte lleva cubos propios (así copia la pose del jugador). */
    private static HumanoidModel<LivingEntity> modelo(int alto, java.util.function.Consumer<PartDefinition> partes) {
        MeshDefinition md = HumanoidModel.createMesh(net.minecraft.client.model.geom.builders.CubeDeformation.NONE, 0);
        PartDefinition r = md.getRoot();
        r.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        r.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        r.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        r.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5, 2, 0));
        r.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5, 2, 0));
        r.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9F, 12, 0));
        r.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9F, 12, 0));
        partes.accept(r);
        return new HumanoidModel<>(LayerDefinition.create(md, 64, alto).bakeRoot());
    }

    private static net.minecraft.client.model.geom.builders.CubeDeformation d(float f) { return new net.minecraft.client.model.geom.builders.CubeDeformation(f); }

    /** Guantelete como los guantes de Artifacts: solo mano y muñeca, con placa en los nudillos. */
    static HumanoidModel<LivingEntity> brazo() {
        if (brazo == null) brazo = modelo(32, r -> r.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, 5, -2, 4, 5, 4, d(0.3F))
                .texOffs(0, 10).addBox(-3, 3.5F, -2, 4, 2, 4, d(0.6F))
                .texOffs(0, 17).addBox(-3, 7.5F, -3, 4, 2, 1, d(0.15F)), PartPose.offset(-5, 2, 0)));
        return brazo;
    }

    /** Botas altas de cuero con puntera y suela de hierro. */
    static HumanoidModel<LivingEntity> piernas() {
        if (piernas == null) piernas = modelo(32, r -> {
            CubeListBuilder bota = CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-2, 5, -2, 4, 7, 4, d(0.3F))
                    .texOffs(0, 11).addBox(-2, 4.5F, -2, 4, 2, 4, d(0.55F))
                    .texOffs(16, 0).addBox(-2, 9, -3, 4, 3, 1, d(0.3F))
                    .texOffs(16, 5).addBox(-2, 11.5F, -3, 4, 1, 5, d(0.35F));
            r.addOrReplaceChild("right_leg", bota, PartPose.offset(-1.9F, 12, 0));
            r.addOrReplaceChild("left_leg", bota, PartPose.offset(1.9F, 12, 0));
        });
        return piernas;
    }

    /** Solo las articulaciones (sin cubos): la capa copia aquí la pose del jugador y cuelga sus telas de cada parte. */
    static HumanoidModel<LivingEntity> pose() {
        if (pose == null) pose = modelo(32, r -> {});
        return pose;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void copiar(RenderLayerParent<?, ?> padre, HumanoidModel<LivingEntity> m) {
        if (padre.getModel() instanceof HumanoidModel h) h.copyPropertiesTo(m);
        m.setAllVisible(false);
    }

    /** Brazos abiertos a los lados mientras planea (k = cuánto está abierta la túnica). */
    static void abrirBrazos(HumanoidModel<?> m, float k) {
        if (k <= 0) return;
        float ang = 80F * k * Mth.DEG_TO_RAD;
        m.rightArm.xRot = Mth.lerp(k, m.rightArm.xRot, 0F); m.rightArm.yRot = 0; m.rightArm.zRot = ang;
        m.leftArm.xRot = Mth.lerp(k, m.leftArm.xRot, 0F); m.leftArm.yRot = 0; m.leftArm.zRot = -ang;
        if (m instanceof net.minecraft.client.model.PlayerModel<?> pm) { pm.rightSleeve.copyFrom(pm.rightArm); pm.leftSleeve.copyFrom(pm.leftArm); }
    }

    private static final java.util.Map<Integer, float[]> CABEZA = new java.util.HashMap<>();
    private static final java.util.Set<Integer> INCLINADOS = new java.util.HashSet<>();

    /** Planeando: el cuerpo se inclina hacia delante como Batman y se esconden los brazos normales (se dibujan abiertos con la túnica). */
    @SubscribeEvent
    public static void antesJugador(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre e) {
        Player p = e.getEntity();
        float k = ClienteArte.abierta(p, e.getPartialTick());
        if (k <= 0 || !puesto(p, Artefactos.CAPA.get())) return;
        var m = e.getRenderer().getModel();
        m.rightArm.visible = m.leftArm.visible = m.rightSleeve.visible = m.leftSleeve.visible = false;
        float yaw = Mth.rotLerp(e.getPartialTick(), p.yBodyRotO, p.yBodyRot);
        CABEZA.put(p.getId(), new float[]{p.getXRot(), p.xRotO});      // el cuerpo se tumba pero la cabeza sigue mirando al frente
        p.setXRot(p.getXRot() - 55F * k); p.xRotO -= 55F * k;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(0, 0.9, 0);
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        ps.mulPose(Axis.XP.rotationDegrees(65F * k));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.translate(0, -0.9, 0);
        INCLINADOS.add(p.getId());
    }

    @SubscribeEvent
    public static void despuesJugador(net.neoforged.neoforge.client.event.RenderPlayerEvent.Post e) {
        if (INCLINADOS.remove(e.getEntity().getId())) e.getPoseStack().popPose();
        float[] c = CABEZA.remove(e.getEntity().getId());
        if (c != null) { e.getEntity().setXRot(c[0]); e.getEntity().xRotO = c[1]; }
    }

    /** Botas puestas sobre los pies. */
    public static class Botas implements ICurioRenderer {
        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack ps,
                RenderLayerParent<T, M> padre, MultiBufferSource buf, int luz, float limbSwing, float limbSwingAmount,
                float pt, float edad, float yawCabeza, float pitchCabeza) {
            HumanoidModel<LivingEntity> m = piernas();
            copiar(padre, m);
            m.rightLeg.visible = m.leftLeg.visible = true;
            m.renderToBuffer(ps, buf.getBuffer(RenderType.entityCutoutNoCull(BOTAS)), luz, OverlayTexture.NO_OVERLAY);
        }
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
            copiar(padre, b);
            if (ctx.entity() instanceof Player pj) abrirBrazos(b, ClienteArte.abierta(pj, pt));
            b.rightArm.visible = true;
            b.renderToBuffer(ps, buf.getBuffer(RenderType.entityCutoutNoCull(GUANTE)), luz, OverlayTexture.NO_OVERLAY);
        }
    }

    /** El guantelete también en la mano de primera persona. */
    @SubscribeEvent
    public static void mangaPrimeraPersona(RenderArmEvent e) {
        if (!puesto(e.getPlayer(), Artefactos.CAPA.get())) return;
        HumanoidModel<LivingEntity> c = pose();
        c.attackTime = 0; c.crouching = false; c.swimAmount = 0;
        c.setupAnim(e.getPlayer(), 0, 0, 0, 0, 0);
        boolean der = e.getArm() == HumanoidArm.RIGHT;
        ModelPart brazo = der ? c.rightArm : c.leftArm;
        brazo.xRot = 0;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        brazo.translateAndRotate(ps);
        RenderCapa.pieza(ps, e.getMultiBufferSource(), der ? MallaCapa.BRAZO_D : MallaCapa.BRAZO_I, e.getPackedLight());
        ps.popPose();
    }

    @SubscribeEvent
    public static void manoPrimeraPersona(RenderArmEvent e) {
        if (e.getArm() != HumanoidArm.RIGHT || !puesto(e.getPlayer(), Artefactos.GUANTE.get())) return;
        HumanoidModel<LivingEntity> b = brazo();
        b.attackTime = 0; b.crouching = false; b.swimAmount = 0;
        b.setupAnim(e.getPlayer(), 0, 0, 0, 0, 0);
        b.rightArm.xRot = 0;
        b.rightArm.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(GUANTE)), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
    }

    /** Capa de ceniza con capucha: el dibujo está en RenderCapa. */
    public static class Capa implements ICurioRenderer {
        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack ps,
                RenderLayerParent<T, M> padre, MultiBufferSource buf, int luz, float limbSwing, float limbSwingAmount,
                float pt, float edad, float yawCabeza, float pitchCabeza) {
            if (!(ctx.entity() instanceof Player p) || p.isInvisible()) return;
            HumanoidModel<LivingEntity> c = pose();
            copiar(padre, c);
            float k = ClienteArte.abierta(p, pt);
            abrirBrazos(c, k);
            if (k > 0 && padre.getModel() instanceof net.minecraft.client.model.PlayerModel<?> pm && p instanceof net.minecraft.client.player.AbstractClientPlayer ap) {
                // brazos del jugador abiertos (los normales se esconden en RenderPlayerEvent.Pre)
                abrirBrazos(pm, k);
                var piel = buf.getBuffer(RenderType.entityTranslucent(ap.getSkin().texture()));
                for (ModelPart b : new ModelPart[]{pm.rightArm, pm.leftArm, pm.rightSleeve, pm.leftSleeve}) {
                    boolean v = b.visible; b.visible = true;
                    b.render(ps, piel, luz, OverlayTexture.NO_OVERLAY);
                    b.visible = v;
                }
            }
            RenderCapa.dibujar(p, c, ps, buf, luz, k, limbSwingAmount, pt);
        }
    }
}
