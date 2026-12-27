package com.bejota.engrasacoins;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** La última hoja del grimorio: está al final de la mazmorra; al leerla, todo el grupo despierta junto a la hoguera. */
public class UltimaHoja extends Item {
    public UltimaHoja(Properties p) { super(p); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player p, InteractionHand mano) {
        if (nivel.isClientSide) ClienteCuentos.abrirHoja();
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(mano), nivel.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Léela para despertar junto a la hoguera.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Despiertan todos los del cuento.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
