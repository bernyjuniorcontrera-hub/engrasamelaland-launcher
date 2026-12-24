package com.bejota.pincel;

import java.util.List;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Pincel de constructor: una sola herramienta con varios modos, como Axiom.
 * Como en VoxelDreamer: la casilla bajo la mira se ve con un contorno (blanco = se puede, rojo = no)
 * y un clic derecho la pinta. V o clic al aire: menú. Ctrl+Z: deshacer.
 */
public class ItemPincel extends Item {
    public ItemPincel(Properties properties) {
        super(properties);
    }

    private static CompoundTag datos(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static Modo modo(ItemStack stack) {
        return Modo.values()[Math.floorMod(datos(stack).getInt("modo"), Modo.values().length)];
    }

    public static GeneradorCasas.Tejado tejado(ItemStack stack) {
        GeneradorCasas.Tejado[] t = GeneradorCasas.Tejado.values();
        return t[Math.floorMod(datos(stack).getInt("tejado"), t.length)];
    }

    public static GeneradorCaminos.Estilo estilo(ItemStack stack) {
        GeneradorCaminos.Estilo[] e = GeneradorCaminos.Estilo.values();
        return e[Math.floorMod(datos(stack).getInt("estilo"), e.length)];
    }

    // Los clics los maneja el cliente (contorno de la casilla bajo la mira, como VoxelDreamer) y manda al
    // servidor lo que hay que construir; el ítem en sí no hace nada al usarlo.
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lineas, TooltipFlag flag) {
        Modo m = modo(stack);
        lineas.add(Component.literal("Herramienta: " + m.nombre).withStyle(ChatFormatting.GOLD));
        lineas.add(Component.literal(m.ayuda).withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Tejado: " + tejado(stack).nombre + " · Camino: " + estilo(stack).nombre).withStyle(ChatFormatting.DARK_GRAY));
        lineas.add(Component.literal("V o clic derecho al aire: menú · Ctrl+Z: deshacer").withStyle(ChatFormatting.GRAY));
    }
}
