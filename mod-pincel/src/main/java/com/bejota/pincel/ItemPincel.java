package com.bejota.pincel;

import java.util.List;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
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
 * Pincel de constructor: una sola herramienta con varios modos, como Axiom.
 * Clic derecho al aire: abre el menú (herramienta, tejado, estilo de camino).
 * Agachado + clic al aire: deshace el último camino (o borra los puntos marcados).
 * Clic en el suelo: lo que haga el modo elegido.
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
        ItemStack stack = ctx.getItemInHand();
        switch (modo(stack)) {
            case CASA -> {
                if (p.isShiftKeyDown()) Obras.borrar(level, p, ctx.getClickedPos());
                else Obras.pintar(level, p, ctx.getClickedPos(), tejado(stack));
            }
            case BORRADOR -> Obras.borrarCasilla(level, p, ctx.getClickedPos());
            case TEJADO -> Obras.cambiarTejado(level, p, ctx.getClickedPos(), tejado(stack));
            case CAMINO -> {
                if (p.isShiftKeyDown()) Caminos.construir(level, p, estilo(stack), ancho(estilo(stack)));
                else Caminos.punto(level, p, ctx.getClickedPos());
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer p && Bloques.permitido(p)) Caminos.deshacer(sl, p);
        } else if (level.isClientSide) {
            AccesoCliente.abrirMenu(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lineas, TooltipFlag flag) {
        Modo m = modo(stack);
        lineas.add(Component.literal("Herramienta: " + m.nombre).withStyle(ChatFormatting.GOLD));
        lineas.add(Component.literal(m.ayuda).withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Tejado: " + tejado(stack).nombre + " · " + estilo(stack).nombre).withStyle(ChatFormatting.DARK_GRAY));
        lineas.add(Component.literal("Clic al aire: abrir el menú").withStyle(ChatFormatting.GRAY));
        lineas.add(Component.literal("Agachado + clic al aire: deshacer camino").withStyle(ChatFormatting.GRAY));
    }
}
