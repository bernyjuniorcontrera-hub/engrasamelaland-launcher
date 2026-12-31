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
 * Pantalla del banco con el estilo de la referencia: marco metálico, luces de neón en las esquinas y los lados,
 * pestaña de título arriba, el saldo en dorado, columnas de monedas con flechas ▲ ▼ para elegir cuánto sacar
 * y el botón Sacar. Abajo, la ranura para meter monedas. Sin rojo en las luces.
 */
public class PantallaBanco extends AbstractContainerScreen<MenuBanco> {
    private static final int FONDO = 0xF00C0D12, METAL_LUZ = 0xFF9BA1AB, METAL = 0xFF6B717B, METAL_OSC = 0xFF3A3F47,
            TEXTO = 0xFFFFFF, TEXTO_2 = 0xB8BCC4, DORADO = 0xFFD45A, CASILLA = 0xFF1C1E26;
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
            if (flecha) {   // triángulo blanco, como en la referencia
                int cx = x + w / 2, col = encima ? 0xFF7FF6FF : 0xFFEDEFF4;
                for (int i = 0; i < 5; i++) {          // ▲ punta arriba, ▼ punta abajo
                    int yy = arriba ? y + 6 - i : y + 2 + i;
                    g.fill(cx - 5 + i, yy, cx + 5 - i, yy + 1, col);
                }
                return;
            }
            g.fill(x, y, x + w, y + h, encima ? METAL_LUZ : METAL);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF15171E);
            if (encima) g.renderOutline(x - 1, y - 1, w + 2, h + 2, 0xFF5FE6FF);
            g.drawCenteredString(font, getMessage(), x + w / 2, y + (h - 8) / 2, TEXTO);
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
            addRenderableWidget(new Boton(cx - 8, y + 66, 16, 9, "", () -> pedir[tt] = Math.max(0, pedir[tt] - (hasShiftDown() ? 10 : 1)), true, false));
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

    /** Color de las luces de neón: cian, azul, morado y verde (sin rojo), corriendo con el tiempo. */
    private int neon(float f) {
        float h = (f + reloj * 0.01f) % 1f;
        float hue = 0.30f + h * 0.55f;          // de verde (0.30) a morado (0.85)
        int rgb = Mth.hsvToRgb(hue, 0.75f, 1f);
        return 0xFF000000 | rgb;
    }

    private void marco(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + h, METAL);                       // esquinas redondeadas
        g.fill(x, y + 2, x + w, y + h - 2, METAL);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, METAL);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, METAL_LUZ);               // brillo arriba
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, METAL_OSC);       // sombra abajo
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, METAL_OSC);
        g.fill(x + 5, y + 5, x + w - 5, y + h - 5, FONDO);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        marco(g, x, y, w, h);
        // luces de neón: esquinas cian y tiras en los lados
        int cian = 0xFF5FE6FF;
        for (int[] e : new int[][]{{x + 8, y + 2}, {x + w - 30, y + 2}, {x + 8, y + h - 4}, {x + w - 30, y + h - 4}}) g.fill(e[0], e[1], e[0] + 22, e[1] + 2, cian);
        for (int i = 0; i < 9; i++) {
            int ly = y + 24 + i * 7;
            g.fill(x + 1, ly, x + 3, ly + 5, neon(i / 9f));
            g.fill(x + w - 3, ly, x + w - 1, ly + 5, neon(1 - i / 9f));
        }
        for (int i = 0; i < 6; i++) g.fill(x + w / 2 - 33 + i * 11, y + h - 3, x + w / 2 - 25 + i * 11, y + h - 1, neon(i / 6f));
        // pestaña del título
        int tw = font.width(title) + 20, tx = x + (w - tw) / 2;
        marco(g, tx, y - 9, tw, 20);
        g.fill(tx + 6, y - 9, tx + tw - 6, y - 8, cian);
        // tarjeta del saldo y de sacar
        g.fill(x + 8, y + 14, x + w - 8, y + 98 - 2, 0x22FFFFFF);
        for (int c = 0; c < 3; c++) {
            int t = 2 - c, cx = x + 46 + c * 70;
            g.renderItem(new ItemStack(Monedas.item(t)), cx - 18, y + 50);
            g.drawString(font, String.valueOf(pedir[t]), cx + 2, y + 54, TEXTO, false);
        }
        // ranuras
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, CASILLA);
            g.renderOutline(sx, sy, 18, 18, s.index == 0 ? cian : 0x33FFFFFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, (imageWidth - font.width(title)) / 2, -3, TEXTO, false);
        // saldo en dorado con cada moneda
        String s = "Saldo:";
        int sx = 18;
        g.drawString(font, s, sx, 22, DORADO, false);
        sx += font.width(s) + 6;
        for (int t = 2; t >= 0; t--) {
            g.renderItem(new ItemStack(Monedas.item(t)), sx, 18);
            g.drawString(font, String.valueOf(menu.saldo(t)), sx + 17, 22, DORADO, false);
            sx += 17 + font.width(String.valueOf(menu.saldo(t))) + 10;
        }
        long total = (long) pedir[0] + pedir[1] * 9L + pedir[2] * 81L;
        String v = total + " cobre";
        g.drawString(font, v, 30, 84, TEXTO_2, false);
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
