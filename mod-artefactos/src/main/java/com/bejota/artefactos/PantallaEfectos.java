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

    public static final int ATERRIZAJE = 1, DESPEGUE = 2, EMBESTIDA = 3, TUMBA = 4, PUNO = 5, ESPADA = 6, CAPA = 7, DOBLE = 8;

    private record Activo(int tipo, long inicio) {}
    private static final List<Activo> ACTIVOS = new ArrayList<>();
    private static PostChain cadena;
    /** Además del shader propio, un shader de Minecraft unos ticks (como hace Eufonia con los "super secret settings"):
     *  invertir en el tajo de la espada, manchas en el puñetazo, temblor de imagen al aterrizar, estela al embestir y planear. */
    private static final java.util.Map<String, PostChain> VANILLA = new java.util.HashMap<>();
    private static final java.util.Set<String> ROTOS = new java.util.HashSet<>();
    private static String vanillaDe(int tipo, float t) {
        return switch (tipo) {
            case ESPADA -> t < 2 ? "invert" : null;
            case PUNO -> t < 5 ? "blobs2" : null;
            case ATERRIZAJE -> t < 10 ? "wobble" : null;
            case EMBESTIDA -> t < Servidor.DURA + 2 ? "phosphor" : null;
            case DESPEGUE -> t < 8 ? "deconverge" : null;
            default -> null;
        };
    }
    private static boolean roto = false;
    private static int ancho, alto;
    private static long reloj = 0;

    /** Sin efectos en pantalla (el usuario los quitó: estaban solo por estar). Se deja el método para no tocar las llamadas. */
    public static void lanzar(int tipo) { }

    public static void tick() { reloj++; ACTIVOS.removeIf(a -> reloj - a.inicio > 30); }

    private static float baja(float t, float dura) { return t >= dura ? 0 : 1 - t / dura; }

    @SubscribeEvent
    public static void dibujar(RenderGuiEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (roto || mc.player == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float onda = -1, fuerza = 0, croma = 0, zoom = 0, tinte = 0, vineta = 0, ondula = 0, destello = 0, tunel = 0, satura = 1;
        float cr = 1, cg = 1, cb = 1, pesoColor = 0;
        for (Activo a : ACTIVOS) {
            float t = reloj - a.inicio + pt;
            float[] color = null; float k = 0;
            switch (a.tipo) {
                case ATERRIZAJE -> { // botas: onda dorada que deforma, destello y colores separados
                    if (t < 18) { onda = Math.max(onda, t / 18f * 1.6f); fuerza = Math.max(fuerza, 1.8f * baja(t, 18)); }
                    croma += 1.6f * baja(t, 12); destello += 0.35f * baja(t, 5); k = baja(t, 14); color = new float[]{1.0f, 0.78f, 0.35f}; satura += 0.5f * baja(t, 14); }
                case DESPEGUE -> { zoom += 1.2f * baja(t, 14); croma += 1.0f * baja(t, 14); tunel += 0.9f * baja(t, 14); k = 0.5f * baja(t, 10); color = new float[]{1.0f, 0.8f, 0.4f}; }
                case DOBLE -> { zoom += 0.6f * baja(t, 8); croma += 0.8f * baja(t, 8); destello += 0.15f * baja(t, 4); if (t < 10) { onda = Math.max(onda, t / 10f * 0.8f); fuerza = Math.max(fuerza, 0.9f * baja(t, 10)); } }
                case EMBESTIDA -> { // escudo: túnel de velocidad ámbar
                    zoom += 1.5f * baja(t, Servidor.DURA + 6); croma += 1.2f * baja(t, Servidor.DURA + 6); tunel += 1.2f * baja(t, Servidor.DURA + 4);
                    vineta += 0.6f * baja(t, Servidor.DURA + 6); k = 0.6f * baja(t, Servidor.DURA + 4); color = new float[]{1.0f, 0.72f, 0.3f}; satura += 0.6f * baja(t, Servidor.DURA); }
                case TUMBA -> { if (t < 12) { onda = Math.max(onda, t / 12f); fuerza = Math.max(fuerza, 1.3f * baja(t, 12)); } croma += 1.3f * baja(t, 8); destello += 0.25f * baja(t, 4); }
                case PUNO -> { // guantelete: golpe rojo, onda fuerte y destello
                    if (t < 14) { onda = Math.max(onda, t / 14f * 1.3f); fuerza = Math.max(fuerza, 2.2f * baja(t, 14)); }
                    croma += 2.0f * baja(t, 10); destello += 0.4f * baja(t, 4); k = 0.8f * baja(t, 10); color = new float[]{1.0f, 0.35f, 0.25f}; satura += 0.6f * baja(t, 10); }
                case ESPADA -> { // espada: tajo de brasas, pantalla roja y naranja
                    if (t < 12) { onda = Math.max(onda, t / 12f * 1.2f); fuerza = Math.max(fuerza, 1.5f * baja(t, 12)); }
                    croma += 1.5f * baja(t, 10); destello += 0.3f * baja(t, 4); k = 0.9f * baja(t, 14); color = new float[]{1.0f, 0.45f, 0.15f}; satura += 0.7f * baja(t, 12); }
                case CAPA -> { destello += 0.2f * baja(t, 5); croma += 0.6f * baja(t, 8); k = 0.4f * baja(t, 12); color = new float[]{0.75f, 0.85f, 1.0f}; }
                default -> {}
            }
            if (color != null && k > 0) { cr = cr * pesoColor / (pesoColor + k) + color[0] * k / (pesoColor + k); cg = cg * pesoColor / (pesoColor + k) + color[1] * k / (pesoColor + k); cb = cb * pesoColor / (pesoColor + k) + color[2] * k / (pesoColor + k); pesoColor += k; }
        }
        tinte = Math.min(pesoColor, 1f);
        if (ClienteArte.planeando) { vineta += 0.55f; ondula += 0.6f; croma += 0.25f; satura -= 0.25f; tinte = Math.max(tinte, 0.35f); if (pesoColor == 0) { cr = 0.78f; cg = 0.88f; cb = 1.0f; } }
        if (onda < 0 && croma < 0.01f && zoom < 0.01f && tinte < 0.01f && vineta < 0.01f && ondula < 0.01f && destello < 0.01f && tunel < 0.01f) return;
        try {
            int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
            if (cadena == null) {
                cadena = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), Artefactos.id("shaders/post/impacto.json"));
                ancho = alto = -1;
            }
            if (w != ancho || h != alto) { cadena.resize(w, h); for (PostChain c2 : VANILLA.values()) c2.resize(w, h); ancho = w; alto = h; }
            cadena.setUniform("Onda", onda);
            cadena.setUniform("Fuerza", fuerza);
            cadena.setUniform("Croma", Math.min(croma, 2.5f));
            cadena.setUniform("Zoom", Math.min(zoom, 2f));
            cadena.setUniform("Tinte", Math.min(tinte, 1f));
            cadena.setUniform("Vineta", Math.min(vineta, 0.9f));
            cadena.setUniform("Ondula", ondula);
            cadena.setUniform("Reloj", (reloj + pt) / 20f);
            cadena.setUniform("ColorR", cr); cadena.setUniform("ColorG", cg); cadena.setUniform("ColorB", cb);
            cadena.setUniform("Destello", Math.min(destello, 0.8f));
            cadena.setUniform("Tunel", Math.min(tunel, 1.5f));
            cadena.setUniform("Satura", satura);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            cadena.process(pt);
            String otro = ClienteArte.planeando ? "phosphor" : null;
            for (Activo a : ACTIVOS) { String v = vanillaDe(a.tipo, reloj - a.inicio + pt); if (v != null) { otro = v; break; } }
            if (otro != null && !ROTOS.contains(otro)) {
                try {
                    PostChain c2 = VANILLA.get(otro);
                    if (c2 == null) { c2 = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), net.minecraft.resources.ResourceLocation.withDefaultNamespace("shaders/post/" + otro + ".json")); VANILLA.put(otro, c2); c2.resize(w, h); }
                    c2.process(pt);
                } catch (Exception ex) { ROTOS.add(otro); Artefactos.LOG.error("Shader {} no disponible", otro, ex); }
            }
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
            if (a.tipo == ATERRIZAJE) e.setFOV(e.getFOV() * (1 - 0.1 * baja(t, 8)));
            if (a.tipo == PUNO) e.setFOV(e.getFOV() * (1 - 0.12 * baja(t, 6)));
            if (a.tipo == DESPEGUE) e.setFOV(e.getFOV() * (1 + 0.15 * baja(t, 12)));
        }
    }
}
