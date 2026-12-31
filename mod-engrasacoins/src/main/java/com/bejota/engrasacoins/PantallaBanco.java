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
 * Banco de Villa Engrasa, con el estilo propio de las interfaces del servidor: blancos y grises sobre fondo oscuro,
 * sin neones ni marcos metálicos. De la referencia solo se toma la idea: elegir cuánto sacar de cada moneda y un botón.
 * Cada moneda es una tarjeta: clic izquierdo suma, clic derecho resta, la rueda del ratón también, con Mayús de 10 en 10.
 */
public class PantallaBanco extends AbstractContainerScreen<MenuBanco> {
    private static final int FONDO = 0xEE101114, LINEA = 0x59FFFFFF, TARJETA = 0x14FFFFFF, TARJETA_ENCIMA = 0x26FFFFFF,
            BLANCO = 0xFFFFFFFF, TEXTO = 0xFFFFFF, TEXTO_2 = 0xA9ADB5, CASILLA = 0xFF1B1C21;
    private static final int TARJ_Y = 30, TARJ_W = 64, TARJ_H = 54;
    private final int[] pedir = new int[3];

    public PantallaBanco(MenuBanco menu, Inventory inv, Component titulo) {
        super(menu, inv, titulo);
        imageWidth = 232;
        imageHeight = 224;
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
            int fondo = llena ? (encima ? 0xFFFFFFFF : 0xFFE6E8EC) : (encima ? 0x33FFFFFF : 0x00000000);
            g.fill(x + 2, y, x + w - 2, y + h, fondo); g.fill(x, y + 2, x + w, y + h - 2, fondo); g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fondo);
            if (!llena) { g.fill(x + 2, y, x + w - 2, y + 1, LINEA); g.fill(x + 2, y + h - 1, x + w - 2, y + h, LINEA); g.fill(x, y + 2, x + 1, y + h - 2, LINEA); g.fill(x + w - 1, y + 2, x + w, y + h - 2, LINEA); }
            g.drawString(font, getMessage(), x + (w - font.width(getMessage())) / 2, y + 4, llena ? 0x15161A : TEXTO, false);
        }
    }

    private void click(int id) { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }

    @Override
    protected void init() {
        super.init();
        int x = leftPos, y = topPos;
        addRenderableWidget(new Pildora(x + 132, y + 88, 90, "Sacar", true, this::sacar));
        addRenderableWidget(new Pildora(x + 176, y + MenuBanco.RANURA_Y + 1, 46, "Todo", false, () -> click(MenuBanco.DEPOSITAR_TODAS)));
        addRenderableWidget(new Pildora(x + 10, y + MenuBanco.RANURA_Y + 1, 54, "9 → 1", false, () -> click(MenuBanco.SUBIR + (hasShiftDown() ? 2 : 1))));
        addRenderableWidget(new Pildora(x + 68, y + MenuBanco.RANURA_Y + 1, 54, "1 → 9", false, () -> click(MenuBanco.BAJAR + (hasShiftDown() ? 2 : 1))));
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
        g.fill(x + 3, y, x + w - 3, y + h, FONDO); g.fill(x, y + 3, x + w, y + h - 3, FONDO); g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FONDO);
        g.fill(x + 3, y, x + w - 3, y + 1, LINEA); g.fill(x + 3, y + h - 1, x + w - 3, y + h, LINEA);
        g.fill(x, y + 3, x + 1, y + h - 3, LINEA); g.fill(x + w - 1, y + 3, x + w, y + h - 3, LINEA);
        g.fill(x + 10, y + 22, x + w - 10, y + 23, 0x26FFFFFF);                         // línea bajo el título
        int sobre = tarjeta(mx, my);
        for (int c = 0; c < 3; c++) {
            int t = 2 - c, tx = x + 10 + c * (TARJ_W + 7), ty = y + TARJ_Y;
            boolean encima = sobre == t;
            g.fill(tx, ty, tx + TARJ_W, ty + TARJ_H, encima ? TARJETA_ENCIMA : TARJETA);
            if (encima) g.renderOutline(tx, ty, TARJ_W, TARJ_H, 0x80FFFFFF);
            // moneda grande
            g.pose().pushPose();
            g.pose().translate(tx + TARJ_W / 2f - 12, ty + 4, 0);
            g.pose().scale(1.5f, 1.5f, 1f);
            g.renderItem(new ItemStack(Monedas.item(t)), 0, 0);
            g.pose().popPose();
            String n = Monedas.NOMBRES[t];
            g.drawString(font, n, tx + (TARJ_W - font.width(n)) / 2, ty + 30, TEXTO_2, false);
            String cant = pedir[t] > 0 ? "− " + pedir[t] + " +" : "+";
            g.drawString(font, cant, tx + (TARJ_W - font.width(cant)) / 2, ty + 42, pedir[t] > 0 ? TEXTO : 0x5C6068, false);
        }
        for (Slot s : menu.slots) {
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.fill(sx, sy, sx + 18, sy + 18, CASILLA);
            g.renderOutline(sx, sy, 18, 18, s.index == 0 ? 0xCCFFFFFF : 0x1FFFFFFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, "Banco de Villa Engrasa", 12, 9, TEXTO, false);
        long cuenta = (long) menu.saldo(0) + menu.saldo(1) * 9L + menu.saldo(2) * 81L;
        String total = cuenta + " cobre en cuenta";
        g.drawString(font, total, imageWidth - 12 - font.width(total), 9, TEXTO_2, false);
        for (int c = 0; c < 3; c++) {   // lo que hay de cada moneda, en la esquina de su tarjeta
            int t = 2 - c; String s = String.valueOf(menu.saldo(t));
            g.drawString(font, s, 10 + c * (TARJ_W + 7) + TARJ_W - 4 - font.width(s), TARJ_Y + 4, TEXTO, false);
        }
        long sale = (long) pedir[0] + pedir[1] * 9L + pedir[2] * 81L;
        g.drawString(font, sale > 0 ? "Vas a sacar " + sale + " cobre" : "Toca una moneda para elegir", 12, 92, TEXTO_2, false);
        g.drawString(font, "Meter", MenuBanco.RANURA_X - 2 - font.width("Meter") - 3, MenuBanco.RANURA_Y + 4, TEXTO_2, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXTO_2, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        int t = tarjeta(mx, my);
        if (t >= 0) g.renderTooltip(font, Component.literal("Clic: +1 · Clic derecho: −1 · Rueda · Mayús: de 10 en 10"), mx, my);
        int by = topPos + MenuBanco.RANURA_Y + 1;
        if (my >= by && my < by + 16) {
            if (mx >= leftPos + 10 && mx < leftPos + 64) g.renderTooltip(font, Component.literal("Cambiar 9 cobre por 1 plata (Mayús: 9 plata por 1 oro)"), mx, my);
            if (mx >= leftPos + 68 && mx < leftPos + 122) g.renderTooltip(font, Component.literal("Cambiar 1 plata por 9 cobre (Mayús: 1 oro por 9 plata)"), mx, my);
        }
    }
}
