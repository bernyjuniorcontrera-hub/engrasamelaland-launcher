package com.bejota.artefactos;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Aros de luz en el suelo al caer con las botas: los mismos que salen alrededor de la hoguera de los cuentos
 * (borde brillante con halo, mezcla aditiva), pero más rápidos: una onda grande y tres aros seguidos.
 */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT)
public final class AnillosSuelo {
    private AnillosSuelo() {}

    private record Golpe(double x, double y, double z, long desde) {}
    private static final List<Golpe> GOLPES = new ArrayList<>();
    private static final int LUZ1 = 0xFFC24A, LUZ2 = 0xFF8A3D;
    private static final float ONDA_TICKS = 10f, ONDA_RADIO = 7f, VIDA = 12f, RADIO = 4f;

    /** Para la prueba: el tick de juego en que llegó el último golpe. */
    public static long ultimoGolpe = -1;

    public static void empezar(double x, double y, double z) {
        if (Minecraft.getInstance().level != null) ultimoGolpe = Minecraft.getInstance().level.getGameTime();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) GOLPES.add(new Golpe(x, y, z, mc.level.getGameTime()));
    }

    @SubscribeEvent
    public static void pintar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || GOLPES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { GOLPES.clear(); return; }
        float ahora = mc.level.getGameTime() + e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var cam = e.getCamera().getPosition();
        var buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        PoseStack ps = e.getPoseStack();
        for (Iterator<Golpe> it = GOLPES.iterator(); it.hasNext(); ) {
            Golpe g = it.next();
            float t = ahora - g.desde;
            if (t > 6 + VIDA) { it.remove(); continue; }
            ps.pushPose();
            ps.translate(g.x - cam.x, g.y + 0.03 - cam.y, g.z - cam.z);
            Matrix4f m = ps.last().pose();
            if (t < ONDA_TICKS) {
                float k = t / ONDA_TICKS, r = ONDA_RADIO * (1 - (1 - k) * (1 - k));
                anillo(vc, m, r, 0.5f + 1.0f * k, LUZ1, (1 - k) * 0.95f, 0.002f);
                anillo(vc, m, r * 0.8f, 0.3f + 0.5f * k, LUZ2, (1 - k) * 0.7f, 0.004f);
            }
            for (int n = 0; n < 3; n++) {
                float edad = t - n * 3;
                if (edad < 0 || edad > VIDA) continue;
                float k = edad / VIDA, r = 0.5f + (RADIO - 0.5f) * (1 - (1 - k) * (1 - k));
                anillo(vc, m, r, 0.2f + 0.15f * k, n % 2 == 0 ? LUZ1 : LUZ2, Math.min(1f, edad / 2f) * (1 - k) * 0.9f, 0.006f + n * 0.002f);
            }
            ps.popPose();
        }
        buf.endBatch(RenderType.lightning());
    }

    private static void anillo(VertexConsumer vc, Matrix4f m, float r, float ancho, int color, float alfa, float y) {
        if (alfa <= 0.01f) return;
        int seg = Math.max(32, (int) (r * 10));
        float r0 = Math.max(0, r - ancho), r2 = r + ancho;
        int cr = (color >> 16) & 255, cg = (color >> 8) & 255, cb = color & 255, a = (int) (Math.min(1f, alfa) * 255);
        for (int i = 0; i < seg; i++) {
            double a1 = Math.PI * 2 * i / seg, a2 = Math.PI * 2 * (i + 1) / seg;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1), c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            quad(vc, m, c1 * r0, s1 * r0, 0, c2 * r0, s2 * r0, 0, c2 * r, s2 * r, a, c1 * r, s1 * r, a, y, cr, cg, cb);
            quad(vc, m, c1 * r, s1 * r, a, c2 * r, s2 * r, a, c2 * r2, s2 * r2, 0, c1 * r2, s1 * r2, 0, y, cr, cg, cb);
        }
    }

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
