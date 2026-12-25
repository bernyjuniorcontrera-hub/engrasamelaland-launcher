package com.bejota.engrasacoins;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * Aviso al entrar a una aldea, como en los juegos de rol: "Entrando a" pequeño y el nombre grande en el centro de arriba,
 * entre dos líneas que se abren, con entrada y salida suaves y un toque de campana. Al salir, uno más pequeño.
 */
public final class AvisoRegion {
    private AvisoRegion() {}

    private static String nombre = "";
    private static boolean entrando;
    private static long inicio = -1;
    private static final long DURA = 4200, FUNDIDO = 700;

    static void mostrar(String n, boolean e) {
        nombre = n;
        entrando = e;
        inicio = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (e) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.9f, 0.6f));
    }

    public static void dibujar(GuiGraphics g, DeltaTracker delta) {
        if (inicio < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long t = System.currentTimeMillis() - inicio;
        long dura = entrando ? DURA : 2600;
        if (t > dura) { inicio = -1; return; }
        float a = t < FUNDIDO ? t / (float) FUNDIDO : t > dura - FUNDIDO ? (dura - t) / (float) FUNDIDO : 1f;
        a = Mth.clamp(a, 0f, 1f);
        int alfa = Math.max(4, (int) (a * 255)) << 24;
        Font f = mc.font;
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() / 5;
        if (entrando) {
            float escala = 2.6f;
            int ancho = (int) (f.width(nombre) * escala);
            // "Entrando a"
            String arriba = "Entrando a";
            g.drawString(f, arriba, cx - f.width(arriba) / 2, y - 14, 0xD0D0D0 | alfa, true);
            // nombre grande
            g.pose().pushPose();
            g.pose().translate(cx - ancho / 2f, y, 0);
            g.pose().scale(escala, escala, 1f);
            g.drawString(f, nombre, 0, 0, 0xFFFFFF | alfa, true);
            g.pose().popPose();
            // líneas que se abren a los lados
            float abre = Mth.clamp(t / 900f, 0f, 1f);
            abre = 1 - (1 - abre) * (1 - abre);
            int largo = (int) (60 * abre);
            int ly = y + (int) (4.5f * escala);
            int sep = 10;
            if (largo > 0) {
                g.fill(cx - ancho / 2 - sep - largo, ly, cx - ancho / 2 - sep, ly + 1, 0xFFFFFF | alfa);
                g.fill(cx + ancho / 2 + sep, ly, cx + ancho / 2 + sep + largo, ly + 1, 0xFFFFFF | alfa);
                // rombos en las puntas
                g.fill(cx - ancho / 2 - sep - largo - 2, ly - 1, cx - ancho / 2 - sep - largo, ly + 2, 0xFFFFFF | alfa);
                g.fill(cx + ancho / 2 + sep + largo, ly - 1, cx + ancho / 2 + sep + largo + 2, ly + 2, 0xFFFFFF | alfa);
            }
            // línea fina debajo
            int ancho2 = (int) ((ancho + 40) * abre);
            g.fill(cx - ancho2 / 2, y + (int) (10 * escala) + 2, cx + ancho2 / 2, y + (int) (10 * escala) + 3, 0x99FFFFFF & (alfa | 0xFFFFFF));
        } else {
            String s = "Saliendo de " + nombre;
            g.drawString(f, s, cx - f.width(s) / 2, y, 0xD0D0D0 | alfa, true);
        }
    }
}
