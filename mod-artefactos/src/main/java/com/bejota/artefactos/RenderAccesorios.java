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
    static final ResourceLocation CAPA = Artefactos.id("textures/entity/capa_ceniza.png");
    static final ResourceLocation BOTAS = Artefactos.id("textures/entity/botas_puestas.png");

    private static HumanoidModel<LivingEntity> brazo, piernas, cuello;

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

    /** Túnica de ceniza (como las túnicas de Iron's Spells): capucha con forro y pico, túnica con cinturón de soga,
     *  faldón hasta las rodillas en cada pierna (se mueve al andar) y mangas con puño ancho. */
    static HumanoidModel<LivingEntity> cuello() {
        if (cuello == null) cuello = modelo(64, r -> {
            r.addOrReplaceChild("head", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8, d(0.85F))
                    .texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, d(0.55F))
                    .texOffs(0, 16).addBox(-4, -7.9F, 4.33F, 8, 2, 2, d(0.84F)), PartPose.ZERO);
            r.addOrReplaceChild("body", CubeListBuilder.create()
                    .texOffs(0, 20).addBox(-4.5F, -0.3F, -2.5F, 9, 13, 5, d(0.25F))
                    .texOffs(24, 16).addBox(-1, 0.4F, -3.15F, 2, 2, 1), PartPose.ZERO);
            r.addOrReplaceChild("right_arm", CubeListBuilder.create()
                    .texOffs(44, 20).addBox(-3, -2, -2, 4, 6, 4, d(0.45F))
                    .texOffs(44, 30).addBox(-3.5F, 2.5F, -2.5F, 5, 2, 5, d(0.15F)), PartPose.offset(-5, 2, 0));
            r.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                    .texOffs(44, 20).addBox(-1, -2, -2, 4, 6, 4, d(0.45F))
                    .texOffs(44, 30).addBox(-1.5F, 2.5F, -2.5F, 5, 2, 5, d(0.15F)), PartPose.offset(5, 2, 0));
            r.addOrReplaceChild("right_leg", CubeListBuilder.create()
                    .texOffs(28, 20).addBox(-2, -0.5F, -2, 4, 7, 4, d(0.6F)), PartPose.offset(-1.9F, 12, 0));
            r.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                    .texOffs(28, 20).addBox(-2, -0.5F, -2, 4, 7, 4, d(0.6F)), PartPose.offset(1.9F, 12, 0));
        });
        return cuello;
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
        HumanoidModel<LivingEntity> c = cuello();
        c.attackTime = 0; c.crouching = false; c.swimAmount = 0;
        c.setupAnim(e.getPlayer(), 0, 0, 0, 0, 0);
        ModelPart brazo = e.getArm() == HumanoidArm.RIGHT ? c.rightArm : c.leftArm;
        brazo.xRot = 0;
        brazo.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(CAPA)), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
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

    /** Túnica de ceniza con capucha; al planear se abre por delante y la espalda se estira entre los brazos como un ala. */
    public static class Capa implements ICurioRenderer {
        private ModelPart modelo;

        private ModelPart modelo() {
            if (modelo != null) return modelo;
            MeshDefinition md = new MeshDefinition();
            PartDefinition r = md.getRoot();
            r.addOrReplaceChild("capa", CubeListBuilder.create().texOffs(0, 40).addBox(-5.0F, 0.0F, -1.0F, 10.0F, 16.0F, 1.0F), PartPose.ZERO);
            modelo = LayerDefinition.create(md, 64, 64).bakeRoot();
            return modelo;
        }

        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack ps,
                RenderLayerParent<T, M> padre, MultiBufferSource buf, int luz, float limbSwing, float limbSwingAmount,
                float pt, float edad, float yawCabeza, float pitchCabeza) {
            if (!(ctx.entity() instanceof Player p) || p.isInvisible()) return;
            HumanoidModel<LivingEntity> c = cuello();          // la túnica sigue la pose del jugador
            copiar(padre, c);
            float k = ClienteArte.abierta(p, pt);
            c.body.visible = c.head.visible = c.rightArm.visible = c.leftArm.visible = c.rightLeg.visible = c.leftLeg.visible = true;
            abrirBrazos(c, k);
            c.renderToBuffer(ps, buf.getBuffer(RenderType.entityCutoutNoCull(CAPA)), luz, OverlayTexture.NO_OVERLAY);
            if (k <= 0) return;
            // brazos del jugador abiertos (los normales se esconden en RenderPlayerEvent.Pre)
            if (padre.getModel() instanceof net.minecraft.client.model.PlayerModel<?> pm && p instanceof net.minecraft.client.player.AbstractClientPlayer ap) {
                abrirBrazos(pm, k);
                var piel = buf.getBuffer(RenderType.entityTranslucent(ap.getSkin().texture()));
                for (ModelPart b : new ModelPart[]{pm.rightArm, pm.leftArm, pm.rightSleeve, pm.leftSleeve}) {
                    boolean v = b.visible; b.visible = true;
                    b.render(ps, piel, luz, OverlayTexture.NO_OVERLAY);
                    b.visible = v;
                }
                c.rightArm.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(CAPA)), luz, OverlayTexture.NO_OVERLAY);
                c.leftArm.render(ps, buf.getBuffer(RenderType.entityCutoutNoCull(CAPA)), luz, OverlayTexture.NO_OVERLAY);
            }
            // la tela de la espalda estirada entre el hombro, la muñeca y el dobladillo: el "ala"
            float ang = 80F * k * Mth.DEG_TO_RAD, ondea = Mth.sin((p.tickCount + pt) * 0.8F) * 0.6F * k;
            var vc = buf.getBuffer(RenderType.entityCutoutNoCull(CAPA));
            ps.pushPose();
            c.body.translateAndRotate(ps);
            var pose = ps.last();
            for (int lado = -1; lado <= 1; lado += 2) {
                float mx = lado * (5F + 9.5F * Mth.sin(ang)), my = 2F + 9.5F * Mth.cos(ang);
                float[] A = {lado * 4.2F, 0.3F, 2.75F};
                float[] B = {mx, my, 2.2F + ondea};
                float[] C = {lado * (4.6F + 9F * k), 21F - 2F * k, 2.75F + ondea * 0.5F};
                float[] D = {0F, 21F, 2.75F};
                cuadro(vc, pose, A, B, C, D, luz, lado > 0);
            }
            ps.popPose();
        }

        /** Un cuadro de tela con la textura del paño de la túnica (fuera ceniza), por las dos caras. */
        private static void cuadro(com.mojang.blaze3d.vertex.VertexConsumer vc, PoseStack.Pose pose, float[] a, float[] b, float[] c, float[] d, int luz, boolean espejo) {
            float u0 = 40 / 64F, u1 = 50 / 64F, v0 = 41 / 64F, v1 = 55 / 64F;
            if (espejo) { float t = u0; u0 = u1; u1 = t; }
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], wx = d[0] - a[0], wy = d[1] - a[1], wz = d[2] - a[2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, nl = Mth.sqrt(nx * nx + ny * ny + nz * nz);
            if (nl < 1e-5F) return;
            nx /= nl; ny /= nl; nz /= nl;
            if (nz < 0) { nx = -nx; ny = -ny; nz = -nz; }          // las dos alas con la cara de fuera hacia la espalda: misma luz
            float[][] pts = {a, b, c, d}; float[][] uv = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
            for (int i = 0; i < 4; i++)
                vc.addVertex(pose, pts[i][0] / 16F, pts[i][1] / 16F, pts[i][2] / 16F).setColor(-1).setUv(uv[i][0], uv[i][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, nx, ny, nz);
        }
    }
}
