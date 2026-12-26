package com.bejota.dedsafio.mixin;

import com.bejota.dedsafio.Vaiven;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** El cuerpo entero se mece un poquito al andar (AvatarRendererSwayMixin del original). */
@Mixin(PlayerRenderer.class)
public abstract class VaivenMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"))
    private void ded$vaiven(AbstractClientPlayer e, PoseStack ps, float bob, float rotCuerpo, float parcial, float escala, CallbackInfo ci) {
        float t = Vaiven.inclinacion(e, parcial);
        if (t != 0f) ps.mulPose(Axis.ZP.rotation(t));
    }
}
