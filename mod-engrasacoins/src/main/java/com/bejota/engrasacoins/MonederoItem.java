package com.bejota.engrasacoins;

import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;

/**
 * Funciona como la bolsa de Minecraft, pero solo acepta Engrasacoins.
 * Las monedas se quedan tal cual; el contador del HUD las muestra juntadas (9:1).
 * El cambio real entre monedas se hace con el aldeano cambista del pueblo.
 */
public class MonederoItem extends BundleItem {

    public MonederoItem(Properties properties) {
        super(properties);
    }

    private static boolean noEsMoneda(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(EngrasaCoins.MONEDAS);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack monedero, Slot slot, ClickAction action, Player player) {
        if (action == ClickAction.SECONDARY && noEsMoneda(slot.getItem())) {
            return false;
        }
        return super.overrideStackedOnOther(monedero, slot, action, player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack monedero, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action == ClickAction.SECONDARY && noEsMoneda(other)) {
            return false;
        }
        return super.overrideOtherStackedOnMe(monedero, other, slot, action, player, access);
    }
}
