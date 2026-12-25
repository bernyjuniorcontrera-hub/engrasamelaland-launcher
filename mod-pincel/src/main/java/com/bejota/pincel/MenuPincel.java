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

    private int yModos, yBotones, anchoFichas, panelX, panelW;
    private final java.util.List<int[]> secciones = new java.util.ArrayList<>(); // {y, alto}
    private final java.util.List<Object[]> titulos = new java.util.ArrayList<>(); // {texto, y}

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

    /** Sección con título y fichas de 26 px; devuelve la y de la siguiente. */
    private int seccion(int y, String titulo, int n, java.util.function.IntFunction<BotonIcono> crear) {
        titulos.add(new Object[]{titulo, y});
        return y + fila(y, n, 26, 26, crear) + 22;
    }

    @Override
    protected void init() {
        clearWidgets();
        secciones.clear();
        titulos.clear();
        boolean ancho = this.width >= 560;
        panelW = ancho ? Math.min(200, this.width / 3) : 0;
        anchoFichas = this.width - panelW - (ancho ? 16 : 0);
        panelX = anchoFichas + 4;
        int y = Math.max(30, this.height / 2 - 130);
        yModos = y + 16;
        Modo[] ms = Modo.fichas();
        titulos.add(new Object[]{"Herramienta", yModos});
        int h = fila(yModos, ms.length, 54, 36, i -> new BotonIcono(0, 0, 54, 36, Iconos.herramienta(ms[i]), ms[i].nombre, ms[i].ayuda,
                () -> ClientePincel.modo == ms[i], () -> { ClientePincel.elegir(ms[i], ClientePincel.tejado, ClientePincel.estilo); init(); })
                .conMuestra(() -> Maqueta.herramienta(ms[i])));
        y = yModos + h + 22;

        // solo las opciones de la herramienta elegida (nada repetido)
        Modo modo = ClientePincel.modo;
        GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
        GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
        java.util.function.IntFunction<BotonIcono> tejados = i -> new BotonIcono(0, 0, 26, 26, Iconos.tejado(ts[i]), ts[i].nombre, Iconos.descripcionTejado(ts[i]),
                () -> ClientePincel.tejado == ts[i], () -> ClientePincel.elegir(ClientePincel.modo, ts[i], ClientePincel.estilo)).conMuestra(() -> Maqueta.tejado(ts[i]));
        java.util.function.IntFunction<BotonIcono> caminos = i -> new BotonIcono(0, 0, 26, 26, Iconos.camino(es[i]), es[i].nombre, Iconos.descripcionCamino(es[i]),
                () -> ClientePincel.estilo == es[i], () -> ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, es[i])).conMuestra(() -> Maqueta.camino(es[i]));
        switch (modo) {
            case CASA, TEJADO -> {
                GeneradorCasas.TipoEdificio[] tes = GeneradorCasas.TipoEdificio.values();
                y = seccion(y, "Tipo de edificio", tes.length, i -> new BotonIcono(0, 0, 26, 26, Iconos.edificio(tes[i]), tes[i].nombre, tes[i].descripcion,
                        () -> ClientePincel.edificio == tes[i], () -> { ClientePincel.edificio = tes[i]; ClientePincel.elegir(ClientePincel.modo, ClientePincel.tejado, ClientePincel.estilo); })
                        .conMuestra(() -> Maqueta.edificio(tes[i])));
                y = seccion(y, "Tejado", ts.length, tejados);
            }
            case CAMINO -> y = seccion(y, "Estilo de camino", es.length, caminos);
            case TRAZADO -> {
                com.bejota.pincel.nucleo.Trazados.Estilo[] tr = com.bejota.pincel.nucleo.Trazados.Estilo.values();
                y = seccion(y, "Trazado", tr.length, i -> new BotonIcono(0, 0, 26, 26, Iconos.trazado(tr[i]), tr[i].nombre, tr[i].descripcion,
                        () -> ClientePincel.trazado == tr[i], () -> ClientePincel.trazado = tr[i]).conMuestra(() -> Maqueta.trazado(tr[i])));
            }
            case DECORAR -> {
                com.bejota.pincel.nucleo.Piezas.Pieza[] ps = com.bejota.pincel.nucleo.Piezas.Pieza.values();
                y = seccion(y, "Pieza (R: girarla)", ps.length, i -> new BotonIcono(0, 0, 26, 26, Iconos.pieza(ps[i]), ps[i].nombre, ps[i].descripcion,
                        () -> ClientePincel.pieza == ps[i], () -> ClientePincel.pieza = ps[i]).conMuestra(() -> Maqueta.pieza(ps[i])));
            }
            case ALDEA -> {
                com.bejota.pincel.nucleo.PlanAldea.Tamano[] tm = com.bejota.pincel.nucleo.PlanAldea.Tamano.values();
                y = seccion(y, "Tamaño de la aldea", tm.length, i -> new BotonIcono(0, 0, 26, 26, Iconos.tamano(tm[i]), tm[i].nombre, "Unos " + tm[i].casas + " edificios en " + tm[i].radio() + " bloques a la redonda",
                        () -> ClientePincel.tamano == tm[i], () -> ClientePincel.tamano = tm[i]).conMuestra(() -> Maqueta.aldea(tm[i])));
                y = seccion(y, "Muralla", 2, i -> new BotonIcono(0, 0, 26, 26, new net.minecraft.world.item.ItemStack(i == 0 ? net.minecraft.world.item.Items.GRASS_BLOCK : net.minecraft.world.item.Items.STONE_BRICK_WALL),
                        i == 0 ? "Sin muralla" : "Con muralla", i == 0 ? "Aldea abierta" : "Rodeada de muralla con torres (empalizada en las pequeñas), con puertas en las calles principales",
                        () -> ClientePincel.aldeaMuralla == (i == 1), () -> ClientePincel.aldeaMuralla = i == 1));
                y = seccion(y, "Tejados del núcleo (las afueras salen rústicas)", ts.length, tejados);
                y = seccion(y, "Calles", es.length, caminos);
            }
            case TERRENO, BOSQUE -> {
                int[] rs = Iconos.RADIOS;
                y = seccion(y, "Tamaño del círculo", rs.length, i -> new BotonIcono(0, 0, 26, 26, Iconos.radio(rs[i]), "Radio " + rs[i], "Círculo de " + rs[i] + " bloques",
                        () -> ClientePincel.radio == rs[i], () -> ClientePincel.radio = rs[i]));
            }
            case BORRADOR -> {
                int[] rs = Iconos.RADIOS;
                y = seccion(y, "Borrar maleza y árboles: tamaño del círculo", rs.length, i -> new BotonIcono(0, 0, 26, 26, Iconos.radio(rs[i]), "Radio " + rs[i], "El eliminador quita la maleza y los árboles en un círculo de " + rs[i] + " bloques",
                        () -> ClientePincel.radio == rs[i], () -> ClientePincel.radio = rs[i]).conMuestra(() -> Maqueta.herramienta(Modo.BORRADOR)));
            }
            default -> { }
        }

        yBotones = y - 12;
        int cx = anchoFichas / 2;
        BotonTexto editor = new BotonTexto(0, yBotones, "Modo construcción", "B", null, EditorPincel::abrir);
        BotonTexto borrar = new BotonTexto(0, yBotones, "Borrar", "X", () -> ClientePincel.modo == Modo.BORRADOR, () -> { ClientePincel.alternarBorrar(); init(); });
        BotonTexto estiloB = new BotonTexto(0, yBotones, "Estilo", "T", () -> ClientePincel.modo == Modo.TEJADO, () -> { ClientePincel.alternarEstilo(); init(); });
        BotonTexto deshacer = new BotonTexto(0, yBotones, "Deshacer", "Ctrl+Z", null, ClientePincel::deshacer);
        BotonTexto listo = new BotonTexto(0, yBotones, "Listo", "Esc", () -> true, this::onClose);
        BotonTexto[] bs = {editor, borrar, estiloB, deshacer, listo};
        int total = -Tema.SEP * 2;
        for (BotonTexto b : bs) total += b.getWidth() + Tema.SEP * 2;
        int x = cx - total / 2;
        for (BotonTexto b : bs) { b.setX(x); x += b.getWidth() + Tema.SEP * 2; addRenderableWidget(b); }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        this.renderBackground(g, mx, my, delta);
        int cx = anchoFichas / 2;
        int sx = 8, sw = anchoFichas - 16;
        for (int[] sec : secciones) Tema.tarjeta(g, sx, sec[0], sw, sec[1]);
        for (var w : this.renderables) w.render(g, mx, my, delta);
        g.drawCenteredString(this.font, this.title, cx, yModos - 30, Tema.TEXTO);
        for (Object[] t : titulos) g.drawString(this.font, (String) t[0], sx + 8, (int) t[1] - 12, Tema.TEXTO_2, false);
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
