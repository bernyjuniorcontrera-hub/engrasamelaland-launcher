package com.bejota.engrasacoins;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

/** Borde dorado en la casilla que señala el ratón, el mismo del selector de la barra. */
@EventBusSubscriber(modid = EngrasaCoins.MODID, value = Dist.CLIENT)
final class CasillaDorada {
    private CasillaDorada() {}

    @SubscribeEvent
    static void pintar(ContainerScreenEvent.Render.Foreground e) {
        Slot s = e.getContainerScreen().getSlotUnderMouse();
        if (s == null || !s.isActive() || !s.isHighlightable()) return;
        var g = e.getGuiGraphics();
        var r = RenderType.guiOverlay();
        int x = s.x, y = s.y;
        g.fill(r, x - 1, y - 1, x + 17, y, 0, 0xFFFFE286);
        g.fill(r, x - 1, y + 16, x + 17, y + 17, 0, 0xFFECA632);
        g.fill(r, x - 1, y, x, y + 16, 0, 0xFFECA632);
        g.fill(r, x + 16, y, x + 17, y + 16, 0, 0xFFECA632);
    }
}
