package com.bejota.pincel;

import java.util.function.BooleanSupplier;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Botón de texto con el estilo del pincel: tarjeta oscura, hover suave, estado activo en blanco y su tecla visible. */
class BotonTexto extends AbstractWidget {
    private final Runnable accion;
    private final String atajo;
    private final BooleanSupplier activo;
    private float brillo;
    private long ultimo = Util.getMillis();

    BotonTexto(int x, int y, String texto, String atajo, BooleanSupplier activo, Runnable accion) {
        super(x, y, ancho(texto, atajo), 20, Component.literal(texto));
        this.accion = accion;
        this.atajo = atajo;
        this.activo = activo;
    }

    static int ancho(String texto, String atajo) {
        var f = Minecraft.getInstance().font;
        return f.width(texto) + 16 + (atajo != null ? f.width(atajo) + 10 : 0);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        long ahora = Util.getMillis();
        float dt = (ahora - ultimo) / 150f;
        ultimo = ahora;
        brillo = isHovered() ? Math.min(1, brillo + dt) : Math.max(0, brillo - dt);
        boolean on = activo != null && activo.getAsBoolean();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        Tema.tarjeta(g, x, y, w, h, on ? 0xE6F1F5F9 : Tema.mezcla(Tema.FONDO, 0xE62A3346, brillo));
        if (!on) Tema.marco(g, x, y, w, h, Tema.mezcla(0x00FFFFFF, 0x66FFFFFF, brillo), 1);
        var f = Minecraft.getInstance().font;
        int color = on ? 0xFF0F172A : Tema.TEXTO;
        g.drawString(f, getMessage().getString(), x + 8, y + 6, color, false);
        if (atajo != null) {
            int ax = x + 8 + f.width(getMessage().getString()) + 6;
            g.drawString(f, atajo, ax, y + 6, on ? 0xFF475569 : Tema.TEXTO_2, false);
        }
    }

    @Override
    public void onClick(double mx, double my) {
        accion.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        defaultButtonNarrationText(out);
    }
}
