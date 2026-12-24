package com.bejota.pincel;

import java.util.List;

import com.bejota.pincel.nucleo.GeneradorCaminos;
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

/**
 * Pala de caminos.
 * Clic derecho en el suelo: marca un punto. Agachado + clic en el suelo: construye el camino.
 * Clic al aire: cambia el estilo. Agachado + clic al aire: deshace (o borra los puntos marcados).
 */
public class ItemPala extends Item {
    public ItemPala(Properties properties) {
        super(properties);
    }

    public static GeneradorCaminos.Estilo estilo(ItemStack stack) {
        int i = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("estilo");
        GeneradorCaminos.Estilo[] e = GeneradorCaminos.Estilo.values();
        return e[Math.floorMod(i, e.length)];
    }

    private static double ancho(GeneradorCaminos.Estilo e) {
        return switch (e) {
            case ADOQUIN, PIEDRA -> 4;
            default -> 3;
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer p)) {
            return InteractionResult.SUCCESS;
        }
        if (!Bloques.permitido(p)) return InteractionResult.FAIL;
        GeneradorCaminos.Estilo e = estilo(ctx.getItemInHand());
        if (p.isShiftKeyDown()) Caminos.construir(level, p, e, ancho(e));
        else Caminos.punto(level, p, ctx.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer p && Bloques.permitido(p)) {
            if (p.isShiftKeyDown()) {
                Caminos.deshacer(sl, p);
            } else {
                int n = Math.floorMod(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("estilo") + 1,
                        GeneradorCaminos.Estilo.values().length);
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt("estilo", n));
                Bloques.aviso(p, "Estilo: " + estilo(stack).nombre, ChatFormatting.GOLD);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lineas, TooltipFlag flag) {
        lineas.add(Component.literal(estilo(stack).nombre).withStyle(ChatFormatting.GOLD));
        lineas.add(Component.literal("Clic en el suelo: marcar punto").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Agachado + clic en el suelo: construir camino").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Clic al aire: cambiar estilo").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Agachado + clic al aire: deshacer").withStyle(ChatFormatting.GRAY));
    }
}
