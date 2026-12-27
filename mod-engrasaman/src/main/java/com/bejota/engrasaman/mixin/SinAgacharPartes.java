package com.bejota.engrasaman.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.bejota.engrasaman.PosturaRana;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;

/**
 * Al agacharse, Minecraft dobla el torso hacia delante y echa las piernas atrás pieza por pieza; en el cuerpo de la rana
 * eso la deja descoyuntada. A quien lleva la rana de CPM se le quita ese doblado por piezas: se agacha entera
 * (lo hace PosturaRana inclinando todo el cuerpo de una vez).
 */
@Mixin(PlayerRenderer.class)
public abstract class SinAgacharPartes {
    @Inject(method = "setModelProperties", at = @At("TAIL"))
    private void engrasaman$sinAgachar(AbstractClientPlayer p, CallbackInfo ci) {
        if (p.isCrouching() && PosturaRana.lleva(p)) ((PlayerRenderer) (Object) this).getModel().crouching = false;
    }
}
