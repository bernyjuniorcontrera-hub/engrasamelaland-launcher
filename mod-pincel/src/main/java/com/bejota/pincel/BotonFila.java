package com.bejota.pincel;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Fila de lista: icono + nombre + dato a la derecha. Elegida: fondo blanco suave y barra blanca a la izquierda. */
class BotonFila extends AbstractWidget {
    private final ItemStack icono;
    private final String dato;
    private final BooleanSupplier elegido;
    private final Runnable accion;
    private float brillo;
    private long ultimo = Util.getMillis();
    Supplier<Maqueta.Muestra> muestra;

    BotonFila(int x, int y, int w, ItemStack icono, String nombre, String dato, BooleanSupplier elegido, Runnable accion) {
        super(x, y, w, 20, Component.literal(nombre));
        this.icono = icono;
        this.dato = dato;
        this.elegido = elegido;
        this.accion = accion;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        long ahora = Util.getMillis();
        float dt = (ahora - ultimo) / 150f;
        ultimo = ahora;
        brillo = isHovered() ? Math.min(1, brillo + dt) : Math.max(0, brillo - dt);
        boolean sel = elegido.getAsBoolean();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int fondo = sel ? 0x33FFFFFF : Tema.mezcla(0x00FFFFFF, 0x1AFFFFFF, brillo);
        g.fill(x, y, x + w, y + h, fondo);
        if (sel) g.fill(x, y, x + 2, y + h, Tema.ELEGIDO);
        if (icono != null) g.renderItem(icono, x + 5, y + 2);
        var f = Minecraft.getInstance().font;
        String n = getMessage().getString();
        int tx = x + (icono != null ? 25 : 8);
        int dw = dato == null ? 0 : f.width(dato) + 6;
        while (f.width(n) > w - (tx - x) - dw - 4 && n.length() > 3) n = n.substring(0, n.length() - 1);
        g.drawString(f, n, tx, y + 6, sel ? Tema.TEXTO : Tema.mezcla(0xFFCBD5E1, Tema.TEXTO, brillo), false);
        if (dato != null) g.drawString(f, dato, x + w - f.width(dato) - 5, y + 6, Tema.TEXTO_3, false);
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
