package com.bejota.engrasanimaciones;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** El servidor avisa a los clientes qué conjunto de animaciones lleva cada jugador. */
public final class Red {
    private Red() {}

    public record Conjunto(UUID jugador, String conjunto) implements CustomPacketPayload {
        public static final Type<Conjunto> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaAnimaciones.MODID, "conjunto"));
        public static final StreamCodec<FriendlyByteBuf, Conjunto> CODEC = CustomPacketPayload.codec(Conjunto::escribir, Conjunto::new);

        Conjunto(FriendlyByteBuf b) {
            this(b.readUUID(), b.readUtf(64));
        }

        void escribir(FriendlyByteBuf b) {
            b.writeUUID(jugador);
            b.writeUtf(conjunto, 64);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(Conjunto c, IPayloadContext ctx) {
            ctx.enqueueWork(() -> Estado.poner(c.jugador, c.conjunto));
        }
    }

    static void registrar(RegisterPayloadHandlersEvent e) {
        // opcional: los jugadores sin el mod pueden entrar igual (solo no ven las animaciones)
        e.registrar("1").optional().playToClient(Conjunto.TYPE, Conjunto.CODEC, Conjunto::recibir);
    }

    static void enviar(ServerPlayer a, Conjunto c) {
        if (a.connection.hasChannel(Conjunto.TYPE)) a.connection.send(c);
    }
}
