package com.bejota.engrasaman;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** En el cliente: a quien lleva puesta la rana se le dibuja la rana (GeckoLib, cel shade) en lugar del jugador. */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class DibujoJugador {
    private DibujoJugador() {}

    /** Solo para la prueba en la nube: gira la rana para fotografiarla de lado. */
    public static float giroPrueba = 0;
    /** Solo para la prueba: hacia dónde mira la rana en vertical (NaN = como el jugador). */
    public static float pitchPrueba = Float.NaN;
    /** Solo para la prueba: giro extra de la cabeza a los lados. */
    public static float yawPrueba = 0;

    static final float BALANCEO = 6f;      // grados de lado a lado al caminar
    static final float INCLINACION = 12f;  // grados hacia delante al agacharse

    private static final Map<UUID, RanaEntity> CUERPOS = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void antes(RenderPlayerEvent.Pre e) {
        Player p = e.getEntity();
        if (!Portadores.PUESTOS.contains(p.getUUID())) return;
        RanaEntity r = CUERPOS.get(p.getUUID());
        if (r == null || r.level() != p.level()) {
            r = Engrasaman.RANA.get().create(p.level());
            if (r == null) return;
            CUERPOS.put(p.getUUID(), r);
        }
        copiar(p, r);
        @SuppressWarnings("unchecked")
        EntityRenderer<RanaEntity> render = (EntityRenderer<RanaEntity>) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(r);
        float yaw = Mth.lerp(e.getPartialTick(), p.yRotO, p.getYRot()) + giroPrueba;
        // Minecraft baja 2 píxeles al jugador agachado; la rana ya se agacha sola, así que se compensa (si no, se hunden los pies)
        var pose = e.getPoseStack();
        pose.pushPose();
        if (p.isCrouching()) pose.translate(0, 0.125, 0);
        float k = Portadores.de(p.getUUID()).escala();
        r.baile = BailesRana.de(p, e.getPartialTick());
        if (r.baile == null) {
            // de una pieza: al caminar se tambalea entera de lado a lado al ritmo de los pasos, y al agacharse se inclina
            // entera hacia delante desde los pies (antes solo se doblaba el cuerpo y parecía descoyuntada)
            float pt = e.getPartialTick();
            float lado = Mth.sin(p.walkAnimation.position(pt) * 0.6662f) * Math.min(1f, p.walkAnimation.speed(pt)) * BALANCEO;
            float delante = p.isCrouching() ? INCLINACION : 0f;
            if (lado != 0 || delante != 0) {
                float giro = 180f - Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot) - giroPrueba;
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(giro));
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(lado));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-delante));   // signo comprobado en la nube con la rana de GeckoLib: hacia delante
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-giro));
            }
        }
        if (r.baile != null) {
            // el cuerpo entero se mueve con el baile, como hace Emotecraft con el jugador, pero a la medida de la rana:
            // sus piernas miden un tercio de las de un jugador, así que baja un tercio (si no, se hunde al sentarse)
            var b = r.baile;
            float giro = 180f - Mth.rotLerp(e.getPartialTick(), p.yBodyRotO, p.yBodyRot) - giroPrueba;
            float pivote = 0.7f * (1.4f / 1.8f) * k;
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(giro));
            pose.translate(b.cx * k, b.cy * k / 3f + pivote, b.cz * k);
            pose.mulPose(com.mojang.math.Axis.ZP.rotation(b.grz));
            pose.mulPose(com.mojang.math.Axis.YP.rotation(b.gry));
            pose.mulPose(com.mojang.math.Axis.XP.rotation(b.grx));
            pose.translate(0, -pivote, 0);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-giro));
        }
        pose.scale(k, k, k);   // tamaño elegido con /engrasaman tamano
        render.render(r, yaw, e.getPartialTick(), pose, e.getMultiBufferSource(), e.getPackedLight());
        pose.popPose();
        e.setCanceled(true);
    }

    private static void copiar(Player p, RanaEntity r) {
        r.portador = p;
        r.setPos(p.getX(), p.getY(), p.getZ());
        r.xo = p.xo; r.yo = p.yo; r.zo = p.zo;
        r.setYRot(p.getYRot() + giroPrueba); r.yRotO = p.yRotO + giroPrueba;
        r.setXRot(p.getXRot()); r.xRotO = p.xRotO;
        r.yBodyRot = p.yBodyRot + giroPrueba; r.yBodyRotO = p.yBodyRotO + giroPrueba;
        r.yHeadRot = p.yHeadRot + giroPrueba + yawPrueba; r.yHeadRotO = p.yHeadRotO + giroPrueba + yawPrueba;
        r.tickCount = p.tickCount;
        r.walkAnimation.setSpeed(p.walkAnimation.speed());
        r.setOnGround(p.onGround());
        r.setShiftKeyDown(p.isShiftKeyDown());
        r.setInvisible(p.isInvisible());
        // el nombre encima, como a cualquier jugador (el propio no se ve, igual que en vanilla)
        r.setCustomName(p.getDisplayName());
        r.setCustomNameVisible(p != Minecraft.getInstance().player && !p.isDiscrete());
    }

    @SubscribeEvent
    public static void sale(ClientPlayerNetworkEvent.LoggingOut e) {
        Portadores.PUESTOS.clear();
        CUERPOS.clear();
    }
}
