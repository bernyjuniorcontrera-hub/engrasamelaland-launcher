package com.bejota.pincel;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Ficha con el icono de un bloque (y su nombre debajo si cabe), resaltada en blanco al pasar o al estar elegida. */
class BotonIcono extends AbstractWidget {
    private final ItemStack icono;
    private final Runnable accion;
    private final BooleanSupplier elegido;
    private final boolean conNombre;
    /** Maqueta 3D que se enseña al pasar el ratón (puede ser null). */
    Supplier<Maqueta.Muestra> muestra;

    BotonIcono(int x, int y, int w, int h, ItemStack icono, String nombre, String descripcion, BooleanSupplier elegido, Runnable accion) {
        super(x, y, w, h, Component.literal(nombre));
        this.icono = icono;
        this.accion = accion;
        this.elegido = elegido;
        this.conNombre = h >= 34;
        setTooltip(Tooltip.create(Component.literal(nombre + "\n" + descripcion)));
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        boolean sel = elegido.getAsBoolean();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        g.fill(x, y, x + w, y + h, sel ? 0x55FFFFFF : isHovered() ? 0x33FFFFFF : 0x66000000);
        int borde = sel ? 0xFFFFFFFF : isHovered() ? 0xAAFFFFFF : 0x44FFFFFF;
        g.fill(x, y, x + w, y + 1, borde);
        g.fill(x, y + h - 1, x + w, y + h, borde);
        g.fill(x, y, x + 1, y + h, borde);
        g.fill(x + w - 1, y, x + w, y + h, borde);
        int iy = conNombre ? y + 4 : y + (h - 16) / 2;
        if (isHovered() && !sel) iy -= 1; // pequeño salto al pasar el ratón
        g.renderItem(icono, x + (w - 16) / 2, iy);
        if (conNombre) {
            var font = Minecraft.getInstance().font;
            String n = getMessage().getString();
            while (font.width(n) > w - 4 && n.length() > 3) n = n.substring(0, n.length() - 1);
            g.drawCenteredString(font, n, x + w / 2, y + h - 12, sel ? 0xFFFFFF : 0xD0D0D0);
        }
    }

    BotonIcono conMuestra(Supplier<Maqueta.Muestra> m) {
        this.muestra = m;
        return this;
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
