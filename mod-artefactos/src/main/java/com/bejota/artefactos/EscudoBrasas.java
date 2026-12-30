package com.bejota.artefactos;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Escudo que se calienta con cada golpe bloqueado; al rojo vivo, al bajarlo suelta un anillo de fuego. */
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
    public void releaseUsing(ItemStack stack, Level level, LivingEntity quien, int restante) {
        if (!level.isClientSide && calor(stack) >= MAX) {
            poner(stack, 0);
            Servidor.anillo((ServerLevel) level, quien);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int hueco, boolean enMano) {
        if (level.isClientSide || calor(stack) <= 0) return;
        boolean usando = e instanceof LivingEntity le && le.isUsingItem() && le.getUseItem() == stack;
        if (!usando && level.getGameTime() % 160 == 0) poner(stack, calor(stack) - 1);   // se enfría poco a poco
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.artefactos.escudo_brasas").withStyle(ChatFormatting.GOLD));
        int c = calor(stack);
        tip.add(Component.literal("Calor: " + "■".repeat(c) + "□".repeat(MAX - c)).withStyle(c >= MAX ? ChatFormatting.RED : ChatFormatting.GRAY));
    }
}
