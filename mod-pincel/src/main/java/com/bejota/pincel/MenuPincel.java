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
    private final java.util.List<int[]> secciones = new java.util.ArrayList<>(); // {y, alto}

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
        int alto = ((n + porFila - 1) / porFila) * (h + sep);
        secciones.add(new int[]{y - 16, alto + 18});
        return alto;
    }

    @Override
    protected void init() {
        clearWidgets();
        secciones.clear();
        boolean ancho = this.width >= 560;
        panelW = ancho ? Math.min(200, this.width / 3) : 0;
        anchoFichas = this.width - panelW - (ancho ? 16 : 0);
        panelX = anchoFichas + 4;
        int y = Math.max(30, this.height / 2 - 150);
        yModos = y + 16;
        Modo[] ms = Modo.fichas();
        int h = fila(yModos, ms.length, 54, 36, i -> new BotonIcono(0, 0, 54, 36, Iconos.herramienta(ms[i]), ms[i].nombre, ms[i].ayuda,
                () -> ClientePincel.modo == ms[i], () -> { ClientePincel.elegir(ms[i], ClientePincel.tejado, ClientePincel.estilo); init(); })
                .conMuestra(() -> Maqueta.herramienta(ms[i])));

        GeneradorCasas.TipoEdificio[] tes = GeneradorCasas.TipoEdificio.values();
        yEdificios = yModos + h + 22;
        h = fila(yEdificios, tes.length, 26, 26, i -> new BotonIcono(0, 0, 26, 26, Iconos.edificio(tes[i]), tes[i].nombre, tes[i].descripcion,
                () -> ClientePincel.edificio == tes[i], () -> { ClientePincel.edificio = tes[i]; ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, ClientePincel.estilo); })
                .conMuestra(() -> Maqueta.edificio(tes[i])));

        GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
        yTejados = yEdificios + h + 22;
        h = fila(yTejados, ts.length, 26, 26, i -> new BotonIcono(0, 0, 26, 26, Iconos.tejado(ts[i]), ts[i].nombre, Iconos.descripcionTejado(ts[i]),
                () -> ClientePincel.tejado == ts[i], () -> ClientePincel.elegir(ClientePincel.modo, ts[i], ClientePincel.estilo))
                .conMuestra(() -> Maqueta.tejado(ts[i])));

        GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
        yEstilos = yTejados + h + 22;
        h = fila(yEstilos, es.length, 26, 26, i -> new BotonIcono(0, 0, 26, 26, Iconos.camino(es[i]), es[i].nombre, Iconos.descripcionCamino(es[i]),
                () -> ClientePincel.estilo == es[i], () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, es[i]))
                .conMuestra(() -> Maqueta.camino(es[i])));

        int[] rs = Iconos.RADIOS;
        yRadios = yEstilos + h + 22;
        h = fila(yRadios, rs.length, 26, 26, i -> new BotonIcono(0, 0, 26, 26, Iconos.radio(rs[i]), "Radio " + rs[i], "El eliminador quita la maleza y los árboles en un círculo de " + rs[i] + " bloques",
                () -> ClientePincel.radio == rs[i], () -> ClientePincel.radio = rs[i]).conMuestra(() -> Maqueta.herramienta(Modo.BORRADOR)));

        yBotones = yRadios + h + 10;
        int cx = anchoFichas / 2;
        BotonTexto editor = new BotonTexto(0, yBotones, "Modo construcción", "B", null, EditorPincel::abrir);
        BotonTexto deshacer = new BotonTexto(0, yBotones, "Deshacer", "Ctrl+Z", null, ClientePincel::deshacer);
        BotonTexto borrar = new BotonTexto(0, yBotones, "Borrar", "X", () -> ClientePincel.modo == Modo.BORRADOR, () -> { ClientePincel.alternarBorrar(); init(); });
        BotonTexto listo = new BotonTexto(0, yBotones, "Listo", "Esc", () -> true, this::onClose);
        int total = editor.getWidth() + borrar.getWidth() + deshacer.getWidth() + listo.getWidth() + 3 * Tema.SEP * 2;
        int x = cx - total / 2;
        editor.setX(x); x += editor.getWidth() + Tema.SEP * 2;
        borrar.setX(x); x += borrar.getWidth() + Tema.SEP * 2;
        addRenderableWidget(borrar);
        deshacer.setX(x); x += deshacer.getWidth() + Tema.SEP * 2;
        listo.setX(x);
        addRenderableWidget(editor);
        addRenderableWidget(deshacer);
        addRenderableWidget(listo);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        this.renderBackground(g, mx, my, delta);
        int cx = anchoFichas / 2;
        int sx = 8, sw = anchoFichas - 16;
        for (int[] sec : secciones) Tema.tarjeta(g, sx, sec[0], sw, sec[1]);
        for (var w : this.renderables) w.render(g, mx, my, delta);
        g.drawCenteredString(this.font, this.title, cx, yModos - 30, Tema.TEXTO);
        String[] titulos = {"Herramienta", "Tipo de edificio", "Tejado", "Estilo de camino", "Borrar maleza y árboles: tamaño del círculo"};
        int[] ys = {yModos, yEdificios, yTejados, yEstilos, yRadios};
        for (int i = 0; i < titulos.length; i++) g.drawString(this.font, titulos[i], sx + 8, ys[i] - 12, Tema.TEXTO_2, false);
        Tema.pildora(g, ClientePincel.modo.nombre + " · " + ClientePincel.modo.ayuda, cx, yBotones + 26, Tema.TEXTO);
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
