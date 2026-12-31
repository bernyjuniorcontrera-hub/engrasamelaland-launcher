package com.bejota.engrasacoins.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** La lista de jugadores (Tab) en marrón con marco dorado, como el HUD de Cuentos. */
@Mixin(PlayerTabOverlay.class)
public class ListaJugadoresMixin {
    @Unique private static final int FONDO = 0xD62B1409, FILA = 0xE85C3214, ORO = 0xFFECA632, CLARO = 0xFFFFE286;
    @Unique private int cuentos$x0, cuentos$y0, cuentos$x1, cuentos$y1;

    @Inject(method = "render", at = @At("HEAD"))
    private void cuentos$empieza(GuiGraphics g, int ancho, Scoreboard sb, Objective o, CallbackInfo ci) {
        cuentos$x0 = Integer.MAX_VALUE; cuentos$y0 = Integer.MAX_VALUE; cuentos$x1 = cuentos$y1 = Integer.MIN_VALUE;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), require = 0)
    private void cuentos$fondo(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        if (color != Integer.MIN_VALUE) { g.fill(x0, y0, x1, y1, FILA); return; }
        g.fill(x0 - 5, y0, x1 + 5, y1, FONDO);
        cuentos$x0 = Math.min(cuentos$x0, x0 - 5); cuentos$x1 = Math.max(cuentos$x1, x1 + 5);
        cuentos$y0 = Math.min(cuentos$y0, y0); cuentos$y1 = Math.max(cuentos$y1, y1);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void cuentos$marco(GuiGraphics g, int ancho, Scoreboard sb, Objective o, CallbackInfo ci) {
        if (cuentos$x0 > cuentos$x1) return;
        int a = cuentos$x0, b = cuentos$y0 - 3, c = cuentos$x1, d = cuentos$y1 + 3;
        g.fill(a, b, c, b + 3, FONDO); g.fill(a, d - 3, c, d, FONDO);
        g.fill(a, b, c, b + 1, ORO); g.fill(a, d - 1, c, d, ORO); g.fill(a, b, a + 1, d, ORO); g.fill(c - 1, b, c, d, ORO);
        for (int x : new int[]{a - 1, c - 2}) for (int y : new int[]{b - 1, d - 2}) g.fill(x, y, x + 3, y + 3, CLARO);
    }
}
