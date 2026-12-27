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
