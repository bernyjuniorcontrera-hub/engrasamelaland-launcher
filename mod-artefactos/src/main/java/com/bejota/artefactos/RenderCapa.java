package com.bejota.artefactos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * La Capa de ceniza puesta, con la forma del item: capucha, broche, dos mitades abiertas por delante y la espalda con el
 * borde quemado. La tela de los hombros va con los brazos; la de la espalda se levanta con el aire al correr y al caer,
 * y al planear se estira hasta las muñecas.
 */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
final class RenderCapa {
    private RenderCapa() {}

    private static final ResourceLocation TEX = Artefactos.id("textures/entity/capa_ceniza.png");
    private static final ResourceLocation TEX_LUZ = Artefactos.id("textures/entity/capa_ceniza_luz.png");
    private static final float LADO = 128F;

    // ---------- el aire: cuánto levanta la caída la tela de cada jugador (0 a 1), suavizado por tick ----------

    private static final java.util.Map<Integer, float[]> AIRE = new java.util.HashMap<>();

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) { AIRE.clear(); return; }
        if (mc.isPaused()) return;
        AIRE.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        for (Player p : mc.level.players()) {
            if (ClienteArte.abierta(p, 1) > 0) p.walkAnimation.setSpeed(0);          // planeando no se corre en el aire
            float cae = p.onGround() || p.isInWater() ? 0 : Mth.clamp((float) (p.yo - p.getY() - 0.25) * 1.3F, 0F, 1F);
            float[] a = AIRE.computeIfAbsent(p.getId(), i -> new float[2]);
            a[0] = a[1];
            a[1] = Mth.lerp(cae > a[1] ? 0.22F : 0.35F, a[1], cae);
        }
    }

    // ---------- dibujo ----------

    private static final int COMPLETA = 0, BRASAS = 1;

    static void pieza(PoseStack ps, MultiBufferSource buf, float[] m, int luz) {
        fijas(buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), ps.last(), m, luz, COMPLETA);
        fijas(buf.getBuffer(RenderType.entityCutoutNoCull(TEX_LUZ)), ps.last(), m, LightTexture.FULL_BRIGHT, BRASAS);
    }

    /** Dos pasadas: la tela con la luz del sitio y encima solo las brasas, siempre encendidas. */
    static void dibujar(Player p, HumanoidModel<LivingEntity> c, PoseStack ps, MultiBufferSource buf, int luz, float k, float andar, float pt) {
        todo(p, c, ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), luz, k, andar, pt, COMPLETA);
        todo(p, c, ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEX_LUZ)), LightTexture.FULL_BRIGHT, k, andar, pt, BRASAS);
    }

    private static void todo(Player p, HumanoidModel<LivingEntity> c, PoseStack ps, VertexConsumer vc, int luz, float k, float andar, float pt, int pasada) {
        // con armadura puesta la capa va un poco más holgada para que no asome
        boolean casco = !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), peto = !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
        ps.pushPose(); c.head.translateAndRotate(ps);
        if (casco) { ps.translate(0, -0.25F, 0); ps.scale(1.09F, 1.09F, 1.09F); ps.translate(0, 0.25F, 0); }
        fijas(vc, ps.last(), MallaCapa.CAPUCHA, luz, pasada); ps.popPose();
        for (int s = -1; s <= 1; s += 2) {
            ps.pushPose(); (s < 0 ? c.rightArm : c.leftArm).translateAndRotate(ps);
            if (peto) { ps.translate(0, -0.035F, 0); ps.scale(1.16F, 1.1F, 1.2F); }
            fijas(vc, ps.last(), s < 0 ? MallaCapa.BRAZO_D : MallaCapa.BRAZO_I, luz, pasada); ps.popPose();
        }
        ps.pushPose(); c.body.translateAndRotate(ps);
        if (peto) ps.scale(1.04F, 1F, 1.22F);
        fijas(vc, ps.last(), MallaCapa.CUELLO, luz, pasada);
        telas(p, ps.last(), vc, luz, k, andar, pt, pasada);
        ps.popPose();
    }

    private static void telas(Player p, PoseStack.Pose pose, VertexConsumer vc, int luz, float g, float andar, float pt, int pasada) {
        float[] a = AIRE.getOrDefault(p.getId(), new float[2]);
        float v = Mth.lerp(pt, a[0], a[1]) * (1 - g), t = p.tickCount + pt;
        float ondea = Mth.sin(t * (g > 0.5F ? 0.5F : 0.75F)) * Math.max(g, v);
        // al correr la tela se va hacia atrás, como la capa de Minecraft
        float corre = 0;
        if (p instanceof net.minecraft.client.player.AbstractClientPlayer ap) {
            double dx = Mth.lerp(pt, ap.xCloakO, ap.xCloak) - Mth.lerp(pt, p.xo, p.getX()), dz = Mth.lerp(pt, ap.zCloakO, ap.zCloak) - Mth.lerp(pt, p.zo, p.getZ());
            float yaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
            corre = Mth.clamp((float) (dx * Mth.sin(yaw) - dz * Mth.cos(yaw)), 0F, 1.4F) * 0.55F * (1 - g);
        }
        if (p.isCrouching()) corre *= 0.3F;
        float paso = Mth.clamp(andar, 0F, 1F) * (1 - g) * (1 - v);
        float th = Math.min(1.45F, 1.45F * v + corre) + ondea * 0.05F + 0.02F * Mth.sin(t * 0.09F), tf = v - ondea * 0.05F;
        float ze = 3 + 20.5F * Mth.sin(th + 0.09F), ye = 0.2F + 20.5F * Mth.cos(th + 0.09F);
        float yf = 0.4F + 17.3F * Mth.cos(tf * 0.8F), zf = -3.7F - 8.4F * Mth.sin(tf * 0.8F) - 1.6F * paso;
        float recoge = 1 - Mth.clamp((Math.max(th - 0.35F, 0) + g * 2) * 2F, 0F, 1F);     // el costado se recoge cuando la espalda se levanta
        for (int s = -1; s <= 1; s += 2) {
            float[] A = {s * 5F, 0.4F, -2.8F}, B = {s * 0.7F, 0.6F, -2.95F};
            float[] D = {s * (6 + 3 * g + 7 * v), yf, zf + 0.6F * g}, E = {s * (1.9F + 4 * g + 6 * v), yf + 0.5F, zf - 0.4F};
            if (s < 0) tela(vc, pose, A, B, E, D, MallaCapa.FRENTE_D, MallaCapa.FRENTE_D_F, 0, 0, -1, luz, pasada);
            else tela(vc, pose, B, A, D, E, MallaCapa.FRENTE_I, MallaCapa.FRENTE_I_F, 0, 0, -1, luz, pasada);
            if (recoge > 0.02F) {
                float[] T = {s * 5F, 0.4F, 3F}, F = {s * (6.8F + 2 * v), ye - 2, ze}, G = D;
                float[] F2 = mezcla(T, F, recoge), G2 = mezcla(A, G, recoge);
                if (s < 0) tela(vc, pose, T, A, G2, F2, MallaCapa.COSTADO, MallaCapa.COSTADO_F, s, 0, 0, luz, pasada);
                else tela(vc, pose, A, T, F2, G2, MallaCapa.COSTADO, MallaCapa.COSTADO_F, s, 0, 0, luz, pasada);
            }
        }
        if (g <= 0.02F) {                                             // la espalda, curvada por tramos
            int n = 4, h = MallaCapa.ESPALDA[3];
            for (int i = 0; i < n; i++) {
                int f0 = i * h / n, f1 = (i + 1) * h / n;
                float[] r0 = fila(f0 / (float) h, th, v, ondea), r1 = fila(f1 / (float) h, th, v, ondea);
                tela(vc, pose, new float[]{r0[0], r0[1], r0[2]}, new float[]{-r0[0], r0[1], r0[2]}, new float[]{-r1[0], r1[1], r1[2]}, new float[]{r1[0], r1[1], r1[2]},
                        trozo(MallaCapa.ESPALDA, f0, f1), trozo(MallaCapa.ESPALDA_F, f0, f1), 0, -0.3F, 1, luz, pasada);
            }
        } else {                                                      // planeando: de los hombros a las muñecas
            float ang = 80F * g * Mth.DEG_TO_RAD, m = Math.min(1F, g * 1.6F);
            for (int s = -1; s <= 1; s += 2) {
                float wx = s * (5 + 4 * Mth.cos(ang) + 8.5F * Mth.sin(ang)), wy = 2 + 8.5F * Mth.cos(ang) - 4 * Mth.sin(ang);
                float[] W = {Mth.lerp(m, s * 5F, wx), Mth.lerp(m, 0.2F, wy), 3.2F}, O = {0, 0.2F, 3.1F};
                float[] P = {s * (6.8F + 6.2F * g), 20 - ondea * 0.4F, 4.4F + ondea * 1.2F}, Q = {0, 21, 4 + ondea * 0.5F};
                if (s > 0) tela(vc, pose, W, O, Q, P, MallaCapa.ALA_I, MallaCapa.ALA_I_F, 0, 0, 1, luz, pasada);
                else tela(vc, pose, O, W, P, Q, MallaCapa.ALA_D, MallaCapa.ALA_D_F, 0, 0, 1, luz, pasada);
            }
        }
    }

    /** Medio ancho, alto y fondo de la espalda a la altura q (0 hombros, 1 borde). */
    private static float[] fila(float q, float th, float v, float ondea) {
        float an = (th + 0.09F) * (0.55F + 0.45F * q);
        return new float[]{5 + 1.8F * q + 2 * v * q, 0.2F + 20.5F * q * Mth.cos(an), 3 + 20.5F * q * Mth.sin(an) + ondea * Mth.sin(q * 5) * 0.8F};
    }

    private static int[] trozo(int[] r, int f0, int f1) { return new int[]{r[0], r[1] + f0, r[2], f1 - f0}; }

    private static float[] mezcla(float[] a, float[] b, float k) { return new float[]{Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2])}; }

    /** Una tela con su cara de fuera y el forro un pelo más adentro; (ox,oy,oz) dice hacia dónde queda fuera. */
    private static void tela(VertexConsumer vc, PoseStack.Pose pose, float[] tl, float[] tr, float[] br, float[] bl, int[] fuera, int[] forro, float ox, float oy, float oz, int luz, int pasada) {
        float ux = tr[0] - tl[0], uy = tr[1] - tl[1], uz = tr[2] - tl[2], wx = bl[0] - tl[0], wy = bl[1] - tl[1], wz = bl[2] - tl[2];
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, l = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-4F) return;
        nx /= l; ny /= l; nz /= l;
        if (nx * ox + ny * oy + nz * oz < 0) { nx = -nx; ny = -ny; nz = -nz; }
        int h = fuera[3], paso = 3;
        for (int f = pasada == BRASAS ? Math.max(0, h - 6) : 0; f < h; f += paso) {      // por filas: así la tela no se quiebra en diagonal
            int f2 = Math.min(h, f + paso);
            float[] a = mezcla(tl, bl, f / (float) h), b = mezcla(tr, br, f / (float) h), c = mezcla(tr, br, f2 / (float) h), d = mezcla(tl, bl, f2 / (float) h);
            cuadro(vc, pose, a, b, c, d, nx, ny, nz, 0, fuera[0], fuera[1] + f, fuera[0] + fuera[2], fuera[1] + f2, luz);
            if (pasada == COMPLETA) cuadro(vc, pose, a, b, c, d, -nx, -ny, -nz, 0.12F, forro[0], forro[1] + f, forro[0] + forro[2], forro[1] + f2, luz);
        }
    }

    private static void cuadro(VertexConsumer vc, PoseStack.Pose pose, float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, float sale, float u0, float v0, float u1, float v1, int luz) {
        punto(vc, pose, a, nx, ny, nz, sale, u0, v0, luz); punto(vc, pose, b, nx, ny, nz, sale, u1, v0, luz);
        punto(vc, pose, c, nx, ny, nz, sale, u1, v1, luz); punto(vc, pose, d, nx, ny, nz, sale, u0, v1, luz);
    }

    private static void punto(VertexConsumer vc, PoseStack.Pose pose, float[] p, float nx, float ny, float nz, float sale, float u, float v, int luz) {
        vc.addVertex(pose, (p[0] + nx * sale) / 16F, (p[1] + ny * sale) / 16F, (p[2] + nz * sale) / 16F).setColor(-1).setUv(u / LADO, v / LADO)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, nx, ny, nz);
    }

    private static void fijas(VertexConsumer vc, PoseStack.Pose pose, float[] m, int luz, int pasada) {
        for (int i = 0; i < m.length; i += MallaCapa.FILA) {
            if (pasada == BRASAS && m[i + 19] == 0) continue;
            for (int k = 0; k < 4; k++) {
                float u = m[i + (k == 0 || k == 3 ? 15 : 17)], v = m[i + (k < 2 ? 16 : 18)];
                vc.addVertex(pose, m[i + k * 3] / 16F, m[i + k * 3 + 1] / 16F, m[i + k * 3 + 2] / 16F).setColor(-1).setUv(u / LADO, v / LADO)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(pose, m[i + 12], m[i + 13], m[i + 14]);
            }
        }
    }
}
