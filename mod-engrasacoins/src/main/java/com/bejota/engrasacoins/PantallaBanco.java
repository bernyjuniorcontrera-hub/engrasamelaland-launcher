package com.bejota.engrasacoins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Pantalla del banco. De la referencia se toma la idea (pestaña de título, saldo arriba, una columna por moneda
 * con ▲ ▼ para elegir cuánto sacar y el botón Sacar), pero con el aspecto de los menús de Minecraft
 * (gris claro con bisel, ranuras hundidas, botones como los del juego) para que no desentone.
 */
public class PantallaBanco extends AbstractContainerScreen<MenuBanco> {
    // colores de los menús de Minecraft (cofre, horno...): gris claro con bisel blanco y gris oscuro
    private static final int GRIS = 0xFFC6C6C6, LUZ = 0xFFFFFFFF, SOMBRA = 0xFF555555, NEGRO = 0xFF000000,
            HUECO = 0xFF8B8B8B, HUECO_OSC = 0xFF373737, TEXTO = 0x404040, TEXTO_2 = 0x606060;
    private final int[] pedir = new int[3];
    private int reloj = 0;

    public PantallaBanco(MenuBanco menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 232;
        imageHeight = 214;
        inventoryLabelY = MenuBanco.INV_Y - 11;
        inventoryLabelX = 20;
    }

    /** Botón propio: caja oscura con borde metálico que se enciende en cian al pasar el ratón. */
    private class Boton extends AbstractButton {
        private final Runnable accion;
        private final boolean flecha, arriba;
        Boton(int x, int y, int w, int h, String texto, Runnable accion) { this(x, y, w, h, texto, accion, false, false); }
        Boton(int x, int y, int w, int h, String texto, Runnable accion, boolean flecha, boolean arriba) {
            super(x, y, w, h, Component.literal(texto));
            this.accion = accion; this.flecha = flecha; this.arriba = arriba;
        }
        @Override public void onPress() { accion.run(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput n) { defaultButtonNarrationText(n); }
        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean encima = isHoveredOrFocused();
            // botón como los de Minecraft: bisel claro arriba, oscuro abajo; más claro con el ratón encima
            g.fill(x, y, x + w, y + h, NEGRO);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, encima ? 0xFF8C96C8 : 0xFF6F6F6F);
            g.fill(x + 1, y + 1, x + w - 1, y + 2, encima ? 0xFFBCC6F0 : 0xFFAAAAAA);
            g.fill(x + 1, y + 1, x + 2, y + h - 1, encima ? 0xFFBCC6F0 : 0xFFAAAAAA);
            g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xFF3F3F3F);
            if (flecha) {
                int cx = x + w / 2, col = 0xFFFFFFFF;
                for (int i = 0; i < 3; i++) {
                    int yy = arriba ? y + h / 2 + 1 - i : y + h / 2 - 2 + i;
                    g.fill(cx - 3 + i, yy, cx + 3 - i, yy + 1, col);
                }
                return;
            }
            g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, encima ? 0xFFFFA0 : 0xFFFFFF);
        }
    }

    private void click(int id) { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        // columnas de monedas: oro, plata, cobre (▲ sube lo que vas a sacar, ▼ lo baja; con mayúsculas de 10 en 10)
        for (int c = 0; c < 3; c++) {
            int t = 2 - c, cx = x + 46 + c * 70;
            final int tt = t;
            addRenderableWidget(new Boton(cx - 8, y + 38, 16, 9, "", () -> pedir[tt] = Math.min(menu.saldo(tt), pedir[tt] + (hasShiftDown() ? 10 : 1)), true, true));
            addRenderableWidget(new Boton(cx - 8, y + 68, 16, 9, "", () -> pedir[tt] = Math.max(0, pedir[tt] - (hasShiftDown() ? 10 : 1)), true, false));
        }
        addRenderableWidget(new Boton(x + 86, y + 80, 60, 14, "Sacar", this::sacar));
        addRenderableWidget(new Boton(x + 176, y + MenuBanco.RANURA_Y, 46, 16, "Todas", () -> click(MenuBanco.DEPOSITAR_TODAS)));
        // cambiar monedas dentro de la cuenta (9 de abajo ↔ 1 de arriba)
        addRenderableWidget(new Boton(x + 10, y + MenuBanco.RANURA_Y, 30, 16, "⇧", () -> click(MenuBanco.SUBIR + (hasShiftDown() ? 2 : 1))));
        addRenderableWidget(new Boton(x + 42, y + MenuBanco.RANURA_Y, 30, 16, "⇩", () -> click(MenuBanco.BAJAR + (hasShiftDown() ? 2 : 1))));
    }

    /** Saca lo elegido en cada moneda con los botones del menú (64, 10 y 1). */
    private void sacar() {
        for (int t = 0; t < 3; t++) {
            int n = Math.min(pedir[t], menu.saldo(t));
            while (n >= 64) { click(t * 10 + MenuBanco.RETIRAR_64); n -= 64; }
            while (n >= 10) { click(t * 10 + MenuBanco.RETIRAR_10); n -= 10; }
            while (n >= 1) { click(t * 10 + MenuBanco.RETIRAR_1); n -= 1; }
            pedir[t] = 0;
        }
    }

    @Override
    protected void containerTick() { super.containerTick(); reloj++; for (int t = 0; t < 3; t++) pedir[t] = Math.min(pedir[t], menu.saldo(t)); }

    /** Panel con el bisel de los menús de Minecraft (esquinas recortadas). */
    private void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + h, NEGRO);
        g.fill(x, y + 2, x + w, y + h - 2, NEGRO);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, NEGRO);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, GRIS);
        g.fill(x + 1, y + 1, x + w - 3, y + 3, LUZ);
        g.fill(x + 1, y + 1, x + 3, y + h - 3, LUZ);
        g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, SOMBRA);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, SOMBRA);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, GRIS);
    }

    /** Zona hundida (como una ranura grande). */
    private void hundido(GuiGraphics g, int x, int y, int w, int h, int relleno) {
        g.fill(x, y, x + w, y + h, relleno);
        g.fill(x, y, x + w - 1, y + 1, HUECO_OSC);
        g.fill(x, y, x + 1, y + h - 1, HUECO_OSC);
        g.fill(x + 1, y + h - 1, x + w, y + h, LUZ);
        g.fill(x + w - 1, y + 1, x + w, y + h, LUZ);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        // pestaña del título pegada arriba, como las pestañas del modo creativo
        int tw = font.width(title) + 16, tx = x + (w - tw) / 2;
        panel(g, tx, y - 12, tw, 18);
        panel(g, x, y, w, h);
        g.fill(tx + 3, y, tx + tw - 3, y + 3, GRIS);                 // la pestaña se une al panel
        // saldo y lo que vas a sacar, en una zona hundida
        hundido(g, x + 8, y + 15, w - 16, 18, 0xFFB4B4B4);
        hundido(g, x + 8, y + 36, w - 16, 58, 0xFFB4B4B4);
        for (int c = 0; c < 3; c++) {
            int t = 2 - c, cx = x + 46 + c * 70;
            hundido(g, cx - 20, y + 48, 40, 18, HUECO);
            g.renderItem(new ItemStack(Monedas.item(t)), cx - 18, y + 49);
        }
        // ranuras como las de Minecraft
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            hundido(g, sx, sy, 18, 18, HUECO);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, (imageWidth - font.width(title)) / 2, -7, TEXTO, false);
        // saldo en dorado con cada moneda
        String s = "Saldo:";
        int sx = 18;
        g.drawString(font, s, sx, 20, TEXTO, false);
        sx += font.width(s) + 6;
        for (int t = 2; t >= 0; t--) {
            g.renderItem(new ItemStack(Monedas.item(t)), sx, 16);
            g.drawString(font, String.valueOf(menu.saldo(t)), sx + 17, 20, TEXTO, false);
            sx += 17 + font.width(String.valueOf(menu.saldo(t))) + 10;
        }
        long total = (long) pedir[0] + pedir[1] * 9L + pedir[2] * 81L;
        String v = total + " cobre";
        g.drawString(font, v, 20, 83, TEXTO_2, false);
        for (int c = 0; c < 3; c++) { int t = 2 - c; String n = String.valueOf(pedir[t]); g.drawString(font, n, 46 + c * 70 + 2, 53, 0xFFFFFF, true); }
        g.drawString(font, "Meter:", MenuBanco.RANURA_X - 2 - font.width("Meter:") - 2, MenuBanco.RANURA_Y + 4, TEXTO_2, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXTO_2, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int bx = leftPos + 10, by = topPos + MenuBanco.RANURA_Y;
        if (my >= by && my < by + 16) {
            if (mx >= bx && mx < bx + 30) g.renderTooltip(font, Component.literal("Cambiar 9 cobre por 1 plata (con Mayús: 9 plata por 1 oro)"), mx, my);
            if (mx >= bx + 32 && mx < bx + 62) g.renderTooltip(font, Component.literal("Cambiar 1 plata por 9 cobre (con Mayús: 1 oro por 9 plata)"), mx, my);
        }
    }
}
