package com.bejota.engrasacoins.mixin;

import com.bejota.engrasacoins.PoseCuentos;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Al final de la animación del jugador se pone la pose del cuento (manos al fuego, cabeceo). */
@Mixin(PlayerModel.class)
public abstract class ModeloJugadorMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void engrasacoins$poseCuento(LivingEntity e, float a, float b, float edad, float yaw, float pitch, CallbackInfo ci) {
        PoseCuentos.aplicar((PlayerModel<?>) (Object) this, e, edad);
    }
}
