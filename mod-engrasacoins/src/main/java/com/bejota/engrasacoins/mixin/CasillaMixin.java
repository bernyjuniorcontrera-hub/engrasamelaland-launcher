package com.bejota.engrasacoins.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;

/** La casilla señalada con el ratón lleva el borde dorado del selector del HUD, en vez del cuadro blanco. */
@Mixin(AbstractContainerScreen.class)
abstract class CasillaMixin {
    @Inject(method = "renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;IIII)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void engrasacoins$dorada(GuiGraphics g, int x, int y, int z, int color, CallbackInfo ci) {
        RenderType r = RenderType.guiOverlay();
        g.fill(r, x, y, x + 16, y + 16, z, 0x30FFC860);
        g.fill(r, x - 1, y - 1, x + 17, y, z, 0xFFFFE286);
        g.fill(r, x - 1, y + 16, x + 17, y + 17, z, 0xFFECA632);
        g.fill(r, x - 1, y, x, y + 16, z, 0xFFECA632);
        g.fill(r, x + 16, y, x + 17, y + 16, z, 0xFFECA632);
        ci.cancel();
    }
}
