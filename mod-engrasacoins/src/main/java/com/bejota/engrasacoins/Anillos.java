package com.bejota.engrasacoins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Anillos de luz en el suelo alrededor de una hoguera (referencia: el efecto de la fogata de DEDsafío, con nuestros colores):
 * una onda grande que se abre al empezar, y anillos que nacen en el fuego y se van abriendo mientras dura.
 * Dos tonos del cuento que se alternan, con brillo suave (mezcla aditiva).
 */
public final class Anillos {
    private Anillos() {}

    private record Efecto(BlockPos centro, int luz1, int luz2, long desde, int ticks, boolean onda) {}
    private static final List<Efecto> EFECTOS = new ArrayList<>();

    /** Cada cuánto nace un anillo, cuánto vive y hasta dónde se abre (bloques). */
    private static final int CADA = 10, VIDA = 46;
    private static final float RADIO = 6.5f, ONDA_RADIO = 22f, ONDA_TICKS = 34f;

    public static void empezar(BlockPos centro, String cuento, int ticks, boolean onda) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        CatalogoCuentos.Cuento c = CatalogoCuentos.porId(cuento);
        if (c == null) c = CatalogoCuentos.TODOS.get(0);
        EFECTOS.removeIf(e -> e.centro.equals(centro));
        EFECTOS.add(new Efecto(centro, c.luz1(), c.luz2(), mc.level.getGameTime(), ticks, onda));
    }

    public static void pintar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || EFECTOS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { EFECTOS.clear(); return; }
        float ahora = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var cam = e.getCamera().getPosition();
        var buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        PoseStack ps = e.getPoseStack();
        for (Iterator<Efecto> it = EFECTOS.iterator(); it.hasNext(); ) {
            Efecto f = it.next();
            float t = ahora - f.desde;
            if (t > f.ticks + VIDA) { it.remove(); continue; }
            ps.pushPose();
            ps.translate(f.centro.getX() + 0.5 - cam.x, f.centro.getY() + 0.04 - cam.y, f.centro.getZ() + 0.5 - cam.z);
            Matrix4f m = ps.last().pose();
            // la onda grande del principio
            if (f.onda && t < ONDA_TICKS) {
                float k = t / ONDA_TICKS, r = ONDA_RADIO * (1 - (1 - k) * (1 - k));
                anillo(vc, m, r, 0.6f + 1.4f * k, f.luz1, (1 - k) * 0.9f, 0.002f);
                anillo(vc, m, r * 0.8f, 0.35f + 0.6f * k, f.luz2, (1 - k) * 0.6f, 0.004f);
            }
            // los anillos que nacen en el fuego y se abren
            int n = 0;
            for (int nace = 0; nace <= f.ticks; nace += CADA, n++) {
                float edad = t - nace;
                if (edad < 0 || edad > VIDA) continue;
                float k = edad / VIDA;
                float r = 0.7f + (RADIO - 0.7f) * (1 - (1 - k) * (1 - k));
                float alfa = Math.min(1f, edad / 5f) * (1 - k) * 0.85f;
                anillo(vc, m, r, 0.22f + 0.18f * k, n % 2 == 0 ? f.luz1 : f.luz2, alfa, 0.006f + n % 3 * 0.002f);
            }
            // un disco suave debajo del fuego mientras dura
            float fin = Math.min(1f, Math.min(t / 10f, (f.ticks + VIDA - t) / 20f));
            if (fin > 0) disco(vc, m, RADIO * 0.85f, f.luz1, 0.22f * fin);
            ps.popPose();
        }
        buf.endBatch(RenderType.lightning());
    }

    /** Un anillo plano: un borde brillante con un halo que se apaga hacia fuera y hacia dentro. */
    private static void anillo(VertexConsumer vc, Matrix4f m, float r, float ancho, int color, float alfa, float y) {
        if (alfa <= 0.01f) return;
        int seg = Math.max(32, (int) (r * 10));
        float r0 = Math.max(0, r - ancho), r2 = r + ancho;
        int cr = (color >> 16) & 255, cg = (color >> 8) & 255, cb = color & 255;
        int a = (int) (Math.min(1f, alfa) * 255);
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1), c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            // por dentro: de nada al borde; por fuera: del borde a nada
            quad(vc, m, c1 * r0, s1 * r0, 0, c2 * r0, s2 * r0, 0, c2 * r, s2 * r, a, c1 * r, s1 * r, a, y, cr, cg, cb);
            quad(vc, m, c1 * r, s1 * r, a, c2 * r, s2 * r, a, c2 * r2, s2 * r2, 0, c1 * r2, s1 * r2, 0, y, cr, cg, cb);
        }
    }

    private static void disco(VertexConsumer vc, Matrix4f m, float r, int color, float alfa) {
        int seg = 48;
        int cr = (color >> 16) & 255, cg = (color >> 8) & 255, cb = color & 255, a = (int) (alfa * 255);
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            quad(vc, m, 0, 0, a, 0, 0, a, (float) Math.cos(a2) * r, (float) Math.sin(a2) * r, 0, (float) Math.cos(a1) * r, (float) Math.sin(a1) * r, 0, 0.001f, cr, cg, cb);
        }
    }

    /** Un cuadro plano en el suelo, por las dos caras (se ve desde arriba y desde abajo). */
    private static void quad(VertexConsumer vc, Matrix4f m, float x1, float z1, int a1, float x2, float z2, int a2,
                             float x3, float z3, int a3, float x4, float z4, int a4, float y, int r, int g, int b) {
        vc.addVertex(m, x1, y, z1).setColor(r, g, b, a1);
        vc.addVertex(m, x2, y, z2).setColor(r, g, b, a2);
        vc.addVertex(m, x3, y, z3).setColor(r, g, b, a3);
        vc.addVertex(m, x4, y, z4).setColor(r, g, b, a4);
        vc.addVertex(m, x4, y, z4).setColor(r, g, b, a4);
        vc.addVertex(m, x3, y, z3).setColor(r, g, b, a3);
        vc.addVertex(m, x2, y, z2).setColor(r, g, b, a2);
        vc.addVertex(m, x1, y, z1).setColor(r, g, b, a1);
    }
}
