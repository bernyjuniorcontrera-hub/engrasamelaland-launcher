package com.bejota.engrasacoins;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * HUD de Engrasamelaland (idea de Mitologías, estilo cuero y plata del grimorio):
 * vida y hambre como barras con números en el sitio de los corazones y los muslos,
 * el nivel entre las dos barras y la experiencia en una barra fina. Usa el mismo hueco que los vanilla
 * (y suma su altura a leftHeight/rightHeight), así la armadura, el aire y los demás mods siguen en su sitio.
 * Nada va en las esquinas de arriba: la izquierda es de Jade y la derecha del minimapa.
 */
public final class HudEngrasa {
    private HudEngrasa() {}

    static CatalogoCuentos.Cuento cartel;
    static String acaba = "";

    private static final int NEGRO = 0xFF0B0E14, CUERO = 0xFF222A3A, CUERO_2 = 0xFF394257, PLATA = 0xFFCED1D4, PLATA_2 = 0xFF808081;

    private static boolean activo() {
        Minecraft mc = Minecraft.getInstance();
        return Config.HUD_PROPIO.get() && mc.player != null && mc.gameMode != null && mc.gameMode.canHurtPlayer() && !mc.options.hideGui;
    }

    /** Se llama antes de cada capa vanilla: tapa las de vida, hambre y experiencia y pinta las propias. */
    public static void antesDeCapa(RenderGuiLayerEvent.Pre e) {
        if (!activo()) return;
        var n = e.getName();
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = e.getGuiGraphics();
        if (n.equals(VanillaGuiLayers.PLAYER_HEALTH)) {
            e.setCanceled(true);
            vida(g, mc.player);
            mc.gui.leftHeight += 10;
        } else if (n.equals(VanillaGuiLayers.FOOD_LEVEL)) {
            // si vas montado en algo con vida, vanilla enseña la vida de la montura ahí: no se toca
            if (mc.player.getVehicle() instanceof LivingEntity) return;
            e.setCanceled(true);
            hambre(g, mc.player);
            mc.gui.rightHeight += 10;
        } else if (n.equals(VanillaGuiLayers.EXPERIENCE_BAR)) {
            if (mc.player.jumpableVehicle() != null) return;   // la barra de salto del caballo va ahí
            e.setCanceled(true);
            experiencia(g, mc.player);
        } else if (n.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            e.setCanceled(true);
            nivel(g, mc.player);
        }
    }

    // ---- piezas ----

    /** Marco de cuero con borde negro y esquinas de plata. */
    private static void marco(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, NEGRO);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, CUERO);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, CUERO_2);
        g.fill(x, y, x + 2, y + 1, PLATA); g.fill(x, y, x + 1, y + 2, PLATA);
        g.fill(x + w - 2, y, x + w, y + 1, PLATA); g.fill(x + w - 1, y, x + w, y + 2, PLATA);
        g.fill(x, y + h - 1, x + 2, y + h, PLATA_2); g.fill(x, y + h - 2, x + 1, y + h, PLATA_2);
        g.fill(x + w - 2, y + h - 1, x + w, y + h, PLATA_2); g.fill(x + w - 1, y + h - 2, x + w, y + h, PLATA_2);
    }

    /** Relleno con brillo arriba y sombra abajo (como las barras de los RPG). */
    private static void relleno(GuiGraphics g, int x, int y, int w, int h, int color, float k) {
        int lleno = Math.round(w * Math.max(0, Math.min(1, k)));
        if (lleno <= 0) return;
        g.fill(x, y, x + lleno, y + h, color);
        g.fill(x, y, x + lleno, y + 1, mezcla(color, 0xFFFFFFFF, 0.35f));
        g.fill(x, y + h - 1, x + lleno, y + h, mezcla(color, 0xFF000000, 0.35f));
    }

    private static int mezcla(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int gg = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bb = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return 0xFF000000 | (r << 16) | (gg << 8) | bb;
    }

    private static String num(float v) {
        float r = Math.round(v * 2) / 2f;
        return r == (int) r ? String.valueOf((int) r) : String.valueOf(r);
    }

    private static void texto(GuiGraphics g, String t, int cx, int y, int color) {
        Font f = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(f, t, -f.width(t) / 2, 0, color, true);
        g.pose().popPose();
    }

    private static void vida(GuiGraphics g, Player p) {
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 39, w = 81, h = 9;
        float vida = p.getHealth(), max = p.getMaxHealth(), extra = p.getAbsorptionAmount();
        int color = p.hasEffect(MobEffects.WITHER) ? 0xFF55555E
                : p.hasEffect(MobEffects.POISON) ? 0xFF94A83C
                : p.isFullyFrozen() ? 0xFFA8E6F5
                : 0xFF4FC25E;
        marco(g, x, y, w, h);
        relleno(g, x + 1, y + 1, w - 2, h - 2, color, vida / max);
        if (extra > 0) relleno(g, x + 1, y + 1, w - 2, 2, 0xFFFFD75E, extra / max);   // absorción: franja dorada
        // parpadea un momento al recibir daño (como los corazones)
        if (p.invulnerableTime > 10 && (p.invulnerableTime / 3) % 2 == 0) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x60FFFFFF);
        texto(g, num(vida) + (extra > 0 ? "+" + num(extra) : "") + " / " + num(max), x + w / 2, y + 2, 0xFFFFFFFF);
    }

    private static void hambre(GuiGraphics g, Player p) {
        int w = 81, x = g.guiWidth() / 2 + 91 - w, y = g.guiHeight() - 39, h = 9;
        var comida = p.getFoodData();
        int color = p.hasEffect(MobEffects.HUNGER) ? 0xFF7C8F3A : 0xFFE0A640;
        marco(g, x, y, w, h);
        relleno(g, x + 1, y + 1, w - 2, h - 2, color, comida.getFoodLevel() / 20f);
        float sat = comida.getSaturationLevel();
        if (sat > 0) relleno(g, x + 1, y + 1, w - 2, 2, 0xFFF6E08A, sat / 20f);   // saturación: franja clara
        texto(g, comida.getFoodLevel() + (sat >= 0.5f ? "+" + num(sat) : "") + " / 20", x + w / 2, y + 2, 0xFFFFFFFF);
    }

    private static void experiencia(GuiGraphics g, Player p) {
        int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 29, w = 182, h = 5;
        g.fill(x, y, x + w, y + h, NEGRO);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, CUERO);
        relleno(g, x + 1, y + 1, w - 2, h - 2, 0xFF88DDE6, p.experienceProgress);
        g.fill(x, y, x + 1, y + 1, PLATA); g.fill(x + w - 1, y, x + w, y + 1, PLATA);
    }

    /** El nivel, entre las barras de vida y de hambre, y los puntos que faltan dentro de la barra de experiencia. */
    private static void nivel(GuiGraphics g, Player p) {
        if (p.experienceLevel <= 0 && p.experienceProgress <= 0) return;
        Font f = Minecraft.getInstance().font;
        String n = String.valueOf(p.experienceLevel);
        int cx = g.guiWidth() / 2, y = g.guiHeight() - 38;
        g.drawString(f, n, cx - f.width(n) / 2 + 1, y, 0xFF000000, false);
        g.drawString(f, n, cx - f.width(n) / 2 - 1, y, 0xFF000000, false);
        g.drawString(f, n, cx - f.width(n) / 2, y + 1, 0xFF000000, false);
        g.drawString(f, n, cx - f.width(n) / 2, y - 1, 0xFF000000, false);
        g.drawString(f, n, cx - f.width(n) / 2, y, 0xFFBAEFF6, false);
    }

    /** Aviso a la derecha, a media altura (donde los RPG ponen las misiones): el cuento en la hoguera, o la última hoja dentro del cuento. */
    public static void avisoHoguera(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.AVISO_HOGUERA.get() || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || ClienteCuentos.conCamara()) return;
        boolean dentro = mc.level != null && mc.level.dimension() == Cuentos.DIM;
        String titulo, linea;
        if (dentro) {
            if (mc.player.getInventory().contains(st -> st.is(Registro.HOJA.get()))) { titulo = "Tienes la última hoja"; linea = "Léela para despertar"; }
            else { titulo = "Busca la última hoja"; linea = "Está al final del cuento"; }
        } else {
            if (cartel == null) return;
            titulo = cartel.titulo();
            linea = acaba.isEmpty() ? "En la hoguera de Villa Engrasa" : "En la hoguera hasta el " + acaba;
        }
        Font f = mc.font;
        float esc = 0.75f;
        int w = (int) (Math.max(f.width(titulo), f.width(linea) * esc) + 26);
        int x = g.guiWidth() - w - 4, y = g.guiHeight() / 2 - 12;
        g.fill(x, y, x + w, y + 24, 0x90101620);
        g.fill(x, y, x + 1, y + 24, PLATA);
        g.pose().pushPose();
        g.pose().translate(x + 3, y + 4, 0);
        g.renderItem(new ItemStack(dentro ? Registro.HOJA.get() : Registro.LIBRO.get()), 0, 0);
        g.pose().popPose();
        g.drawString(f, titulo, x + 22, y + 4, 0xFFFFFFFF, true);
        g.pose().pushPose();
        g.pose().translate(x + 22, y + 14, 0);
        g.pose().scale(esc, esc, 1);
        g.drawString(f, linea, 0, 0, 0xFFAAB0BA, true);
        g.pose().popPose();
    }
}
