package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menú del pincel: fichas con icono para la herramienta, el tejado y el camino; y la entrada al modo construcción. */
public class MenuPincel extends Screen {
    public MenuPincel() {
        super(Component.literal("Pincel de constructor"));
    }

    public static void abrir() {
        Minecraft.getInstance().setScreen(new MenuPincel());
    }

    private int yModos, yTejados, yEstilos, yBotones;

    /** Fila centrada de fichas; devuelve el alto que ocupa. */
    private int fila(int y, int n, int w, int h, java.util.function.IntFunction<BotonIcono> crear) {
        int sep = 4;
        int porFila = Math.min(n, Math.max(1, (this.width - 20) / (w + sep)));
        for (int i = 0; i < n; i++) {
            int f = i / porFila, col = i % porFila;
            int enFila = Math.min(porFila, n - f * porFila);
            int x0 = (this.width - (enFila * w + (enFila - 1) * sep)) / 2;
            BotonIcono b = crear.apply(i);
            b.setPosition(x0 + col * (w + sep), y + f * (h + sep));
            addRenderableWidget(b);
        }
        return ((n + porFila - 1) / porFila) * (h + sep);
    }

    @Override
    protected void init() {
        clearWidgets();
        int y = Math.max(28, this.height / 2 - 112);
        yModos = y + 12;
        Modo[] ms = Modo.values();
        int h = fila(yModos, ms.length, 58, 38, i -> new BotonIcono(0, 0, 58, 38, Iconos.herramienta(ms[i]), ms[i].nombre, ms[i].ayuda,
                () -> ClientePincel.modo == ms[i], () -> ClientePincel.elegir(ms[i], ClientePincel.tejado, ClientePincel.estilo)));

        GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
        yTejados = yModos + h + 14;
        h = fila(yTejados, ts.length, 52, 38, i -> new BotonIcono(0, 0, 52, 38, Iconos.tejado(ts[i]), ts[i].nombre, Iconos.descripcionTejado(ts[i]),
                () -> ClientePincel.tejado == ts[i], () -> ClientePincel.elegir(ClientePincel.modo, ts[i], ClientePincel.estilo)));

        GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
        yEstilos = yTejados + h + 14;
        h = fila(yEstilos, es.length, 52, 38, i -> new BotonIcono(0, 0, 52, 38, Iconos.camino(es[i]), es[i].nombre, Iconos.descripcionCamino(es[i]),
                () -> ClientePincel.estilo == es[i], () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, es[i])));

        yBotones = yEstilos + h + 8;
        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Component.literal("Modo construcción (B)"), b -> EditorPincel.abrir())
                .bounds(cx - 160, yBotones, 140, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Deshacer (Ctrl+Z)"), b -> ClientePincel.deshacer())
                .bounds(cx - 16, yBotones, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(cx + 88, yBotones, 72, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        int cx = this.width / 2;
        g.drawCenteredString(this.font, this.title, cx, yModos - 26, 0xFFFFFF);
        g.drawCenteredString(this.font, "Herramienta", cx, yModos - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Tejado de las casas nuevas", cx, yTejados - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Estilo de camino", cx, yEstilos - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, ClientePincel.modo.ayuda, cx, yBotones + 28, 0xEEEEEE);
        g.drawCenteredString(this.font, "Pasa el ratón por una ficha para ver qué hace", cx, yBotones + 40, 0x999999);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
