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
        float yaw = Mth.lerp(e.getPartialTick(), p.yRotO, p.getYRot());
        render.render(r, yaw, e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
        e.setCanceled(true);
    }

    private static void copiar(Player p, RanaEntity r) {
        r.portador = p;
        r.setPos(p.getX(), p.getY(), p.getZ());
        r.xo = p.xo; r.yo = p.yo; r.zo = p.zo;
        r.setYRot(p.getYRot()); r.yRotO = p.yRotO;
        r.setXRot(p.getXRot()); r.xRotO = p.xRotO;
        r.yBodyRot = p.yBodyRot; r.yBodyRotO = p.yBodyRotO;
        r.yHeadRot = p.yHeadRot; r.yHeadRotO = p.yHeadRotO;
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
