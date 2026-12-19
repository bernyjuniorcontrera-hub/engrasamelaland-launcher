package com.bejota.engrasacoins;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

/** Muestra en la esquina superior derecha las monedas guardadas en los monederos del inventario. */
public final class HudMonedas {
    private HudMonedas() {}

    private static final String[] TIPOS = {"gold_coin", "silver_coin", "copper_coin"};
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
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(EngrasaCoins.MONEDERO.get())) {
                continue;
            }
            tieneMonedero = true;
            BundleContents contenido = stack.get(DataComponents.BUNDLE_CONTENTS);
            if (contenido == null) {
                continue;
            }
            for (ItemStack moneda : contenido.items()) {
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
        if (!tieneMonedero) {
            return;
        }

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
        int ancho = g.guiWidth();
        int filas = 0;
        int textoMax = 0;
        for (int t = 0; t < TIPOS.length; t++) {
            if (cuenta[t] > 0 || t == TIPOS.length - 1) {
                filas++;
                textoMax = Math.max(textoMax, font.width(String.valueOf(cuenta[t])));
            }
        }
        boolean vacio = cuenta[0] == 0 && cuenta[1] == 0 && cuenta[2] == 0;
        if (vacio) {
            filas = 1;
            textoMax = font.width("0");
        }

        int cajaAncho = textoMax + 26;
        int x1 = derecha ? ancho - 4 - cajaAncho : 4;
        int x2 = x1 + cajaAncho;
        int alto = filas * 18 + 2;
        g.fill(x1, y, x2, y + alto, 0xA0101018);
        g.renderOutline(x1, y, cajaAncho, alto, 0x60FFFFFF);

        int fila = 0;
        for (int t = 0; t < TIPOS.length; t++) {
            boolean mostrar = vacio ? t == TIPOS.length - 1 : cuenta[t] > 0;
            if (!mostrar) continue;
            int fy = y + 2 + fila * 18;
            String texto = String.valueOf(cuenta[t]);
            g.drawString(font, texto, x2 - 20 - font.width(texto), fy + 5, 0xFFFFFF, true);
            g.renderItem(icono[t], x2 - 18, fy);
            fila++;
        }
    }
}
