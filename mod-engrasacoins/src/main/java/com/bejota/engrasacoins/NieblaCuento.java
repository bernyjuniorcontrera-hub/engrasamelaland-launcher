package com.bejota.engrasacoins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Dentro de un cuento: niebla espesa como la del Nether, del color del cuento, que se va cerrando al llegar,
 * y motas de ceniza flotando alrededor.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID, value = Dist.CLIENT)
public final class NieblaCuento {
    private NieblaCuento() {}

    /** Hasta dónde se ve con la niebla ya cerrada (en bloques) y cuánto tarda en cerrarse al entrar (ticks). */
    private static final float CERCA = 34f, CIERRE = 70f;

    private static CatalogoCuentos.Cuento cuento;
    private static long desde = Long.MIN_VALUE;

    static void entrar(String id, boolean entrada) {
        cuento = CatalogoCuentos.porId(id);
        Minecraft mc = Minecraft.getInstance();
        desde = entrada && mc.level != null ? mc.level.getGameTime() : Long.MIN_VALUE;
    }

    private static boolean dentro() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == Cuentos.DIM;
    }

    public static CatalogoCuentos.Cuento cuentoActual() {
        return actual();
    }

    private static CatalogoCuentos.Cuento actual() {
        return cuento != null ? cuento : CatalogoCuentos.TODOS.get(0);
    }

    /** 0 al llegar, 1 con la niebla ya cerrada. */
    private static float cierre(float parcial) {
        Minecraft mc = Minecraft.getInstance();
        if (desde == Long.MIN_VALUE || mc.level == null) return 1f;
        float k = (mc.level.getGameTime() - desde + parcial) / CIERRE;
        return Mth.clamp(k, 0f, 1f);
    }

    @SubscribeEvent
    static void niebla(ViewportEvent.RenderFog e) {
        if (!dentro()) return;
        float k = cierre((float) e.getPartialTick());
        k = k * k * (3 - 2 * k);
        float lejos = Math.min(e.getFarPlaneDistance(), 160f);
        float fin = Mth.lerp(k, lejos, Math.min(lejos, CERCA));
        e.setNearPlaneDistance(e.getMode() == FogRenderer.FogMode.FOG_SKY ? 0f : fin * 0.06f);
        e.setFarPlaneDistance(fin);
        e.setCanceled(true);
    }

    @SubscribeEvent
    static void color(ViewportEvent.ComputeFogColor e) {
        if (!dentro()) return;
        int c = actual().niebla();
        e.setRed(((c >> 16) & 255) / 255f);
        e.setGreen(((c >> 8) & 255) / 255f);
        e.setBlue((c & 255) / 255f);
    }

    /** Motas flotando, como la ceniza de los valles del Nether. */
    @SubscribeEvent
    static void motas(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (!dentro() || mc.player == null || mc.isPaused()) {
            if (mc.level != null && !dentro()) { cuento = null; desde = Long.MIN_VALUE; }
            return;
        }
        var r = mc.level.random;
        for (int i = 0; i < 3; i++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.5) * 28;
            double y = mc.player.getY() + (r.nextDouble() - 0.3) * 12;
            double z = mc.player.getZ() + (r.nextDouble() - 0.5) * 28;
            mc.level.addParticle(Particulas.MOTA.get(), x, y, z, (r.nextDouble() - 0.5) * 0.01, -0.004, (r.nextDouble() - 0.5) * 0.01);
        }
    }
}
