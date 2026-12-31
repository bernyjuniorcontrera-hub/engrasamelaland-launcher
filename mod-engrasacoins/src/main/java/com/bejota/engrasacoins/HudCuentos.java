package com.bejota.engrasacoins;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * HUD de Cuentos: barra de objetos con su selector, armadura a los lados, efectos pequeños abajo a la izquierda,
 * marco del minimapa con las coordenadas y brújula con los waypoints. Corazones, hambre y experiencia son los del juego.
 */
public final class HudCuentos {
    private HudCuentos() {}

    /** Caja del minimapa de Xaero (tamaño 110, arriba a la derecha). El mapa mide siempre lo mismo en la pantalla,
     *  2 píxeles por punto, sea cual sea la escala de la interfaz: el marco se dibuja con esa misma medida. */
    private static final int MAPA = 120, MARGEN = 4;
    /** Escala de las placas pequeñas (coordenadas, monedas, efectos, flechas): unas tres cuartas partes de la interfaz,
     *  siempre en píxeles enteros para que la letra no se vea borrosa, y nunca más ancha que "tope". */
    static float chica(int ancho, float tope) {
        int gui = (int) Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        for (int n = Math.max(1, Math.round(gui * 0.7f)); n > 1; n--) if (ancho * n / (float) gui <= tope) return n / (float) gui;
        return 1f / gui;
    }
    static float anchoMapa() { return MAPA * escalaMapa(); }
    static float centroMapa(GuiGraphics g) { return g.guiWidth() - (MARGEN + MAPA / 2f) * escalaMapa(); }
    private static float escalaMapa() { return 2f / (float) Minecraft.getInstance().getWindow().getGuiScale(); }
    private static int bajoMapa() { return Mth.ceil((MARGEN + MAPA) * escalaMapa()) + 2; }
    static float monedasY() { return Config.HUD_CUENTOS.get() && Config.MARCO_MINIMAPA.get() ? bajoMapa() + 13 : Config.ALTURA_PANEL.get(); }

    private static boolean oculto(Minecraft mc) {
        return !Config.HUD_CUENTOS.get() || mc.player == null || mc.level == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen() || ClienteCuentos.conCamara();
    }

    /** El blanco pasa a crema mientras se juega (no en inventarios ni menús); los demás colores no se tocan. */
    public static int colorTexto(int c) {
        // los títulos gris oscuro de los inventarios (cofres, horno...) pasan a crema: ahora van sobre marrón
        if ((c & 0xFFFFFF) == 0x404040) {
            var p = Minecraft.getInstance().screen;
            if (p instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>
                    && (p.getClass().getName().startsWith("net.minecraft.") || p.getClass().getName().startsWith("com.bejota."))) return c & 0xFF000000 | Placa.CREMA;
            return c;
        }
        if ((c & 0xFFFFFF) != 0xFFFFFF || !Config.SPEC.isLoaded() || !Config.HUD_CUENTOS.get()) return c;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) return c;
        return c & 0xFF000000 | Placa.CREMA;
    }

    // ---------- barra de objetos ----------
    private static float seleccion = -1;
    private static long antes;

    /** Justo antes de la barra del juego (sus texturas van vacías): debajo de los objetos. */
    static void barra(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()) return;
        int cx = g.guiWidth() / 2, h = g.guiHeight(), x = cx - 90, y = h - 22;
        Placa.pintar(g, x - 9, y - 1, 198, 24, 9, 1);
        for (int i = 1; i < 9; i++) {
            g.fill(x + 20 * i - 1, y + 3, x + 20 * i, y + 19, 0xFF180A05);
            g.fill(x + 20 * i, y + 3, x + 20 * i + 1, y + 19, 0xFF683A1A);
        }
        // el selector se desliza un poco hasta la casilla nueva
        int s = mc.player.getInventory().selected;
        long ahora = net.minecraft.Util.getMillis();
        float dt = Math.min(0.1f, (ahora - antes) / 1000f);
        antes = ahora;
        if (seleccion < 0 || Math.abs(seleccion - s) > 4) seleccion = s;
        seleccion += (s - seleccion) * Math.min(1, dt * 28);
        if (Math.abs(seleccion - s) < 0.03f) seleccion = s;
        selector(g, x + Math.round(20 * seleccion) + 10, y);
    }

    private static final int S_BORDE = 0xFF1E0D06, S_LUZ = 0xFFECB854, S_CLARO = 0xFFC8882A, S_MEDIO = 0xFF9E5E1A, S_OSCURO = 0xFF5E300E;

    private static void selector(GuiGraphics g, int c, int y) {
        int x0 = c - 13, x1 = c + 13, y0 = y - 2, y1 = y + 25;
        g.fill(x0, y0, x1, y1, S_BORDE);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, S_MEDIO);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, S_LUZ);
        g.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 1, S_CLARO);
        g.fill(x1 - 2, y0 + 2, x1 - 1, y1 - 1, S_OSCURO);
        g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, S_OSCURO);
        g.fill(x0 + 4, y0 + 4, x1 - 4, y1 - 4, S_BORDE);
        g.fill(x0 + 5, y0 + 5, x1 - 5, y1 - 5, 0xFF3A1C0D);
        g.fill(x0 + 5, y0 + 5, x1 - 5, y0 + 11, 0xFF462311);
        for (int[] e : new int[][] {{x0 + 1, y0 + 1}, {x1 - 4, y0 + 1}, {x0 + 1, y1 - 4}, {x1 - 4, y1 - 4}}) {
            g.fill(e[0], e[1], e[0] + 3, e[1] + 3, S_CLARO);
            g.fill(e[0] + 1, e[1] + 1, e[0] + 2, e[1] + 2, S_LUZ);
        }
        for (int k = 0; k < 5; k++) {   // puntas hacia dentro
            int w = 5 - k, f = k > 1 ? S_BORDE : S_MEDIO, b = k < 2 ? 1 : 0;
            g.fill(c - w - 1, y0 + 2 + k, c + w + 1, y0 + 3 + k, f);
            g.fill(c - w - 1, y1 - 3 - k, c + w + 1, y1 - 2 - k, f);
            if (k == 4) continue;
            g.fill(c - w + 1 - b, y0 + 2 + k, c + w - 1 + b, y0 + 3 + k, k == 0 ? S_LUZ : k < 3 ? S_CLARO : S_MEDIO);
            g.fill(c - w + 1 - b, y1 - 3 - k, c + w - 1 + b, y1 - 2 - k, k == 3 ? S_LUZ : k == 0 ? S_MEDIO : S_CLARO);
        }
    }

    // ---------- lo demás ----------
    public static void dibujar(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance();
        if (oculto(mc)) return;
        Player p = mc.player;
        if (!p.isSpectator()) { armadura(g, p); efectos(g, p); }
        var abierta = Minecraft.getInstance().screen;   // Xaero esconde el mapa con cualquier pantalla menos el chat: el marco también
        if (Config.MARCO_MINIMAPA.get() && (abierta == null || abierta instanceof net.minecraft.client.gui.screens.ChatScreen)) minimapa(g, p);
        if (Config.BRUJULA.get() && !mc.options.keyPlayerList.isDown()) brujula(g, d, mc, p);
    }

    private static final int ALTO_ARMADURA = 45;

    private static void armadura(GuiGraphics g, Player p) {
        int cx = g.guiWidth() / 2, y = g.guiHeight() + 1 - ALTO_ARMADURA - Cliente.Juego.SUBIR;
        boolean mano = !p.getOffhandItem().isEmpty(), izq = p.getMainArm() == HumanoidArm.RIGHT;
        int xi = cx - 135 - (mano && izq ? 13 : 0), xd = cx + 111 + (mano && !izq ? 13 : 0);
        par(g, xi, y, p.getItemBySlot(EquipmentSlot.HEAD), p.getItemBySlot(EquipmentSlot.CHEST));
        boolean der = par(g, xd, y, p.getItemBySlot(EquipmentSlot.LEGS), p.getItemBySlot(EquipmentSlot.FEET));
        // flechas (solo con arco o ballesta en la mano) y huecos libres (solo si quedan pocos)
        float x = xd, yy = der ? y - 13 : y + ALTO_ARMADURA - 12;
        ItemStack arma = p.getMainHandItem().getItem() instanceof ProjectileWeaponItem ? p.getMainHandItem() : p.getOffhandItem();
        if (arma.getItem() instanceof ProjectileWeaponItem) {
            int n = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(ItemTags.ARROWS)) n += s.getCount(); }
            x += chapa(g, new ItemStack(Items.ARROW), String.valueOf(n), x, yy) + 2;
        }
        int libres = 0;
        for (ItemStack s : p.getInventory().items) if (s.isEmpty()) libres++;
        if (libres <= 5) chapa(g, new ItemStack(Items.CHEST), String.valueOf(libres), x, yy);
    }

    private static float chapa(GuiGraphics g, ItemStack s, String t, float x, float y) {
        int w = 21 + Minecraft.getInstance().font.width(t);
        float e = chica(w, 999);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(e, e, 1);
        Placa.pintar(g, 0, 0, w, 15, 0, 1);
        Placa.icono(g, s, 4, 3, 9);
        Placa.texto(g, t, 16, 4, Placa.CREMA, 1);
        g.pose().popPose();
        return w * e;
    }

    private static boolean par(GuiGraphics g, int x, int y, ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return false;
        Placa.pintar(g, x, y, 24, ALTO_ARMADURA, 0, 1);
        for (int i = 0; i < 2; i++) {
            ItemStack s = i == 0 ? a : b;
            if (s.isEmpty()) continue;
            int xx = x + 4, yi = y + 4 + 19 * i;
            g.renderItem(s, xx, yi);
            if (!s.isDamageableItem()) continue;
            float k = 1 - s.getDamageValue() / (float) s.getMaxDamage();
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(xx + 1, yi + 16, xx + 15, yi + 17, 0xFF180A05);
            g.fill(xx + 1, yi + 16, xx + 1 + Math.max(1, Math.round(14 * k)), yi + 17, k > 0.5f ? 0xFF96CE46 : k > 0.2f ? 0xFFF4B238 : 0xFFE8702A);
            g.pose().popPose();
        }
        return true;
    }

    /** Efectos: pequeños, apilados desde la esquina de abajo a la izquierda. */
    private static void efectos(GuiGraphics g, Player p) {
        Minecraft mc = Minecraft.getInstance();
        List<MobEffectInstance> l = new ArrayList<>(p.getActiveEffects());
        if (l.isEmpty()) return;
        l.sort(Comparator.comparingInt((MobEffectInstance e) -> e.isInfiniteDuration() ? Integer.MAX_VALUE : e.getDuration()).reversed());
        float e0 = chica(1, 999), y = g.guiHeight() + 1 - Cliente.Juego.SUBIR - 19 * e0;
        for (MobEffectInstance e : l) {   // uno encima de otro desde la esquina
            int s = e.getDuration() / 20;
            String t = e.isInfiniteDuration() ? "∞" : s >= 3600 ? s / 3600 + "h" : s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
            boolean acaba = !e.isInfiniteDuration() && s < 10 && (net.minecraft.Util.getMillis() / 400) % 2 == 0;
            g.pose().pushPose();
            g.pose().translate(4, y, 0);
            g.pose().scale(e0, e0, 1);
            Placa.pintar(g, 0, 0, 25 + mc.font.width(t), 19, 0, 1);
            g.blit(4, 3, 0, 13, 13, mc.getMobEffectTextures().get(e.getEffect()));
            if (e.getAmplifier() > 0) Placa.texto(g, String.valueOf(e.getAmplifier() + 1), 13, 9, Placa.CREMA, 1);
            Placa.texto(g, t, 20, 6, acaba ? 0xF4A038 : Placa.CREMA, 1);
            g.pose().popPose();
            y -= 20 * e0;
        }
    }

    // ---------- minimapa ----------
    private static void minimapa(GuiGraphics g, Player p) {
        float e0 = escalaMapa();
        g.pose().pushPose();
        g.pose().translate(g.guiWidth(), 0, 0);
        g.pose().scale(e0, e0, 1);
        int x0 = -MARGEN - MAPA, y0 = MARGEN, x1 = x0 + MAPA, y1 = y0 + MAPA;
        int[] c = {0xFF1C0C06, 0xFFECA632, 0xFF180A05, 0xFF3A1C0D, 0xFF2E150A};
        for (int k = 0; k < 5; k++) {
            int a = k == 1 ? 0xFFFFE286 : c[k], b = k == 1 ? 0xFF965014 : c[k];
            g.fill(x0 + k, y0 + k, x1 - k, y0 + k + 1, a);
            g.fill(x0 + k, y1 - k - 1, x1 - k, y1 - k, b);
            g.fill(x0 + k, y0 + k + 1, x0 + k + 1, y1 - k - 1, c[k]);
            g.fill(x1 - k - 1, y0 + k + 1, x1 - k, y1 - k - 1, c[k]);
        }
        for (int[] e : new int[][] {{x0 + 3, y0 + 3}, {x1 - 4, y0 + 3}, {x0 + 3, y1 - 4}, {x1 - 4, y1 - 4}}) rombo(g, e[0], e[1], 2, 0xFFECA632, 0xFF1C0C06, 0xFFFFE286);
        String t = p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ();
        g.pose().popPose();
        int w = Minecraft.getInstance().font.width(t) + 18;
        float e = chica(w, anchoMapa() - 4);
        g.pose().pushPose();
        g.pose().translate(centroMapa(g) - w * e / 2, bajoMapa(), 0);
        g.pose().scale(e, e, 1);
        Placa.pintar(g, 0, 0, w, 15, 5, 1);
        Placa.texto(g, t, 9, 4, Placa.CREMA, 1);
        g.pose().popPose();
    }

    static void rombo(GuiGraphics g, int x, int y, int r, int color, int borde, int brillo) {
        for (int dy = -r - 1; dy <= r + 1; dy++) { int k = r + 1 - Math.abs(dy); g.fill(x - k, y + dy, x + k + 1, y + dy + 1, borde); }
        for (int dy = -r; dy <= r; dy++) { int k = r - Math.abs(dy); g.fill(x - k, y + dy, x + k + 1, y + dy + 1, color); }
        g.fill(x - 1, y - 1, x + (r > 2 ? 1 : 0), y, brillo);
    }

    // ---------- brújula ----------
    /** Hasta dónde llegan las barras de los jefes este cuadro (0 = no hay). */
    static int finJefes;
    static int bajada() { return finJefes > 0 ? finJefes + 1 : 0; }

    private static final int PX_90 = 100, LARGO = 104;
    private static final String[] LETRAS = {"S", "O", "N", "E"};

    private static void brujula(GuiGraphics g, DeltaTracker d, Minecraft mc, Player p) {
        int cx = g.guiWidth() / 2, y = 10 + bajada();
        float yaw = Mth.wrapDegrees(mc.gameRenderer.getMainCamera().getYRot());
        for (int i = 0; i < 16; i++) {
            float dif = Mth.wrapDegrees(i * 22.5f - yaw);
            int x = cx + Math.round(dif / 90f * PX_90);
            if (Math.abs(x - cx) > LARGO) continue;
            if (i % 4 == 0) {
                String s = LETRAS[i / 4];
                Placa.texto(g, s, x - 2, y, Math.abs(dif) < 11 ? 0xFFDE80 : 0xF6B848, 1);
            } else {
                int h = i % 2 == 0 ? 5 : 3;
                g.fill(x + 1, y + 8 - h, x + 2, y + 8, 0xFF281208);
                g.fill(x, y + 7 - h, x + 1, y + 7, 0xFFF6B848);
            }
        }
        for (int k = 0; k < 2; k++) {   // triangulito
            int c = k == 0 ? 0xFF281208 : 0xFFFFDE80, o = 1 - k;
            g.fill(cx + o, y + 12 + o, cx + 1 + o, y + 14 + o, c);
            g.fill(cx - 1 + o, y + 14 + o, cx + 2 + o, y + 16 + o, c);
        }
        // los 5 waypoints más cercanos, cada uno con su color; la distancia solo en el que apuntas
        List<Marcas.Marca> l = new ArrayList<>(Marcas.todas());
        l.sort(Comparator.comparingDouble(m -> plano(m, p)));
        Marcas.Marca mirada = null;
        int mejor = 6;
        for (int i = Math.min(5, l.size()) - 1; i >= 0; i--) {
            Marcas.Marca m = l.get(i);
            float ang = (float) Math.toDegrees(Math.atan2(-(m.x() - p.getX()), m.z() - p.getZ()));
            int dx = Math.round(Mth.wrapDegrees(ang - yaw) / 90f * PX_90);
            if (Math.abs(dx) > LARGO) continue;
            rombo(g, cx + dx, y + 13, 2, m.color(), 0xFF1A0B06, claro(m.color()));
            if (Math.abs(dx) < mejor) { mejor = Math.abs(dx); mirada = m; }
        }
        if (mirada != null) {
            String t = Math.round(Math.sqrt(plano(mirada, p))) + " m";
            Placa.texto(g, t, cx - mc.font.width(t) / 2, y + 19, Placa.CREMA, 1);
        }
    }

    private static double plano(Marcas.Marca m, Player p) { double x = m.x() - p.getX(), z = m.z() - p.getZ(); return x * x + z * z; }

    private static int claro(int c) {
        int r = ((c >> 16 & 255) + 255) / 2, gg = ((c >> 8 & 255) + 255) / 2, b = ((c & 255) + 255) / 2;
        return 0xFF000000 | r << 16 | gg << 8 | b;
    }
}
