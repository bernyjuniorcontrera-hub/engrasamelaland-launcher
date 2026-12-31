package com.bejota.engrasacoins;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** La placa marrón con borde dorado del HUD de Cuentos (la del botón JUGAR del menú, en píxeles). */
final class Placa {
    private Placa() {}

    static final int CREMA = 0xFFF0CE, TINTA = 0x1A0B06;
    private static final int LUZ = 0xFFE286, ORO = 0xECA632, SOMBRA = 0x965014, BORDE = 0x1C0C06, HUNDIDO = 0x180A05;
    private static final int[] MARRON = {0x4A2612, 0x3A1C0D, 0x2E150A};
    private static final Map<Long, int[][]> FORMAS = new HashMap<>();

    /** Cuánto se mete cada fila por los lados, en la forma y en las tres de dentro (cada una un píxel más chica). */
    private static int[][] forma(int h, int punta) {
        return FORMAS.computeIfAbsent(((long) h << 8) | punta, k -> {
            int[][] o = new int[4][h];
            float c = (h - 1) / 2f;
            for (int y = 0; y < h; y++) o[0][y] = punta > 0 ? Math.round(Math.abs(y - c) / (h / 2f) * punta) : (y == 0 || y == h - 1 ? 1 : 0);
            for (int n = 1; n < 4; n++) {
                Arrays.fill(o[n], 9999);
                for (int y = n; y < h - n; y++) o[n][y] = Math.max(o[n - 1][y] + 1, Math.max(o[n - 1][y - 1], o[n - 1][y + 1]));
            }
            return o;
        });
    }

    private static void fila(GuiGraphics g, int x0, int x1, int y, int c) { if (x1 > x0) g.fill(x0, y, x1, y + 1, c); }

    /** punta = cuánto sobresale el pico a los lados (0 = rectángulo). */
    static void pintar(GuiGraphics g, int x, int y, int w, int h, int punta, float alfa) {
        int a = Math.max(0, Math.min(255, (int) (alfa * 255))) << 24;
        if (a == 0) return;
        int[][] o = forma(h, punta);
        for (int j = 0; j < h; j++) {
            int yy = y + j;
            // de fuera hacia dentro, sin encimar (para que se apague bien)
            lado(g, x, w, yy, o[0][j], Math.min(o[1][j], w / 2), a | BORDE);
            if (o[1][j] >= 9999) continue;
            int arriba = j > 0 ? o[1][j - 1] : 9999, abajo = j < h - 1 ? o[1][j + 1] : 9999;
            if (o[2][j] >= 9999) { fila(g, x + o[1][j], x + w - o[1][j], yy, a | (j < h / 2 ? LUZ : SOMBRA)); continue; }
            for (int q = o[1][j]; q < o[2][j]; q++) {
                int c = a | (q < arriba ? LUZ : q < abajo ? SOMBRA : ORO);
                g.fill(x + q, yy, x + q + 1, yy + 1, c);
                g.fill(x + w - q - 1, yy, x + w - q, yy + 1, c);
            }
            if (o[3][j] >= 9999) { fila(g, x + o[2][j], x + w - o[2][j], yy, a | HUNDIDO); continue; }
            lado(g, x, w, yy, o[2][j], o[3][j], a | HUNDIDO);
            fila(g, x + o[3][j], x + w - o[3][j], yy, a | MARRON[Math.min(2, j * 3 / h)]);
        }
    }

    private static void lado(GuiGraphics g, int x, int w, int y, int desde, int hasta, int c) {
        if (hasta * 2 >= w) { fila(g, x + desde, x + w - desde, y, c); return; }
        fila(g, x + desde, x + hasta, y, c);
        fila(g, x + w - hasta, x + w - desde, y, c);
    }

    /** Texto crema con la sombra marrón del HUD. */
    static void texto(GuiGraphics g, String s, int x, int y, int color, float alfa) {
        int a = Math.max(5, Math.min(255, (int) (alfa * 255))) << 24;
        var f = Minecraft.getInstance().font;
        g.drawString(f, s, x + 1, y + 1, a | TINTA, false);
        g.drawString(f, s, x, y, a | color, false);
    }

    static void icono(GuiGraphics g, ItemStack s, int x, int y, float lado) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(lado / 16f, lado / 16f, 1f);
        g.renderItem(s, 0, 0);
        g.pose().popPose();
    }
}
