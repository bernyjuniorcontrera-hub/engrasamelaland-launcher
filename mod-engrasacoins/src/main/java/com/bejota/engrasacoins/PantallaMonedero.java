package com.bejota.engrasacoins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Pantalla del Monedero Engrasacoins: tres huecos (cobre, plata, oro) con su cuenta x/64. Sin rojo: blancos sobre fondo oscuro. */
public class PantallaMonedero extends AbstractContainerScreen<MenuMonedero> {
    private static final int FONDO = 0xE6141414, BORDE = 0xFFFFFFFF, MARCO = 0x66FFFFFF, RANURA = 0xFF2A2A2A, TEXTO = 0xFFFFFF, TEXTO_2 = 0xBFBFBF;

    public PantallaMonedero(MenuMonedero menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 176;
        imageHeight = 140;
        inventoryLabelY = MenuMonedero.INV_Y - 11;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, FONDO);
        g.renderOutline(x, y, imageWidth, imageHeight, BORDE);
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, RANURA);
            g.renderOutline(sx, sy, 18, 18, s.index < 3 ? BORDE : MARCO);
            if (s.index < 3 && !s.hasItem()) {
                // la moneda que va en ese hueco, apagada
                g.renderItem(new ItemStack(Monedas.item(s.index)), sx + 1, sy + 1);
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xB02A2A2A);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, TEXTO, false);
        for (int t = 0; t < 3; t++) {
            Slot s = menu.slots.get(t);
            String n = s.getItem().getCount() + "/" + Bolsa.LIMITE;
            String nombre = Monedas.NOMBRES[t];
            g.drawString(font, nombre, s.x + 8 - font.width(nombre) / 2, s.y - 10, TEXTO_2, false);
            g.drawString(font, n, s.x + 8 - font.width(n) / 2, s.y + 19, s.getItem().getCount() >= Bolsa.LIMITE ? TEXTO : TEXTO_2, false);
        }
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXTO_2, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
