package com.bejota.engrasaman;

import java.util.function.Function;

import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

/** Tipos de dibujo con los shaders propios de la rana: cel shade y contorno (inverted hull). */
public final class TiposToon extends RenderType {
    private TiposToon(String n, VertexFormat f, VertexFormat.Mode m, int b, boolean c, boolean s, Runnable a, Runnable z) {
        super(n, f, m, b, c, s, a, z);
    }

    static ShaderInstance toon;
    static ShaderInstance contorno;

    private static final ShaderStateShard SHADER_TOON = new ShaderStateShard(() -> toon);
    private static final ShaderStateShard SHADER_CONTORNO = new ShaderStateShard(() -> contorno);

    /** Solo las caras de atrás (para el contorno). */
    private static final CullStateShard CARAS_DE_ATRAS = new CullStateShard(true) {
        @Override public void setupRenderState() { RenderSystem.enableCull(); GL11.glCullFace(GL11.GL_FRONT); }
        @Override public void clearRenderState() { GL11.glCullFace(GL11.GL_BACK); }
    };

    private static final Function<ResourceLocation, RenderType> TOON = Util.memoize(tex -> create("engrasaman_toon",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, false,
            CompositeState.builder().setShaderState(SHADER_TOON).setTextureState(new TextureStateShard(tex, false, false))
                    .setTransparencyState(NO_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                    .createCompositeState(true)));

    private static final Function<ResourceLocation, RenderType> CONTORNO = Util.memoize(tex -> create("engrasaman_contorno",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder().setShaderState(SHADER_CONTORNO).setTextureState(new TextureStateShard(tex, false, false))
                    .setTransparencyState(NO_TRANSPARENCY).setCullState(CARAS_DE_ATRAS).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                    .createCompositeState(false)));

    /** Si el shader no cargó (por ejemplo, con un pack de shaders de Iris puesto), se dibuja normal. */
    public static RenderType toon(ResourceLocation tex) { return toon != null ? TOON.apply(tex) : RenderType.entityCutoutNoCull(tex); }

    public static RenderType contorno(ResourceLocation tex) { return contorno != null ? CONTORNO.apply(tex) : null; }
}
