package com.bejota.engrasacoins;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Banco de Villa Engrasa, con el estilo propio de las interfaces del servidor: placas marrones con borde dorado, como el HUD. De la referencia solo se toma la idea: elegir cuánto sacar de cada moneda y un botón.
 * Cambiar monedas (9 cobre por 1 plata, etc.) lo hace el Banquero, comerciando con él.
 * Cada moneda es una tarjeta: clic izquierdo suma, clic derecho resta, la rueda del ratón también, con Mayús de 10 en 10.
 */
public class PantallaBanco extends AbstractContainerScreen<MenuBanco> {
    private static final int LINEA = 0xFF965014,
            TEXTO = 0xFFF0CE, TEXTO_2 = 0xD0A468;
    private static final int TARJ_Y = 28, TARJ_W = 64, TARJ_H = 54;
    private final int[] pedir = new int[3];

    public PantallaBanco(MenuBanco menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 232;
        imageHeight = 226;
        inventoryLabelY = MenuBanco.INV_Y - 11;
        inventoryLabelX = 20;
    }

    /** Botón en forma de píldora: lleno de blanco (principal) o solo con borde. */
    private class Pildora extends AbstractButton {
        private final Runnable accion; private final boolean llena;
        Pildora(int x, int y, int w, String texto, boolean llena, Runnable accion) {
            super(x, y, w, 16, Component.literal(texto)); this.accion = accion; this.llena = llena;
        }
        @Override public void onPress() { accion.run(); }
        @Override protected void updateWidgetNarration(NarrationElementOutput n) { defaultButtonNarrationText(n); }
        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean encima = isHoveredOrFocused();
            Placa.pintar(g, x, y, w, h, 5, 1);   // la placa del HUD; con el ratón encima se enciende
            if (encima) g.fill(x + 6, y + 3, x + w - 6, y + h - 3, 0x66FFA028);
            Placa.texto(g, getMessage().getString(), x + (w - font.width(getMessage())) / 2, y + 4, Placa.CREMA, 1);
        }
    }

    private void click(int id) { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        addRenderableWidget(new Pildora(x + 150, y + 86, 72, "Sacar", true, this::sacar));
        addRenderableWidget(new Pildora(x + 176, y + MenuBanco.RANURA_Y + 1, 46, "Todas", false, () -> click(MenuBanco.DEPOSITAR_TODAS)));
    }

    private void sacar() {
        for (int t = 0; t < 3; t++) {
            int n = Math.min(pedir[t], menu.saldo(t));
            while (n >= 64) { click(t * 10 + MenuBanco.RETIRAR_64); n -= 64; }
            while (n >= 10) { click(t * 10 + MenuBanco.RETIRAR_10); n -= 10; }
            while (n >= 1) { click(t * 10 + MenuBanco.RETIRAR_1); n -= 1; }
            pedir[t] = 0;
        }
    }

    /** Qué tarjeta de moneda hay bajo el ratón (-1 ninguna). Orden: oro, plata, cobre. */
    private int tarjeta(double mx, double my) {
        for (int c = 0; c < 3; c++) {
            int tx = leftPos + 10 + c * (TARJ_W + 7), ty = topPos + TARJ_Y;
            if (mx >= tx && mx < tx + TARJ_W && my >= ty && my < ty + TARJ_H) return 2 - c;
        }
        return -1;
    }

    private void cambiar(int t, int d) { pedir[t] = Math.max(0, Math.min(menu.saldo(t), pedir[t] + d * (hasShiftDown() ? 10 : 1))); }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        int t = tarjeta(mx, my);
        if (t >= 0 && (boton == 0 || boton == 1)) { cambiar(t, boton == 0 ? 1 : -1); return true; }
        return super.mouseClicked(mx, my, boton);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int t = tarjeta(mx, my);
        if (t >= 0 && sy != 0) { cambiar(t, sy > 0 ? 1 : -1); return true; }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    protected void containerTick() { super.containerTick(); for (int t = 0; t < 3; t++) pedir[t] = Math.min(pedir[t], menu.saldo(t)); }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos, w = imageWidth, h = imageHeight;
        Placa.pintar(g, x, y, w, h, 0, 1);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFF3A1C0D);
        g.fill(x + 10, y + 22, x + w - 10, y + 23, LINEA);                         // línea bajo el título
        g.fill(x + 10, y + 105, x + w - 10, y + 106, LINEA);                       // sacar | meter
        int sobre = tarjeta(mx, my);
        for (int c = 0; c < 3; c++) {
            int t = 2 - c, tx = x + 10 + c * (TARJ_W + 7), ty = y + TARJ_Y;
            boolean encima = sobre == t;
            g.fill(tx, ty, tx + TARJ_W, ty + TARJ_H, encima ? 0xFF5A2E14 : 0xFF2A130A);
            g.renderOutline(tx, ty, TARJ_W, TARJ_H, encima ? 0xFFFFE286 : 0xFF6C3C1A);
            // moneda grande
            g.pose().pushPose();
            g.pose().translate(tx + TARJ_W / 2f - 12, ty + 4, 0);
            g.pose().scale(1.5f, 1.5f, 1f);
            g.renderItem(new ItemStack(Monedas.item(t)), 0, 0);
            g.pose().popPose();
            String n = Monedas.NOMBRES[t];
            g.drawString(font, n, tx + (TARJ_W - font.width(n)) / 2, ty + 30, TEXTO_2, false);
            String cant = pedir[t] > 0 ? "− " + pedir[t] + " +" : "+";
            g.drawString(font, cant, tx + (TARJ_W - font.width(cant)) / 2, ty + 42, pedir[t] > 0 ? TEXTO : 0x9A6A3C, false);
        }
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF6C3C1A);
            g.fill(sx, sy, sx + 17, sy + 17, 0xFF120804);
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF1E0E07);
            if (s.index == 0) g.renderOutline(sx, sy, 18, 18, 0xFFECA632);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Banco", 12, 9, TEXTO, false);
        long cuenta = (long) menu.saldo(0) + menu.saldo(1) * 9L + menu.saldo(2) * 81L;
        String total = "Total: " + cuenta + " cobre";
        g.drawString(font, total, imageWidth - 12 - font.width(total), 9, TEXTO_2, false);
        for (int c = 0; c < 3; c++) {   // lo que hay de cada moneda, en la esquina de su tarjeta
            int t = 2 - c; String s = String.valueOf(menu.saldo(t));
            g.drawString(font, s, 10 + c * (TARJ_W + 7) + TARJ_W - 4 - font.width(s), TARJ_Y + 4, TEXTO, false);
        }
        long sale = (long) pedir[0] + pedir[1] * 9L + pedir[2] * 81L;
        g.drawString(font, sale > 0 ? "Sacas " + sale + " cobre" : "Toca una moneda", 12, 90, TEXTO_2, false);
        g.drawString(font, "Meter monedas →", MenuBanco.RANURA_X - 6 - font.width("Meter monedas →"), MenuBanco.RANURA_Y + 5, TEXTO, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXTO_2, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int t = tarjeta(mx, my);
        if (t >= 0) g.renderTooltip(font, Component.literal("Clic: +1 · Clic derecho: −1 · Rueda · Mayús: de 10 en 10"), mx, my);
    }
}
