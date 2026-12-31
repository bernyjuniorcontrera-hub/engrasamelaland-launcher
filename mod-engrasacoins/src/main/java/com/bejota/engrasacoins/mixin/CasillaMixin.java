package com.bejota.engrasacoins.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** La casilla señalada se enciende en dorado suave en vez de blanco; el borde lo pone CasillaDorada. */
@Mixin(AbstractContainerScreen.class)
abstract class CasillaMixin {
    @Inject(method = "getSlotColor(I)I", at = @At("HEAD"), cancellable = true, require = 0)
    private void engrasacoins$dorada(int casilla, CallbackInfoReturnable<Integer> cir) { cir.setReturnValue(0x38FFC860); }
}
