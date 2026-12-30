package com.bejota.artefactos;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Accesorio que se pone en un hueco de Curios (pies, espalda o manos). */
public class Accesorio extends Item implements top.theillusivec4.curios.api.type.capability.ICurioItem {
    private final String nombre;

    public Accesorio(Properties p, String nombre) { super(p); this.nombre = nombre; }

    /** Clic derecho con el accesorio en la mano: se pone solo en su hueco de Curios (como la armadura). */
    @Override
    public boolean canEquipFromUse(top.theillusivec4.curios.api.SlotContext ctx, ItemStack stack) { return true; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.artefactos." + nombre).withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("Clic derecho para ponértelo").withStyle(ChatFormatting.GRAY));
    }
}
