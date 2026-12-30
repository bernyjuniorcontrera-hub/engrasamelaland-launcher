package com.bejota.artefactos;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Efectos de pantalla con shader (como los de las series de Eufonia): la pantalla se deforma con una onda,
 * los colores se separan, se desenfoca hacia el centro al embestir o despegar, ondula con el calor y destella.
 */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class PantallaEfectos {
    private PantallaEfectos() {}

    public static final int ATERRIZAJE = 1, DESPEGUE = 2, EMBESTIDA = 3, TUMBA = 4;

    private record Activo(int tipo, long inicio) {}
    private static final List<Activo> ACTIVOS = new ArrayList<>();
    private static PostChain cadena;
    private static boolean roto = false;
    private static int ancho, alto;
    private static long reloj = 0;

    public static void lanzar(int tipo) { ACTIVOS.add(new Activo(tipo, reloj)); }

    public static void tick() { reloj++; ACTIVOS.removeIf(a -> reloj - a.inicio > 30); }

    private static float baja(float t, float dura) { return t >= dura ? 0 : 1 - t / dura; }

    @SubscribeEvent
    public static void dibujar(RenderGuiEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (roto || mc.player == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float onda = -1, fuerza = 0, croma = 0, zoom = 0, tinte = 0, vineta = 0, ondula = 0;
        for (Activo a : ACTIVOS) {
            float t = reloj - a.inicio + pt;
            switch (a.tipo) {
                case ATERRIZAJE -> { if (t < 16) { onda = Math.max(onda, t / 16f * 1.5f); fuerza = Math.max(fuerza, 1.2f * baja(t, 16)); }
                                     croma += 0.9f * baja(t, 10); tinte += 0.45f * baja(t, 8); }
                case DESPEGUE -> { zoom += 0.8f * baja(t, 12); croma += 0.6f * baja(t, 12); }
                case EMBESTIDA -> { zoom += 1.1f * baja(t, Servidor.DURA + 4); croma += 0.8f * baja(t, Servidor.DURA + 4); tinte += 0.3f * baja(t, 6); vineta += 0.5f * baja(t, Servidor.DURA + 4); }
                case TUMBA -> { if (t < 10) { onda = Math.max(onda, t / 10f * 0.9f); fuerza = Math.max(fuerza, 0.8f * baja(t, 10)); } croma += 0.7f * baja(t, 7); }
                default -> {}
            }
        }
        if (ClienteArte.planeando) { vineta += 0.45f; ondula += 0.5f; croma += 0.15f; }
        if (onda < 0 && croma < 0.01f && zoom < 0.01f && tinte < 0.01f && vineta < 0.01f && ondula < 0.01f) return;
        try {
            int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
            if (cadena == null) {
                cadena = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), Artefactos.id("shaders/post/impacto.json"));
                ancho = alto = -1;
            }
            if (w != ancho || h != alto) { cadena.resize(w, h); ancho = w; alto = h; }
            cadena.setUniform("Onda", onda);
            cadena.setUniform("Fuerza", fuerza);
            cadena.setUniform("Croma", Math.min(croma, 1.5f));
            cadena.setUniform("Zoom", Math.min(zoom, 1.5f));
            cadena.setUniform("Tinte", Math.min(tinte, 1f));
            cadena.setUniform("Vineta", Math.min(vineta, 0.9f));
            cadena.setUniform("Ondula", ondula);
            cadena.setUniform("Reloj", (reloj + pt) / 20f);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            cadena.process(pt);
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableDepthTest();
        } catch (Exception ex) {
            roto = true;
            Artefactos.LOG.error("No se pudo cargar el shader de efectos de pantalla", ex);
        }
    }

    /** Golpe de cámara: al embestir el campo de visión se abre de golpe y vuelve. */
    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov e) {
        for (Activo a : ACTIVOS) {
            float t = (float) (reloj - a.inicio + e.getPartialTick());
            if (a.tipo == EMBESTIDA) e.setFOV(e.getFOV() * (1 + 0.18 * baja(t, Servidor.DURA + 4)));
            if (a.tipo == ATERRIZAJE) e.setFOV(e.getFOV() * (1 - 0.06 * baja(t, 8)));
        }
    }
}
