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
    private static final int ENTRA = 15, QUEDA = 75, SALE = 25;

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
        // animado: las letras salen una a una (suben un poco y se encienden), luego un brillo recorre el título,
        // y al final todo sube y se desvanece
        int n = titulo.length();
        float salida = t > ENTRA + QUEDA ? (t - ENTRA - QUEDA) / SALE : 0;
        float brillo = (t - (ENTRA + 14)) / 22f * (n + 6) - 3;   // posición del brillo (en letras)
        g.pose().pushPose();
        g.pose().translate(w / 2f - ancho / 2f, cy - 4 * esc - salida * 6, 0);
        g.pose().scale(esc, esc, 1);
        float x = 0;
        for (int k = 0; k < n; k++) {
            String ch = String.valueOf(titulo.charAt(k));
            float tk = t - k * 1.1f;                       // cada letra empieza un poco después
            float ak = Mth.clamp(tk / 7f, 0, 1) * (1 - salida);
            if (ak > 0.03f) {
                float dy = (1 - Mth.clamp(tk / 7f, 0, 1)) * 5;
                float cerca = Math.max(0, 1 - Math.abs(k - brillo) / 2.5f);   // la luz que pasa
                int c = mezclar(color & 0xFFFFFF, 0xFFFFFF, cerca * 0.85f);
                g.pose().pushPose();
                g.pose().translate(x, dy, 0);
                g.drawString(f, ch, 0, 0, (Math.max(4, (int) (ak * 255)) << 24) | c, true);
                g.pose().popPose();
            }
            x += f.width(ch);
        }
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
        if (linea != null) {   // la línea de abajo entra cuando ya salió el título
            int lw = f.width(linea);
            float al = Mth.clamp((t - n * 1.1f - 4) / 10f, 0, 1) * alfa;
            if (al > 0.03f) g.drawString(f, linea, w / 2 - lw / 2, cy + (int) (6 * esc) + 2 - (int) (salida * 6), (Math.max(4, (int) (al * 200)) << 24) | 0xB8BEC8, true);
        }
    }

    private static int mezclar(int a, int b, float k) {
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255), gg = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255), bb = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | gg << 8 | bb;
    }
}
