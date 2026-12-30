package com.bejota.engrasacoins;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Muestra en una esquina las monedas guardadas en las bolsas de Treasure2 que llevas en el inventario. */
public final class HudMonedas {
    private HudMonedas() {}

    private static final String[] TIPOS = {"gold_coin", "silver_coin", "copper_coin"};
    /** La bolsa de Treasure2 y el componente donde guarda lo que lleva. */
    private static final ResourceLocation BOLSA = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch");
    private static final ResourceLocation BOLSA_INVENTARIO = ResourceLocation.fromNamespaceAndPath("treasure2", "pouch_inventory");
    private static ItemStack[] iconos;
    /** Sonido de oro elegido en el servidor (índice de Sonidos.ORO). */
    static volatile int sonido = 3;
    private static long valorAnterior = -1;
    private static long cambioEn = -100000;
    private static long saldoAnterior = -1;
    private static final long VISIBLE_MS = 5000, FUNDIDO_MS = 1200;

    /** Valor en cobre de todas las monedas que llevas (sueltas y en bolsas). */
    static long valorLlevado(Player player) {
        DataComponentType<?> tipoInv = BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOLSA_INVENTARIO);
        long v = 0;
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            v += valorMoneda(stack);
            if (BOLSA.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())) && tipoInv != null && stack.get(tipoInv) instanceof ItemContainerContents c)
                for (ItemStack m : c.nonEmptyItems()) v += valorMoneda(m);
        }
        return v;
    }

    private static long valorMoneda(ItemStack s) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (!"treasure2".equals(id.getNamespace())) return 0;
        return switch (id.getPath()) {
            case "gold_coin" -> 81L * s.getCount();
            case "silver_coin" -> 9L * s.getCount();
            case "copper_coin" -> s.getCount();
            default -> 0;
        };
    }

    /** Cada tick: si subieron tus monedas, suena el oro; si cambiaron, el contador vuelve a verse un rato. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { valorAnterior = -1; saldoAnterior = -1; return; }
        long v = valorLlevado(mc.player);
        // el contador solo se ve un rato cuando depositas en el banco (sube tu saldo)
        long saldo = SaldoCliente.conocido ? SaldoCliente.valor() : -1;
        if (saldoAnterior >= 0 && saldo > saldoAnterior) cambioEn = net.minecraft.Util.getMillis();
        saldoAnterior = saldo;
        if (valorAnterior >= 0 && v != valorAnterior) {
            org.slf4j.LoggerFactory.getLogger("engrasacoins").info("Monedas: {} -> {} (sonido {})", valorAnterior, v, sonido);
            {   // suena al recoger y al tirar
                var ev = Sonidos.ORO.get(Math.floorMod(sonido, Sonidos.ORO.size())).get();
                mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(), ev, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 0.97f + mc.player.getRandom().nextFloat() * 0.06f, false);
            }
        }
        valorAnterior = v;
    }

    /** Opacidad del contador: entero al cambiar y se va apagando. */
    /** Enseña el contador un rato (como cuando cambian las monedas). */
    public static void mostrar() { cambioEn = net.minecraft.Util.getMillis(); }

    private static float opacidad() {
        long t = net.minecraft.Util.getMillis() - cambioEn;
        if (t < VISIBLE_MS) return 1f;
        return Math.max(0f, 1f - (t - VISIBLE_MS) / (float) FUNDIDO_MS);
    }

    private static ItemStack[] iconos() {
        if (iconos == null) {
            iconos = new ItemStack[TIPOS.length];
            for (int i = 0; i < TIPOS.length; i++) {
                iconos[i] = new ItemStack(BuiltInRegistries.ITEM.get(
                        ResourceLocation.fromNamespaceAndPath("treasure2", TIPOS[i])));
            }
        }
        return iconos;
    }

    public static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || !Config.MOSTRAR.get() || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        float alfa = opacidad();
        if (alfa <= 0.02f) return;
        int a = Math.max(4, (int) (alfa * 255)) << 24;

        long[] cuenta = new long[TIPOS.length];
        boolean tieneMonedero = false;
        DataComponentType<?> tipoInv = BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOLSA_INVENTARIO);
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!BOLSA.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
                continue;
            }
            tieneMonedero = true;
            if (tipoInv == null || !(stack.get(tipoInv) instanceof ItemContainerContents contenido)) {
                continue;
            }
            for (ItemStack moneda : contenido.nonEmptyItems()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(moneda.getItem());
                if (!"treasure2".equals(id.getNamespace())) {
                    continue;
                }
                for (int t = 0; t < TIPOS.length; t++) {
                    if (TIPOS[t].equals(id.getPath())) {
                        cuenta[t] += moneda.getCount();
                    }
                }
            }
        }
        boolean banco = SaldoCliente.conocido && SaldoCliente.valor() > 0;
        if (!tieneMonedero && !banco) {
            return;
        }
        // Solo para mostrar: se juntan a 9 por 1 (las monedas reales del monedero no cambian).
        long total = cuenta[0] * 81 + cuenta[1] * 9 + cuenta[2];
        cuenta[0] = total / 81;
        cuenta[1] = (total % 81) / 9;
        cuenta[2] = total % 9;

        boolean derecha = Config.ESQUINA.get() == Config.Esquina.ARRIBA_DERECHA;
        boolean barra = Config.ESQUINA.get() == Config.Esquina.JUNTO_A_LA_BARRA;
        boolean medio = Config.ESQUINA.get() == Config.Esquina.DEBAJO_DEL_MINIMAPA;
        int y = barra ? g.guiHeight() - 15 : medio ? HudEngrasa.panelY() + (HudEngrasa.avisoVisible ? 10 : 0) : 4;
        if (medio) derecha = true;
        if (derecha && !medio && !Config.OCULTAR_ICONOS_EFECTOS.get()) {
            // Debajo de los iconos de efectos de pocion, que van arriba a la derecha.
            boolean buenos = false, malos = false;
            for (MobEffectInstance efecto : player.getActiveEffects()) {
                if (!efecto.showIcon()) continue;
                if (efecto.getEffect().value().isBeneficial()) buenos = true; else malos = true;
            }
            if (buenos) y += 25;
            if (malos) y += 26;
        }

        Font font = mc.font;
        ItemStack[] icono = iconos();
        boolean vacio = cuenta[0] == 0 && cuenta[1] == 0 && cuenta[2] == 0;

        // En una fila: numero y moneda, uno al lado del otro (cobre, plata, oro). Sin fondo.
        List<Integer> mostrar = new ArrayList<>();
        for (int t = TIPOS.length - 1; t >= 0; t--) {
            if (vacio ? t == TIPOS.length - 1 : cuenta[t] > 0) mostrar.add(t);
        }
        if (!tieneMonedero) mostrar.clear();
        // Numero del tamano normal del texto y moneda pequena (9 px), como el contador de referencia.
        final float escalaTexto = 1.0f;
        final float escalaMoneda = 9f / 16f;
        final int lado = Math.round(16 * escalaMoneda);
        int anchoTotal = 0;
        for (int t : mostrar) {
            anchoTotal += Math.round(font.width(String.valueOf(cuenta[t])) * escalaTexto) + 3 + lado + 6;
        }
        anchoTotal -= 6;
        int x0 = g.guiWidth() / 2 + 91 + 8; // a la derecha de la barra de objetos
        int x = barra ? x0 : derecha ? g.guiWidth() - 4 - anchoTotal : 4;

        for (int t : mostrar) {
            String texto = String.valueOf(cuenta[t]);
            g.pose().pushPose();
            g.pose().translate(x, y + 1, 0);
            g.pose().scale(escalaTexto, escalaTexto, 1f);
            g.drawString(font, texto, 0, 0, a | 0xFFFFFF, true);
            g.pose().popPose();
            x += Math.round(font.width(texto) * escalaTexto) + 3;

            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(escalaMoneda, escalaMoneda, 1f);
            if (alfa > 0.45f) g.renderItem(icono[t], 0, 0);
            g.pose().popPose();
            x += lado + 6;
        }
        // debajo, lo que tienes en el banco: el icono del banco y luego número y moneda, como la fila de arriba (más apagado)
        if (banco) {
            long v = SaldoCliente.valor();
            long[] b = {v / 81, (v % 81) / 9, v % 9};
            List<Integer> filas = new ArrayList<>();
            for (int t = TIPOS.length - 1; t >= 0; t--) if (v == 0 ? t == TIPOS.length - 1 : b[t] > 0) filas.add(t);
            int ancho = lado + 4;
            for (int t : filas) ancho += font.width(String.valueOf(b[t])) + 3 + lado + 6;
            ancho -= 6;
            int yb = barra ? (tieneMonedero ? y - 11 : y) : tieneMonedero ? y + 12 : y;
            int xb = barra ? x0 : derecha ? g.guiWidth() - 4 - ancho : 4;
            g.pose().pushPose();
            g.pose().translate(xb, yb, 0);
            g.pose().scale(escalaMoneda, escalaMoneda, 1f);
            if (alfa > 0.45f) g.renderItem(new ItemStack(Registro.BANCO_ITEM.get()), 0, 0);
            g.pose().popPose();
            xb += lado + 4;
            for (int t : filas) {
                String texto = String.valueOf(b[t]);
                g.drawString(font, texto, xb, yb + 1, a | 0xD8D0B8, true);
                xb += font.width(texto) + 3;
                g.pose().pushPose();
                g.pose().translate(xb, yb, 0);
                g.pose().scale(escalaMoneda, escalaMoneda, 1f);
                if (alfa > 0.45f) g.renderItem(icono[t], 0, 0);
                g.pose().popPose();
                xb += lado + 6;
            }
        }
    }
}
