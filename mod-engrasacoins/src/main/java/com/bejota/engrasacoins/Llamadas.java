package com.bejota.engrasacoins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/** Las llamadas del silbato: el nombre y la distancia flotando donde silbó, visibles a través de las paredes. */
public final class Llamadas {
    private Llamadas() {}

    private record Llamada(String quien, Vec3 donde, long hasta) {}
    private static final List<Llamada> LISTA = new ArrayList<>();

    public static void nueva(String quien, double x, double y, double z, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        LISTA.removeIf(l -> l.quien.equals(quien));
        LISTA.add(new Llamada(quien, new Vec3(x, y, z), mc.level.getGameTime() + ticks));
    }

    public static void pintar(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || LISTA.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { LISTA.clear(); return; }
        long ahora = mc.level.getGameTime();
        LISTA.removeIf(l -> l.hasta < ahora);
        var cam = e.getCamera();
        Vec3 c = cam.getPosition();
        var buf = mc.renderBuffers().bufferSource();
        Font f = mc.font;
        PoseStack ps = e.getPoseStack();
        for (Llamada l : LISTA) {
            if (l.quien.equals(mc.player.getName().getString())) continue;
            Vec3 d = l.donde.subtract(c);
            double dist = d.length();
            // lejos se dibuja a 24 bloques en su dirección, con el tamaño que tendría ahí
            double k = dist > 24 ? 24 / dist : 1;
            ps.pushPose();
            ps.translate(d.x * k, d.y * k, d.z * k);
            ps.mulPose(cam.rotation());
            float esc = (float) (0.025 * Math.max(1, Math.min(dist, 24) / 6));
            ps.scale(esc, -esc, esc);
            long resta = l.hasta - ahora;
            int alfa = (int) (Math.min(1, resta / 20.0) * 255);
            String t1 = "▼ " + l.quien, t2 = (int) dist + " m";
            var m = ps.last().pose();
            f.drawInBatch(t1, -f.width(t1) / 2f, 0, (alfa << 24) | 0xFFE9B0, false, m, buf, Font.DisplayMode.SEE_THROUGH, (alfa / 3) << 24, LightTexture.FULL_BRIGHT);
            f.drawInBatch(t2, -f.width(t2) / 2f, 11, (alfa << 24) | 0xC8CCD2, false, m, buf, Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
        buf.endBatch();
    }
}
