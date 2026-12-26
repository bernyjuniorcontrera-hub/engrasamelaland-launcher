package com.bejota.pincel;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Cargador en pantalla mientras se construye un pueblo (y el aviso para no pedir otro a la vez). */
@EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT)
public final class CargadorPueblo {
    private CargadorPueblo() {}

    private static volatile boolean activo;
    private static volatile long desde;
    private static volatile String quien = "";
    private static final long MAXIMO_MS = 180_000; // por si el aviso de fin se pierde

    static void poner(boolean a, String q) {
        activo = a;
        quien = q == null ? "" : q;
        if (a) desde = Util.getMillis();
    }

    /** Lo enciende ya al hacer clic, sin esperar al servidor. */
    static void empezarLocal() {
        Minecraft mc = Minecraft.getInstance();
        poner(true, mc.player != null ? mc.player.getGameProfile().getName() : "");
    }

    static boolean activo() {
        if (activo && Util.getMillis() - desde > MAXIMO_MS) activo = false;
        return activo;
    }

    @SubscribeEvent
    static void hud(RenderGuiEvent.Post e) {
        if (Minecraft.getInstance().screen == null && activo()) dibujar(e.getGuiGraphics());
    }

    @SubscribeEvent
    static void pantalla(ScreenEvent.Render.Post e) {
        if (activo()) dibujar(e.getGuiGraphics());
    }

    private static void dibujar(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Font f = mc.font;
        int sw = g.guiWidth(), sh = g.guiHeight();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(0, 0, sw, sh, 0x66000000);
        String titulo = "Construyendo Villa Engrasa…";
        Minecraft m = mc;
        boolean mio = m.player != null && m.player.getGameProfile().getName().equals(quien);
        String linea2 = mio || quien.isEmpty() ? "El mundo se queda quieto unos segundos" : "Lo está construyendo " + quien;
        long seg = (Util.getMillis() - desde) / 1000;
        String linea3 = seg + " s";
        int w = Math.max(f.width(titulo), f.width(linea2)) + 40, h = 74;
        int x = (sw - w) / 2, y = (sh - h) / 2;
        Tema.tarjeta(g, x, y, w, h, Tema.FONDO);
        // círculo de puntos que gira
        int cx = sw / 2, cy = y + 20;
        double t = Util.getMillis() / 90.0;
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            int px = cx + (int) Math.round(Math.cos(a) * 8), py = cy + (int) Math.round(Math.sin(a) * 8);
            double fase = ((t - i) % 10 + 10) % 10;
            int alfa = (int) (255 * Math.max(0.15, 1 - fase / 10));
            g.fill(px - 1, py - 1, px + 2, py + 2, (alfa << 24) | 0xFFFFFF);
        }
        g.drawCenteredString(f, titulo, cx, y + 36, Tema.TEXTO);
        g.drawCenteredString(f, linea2, cx, y + 48, Tema.TEXTO_2);
        g.drawCenteredString(f, linea3, cx, y + 60, Tema.TEXTO_3);
        g.pose().popPose();
    }
}
