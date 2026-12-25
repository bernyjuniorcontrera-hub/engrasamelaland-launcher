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
        int y = 4;
        if (derecha) {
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
        int x = derecha ? g.guiWidth() - 4 - anchoTotal : 4;

        for (int t : mostrar) {
            String texto = String.valueOf(cuenta[t]);
            g.pose().pushPose();
            g.pose().translate(x, y + 1, 0);
            g.pose().scale(escalaTexto, escalaTexto, 1f);
            g.drawString(font, texto, 0, 0, 0xFFFFFF, true);
            g.pose().popPose();
            x += Math.round(font.width(texto) * escalaTexto) + 3;

            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(escalaMoneda, escalaMoneda, 1f);
            g.renderItem(icono[t], 0, 0);
            g.pose().popPose();
            x += lado + 6;
        }
        // debajo, lo que tienes en el banco (en gris), juntado igual 9 por 1
        if (banco) {
            long v = SaldoCliente.valor();
            String linea = "Banco: " + (v / 81 > 0 ? (v / 81) + " oro " : "") + ((v % 81) / 9 > 0 ? ((v % 81) / 9) + " plata " : "") + (v % 9 > 0 || v == 0 ? (v % 9) + " cobre" : "");
            linea = linea.trim();
            int yb = tieneMonedero ? y + 12 : y + 1;
            int xb = derecha ? g.guiWidth() - 4 - font.width(linea) : 4;
            g.drawString(font, linea, xb, yb, 0xBFBFBF, true);
        }
    }
}
