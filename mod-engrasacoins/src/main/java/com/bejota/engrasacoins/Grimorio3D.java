package com.bejota.engrasacoins;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;

/**
 * El grimorio en 3D mientras se abre en la mano (como el libro de la mesa de encantamientos, con su propia textura):
 * sube delante de la cara, se abren las tapas y se pasan dos hojas. En el inventario sigue siendo el dibujo 2D.
 */
public final class Grimorio3D {
    private Grimorio3D() {}

    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "textures/entity/grimorio_3d.png");
    private static BookModel modelo;

    private static float suave(float a, float b, float x) {
        float k = Mth.clamp((x - a) / (b - a), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Pinta el grimorio en la mano en primera persona. Devuelve true si lo pintó (y hay que tapar la mano normal). */
    public static boolean pintar(PoseStack ps, MultiBufferSource buf, int luz, float pt, InteractionHand mano) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null || !p.isUsingItem() || p.getUsedItemHand() != mano || !p.getUseItem().is(Registro.LIBRO.get())) return false;
        if (modelo == null) modelo = new BookModel(mc.getEntityModels().bakeLayer(ModelLayers.BOOK));
        float t = LibroCuentos.ABRIR - p.getUseItemRemainingTicks() + pt;   // 0 a 16
        float sube = suave(0, 6, t);
        float abrir = suave(3, 11, t);
        float hoja1 = suave(8, 13, t), hoja2 = suave(10.5f, 15.5f, t);
        int lado = (mano == InteractionHand.MAIN_HAND) == (p.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1;
        ps.pushPose();
        // de la mano al centro, delante de la cara
        ps.translate(lado * Mth.lerp(sube, 0.55f, 0.0f), Mth.lerp(sube, -0.6f, 0.0f), Mth.lerp(sube, -0.75f, -0.72f));
        ps.mulPose(Axis.YP.rotationDegrees(Mth.lerp(sube, lado * -35f, 0f) + Cliente3D.GIRO_Y));
        ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(sube, lado * 30f, 0f)));   // de ladeado en la mano a derecho
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(sube, 0f, Cliente3D.INCLINA)));   // la parte de arriba un poco hacia atrás, como al leer
        float esc = 0.6f;
        ps.scale(esc, esc, esc);
        modelo.setupAnim(t, hoja1, hoja2, abrir);
        int tapa = CatalogoCuentos.de(p.getUseItem()).indice();   // cada cuento con su tapa recoloreada
        ResourceLocation tex = tapa == 0 ? TEX : ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "textures/entity/grimorio_3d_t" + tapa + ".png");
        modelo.renderToBuffer(ps, buf.getBuffer(RenderType.entityCutout(tex)), luz, OverlayTexture.NO_OVERLAY);
        ps.popPose();
        return true;
    }

    /** Ángulos para ajustar la orientación del libro. */
    static final class Cliente3D {
        static float GIRO_Y = -90f, INCLINA = 18f;
    }
}
