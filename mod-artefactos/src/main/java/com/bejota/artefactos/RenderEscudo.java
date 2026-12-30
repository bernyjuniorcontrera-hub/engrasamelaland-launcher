package com.bejota.artefactos;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * El escudo de brasas en 3D: la misma forma y los mismos píxeles que su dibujo del inventario,
 * con grosor, y sujeto en el brazo como el escudo de Minecraft (con su asa).
 */
public class RenderEscudo extends BlockEntityWithoutLevelRenderer {
    private static final String[] TEX = {"escudo_brasas", "escudo_brasas_tibio", "escudo_brasas_rojo"};
    private final Dibujo[] dibujos = new Dibujo[3];
    private ShieldModel asa;

    private record Dibujo(ResourceLocation tex, boolean[][] lleno, int w, int h, int x0, int y0, int x1, int y1) {}

    public RenderEscudo() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    private Dibujo dibujo(int i) {
        if (dibujos[i] != null) return dibujos[i];
        ResourceLocation tex = Artefactos.id("textures/item/" + TEX[i] + ".png");
        try (var in = Minecraft.getInstance().getResourceManager().getResource(tex).orElseThrow().open(); NativeImage img = NativeImage.read(in)) {
            int w = img.getWidth(), h = img.getHeight(), x0 = w, y0 = h, x1 = -1, y1 = -1;
            boolean[][] lleno = new boolean[w][h];
            for (int x = 0; x < w; x++) for (int y = 0; y < h; y++)
                if (((img.getPixelRGBA(x, y) >>> 24) & 255) > 127) {
                    lleno[x][y] = true;
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                }
            dibujos[i] = new Dibujo(tex, lleno, w, h, x0, y0, x1, y1);
        } catch (Exception e) {
            Artefactos.LOG.error("No se pudo leer el dibujo del escudo {}", tex, e);
            dibujos[i] = new Dibujo(tex, new boolean[1][1], 1, 1, 0, 0, 0, 0);
        }
        return dibujos[i];
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        int c = EscudoBrasas.calor(stack);
        Dibujo d = dibujo(c >= EscudoBrasas.MAX ? 2 : c >= 1 ? 1 : 0);
        if (asa == null) asa = new ShieldModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.SHIELD));
        ps.pushPose();
        ps.scale(1.0F, -1.0F, -1.0F);
        // asa del escudo de Minecraft
        asa.handle().render(ps, buf.getBuffer(asa.renderType(ResourceLocation.withDefaultNamespace("textures/entity/shield_base_nopattern.png"))), luz, overlay);
        // tabla: un cubito por cada píxel del dibujo
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(d.tex));
        PoseStack.Pose p = ps.last();
        float s = 0.8F / 16F, zf = -2.0F / 16F, zb = -1.0F / 16F;   // tamaño parecido al escudo de Minecraft (13x16)
        float cx = (d.x0 + d.x1 + 1) / 2F, cy = (d.y0 + d.y1 + 1) / 2F;
        for (int x = d.x0; x <= d.x1; x++)
            for (int y = d.y0; y <= d.y1; y++) {
                if (!d.lleno[x][y]) continue;
                float a = (x - cx) * s, b = a + s, t = (y - cy) * s, u = t + s;
                float u0 = (x + 0.1F) / d.w, u1 = (x + 0.9F) / d.w, v0 = (y + 0.1F) / d.h, v1 = (y + 0.9F) / d.h;
                cara(vc, p, a, t, zf, b, t, zf, b, u, zf, a, u, zf, u0, v0, u1, v1, luz, overlay, 0, 0, -1);   // frente
                cara(vc, p, b, t, zb, a, t, zb, a, u, zb, b, u, zb, u0, v0, u1, v1, luz, overlay, 0, 0, 1);    // atrás
                if (!lleno(d, x - 1, y)) cara(vc, p, a, t, zb, a, t, zf, a, u, zf, a, u, zb, u0, v0, u1, v1, luz, overlay, -1, 0, 0);
                if (!lleno(d, x + 1, y)) cara(vc, p, b, t, zf, b, t, zb, b, u, zb, b, u, zf, u0, v0, u1, v1, luz, overlay, 1, 0, 0);
                if (!lleno(d, x, y - 1)) cara(vc, p, a, t, zb, b, t, zb, b, t, zf, a, t, zf, u0, v0, u1, v1, luz, overlay, 0, -1, 0);
                if (!lleno(d, x, y + 1)) cara(vc, p, a, u, zf, b, u, zf, b, u, zb, a, u, zb, u0, v0, u1, v1, luz, overlay, 0, 1, 0);
            }
        ps.popPose();
    }

    private static boolean lleno(Dibujo d, int x, int y) { return x >= 0 && y >= 0 && x < d.w && y < d.h && d.lleno[x][y]; }

    private static void cara(VertexConsumer vc, PoseStack.Pose p, float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float u0, float v0, float u1, float v1, int luz, int ov, float nx, float ny, float nz) {
        vc.addVertex(p, x1, y1, z1).setColor(-1).setUv(u0, v0).setOverlay(ov).setLight(luz).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x2, y2, z2).setColor(-1).setUv(u1, v0).setOverlay(ov).setLight(luz).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x3, y3, z3).setColor(-1).setUv(u1, v1).setOverlay(ov).setLight(luz).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x4, y4, z4).setColor(-1).setUv(u0, v1).setOverlay(ov).setLight(luz).setNormal(p, nx, ny, nz);
    }
}
