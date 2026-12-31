package com.bejota.engrasacoins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Pantalla de la Bolsa: fondo marrón y dorado como los demás menús, tres huecos separados (cobre, plata, oro)
 * y debajo de cada uno su cuenta (x/64) y su nombre. Sin monedas apagadas de fondo.
 */
public class PantallaMonedero extends AbstractContainerScreen<MenuMonedero> {
    private static final ResourceLocation TOLVA = ResourceLocation.withDefaultNamespace("textures/gui/container/hopper.png");
    private static final ResourceLocation HUECO = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int ARRIBA = 18, MEDIO = 44, ABAJO_V = 38, ABAJO_ALTO = 95;
    private static final int TEXTO = 0x404040, NOMBRE = 0xD0A468;

    public PantallaMonedero(MenuMonedero menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 176;
        imageHeight = ARRIBA + MEDIO + ABAJO_ALTO;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        // arriba (título), una franja lisa estirada para la zona de las monedas, y abajo el inventario
        g.blit(TOLVA, x, y, 0, 0, imageWidth, ARRIBA, 256, 256);
        for (int k = 0; k < MEDIO; k += 11) g.blit(TOLVA, x, y + ARRIBA + k, 0, 6, imageWidth, Math.min(11, MEDIO - k), 256, 256);   // trozos lisos de la placa, sin estirar
        g.blit(TOLVA, x, y + ARRIBA + MEDIO, 0, ABAJO_V, imageWidth, ABAJO_ALTO, 256, 256);
        for (int t = 0; t < 3; t++) {
            Slot s = menu.slots.get(t);
            g.blitSprite(HUECO, x + s.x - 1, y + s.y - 1, 18, 18);
            int cx = x + s.x + 8;
            String cuenta = s.getItem().getCount() + "/" + Bolsa.LIMITE;
            g.drawString(font, cuenta, cx - font.width(cuenta) / 2, y + s.y + 20, TEXTO, false);
            String nombre = Monedas.NOMBRES[t];
            g.drawString(font, nombre, cx - font.width(nombre) / 2, y + s.y + 30, NOMBRE, false);
        }
    }

    /** En los huecos de las monedas no se pinta el número encima: la cuenta ya va debajo. */
    @Override
    protected void renderSlot(GuiGraphics g, Slot s) {
        if (s.index < 3 && s.hasItem()) { g.renderItem(s.getItem(), s.x, s.y); return; }
        super.renderSlot(g, s);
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
