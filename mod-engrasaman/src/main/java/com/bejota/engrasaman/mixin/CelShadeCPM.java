package com.bejota.engrasaman.mixin;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import com.bejota.engrasaman.TiposToon;

/**
 * Cel shade para los modelos de Customizable Player Models: donde CPM dibuja la skin del modelo con el tipo translúcido
 * normal, se usa el shader de cel shade de Engrasaman (luz en dos bandas duras). Si CPM no está instalado, no se aplica.
 */
@Pseudo
@Mixin(targets = "com.tom.cpm.client.ModelTexture", remap = false)
public abstract class CelShadeCPM {
    @Shadow(remap = false) private Function<ResourceLocation, RenderType> renderType;

    @Shadow(remap = false) public abstract ResourceLocation getTexture();

    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true, remap = false)
    private void engrasaman$celShade(CallbackInfoReturnable<RenderType> cir) {
        ResourceLocation tex = getTexture();
        if (tex == null) return;
        if (cir.getReturnValue() != RenderType.entityTranslucent(tex)) return;   // solo la skin normal (no armadura, no brillos)
        RenderType toon = TiposToon.toon(tex);
        if (toon != null) cir.setReturnValue(toon);
    }
}
