package com.bejota.engrasacoins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Botón con el estilo del grimorio: placa de cuero con esquinas de plata (textura hecha con SpriteCook),
 * puntadas que se iluminan al pasar el ratón y aspecto apagado cuando no se puede pulsar.
 * Con 'flecha' es una pestaña de cuero con punta de plata para pasar de página.
 */
public class BotonGrimorio extends Button {
    private static ResourceLocation s(String n) { return ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "grimorio/" + n); }
    private static final ResourceLocation NORMAL = s("boton"), ENCIMA = s("boton_encima"), APAGADO = s("boton_apagado");
    private final int flecha;   // 0 = botón de texto, -1 = página anterior, 1 = página siguiente

    public BotonGrimorio(int x, int y, int w, int h, Component texto, OnPress accion, int flecha) {
        super(x, y, w, h, texto, accion, DEFAULT_NARRATION);
        this.flecha = flecha;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        boolean encima = active && isHoveredOrFocused();
        if (flecha != 0) {
            g.blitSprite(s((flecha < 0 ? "flecha_izq" : "flecha_der") + (encima ? "_encima" : "")), getX(), getY(), getWidth(), getHeight());
            return;
        }
        g.blitSprite(!active ? APAGADO : encima ? ENCIMA : NORMAL, getX(), getY(), getWidth(), getHeight());
        var font = Minecraft.getInstance().font;
        int color = !active ? 0xFF8A8C92 : encima ? 0xFFFFFFFF : 0xFFE9ECEE;
        int tx = getX() + getWidth() / 2 - font.width(getMessage()) / 2;
        int ty = getY() + (getHeight() - 8) / 2;
        g.drawString(font, getMessage(), tx, ty, color, active);
    }
}
