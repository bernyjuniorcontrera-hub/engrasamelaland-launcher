package com.bejota.engrasaman;

import com.mojang.math.Axis;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Quien lleva la rana de CPM se mueve de una pieza: al caminar se tambalea entera de lado a lado, al ritmo de los pasos,
 * y al agacharse se inclina entera hacia delante desde los pies (Minecraft ya no dobla sus partes por separado, ver
 * SinAgacharPartes). Todo gira alrededor de los pies y mirando hacia donde mira el cuerpo.
 */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class PosturaRana {
    private PosturaRana() {}

    static final float BALANCEO = 6f;      // grados de lado a lado al caminar
    static final float INCLINACION = 10f;  // grados hacia delante al agacharse
    private static final ThreadLocal<Boolean> empujado = ThreadLocal.withInitial(() -> false);

    public static boolean lleva(Player p) {
        try { return SueloBailes.llevaRana(p); } catch (Throwable t) { return false; }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void antes(RenderPlayerEvent.Pre e) {
        if (e.isCanceled()) return;
        Player p = e.getEntity();
        if (!lleva(p)) return;
        float pt = e.getPartialTick();
        float paso = p.walkAnimation.position(pt);
        float fuerza = Math.min(1f, p.walkAnimation.speed(pt));
        float lado = Mth.sin(paso * 0.6662f) * fuerza * BALANCEO;
        float delante = p.isCrouching() ? INCLINACION : 0f;
        if (lado == 0 && delante == 0) return;
        float giro = 180f - Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        var ps = e.getPoseStack();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(giro));
        ps.mulPose(Axis.ZP.rotationDegrees(lado));
        ps.mulPose(Axis.XP.rotationDegrees(delante));    // signo comprobado en la prueba en la nube: así se inclina hacia delante
        ps.mulPose(Axis.YP.rotationDegrees(-giro));
        empujado.set(true);
    }

    @SubscribeEvent
    public static void despues(RenderPlayerEvent.Post e) {
        if (empujado.get()) {
            e.getPoseStack().popPose();
            empujado.set(false);
        }
    }
}
