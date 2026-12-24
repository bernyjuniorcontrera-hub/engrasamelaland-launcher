package com.bejota.pincel;

import com.bejota.pincel.nucleo.GeneradorCaminos;
import com.bejota.pincel.nucleo.GeneradorCasas;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Lo que el jugador eligió en el menú (herramienta, tejado, camino) o una acción (deshacer, borrar puntos). */
public record Seleccion(int modo, int tejado, int estilo, int accion) implements CustomPacketPayload {
    public static final int NADA = 0, DESHACER = 1;

    public static final Type<Seleccion> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(PincelMedieval.MODID, "seleccion"));
    public static final StreamCodec<ByteBuf, Seleccion> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Seleccion::modo,
            ByteBufCodecs.VAR_INT, Seleccion::tejado,
            ByteBufCodecs.VAR_INT, Seleccion::estilo,
            ByteBufCodecs.VAR_INT, Seleccion::accion,
            Seleccion::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void recibir(Seleccion s, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer p)) return;
            ItemStack stack = p.getMainHandItem().is(PincelMedieval.PINCEL.get()) ? p.getMainHandItem() : p.getOffhandItem();
            if (!stack.is(PincelMedieval.PINCEL.get())) return;
            int m = Math.floorMod(s.modo(), Modo.values().length);
            int t = Math.floorMod(s.tejado(), GeneradorCasas.Tejado.values().length);
            int e = Math.floorMod(s.estilo(), GeneradorCaminos.Estilo.values().length);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putInt("modo", m);
                tag.putInt("tejado", t);
                tag.putInt("estilo", e);
            });
            if (s.accion() == DESHACER && p.level() instanceof ServerLevel sl && Bloques.permitido(p)) {
                Caminos.deshacer(sl, p);
            } else {
                Bloques.aviso(p, Modo.values()[m].nombre + " · " + Modo.values()[m].ayuda, ChatFormatting.GOLD);
            }
        });
    }
}
