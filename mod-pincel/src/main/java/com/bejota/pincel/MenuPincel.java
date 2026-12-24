package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Menú del pincel: elegir herramienta, tejado y estilo de camino. */
public class MenuPincel extends Screen {
    private int modo, tejado, estilo;

    public MenuPincel(int modo, int tejado, int estilo) {
        super(Component.literal("Pincel de constructor"));
        this.modo = modo;
        this.tejado = tejado;
        this.estilo = estilo;
    }

    private static Component etiqueta(String texto, boolean elegido) {
        return elegido ? Component.literal("» " + texto + " «").withStyle(ChatFormatting.GOLD) : Component.literal(texto);
    }

    /** Fila de botones; si no caben, en dos filas (la segunda 22 px más abajo). */
    private void fila(int y, String[] nombres, int elegido, java.util.function.IntConsumer al) {
        int ancho = nombres.length > 5 ? 76 : 96, sep = 4;
        int porFila = nombres.length > 5 ? (nombres.length + 1) / 2 : nombres.length;
        for (int i = 0; i < nombres.length; i++) {
            final int n = i;
            int fila = i / porFila, col = i % porFila;
            int enFila = Math.min(porFila, nombres.length - fila * porFila);
            int x = (this.width - (enFila * ancho + (enFila - 1) * sep)) / 2;
            addRenderableWidget(Button.builder(etiqueta(nombres[i], i == elegido), b -> al.accept(n))
                    .bounds(x + col * (ancho + sep), y + fila * 22, ancho, 20).build());
        }
    }

    @Override
    protected void init() {
        clearWidgets();
        int y = this.height / 2 - 84;
        Modo[] ms = Modo.values();
        String[] modos = new String[ms.length];
        for (int i = 0; i < ms.length; i++) modos[i] = ms[i].nombre;
        fila(y + 14, modos, modo, n -> { modo = n; init(); });

        GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
        String[] tejados = new String[ts.length];
        for (int i = 0; i < ts.length; i++) tejados[i] = ts[i].nombre.replace("Tejado de ", "");
        fila(y + 54, tejados, tejado, n -> { tejado = n; init(); });

        GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
        String[] estilos = new String[es.length];
        for (int i = 0; i < es.length; i++) estilos[i] = es[i].nombre;
        fila(y + 116, estilos, estilo, n -> { estilo = n; init(); });

        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Component.literal("Deshacer último camino"), b -> enviar(Seleccion.DESHACER))
                .bounds(cx - 154, y + 150, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(cx + 4, y + 150, 150, 20).build());
    }

    private void enviar(int accion) {
        PacketDistributor.sendToServer(new Seleccion(modo, tejado, estilo, accion));
    }

    @Override
    public void onClose() {
        enviar(Seleccion.NADA);
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        int y = this.height / 2 - 84;
        g.drawCenteredString(this.font, this.title, this.width / 2, y - 16, 0xFFFFFF);
        g.drawCenteredString(this.font, "Herramienta", this.width / 2, y + 2, 0xBBBBBB);
        g.drawCenteredString(this.font, "Tejado de las casas (Al azar: cada casa distinta)", this.width / 2, y + 42, 0xBBBBBB);
        g.drawCenteredString(this.font, "Estilo de camino", this.width / 2, y + 104, 0xBBBBBB);
        g.drawCenteredString(this.font, Modo.values()[modo].ayuda, this.width / 2, y + 178, 0xE0C080);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
