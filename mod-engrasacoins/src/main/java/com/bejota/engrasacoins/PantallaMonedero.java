package com.bejota.engrasacoins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Pantalla de la Bolsa: el mismo aspecto que los cofres y la tolva de Minecraft, con tres huecos en medio
 * (cobre, plata, oro). En un hueco vacío se ve la moneda que va ahí, apagada; el nombre y el x/64 salen al pasar el ratón.
 */
public class PantallaMonedero extends AbstractContainerScreen<MenuMonedero> {
    private static final ResourceLocation TOLVA = ResourceLocation.withDefaultNamespace("textures/gui/container/hopper.png");
    private static final int FONDO_GUI = 0xFFC6C6C6;

    public PantallaMonedero(MenuMonedero menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 176;
        imageHeight = 133;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.blit(TOLVA, x, y, 0, 0, imageWidth, imageHeight);
        // la tolva tiene 5 huecos: se tapan el primero y el último
        g.fill(x + 43, y + 19, x + 61, y + 37, FONDO_GUI);
        g.fill(x + 115, y + 19, x + 133, y + 37, FONDO_GUI);
        for (int t = 0; t < 3; t++) {
            Slot s = menu.slots.get(t);
            if (s.hasItem()) continue;
            g.renderItem(new ItemStack(Monedas.item(t)), x + s.x, y + s.y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);   // por encima del dibujo de la moneda: se ve apagada
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xB08B8B8B);
            g.pose().popPose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        for (int t = 0; t < 3; t++) {
            Slot s = menu.slots.get(t);
            if (!s.hasItem() && isHovering(s.x, s.y, 16, 16, mx, my))
                g.renderTooltip(font, Component.literal(Monedas.NOMBRES[t] + " · 0/" + Bolsa.LIMITE), mx, my);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int mx, int my) {
        if (hoveredSlot != null && hoveredSlot.index < 3 && hoveredSlot.hasItem()) {
            g.renderTooltip(font, Component.literal(Monedas.NOMBRES[hoveredSlot.index] + " · " + hoveredSlot.getItem().getCount() + "/" + Bolsa.LIMITE), mx, my);
            return;
        }
        super.renderTooltip(g, mx, my);
    }
}
