package com.bejota.engrasacoins;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * El nombre del cuento al llegar, como el nombre de una zona en Dark Souls / Elden Ring: centrado un poco arriba,
 * tamaño medio, con una línea fina a cada lado que se apaga hacia fuera; aparece y se desvanece solo.
 * Debajo, si hace falta, una línea pequeña (p. ej. "Cuento completado").
 */
public final class TituloZona {
    private TituloZona() {}

    private static String titulo, linea;
    private static int color;
    private static long desde = Long.MIN_VALUE;
    private static final int ENTRA = 15, QUEDA = 55, SALE = 25;

    public static void mostrar(String t, String l, int c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        titulo = t; linea = l == null || l.isEmpty() ? null : l; color = c; desde = mc.level.getGameTime();
    }

    public static void dibujar(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (titulo == null || mc.level == null || mc.options.hideGui) return;
        float t = mc.level.getGameTime() - desde + d.getGameTimeDeltaPartialTick(false);
        if (t > ENTRA + QUEDA + SALE) { titulo = null; return; }
        float alfa = t < ENTRA ? t / ENTRA : t > ENTRA + QUEDA ? 1 - (t - ENTRA - QUEDA) / SALE : 1;
        alfa = Mth.clamp(alfa, 0, 1);
        if (alfa < 0.03f) return;
        Font f = mc.font;
        float esc = 1.8f;
        int w = g.guiWidth(), cy = (int) (g.guiHeight() * 0.3f);
        int ancho = (int) (f.width(titulo) * esc);
        int a = Math.max(4, (int) (alfa * 255)) << 24;
        g.pose().pushPose();
        g.pose().translate(w / 2f - ancho / 2f, cy - 4 * esc, 0);
        g.pose().scale(esc, esc, 1);
        g.drawString(f, titulo, 0, 0, a | (color & 0xFFFFFF), true);
        g.pose().popPose();
        // las líneas finas a los lados, que se abren al aparecer y se apagan hacia fuera
        int largo = (int) (70 * Mth.clamp(t / (ENTRA + 10f), 0, 1));
        int y = cy + 1;
        for (int i = 0; i < largo; i++) {
            int ai = (int) (alfa * 200 * (1 - i / (float) largo));
            if (ai <= 2) continue;
            int c = (ai << 24) | (color & 0xFFFFFF);
            g.fill(w / 2 - ancho / 2 - 8 - i - 1, y, w / 2 - ancho / 2 - 8 - i, y + 1, c);
            g.fill(w / 2 + ancho / 2 + 8 + i, y, w / 2 + ancho / 2 + 8 + i + 1, y + 1, c);
        }
        if (linea != null) {
            int lw = f.width(linea);
            g.drawString(f, linea, w / 2 - lw / 2, cy + (int) (6 * esc) + 2, (Math.max(4, (int) (alfa * 200)) << 24) | 0xB8BEC8, true);
        }
    }
}
