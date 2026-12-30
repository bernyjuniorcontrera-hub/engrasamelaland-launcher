package com.bejota.artefactos;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Accesorio que se pone en un hueco de Curios (pies, espalda o manos). */
public class Accesorio extends Item {
    private final String nombre;

    public Accesorio(Properties p, String nombre) { super(p); this.nombre = nombre; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.artefactos." + nombre).withStyle(ChatFormatting.GOLD));
    }
}
