package com.bejota.engrasaman;

import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Avisa a los clientes quién lleva puesta la rana. */
public final class Red {
    private Red() {}

    public record Puesto(UUID jugador, boolean puesto) implements CustomPacketPayload {
        public static final Type<Puesto> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "puesto"));
        public static final StreamCodec<FriendlyByteBuf, Puesto> CODEC = CustomPacketPayload.codec(
                (m, b) -> { UUIDUtil.STREAM_CODEC.encode(b, m.jugador); b.writeBoolean(m.puesto); },
                b -> new Puesto(UUIDUtil.STREAM_CODEC.decode(b), b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Puesto m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (m.puesto) Portadores.PUESTOS.add(m.jugador); else Portadores.PUESTOS.remove(m.jugador);
                var j = ctx.player().level().getPlayerByUUID(m.jugador);
                if (j != null) j.refreshDimensions();
            });
        }
    }

    static void registrar(RegisterPayloadHandlersEvent e) {
        e.registrar("1").optional().playToClient(Puesto.TYPE, Puesto.CODEC, Puesto::recibir);
    }

    /** A todos: este jugador se puso o se quitó la rana. */
    static void avisarTodos(ServerPlayer p) {
        PacketDistributor.sendToAllPlayers(new Puesto(p.getUUID(), p.getData(Engrasaman.PUESTO.get())));
    }

    /** Al que entra: quién la lleva puesta ahora mismo. */
    static void avisarA(ServerPlayer a) {
        for (ServerPlayer o : a.server.getPlayerList().getPlayers())
            if (o.getData(Engrasaman.PUESTO.get())) PacketDistributor.sendToPlayer(a, new Puesto(o.getUUID(), true));
    }
}
