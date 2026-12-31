package com.bejota.engrasacoins.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.bejota.engrasacoins.HudCuentos;

import net.minecraft.client.gui.GuiGraphics;

/** Todo el texto blanco de la pantalla de juego (números de los objetos, jefes, avisos, chat...) sale en el crema del HUD. */
@Mixin(GuiGraphics.class)
abstract class TextoHudMixin {
    @ModifyVariable(method = {
            "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I",
            "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;FFIZ)I"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int engrasacoins$crema(int color) { return HudCuentos.colorTexto(color); }

    @ModifyVariable(method = {
            "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I",
            "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private int engrasacoins$cremaEntero(int color) { return HudCuentos.colorTexto(color); }
}
