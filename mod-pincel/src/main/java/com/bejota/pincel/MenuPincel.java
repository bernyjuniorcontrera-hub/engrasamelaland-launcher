package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Menú del pincel: fichas con icono para la herramienta, el tejado, el camino y el tamaño del eliminador.
 * A la derecha, una maqueta 3D que gira enseña cómo se verá lo que está bajo el ratón (o lo elegido).
 */
public class MenuPincel extends Screen {
    public MenuPincel() {
        super(Component.literal("Pincel de constructor"));
    }

    public static void abrir() {
        Minecraft.getInstance().setScreen(new MenuPincel());
    }

    private int yModos, yEdificios, yTejados, yEstilos, yRadios, yBotones, anchoFichas, panelX, panelW;

    /** Fila de fichas centrada en la zona izquierda; devuelve el alto que ocupa. */
    private int fila(int y, int n, int w, int h, java.util.function.IntFunction<BotonIcono> crear) {
        int sep = 4;
        int porFila = Math.min(n, Math.max(1, (anchoFichas - 10) / (w + sep)));
        for (int i = 0; i < n; i++) {
            int f = i / porFila, col = i % porFila;
            int enFila = Math.min(porFila, n - f * porFila);
            int x0 = (anchoFichas - (enFila * w + (enFila - 1) * sep)) / 2;
            BotonIcono b = crear.apply(i);
            b.setPosition(x0 + col * (w + sep), y + f * (h + sep));
            addRenderableWidget(b);
        }
        return ((n + porFila - 1) / porFila) * (h + sep);
    }

    @Override
    protected void init() {
        clearWidgets();
        boolean ancho = this.width >= 560;
        panelW = ancho ? Math.min(200, this.width / 3) : 0;
        anchoFichas = this.width - panelW - (ancho ? 16 : 0);
        panelX = anchoFichas + 4;
        int y = Math.max(28, this.height / 2 - 150);
        yModos = y + 12;
        Modo[] ms = Modo.values();
        int h = fila(yModos, ms.length, 54, 38, i -> new BotonIcono(0, 0, 54, 38, Iconos.herramienta(ms[i]), ms[i].nombre, ms[i].ayuda,
                () -> ClientePincel.modo == ms[i], () -> { ClientePincel.elegir(ms[i], ClientePincel.tejado, ClientePincel.estilo); init(); })
                .conMuestra(() -> Maqueta.herramienta(ms[i])));

        GeneradorCasas.TipoEdificio[] tes = GeneradorCasas.TipoEdificio.values();
        yEdificios = yModos + h + 14;
        h = fila(yEdificios, tes.length, 54, 38, i -> new BotonIcono(0, 0, 54, 38, Iconos.edificio(tes[i]), tes[i].nombre, tes[i].descripcion,
                () -> ClientePincel.edificio == tes[i], () -> { ClientePincel.edificio = tes[i]; ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, ClientePincel.estilo); })
                .conMuestra(() -> Maqueta.edificio(tes[i])));

        GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
        yTejados = yEdificios + h + 14;
        h = fila(yTejados, ts.length, 50, 38, i -> new BotonIcono(0, 0, 50, 38, Iconos.tejado(ts[i]), ts[i].nombre, Iconos.descripcionTejado(ts[i]),
                () -> ClientePincel.tejado == ts[i], () -> ClientePincel.elegir(ClientePincel.modo, ts[i], ClientePincel.estilo))
                .conMuestra(() -> Maqueta.tejado(ts[i])));

        GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
        yEstilos = yTejados + h + 14;
        h = fila(yEstilos, es.length, 50, 38, i -> new BotonIcono(0, 0, 50, 38, Iconos.camino(es[i]), es[i].nombre, Iconos.descripcionCamino(es[i]),
                () -> ClientePincel.estilo == es[i], () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, es[i]))
                .conMuestra(() -> Maqueta.camino(es[i])));

        int[] rs = Iconos.RADIOS;
        yRadios = yEstilos + h + 14;
        h = fila(yRadios, rs.length, 50, 30, i -> new BotonIcono(0, 0, 50, 30, Iconos.radio(rs[i]), "Radio " + rs[i], "El eliminador quita la maleza y los árboles en un círculo de " + rs[i] + " bloques",
                () -> ClientePincel.radio == rs[i], () -> ClientePincel.radio = rs[i]).conMuestra(() -> Maqueta.herramienta(Modo.LIMPIAR)));

        yBotones = yRadios + h + 8;
        int cx = anchoFichas / 2;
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
        int cx = anchoFichas / 2;
        g.drawCenteredString(this.font, this.title, cx, yModos - 26, 0xFFFFFF);
        g.drawCenteredString(this.font, "Herramienta", cx, yModos - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Tipo de edificio", cx, yEdificios - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Tejado", cx, yTejados - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Estilo de camino", cx, yEstilos - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Tamaño del eliminador de maleza y árboles", cx, yRadios - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, ClientePincel.modo.ayuda, cx, yBotones + 28, 0xEEEEEE);
        if (panelW > 0) {
            Maqueta.Muestra m = null;
            for (var w : children()) if (w instanceof BotonIcono b && b.isHovered() && b.muestra != null) m = b.muestra.get();
            if (m == null) m = Maqueta.herramienta(ClientePincel.modo);
            int ph = Math.min(this.height - 40, panelW + 30);
            Maqueta.dibujar(g, m, panelX, (this.height - ph) / 2, panelW, ph);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
