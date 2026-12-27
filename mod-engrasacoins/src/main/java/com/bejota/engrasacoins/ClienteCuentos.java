package com.bejota.engrasacoins;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Parte del cliente de la hoguera de los cuentos: el libro y el fundido a negro. */
public final class ClienteCuentos {
    private ClienteCuentos() {}

    private static int entra, negro, sale, t = -1;
    private static String texto = "";

    public static void abrirLibro() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean enCuento = mc.player.level().dimension() == Cuentos.DIM;
        boolean sentado = mc.player.getVehicle() instanceof Asiento;
        mc.setScreen(new Libro(enCuento, sentado));
    }

    public static void fundido(int e, int n, int s, String txt) {
        entra = e; negro = n; sale = s; texto = txt; t = 0;
    }

    public static void tick() {
        if (t >= 0) { t++; if (t > entra + negro + sale) t = -1; }
    }

    /** Capa encima de todo: negro que entra, se queda (con el texto) y sale. */
    public static void dibujar(GuiGraphics g, DeltaTracker d) {
        if (t < 0) return;
        float x = t + d.getGameTimeDeltaPartialTick(true);
        float a;
        if (x < entra) a = x / entra;
        else if (x < entra + negro) a = 1f;
        else a = 1f - (x - entra - negro) / sale;
        a = Mth.clamp(a, 0f, 1f);
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, ((int) (a * 255) << 24));
        if (x > entra * 0.6f && x < entra + negro + sale * 0.4f) {
            var f = Minecraft.getInstance().font;
            float ta = Mth.clamp(Math.min((x - entra * 0.6f) / 15f, (entra + negro + sale * 0.4f - x) / 15f), 0f, 1f);
            int col = ((int) (ta * 255) << 24) | 0xFFFFFF;
            if (ta > 0.02f) {
                g.pose().pushPose();
                g.pose().translate(w / 2f, h / 2f - 6, 0);
                g.pose().scale(1.5f, 1.5f, 1f);
                g.drawString(f, texto, -f.width(texto) / 2, 0, col, false);
                g.pose().popPose();
            }
        }
    }

    /** El libro de cuentos: páginas del cuento y, al final, el botón para empezarlo (o para despertar dentro del cuento). */
    public static final class Libro extends Screen {
        private static final int ANCHO = 230, ALTO = 190;
        private static final int FONDO = 0xF0141414, BORDE = 0xFFFFFFFF, TEXTO = 0xFFFFFF, TEXTO_2 = 0xBFBFBF;
        private final boolean enCuento, sentado;
        private final List<String> paginas;
        private int pagina = 0;
        private Button atras, adelante, accion;

        public Libro(boolean enCuento, boolean sentado) {
            super(Component.literal(Cuentos.TITULO));
            this.enCuento = enCuento;
            this.sentado = sentado;
            this.paginas = enCuento
                    ? List.of("Aquí estaría la Cripta de los Olvidados, con sus tumbas, sus soldados de hueso y el Rey Esqueleto esperando al fondo.\n\nEsto es solo una prueba: pulsa el botón para despertar junto a la hoguera con tu grupo.")
                    : Cuentos.PAGINAS;
        }

        private int x0() { return (width - ANCHO) / 2; }
        private int y0() { return (height - ALTO) / 2; }

        public int pagina() { return pagina; }
        public void irA(int p) { pagina = Mth.clamp(p, 0, paginas.size() - 1); actualizar(); }
        public void pulsarAccion() { if (accion.visible && accion.active) accion.onPress(); }

        @Override
        protected void init() {
            int x = x0(), y = y0();
            atras = addRenderableWidget(Button.builder(Component.literal("‹"), b -> irA(pagina - 1)).bounds(x + 10, y + ALTO - 26, 20, 16).build());
            adelante = addRenderableWidget(Button.builder(Component.literal("›"), b -> irA(pagina + 1)).bounds(x + ANCHO - 30, y + ALTO - 26, 20, 16).build());
            String txt = enCuento ? "Despertar junto a la hoguera" : "Empezar el cuento";
            accion = addRenderableWidget(Button.builder(Component.literal(txt), b -> {
                PacketDistributor.sendToServer(new RedCuentos.Accion(!enCuento));
                onClose();
            }).bounds(x + ANCHO / 2 - 85, y + ALTO - 28, 170, 20).build());
            actualizar();
        }

        private void actualizar() {
            boolean ultima = pagina == paginas.size() - 1;
            atras.visible = pagina > 0;
            adelante.visible = !ultima;
            accion.visible = ultima;
            accion.active = enCuento || sentado;
        }

        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
            super.renderBackground(g, mx, my, pt);
            int x = x0(), y = y0();
            g.fill(x, y, x + ANCHO, y + ALTO, FONDO);
            g.renderOutline(x, y, ANCHO, ALTO, BORDE);
            g.renderOutline(x + 3, y + 3, ANCHO - 6, ALTO - 6, 0x40FFFFFF);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            super.render(g, mx, my, pt);
            int x = x0(), y = y0();
            g.drawString(font, "Libro de cuentos", x + ANCHO / 2 - font.width("Libro de cuentos") / 2, y + 10, TEXTO_2, false);
            g.pose().pushPose();
            g.pose().translate(x + ANCHO / 2f, y + 24, 0);
            g.pose().scale(1.25f, 1.25f, 1f);
            g.drawString(font, Cuentos.TITULO, -font.width(Cuentos.TITULO) / 2, 0, TEXTO, false);
            g.pose().popPose();
            g.fill(x + 30, y + 40, x + ANCHO - 30, y + 41, 0x60FFFFFF);
            int ty = y + 50;
            for (String parrafo : paginas.get(pagina).split("\n", -1)) {
                for (FormattedCharSequence l : font.split(Component.literal(parrafo), ANCHO - 36)) {
                    g.drawString(font, l, x + 18, ty, TEXTO, false);
                    ty += 11;
                }
                if (parrafo.isEmpty()) ty += 2;
            }
            String num = (pagina + 1) + " / " + paginas.size();
            boolean ultima = pagina == paginas.size() - 1;
            if (!ultima) g.drawString(font, num, x + ANCHO / 2 - font.width(num) / 2, y + ALTO - 22, TEXTO_2, false);
            if (ultima && !enCuento && !sentado) {
                String aviso = "Siéntate junto a la hoguera para empezar";
                g.drawString(font, aviso, x + ANCHO / 2 - font.width(aviso) / 2, y + ALTO - 40, TEXTO_2, false);
            }
            if (ultima && !enCuento && sentado) {
                String aviso = "Viajarán todos los que estén sentados";
                g.drawString(font, aviso, x + ANCHO / 2 - font.width(aviso) / 2, y + ALTO - 40, TEXTO_2, false);
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
