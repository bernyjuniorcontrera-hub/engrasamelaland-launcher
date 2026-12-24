package com.bejota.pincel;

import java.util.List;

import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Pincel de casas medievales.
 * Clic derecho en el suelo: pinta una casilla de 5x5 (o sube un piso si ya está pintada).
 * Agachado + clic en el suelo: quita un piso / borra la casilla.
 * Clic al aire: cambia el tejado. Agachado + clic al aire mirando una casa: le pone ese tejado.
 */
public class ItemPincel extends Item {
    public ItemPincel(Properties properties) {
        super(properties);
    }

    public static GeneradorCasas.Tejado tejado(ItemStack stack) {
        int i = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("tejado");
        GeneradorCasas.Tejado[] t = GeneradorCasas.Tejado.values();
        return t[Math.floorMod(i, t.length)];
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer p)) {
            return InteractionResult.SUCCESS;
        }
        if (!Bloques.permitido(p)) return InteractionResult.FAIL;
        if (p.isShiftKeyDown()) Obras.borrar(level, p, ctx.getClickedPos());
        else Obras.pintar(level, p, ctx.getClickedPos(), tejado(ctx.getItemInHand()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer p && Bloques.permitido(p)) {
            if (p.isShiftKeyDown()) {
                // agachado mirando una casa lejana: aplicarle el tejado elegido
                HitResult hit = p.pick(64, 1, false);
                if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
                    Obras.cambiarTejado(sl, bh.getBlockPos(), tejado(stack));
                    Bloques.aviso(p, tejado(stack).nombre + " aplicado a esa casa.", ChatFormatting.GOLD);
                }
            } else {
                int n = Math.floorMod(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("tejado") + 1,
                        GeneradorCasas.Tejado.values().length);
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("tejado", n));
                Bloques.aviso(p, "Tejado: " + tejado(stack).nombre, ChatFormatting.GOLD);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.literal(tejado(stack).nombre).withStyle(ChatFormatting.GOLD));
        lineas.add(Component.literal("Clic en el suelo: pintar casilla / subir piso").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Agachado + clic en el suelo: quitar piso").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Clic al aire: cambiar tejado").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Agachado + clic al aire mirando una casa: aplicar tejado").withStyle(ChatFormatting.GRAY));
    }
}
