package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Menú del pincel: herramienta (como la barra de VoxelDreamer), tejado y estilo de camino. */
public class MenuPincel extends Screen {
    private int modo, tejado, estilo;

    public MenuPincel(int modo, int tejado, int estilo) {
        super(Component.literal("Pincel de constructor"));
        this.modo = modo;
        this.tejado = tejado;
        this.estilo = estilo;
    }

    private static Component etiqueta(String texto, boolean elegido) {
        return elegido ? Component.literal("» " + texto + " «").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD) : Component.literal(texto);
    }

    /** Fila de botones centrada; si son muchos, en dos filas. Devuelve la altura que ocupa. */
    private int fila(int y, String[] nombres, int elegido, java.util.function.IntConsumer al) {
        int porFila = nombres.length > 5 ? (nombres.length + 1) / 2 : nombres.length;
        int ancho = porFila > 4 ? 76 : 96, sep = 4;
        for (int i = 0; i < nombres.length; i++) {
            final int n = i;
            int f = i / porFila, col = i % porFila;
            int enFila = Math.min(porFila, nombres.length - f * porFila);
            int x = (this.width - (enFila * ancho + (enFila - 1) * sep)) / 2;
            addRenderableWidget(Button.builder(etiqueta(nombres[i], i == elegido), b -> al.accept(n))
                    .bounds(x + col * (ancho + sep), y + f * 22, ancho, 20).build());
        }
        return ((nombres.length + porFila - 1) / porFila) * 22;
    }

    private int yModos, yTejados, yEstilos, yBotones;

    @Override
    protected void init() {
        clearWidgets();
        int y = this.height / 2 - 96;
        Modo[] ms = Modo.values();
        String[] modos = new String[ms.length];
        for (int i = 0; i < ms.length; i++) modos[i] = ms[i].nombre;
        yModos = y + 12;
        int h = fila(yModos, modos, modo, n -> { modo = n; init(); });

        GeneradorCasas.Tejado[] ts = GeneradorCasas.Tejado.values();
        String[] tejados = new String[ts.length];
        for (int i = 0; i < ts.length; i++) tejados[i] = ts[i].nombre;
        yTejados = yModos + h + 14;
        h = fila(yTejados, tejados, tejado, n -> { tejado = n; init(); });

        GeneradorCaminos.Estilo[] es = GeneradorCaminos.Estilo.values();
        String[] estilos = new String[es.length];
        for (int i = 0; i < es.length; i++) estilos[i] = es[i].nombre;
        yEstilos = yTejados + h + 14;
        h = fila(yEstilos, estilos, estilo, n -> { estilo = n; init(); });

        yBotones = yEstilos + h + 8;
        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Component.literal("Deshacer (Ctrl+Z)"), b -> enviar(Seleccion.DESHACER))
                .bounds(cx - 154, yBotones, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(cx + 4, yBotones, 150, 20).build());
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
        int cx = this.width / 2;
        g.drawCenteredString(this.font, this.title, cx, yModos - 26, 0xFFFFFF);
        g.drawCenteredString(this.font, "Herramienta", cx, yModos - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Tejado (Al azar: cada casa con su estilo)", cx, yTejados - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, "Estilo de camino", cx, yEstilos - 11, 0xBBBBBB);
        g.drawCenteredString(this.font, Modo.values()[modo].ayuda, cx, yBotones + 28, 0xEEEEEE);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
