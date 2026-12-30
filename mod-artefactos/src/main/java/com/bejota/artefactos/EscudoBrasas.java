package com.bejota.artefactos;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

/** Escudo de brasas: subido mientras corres, embistes hacia delante (ver Servidor.embestida). */
public class EscudoBrasas extends ShieldItem {
    public static final int MAX = 3;

    public EscudoBrasas(Properties p) { super(p); }

    public static int calor(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getInt("calor");
    }

    public static void poner(ItemStack s, int v) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt("calor", Math.max(0, Math.min(MAX, v))));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.artefactos.escudo_brasas").withStyle(ChatFormatting.GOLD));
    }
}
