package com.bejota.engrasacoins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Pantalla del banco: saldo de cada moneda, depositar y retirar, y la ranura que solo acepta monedas. Sin rojo: blancos sobre fondo oscuro. */
public class PantallaBanco extends AbstractContainerScreen<MenuBanco> {
    private static final int FONDO = 0xE6141414, BORDE = 0xFFFFFFFF, TARJETA = 0x66FFFFFF, RANURA = 0xFF2A2A2A, TEXTO = 0xFFFFFF, TEXTO_2 = 0xBFBFBF;

    public PantallaBanco(MenuBanco menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 232;
        imageHeight = 212;
        inventoryLabelY = MenuBanco.INV_Y - 11;
        inventoryLabelX = 20;
    }

    private void boton(int x, int y, int w, String texto, int id) {
        addRenderableWidget(Button.builder(Component.literal(texto), b -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }).bounds(leftPos + x, topPos + y, w, 16).build());
    }

    @Override
    protected void init() {
        super.init();
        // una fila por moneda (oro arriba): Depositar todo · −1 · −10 · −64
        for (int fila = 0; fila < 3; fila++) {
            int t = 2 - fila;
            int y = 22 + fila * 22;
            if (t > 0) {   // cambiar dentro de la cuenta: ▲ 9 de la de abajo por 1 de esta, ▼ 1 de esta por 9 de la de abajo
                boton(96, y, 13, "▲", MenuBanco.SUBIR + t);
                boton(110, y, 13, "▼", MenuBanco.BAJAR + t);
            }
            boton(126, y, 46, "Depositar", t * 10 + MenuBanco.DEPOSITAR);
            boton(174, y, 18, "1", t * 10 + MenuBanco.RETIRAR_1);
            boton(193, y, 18, "10", t * 10 + MenuBanco.RETIRAR_10);
            boton(212, y, 18, "64", t * 10 + MenuBanco.RETIRAR_64);
        }
        boton(10, MenuBanco.RANURA_Y, 100, "Depositar todas", MenuBanco.DEPOSITAR_TODAS);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, FONDO);
        g.renderOutline(x, y, imageWidth, imageHeight, BORDE);
        // tarjeta de saldos
        g.fill(x + 6, y + 18, x + imageWidth - 6, y + 88, 0x33FFFFFF);
        for (int fila = 0; fila < 3; fila++) {
            int t = 2 - fila;
            int fy = y + 22 + fila * 22;
            g.renderItem(new ItemStack(Monedas.item(t)), x + 10, fy);
            g.drawString(font, Monedas.NOMBRES[t], x + 30, fy + 4, TEXTO_2, false);
            g.drawString(font, String.valueOf(menu.saldo(t)), x + 62, fy + 4, TEXTO, false);
        }
        // ranuras (la de depositar, marcada en blanco)
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, RANURA);
            g.renderOutline(sx, sy, 18, 18, s.index == 0 ? BORDE : TARJETA);
        }
        g.drawString(font, "Mete monedas →", x + 112 - font.width("Mete monedas →") + 34, y + MenuBanco.RANURA_Y - 10, TEXTO_2, false);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, TEXTO, false);
        long total = (long) menu.saldo(0) + menu.saldo(1) * 9L + menu.saldo(2) * 81L;
        String valor = "Total: " + total + " en cobre";
        g.drawString(font, valor, imageWidth - 8 - font.width(valor), 6, TEXTO_2, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXTO_2, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        // ayuda de los botones de cambio
        for (int fila = 0; fila < 2; fila++) {
            int t = 2 - fila, y = topPos + 22 + fila * 22;
            if (my >= y && my < y + 16) {
                if (mx >= leftPos + 96 && mx < leftPos + 109) g.renderTooltip(font, Component.literal("Cambiar 9 de " + Monedas.NOMBRES[t - 1].toLowerCase() + " por 1 de " + Monedas.NOMBRES[t].toLowerCase()), mx, my);
                if (mx >= leftPos + 110 && mx < leftPos + 123) g.renderTooltip(font, Component.literal("Cambiar 1 de " + Monedas.NOMBRES[t].toLowerCase() + " por 9 de " + Monedas.NOMBRES[t - 1].toLowerCase()), mx, my);
            }
        }
    }
}
