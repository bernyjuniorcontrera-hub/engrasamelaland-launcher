package com.bejota.engrasacoins;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.ArrayDeque;

/**
 * El texto del cuento como subtítulos de película: una línea en una caja oscura encima de la barra,
 * una detrás de otra, apareciendo y desapareciendo suave (en vez de los títulos grandes del centro).
 */
public final class Subtitulos {
    private Subtitulos() {}

    private record Linea(String texto, int color, boolean cursiva, int ticks) {}
    private static final ArrayDeque<Linea> COLA = new ArrayDeque<>();
    private static Linea actual;
    private static long desde;

    /** encolar: si es false, corta lo que se esté diciendo (la narración manda). */
    public static void decir(String texto, int color, boolean cursiva, int ticks, boolean encolar) {
        if (!encolar) { COLA.clear(); actual = null; }
        COLA.add(new Linea(texto, color, cursiva, ticks));
    }

    public static void dibujar(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui) return;
        long ahora = mc.level.getGameTime();
        if (actual != null && ahora - desde > actual.ticks) actual = null;
        if (actual == null) {
            actual = COLA.poll();
            desde = ahora;
            if (actual == null) return;
        }
        float t = ahora - desde + d.getGameTimeDeltaPartialTick(false);
        float alfa = Mth.clamp(Math.min(t / 6f, (actual.ticks - t) / 8f), 0f, 1f);
        if (alfa <= 0.02f) return;
        Font f = mc.font;
        String s = actual.cursiva ? "§o" + actual.texto : actual.texto;
        int ancho = f.width(s), w = g.guiWidth(), h = g.guiHeight();
        int x = (w - ancho) / 2, y = h - 92;
        int fondo = (int) (alfa * 0.55f * 255) << 24;
        g.fill(x - 4, y - 3, x + ancho + 4, y + 10, fondo);
        int a = Math.max(4, (int) (alfa * 255)) << 24;
        g.drawString(f, s, x, y, a | (actual.color & 0xFFFFFF), false);
    }

    /** Al cambiar de mundo o salir, se limpia. */
    public static void limpiar() {
        COLA.clear();
        actual = null;
    }
}
