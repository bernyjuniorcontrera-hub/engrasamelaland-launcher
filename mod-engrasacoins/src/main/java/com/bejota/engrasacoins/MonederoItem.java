package com.bejota.engrasacoins;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

/**
 * Funciona como la bolsa de Minecraft, pero solo acepta Engrasacoins.
 * Al guardar monedas se juntan solas: 9 de cobre = 1 de plata, 9 de plata = 1 de oro.
 */
public class MonederoItem extends BundleItem {

    public static final int CAMBIO = 9;

    public MonederoItem(Properties properties) {
        super(properties);
    }

    private static boolean noEsMoneda(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(EngrasaCoins.MONEDAS);
    }

    private static Item moneda(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("treasure2", id));
    }

    /** Valor de una moneda en cobres (0 si no es una Engrasacoin). */
    private static long valor(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"treasure2".equals(id.getNamespace())) return 0;
        return switch (id.getPath()) {
            case "copper_coin" -> 1;
            case "silver_coin" -> CAMBIO;
            case "gold_coin" -> CAMBIO * CAMBIO;
            default -> 0;
        };
    }

    /** Junta las monedas del monedero en las mas grandes posibles. */
    public static void juntar(ItemStack monedero) {
        BundleContents contenido = monedero.get(DataComponents.BUNDLE_CONTENTS);
        if (contenido == null || contenido.isEmpty()) return;
        long total = 0;
        List<ItemStack> otros = new ArrayList<>();
        for (ItemStack s : contenido.items()) {
            long v = valor(s);
            if (v > 0) total += v * s.getCount(); else otros.add(s.copy());
        }
        long oro = total / (CAMBIO * CAMBIO);
        long plata = (total % (CAMBIO * CAMBIO)) / CAMBIO;
        long cobre = total % CAMBIO;

        List<ItemStack> nuevos = new ArrayList<>();
        agregar(nuevos, moneda("gold_coin"), oro);
        agregar(nuevos, moneda("silver_coin"), plata);
        agregar(nuevos, moneda("copper_coin"), cobre);
        nuevos.addAll(otros);
        monedero.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(nuevos));
    }

    private static void agregar(List<ItemStack> lista, Item item, long cantidad) {
        int max = new ItemStack(item).getMaxStackSize();
        while (cantidad > 0) {
            int n = (int) Math.min(cantidad, max);
            lista.add(new ItemStack(item, n));
            cantidad -= n;
        }
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack monedero, Slot slot, ClickAction action, Player player) {
        if (action == ClickAction.SECONDARY && noEsMoneda(slot.getItem())) {
            return false;
        }
        boolean hecho = super.overrideStackedOnOther(monedero, slot, action, player);
        if (hecho) juntar(monedero);
        return hecho;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack monedero, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action == ClickAction.SECONDARY && noEsMoneda(other)) {
            return false;
        }
        boolean hecho = super.overrideOtherStackedOnMe(monedero, other, slot, action, player, access);
        if (hecho) juntar(monedero);
        return hecho;
    }
}
