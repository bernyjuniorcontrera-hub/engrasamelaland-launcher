package com.bejota.pincel;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Bloques "fantasma": la vista previa en 3D, translúcida, de lo que se va a construir. */
final class Fantasmas {
    private Fantasmas() {}

    record Fantasma(BlockPos pos, BlockState estado) {
    }

    static final int MAX = 9000;

    /** Pasa bloques del núcleo a fantasmas: sin aire y sin los que ya son iguales en el mundo (así se ve solo lo que cambia). */
    static List<Fantasma> de(Level level, List<com.bejota.pincel.nucleo.Bloque> bloques) {
        List<Fantasma> out = new ArrayList<>();
        for (com.bejota.pincel.nucleo.Bloque b : bloques) {
            if (b.estado().equals("minecraft:air")) continue;
            BlockPos p = new BlockPos(b.x(), b.y(), b.z());
            BlockState st = Bloques.estado(level, b.estado());
            if (st.isAir() || level.getBlockState(p).getBlock() == st.getBlock()) continue;
            out.add(new Fantasma(p, st));
            if (out.size() >= MAX) break;
        }
        return out;
    }

    /** Envuelve un VertexConsumer bajando la opacidad. */
    record Translucido(VertexConsumer d, int alfa) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { d.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { d.setColor(r, g, b, a * alfa / 255); return this; }
        @Override public VertexConsumer setUv(float u, float v) { d.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { d.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { d.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { d.setNormal(x, y, z); return this; }
    }

    /** Dibuja los fantasmas (la pose ya está trasladada a coordenadas de mundo). */
    static void dibujar(PoseStack ps, MultiBufferSource.BufferSource buf, Level level, List<Fantasma> lista, int alfa) {
        if (lista.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher br = mc.getBlockRenderer();
        VertexConsumer vc = new Translucido(buf.getBuffer(Sheets.translucentCullBlockSheet()), alfa);
        for (Fantasma f : lista) {
            if (f.estado.getRenderShape() != RenderShape.MODEL) continue;
            BakedModel model = br.getBlockModel(f.estado);
            int color = mc.getBlockColors().getColor(f.estado, level, f.pos, 0);
            float r = 1, g = 1, b = 1;
            if (color != -1) { r = ((color >> 16) & 255) / 255f; g = ((color >> 8) & 255) / 255f; b = (color & 255) / 255f; }
            ps.pushPose();
            ps.translate(f.pos.getX() + 0.5, f.pos.getY() + 0.5, f.pos.getZ() + 0.5);
            ps.scale(1.004f, 1.004f, 1.004f); // un pelo más grande: no parpadea contra el bloque real
            ps.translate(-0.5, -0.5, -0.5);
            br.getModelRenderer().renderModel(ps.last(), vc, f.estado, model, r, g, b, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            ps.popPose();
        }
        buf.endBatch(Sheets.translucentCullBlockSheet());
    }
}
