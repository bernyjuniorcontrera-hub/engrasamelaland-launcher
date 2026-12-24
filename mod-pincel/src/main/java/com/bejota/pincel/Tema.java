package com.bejota.pincel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Estilo de la interfaz del pincel (guías de ui-ux-pro-max adaptadas a Minecraft): tarjetas oscuras translúcidas
 * con borde fino para que el texto se lea sobre el mundo (contraste 4.5:1), blanco para lo elegido (sin rojo),
 * gris para lo secundario, rejilla de 4 px y atajos de teclado siempre visibles.
 */
final class Tema {
    private Tema() {}

    static final int FONDO = 0xD9141B2B;        // tarjeta
    static final int FONDO_SUAVE = 0xB3141B2B;  // barras
    static final int BORDE = 0x22FFFFFF;
    static final int BRILLO = 0x14FFFFFF;       // línea de luz arriba
    static final int TEXTO = 0xFFFFFFFF;
    static final int TEXTO_2 = 0xFF94A3B8;      // secundario
    static final int TEXTO_3 = 0xFF64748B;
    static final int ELEGIDO = 0xFFFFFFFF;
    static final int AVISO = 0xFFF5C56B;        // ámbar: "aquí no se puede" (sin rojo)
    static final int SEP = 4;

    static Font fuente() {
        return Minecraft.getInstance().font;
    }

    /** Tarjeta con esquinas recortadas (aspecto redondeado en píxel), borde fino y línea de luz. */
    static void tarjeta(GuiGraphics g, int x, int y, int w, int h, int fondo) {
        g.fill(x + 1, y, x + w - 1, y + h, fondo);
        g.fill(x, y + 1, x + 1, y + h - 1, fondo);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, fondo);
        g.fill(x + 1, y, x + w - 1, y + 1, BORDE);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, BORDE);
        g.fill(x, y + 1, x + 1, y + h - 1, BORDE);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, BORDE);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, BRILLO);
    }

    static void tarjeta(GuiGraphics g, int x, int y, int w, int h) {
        tarjeta(g, x, y, w, h, FONDO);
    }

    /** Marco de 1 o 2 px. */
    static void marco(GuiGraphics g, int x, int y, int w, int h, int color, int grosor) {
        g.fill(x, y, x + w, y + grosor, color);
        g.fill(x, y + h - grosor, x + w, y + h, color);
        g.fill(x, y, x + grosor, y + h, color);
        g.fill(x + w - grosor, y, x + w, y + h, color);
    }

    /** Tecla dibujada (por ejemplo «R» o «Ctrl+Z»). Devuelve el ancho. */
    static int tecla(GuiGraphics g, String t, int x, int y) {
        Font f = fuente();
        int w = f.width(t) + 6;
        g.fill(x, y, x + w, y + 11, 0xFF2A3346);
        g.fill(x, y + 10, x + w, y + 11, 0xFF0B0F18);
        marco(g, x, y, w, 11, 0x33FFFFFF, 1);
        g.drawString(f, t, x + 3, y + 2, TEXTO, false);
        return w;
    }

    /** Píldora de texto centrada (texto legible sobre el mundo). */
    static void pildora(GuiGraphics g, String t, int cx, int y, int color) {
        Font f = fuente();
        int w = f.width(t) + 16;
        tarjeta(g, cx - w / 2, y, w, 16, FONDO);
        g.drawString(f, t, cx - w / 2 + 8, y + 4, color, false);
    }

    /** Fila de ayuda: [tecla] texto · [tecla] texto … Devuelve el ancho total. */
    static int leyenda(GuiGraphics g, int x, int y, String... pares) {
        Font f = fuente();
        int cx = x;
        for (int i = 0; i + 1 < pares.length; i += 2) {
            cx += tecla(g, pares[i], cx, y) + 3;
            g.drawString(f, pares[i + 1], cx, y + 2, TEXTO_2, false);
            cx += f.width(pares[i + 1]) + 10;
        }
        return cx - x;
    }

    static int anchoLeyenda(String... pares) {
        Font f = fuente();
        int w = 0;
        for (int i = 0; i + 1 < pares.length; i += 2) w += f.width(pares[i]) + 6 + 3 + f.width(pares[i + 1]) + 10;
        return w;
    }

    /** Mezcla lineal de dos colores ARGB (para las transiciones de hover). */
    static int mezcla(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
}
