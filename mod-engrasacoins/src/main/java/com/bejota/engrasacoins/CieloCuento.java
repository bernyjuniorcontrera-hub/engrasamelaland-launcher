package com.bejota.engrasacoins;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * El cielo de los cuentos: la niebla del color del cuento abajo (ver NieblaCuento) y, al mirar arriba,
 * un cielo de estrellas que titilan con auroras del color del cuento (referencia: el cielo de la fogata de DEDsafío).
 */
public final class CieloCuento extends DimensionSpecialEffects {
    public CieloCuento() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brillo) {
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    private static final int ESTRELLAS = 1400;
    private static final float[] DIR = new float[ESTRELLAS * 3], TAM = new float[ESTRELLAS], FASE = new float[ESTRELLAS];
    static {
        RandomSource r = RandomSource.create(7351L);
        for (int i = 0; i < ESTRELLAS; i++) {
            double x, y, z, l;
            do { x = r.nextDouble() * 2 - 1; y = r.nextDouble() * 2 - 1; z = r.nextDouble() * 2 - 1; l = x * x + y * y + z * z; } while (l > 1 || l < 0.01);
            l = Math.sqrt(l);
            DIR[i * 3] = (float) (x / l); DIR[i * 3 + 1] = (float) (y / l); DIR[i * 3 + 2] = (float) (z / l);
            TAM[i] = 0.12f + r.nextFloat() * r.nextFloat() * 0.35f;
            FASE[i] = r.nextFloat() * 6.28f;
        }
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float parcial, Matrix4f vista, Camera camara, Matrix4f proyeccion, boolean niebla, Runnable ponerNiebla) {
        CatalogoCuentos.Cuento c = NieblaCuento.cuentoActual();
        float t = ticks + parcial;
        PoseStack ps = new PoseStack();
        ps.mulPose(vista);
        Matrix4f m = ps.last().pose();

        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        aurora(b, m, t, c.luz1(), c.luz2());
        estrellas(b, m, t);
        BufferUploader.drawWithShader(b.buildOrThrow());

        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        ponerNiebla.run();
        return true;
    }

    /** Estrellas: más claras arriba, se pierden en la niebla hacia el horizonte; titilan despacio. */
    private static void estrellas(BufferBuilder b, Matrix4f m, float t) {
        for (int i = 0; i < ESTRELLAS; i++) {
            float x = DIR[i * 3], y = DIR[i * 3 + 1], z = DIR[i * 3 + 2];
            if (y < 0.08f) continue;
            float alto = Math.min(1f, (y - 0.08f) / 0.35f);
            float brillo = alto * (0.55f + 0.45f * (float) Math.sin(t * 0.05f + FASE[i]));
            if (brillo < 0.04f) continue;
            float s = TAM[i];
            // dos vectores perpendiculares a la dirección para el cuadrito
            float ux, uy, uz;
            if (Math.abs(y) < 0.9f) { ux = -z; uy = 0; uz = x; } else { ux = 1; uy = 0; uz = 0; }
            float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz); ux /= ul; uy /= ul; uz /= ul;
            float vx = y * uz - z * uy, vy = z * ux - x * uz, vz = x * uy - y * ux;
            float d = 100f, cx = x * d, cy = y * d, cz = z * d;
            int a = (int) (brillo * 255);
            b.addVertex(m, cx - ux * s - vx * s, cy - uy * s - vy * s, cz - uz * s - vz * s).setColor(235, 240, 255, a);
            b.addVertex(m, cx - ux * s + vx * s, cy - uy * s + vy * s, cz - uz * s + vz * s).setColor(235, 240, 255, a);
            b.addVertex(m, cx + ux * s + vx * s, cy + uy * s + vy * s, cz + uz * s + vz * s).setColor(235, 240, 255, a);
            b.addVertex(m, cx + ux * s - vx * s, cy + uy * s - vy * s, cz + uz * s - vz * s).setColor(235, 240, 255, a);
        }
    }

    /** Auroras: cortinas que ondulan, brillantes abajo y que se apagan hacia arriba, en los dos tonos del cuento. */
    private static void aurora(BufferBuilder b, Matrix4f m, float t, int luz1, int luz2) {
        for (int banda = 0; banda < 3; banda++) {
            int color = banda == 1 ? luz2 : luz1;
            int cr = (color >> 16) & 255, cg = (color >> 8) & 255, cb = color & 255;
            float giro = banda * 2.1f + t * 0.0008f;
            float base = 22f + banda * 9f, altura = 26f + banda * 6f;
            int seg = 48;
            for (int i = 0; i < seg; i++) {
                float k1 = (float) i / seg, k2 = (float) (i + 1) / seg;
                // una cortina que recorre ~140 grados del cielo
                float ang1 = giro + k1 * 2.4f, ang2 = giro + k2 * 2.4f;
                float o1 = (float) Math.sin(k1 * 9 + t * 0.02f + banda) * 6f, o2 = (float) Math.sin(k2 * 9 + t * 0.02f + banda) * 6f;
                float r1 = 80f + o1, r2 = 80f + o2;
                float x1 = (float) Math.cos(ang1) * r1, z1 = (float) Math.sin(ang1) * r1;
                float x2 = (float) Math.cos(ang2) * r2, z2 = (float) Math.sin(ang2) * r2;
                // se apaga en los extremos de la cortina y late despacio
                float borde = (float) Math.sin(Math.PI * (k1 + k2) / 2);
                float late = 0.6f + 0.4f * (float) Math.sin(t * 0.03f + k1 * 5 + banda * 1.7f);
                int a = (int) (190 * borde * late);
                b.addVertex(m, x1, base, z1).setColor(cr, cg, cb, a);
                b.addVertex(m, x2, base, z2).setColor(cr, cg, cb, a);
                b.addVertex(m, x2, base + altura, z2).setColor(cr, cg, cb, 0);
                b.addVertex(m, x1, base + altura, z1).setColor(cr, cg, cb, 0);
                // y por debajo un resplandor corto que se funde con la niebla
                b.addVertex(m, x1, base - 6, z1).setColor(cr, cg, cb, 0);
                b.addVertex(m, x2, base - 6, z2).setColor(cr, cg, cb, 0);
                b.addVertex(m, x2, base, z2).setColor(cr, cg, cb, a);
                b.addVertex(m, x1, base, z1).setColor(cr, cg, cb, a);
            }
        }
    }
}
