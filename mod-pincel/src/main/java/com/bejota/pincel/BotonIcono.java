package com.bejota.pincel;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Ficha con el icono de un bloque: transición suave al pasar el ratón (~150 ms), marco blanco de 2 px cuando
 * está elegida, nombre debajo si cabe y su tecla de atajo en la esquina.
 */
class BotonIcono extends AbstractWidget {
    private final ItemStack icono;
    private final Runnable accion;
    private final BooleanSupplier elegido;
    private final boolean conNombre;
    private String atajo;
    private float brillo;
    private long ultimo = Util.getMillis();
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

    BotonIcono conMuestra(Supplier<Maqueta.Muestra> m) {
        this.muestra = m;
        return this;
    }

    BotonIcono conAtajo(String a) {
        this.atajo = a;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        long ahora = Util.getMillis();
        float dt = (ahora - ultimo) / 150f;
        ultimo = ahora;
        brillo = isHovered() ? Math.min(1, brillo + dt) : Math.max(0, brillo - dt);
        boolean sel = elegido.getAsBoolean();
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int fondo = sel ? 0x40FFFFFF : Tema.mezcla(0x30000000, 0x26FFFFFF, brillo);
        g.fill(x + 1, y, x + w - 1, y + h, fondo);
        g.fill(x, y + 1, x + w, y + h - 1, fondo);
        if (sel) Tema.marco(g, x, y, w, h, Tema.ELEGIDO, 2);
        else Tema.marco(g, x, y, w, h, Tema.mezcla(0x22FFFFFF, 0x99FFFFFF, brillo), 1);
        int iy = conNombre ? y + 5 : y + (h - 16) / 2;
        iy -= Math.round(brillo * 1.5f); // pequeño salto al pasar
        g.renderItem(icono, x + (w - 16) / 2, iy);
        var font = Minecraft.getInstance().font;
        if (conNombre) {
            String n = getMessage().getString();
            while (font.width(n) > w - 6 && n.length() > 3) n = n.substring(0, n.length() - 1);
            g.drawCenteredString(font, n, x + w / 2, y + h - 12, sel ? Tema.TEXTO : Tema.mezcla(0xFFCBD5E1, Tema.TEXTO, brillo));
        }
        if (atajo != null) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            int tw = font.width(atajo);
            g.fill(x + w - tw - 4, y + 1, x + w - 1, y + 10, 0xCC0B0F18);
            g.drawString(font, atajo, x + w - tw - 2, y + 2, sel ? Tema.TEXTO : Tema.TEXTO_2, false);
            g.pose().popPose();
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
