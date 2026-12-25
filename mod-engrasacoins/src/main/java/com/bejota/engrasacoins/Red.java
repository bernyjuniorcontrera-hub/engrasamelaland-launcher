package com.bejota.engrasacoins;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Mensajes del servidor al jugador: su saldo del banco (para verlo en el HUD sin ir al banco). */
public final class Red {
    private Red() {}

    public record Saldo(int cobre, int plata, int oro) implements CustomPacketPayload {
        public static final Type<Saldo> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "saldo"));
        public static final StreamCodec<FriendlyByteBuf, Saldo> CODEC = CustomPacketPayload.codec(Saldo::escribir, Saldo::new);

        Saldo(FriendlyByteBuf b) {
            this(b.readVarInt(), b.readVarInt(), b.readVarInt());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(cobre);
            b.writeVarInt(plata);
            b.writeVarInt(oro);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(Saldo s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> SaldoCliente.poner(s.cobre, s.plata, s.oro));
        }
    }

    /** Al cruzar el borde de una aldea: su nombre y si entras o sales. */
    public record Region(String nombre, boolean entrando) implements CustomPacketPayload {
        public static final Type<Region> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "region"));
        public static final StreamCodec<FriendlyByteBuf, Region> CODEC = CustomPacketPayload.codec(Region::escribir, Region::new);

        Region(FriendlyByteBuf b) {
            this(b.readUtf(64), b.readBoolean());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeUtf(nombre, 64);
            b.writeBoolean(entrando);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(Region r, IPayloadContext ctx) {
            ctx.enqueueWork(() -> AvisoRegion.mostrar(r.nombre, r.entrando));
        }
    }

    static void registrar(RegisterPayloadHandlersEvent e) {
        // opcional: un cliente sin esta versión del mod puede seguir entrando
        var r = e.registrar("1").optional();
        r.playToClient(Saldo.TYPE, Saldo.CODEC, Saldo::recibir);
        r.playToClient(Region.TYPE, Region.CODEC, Region::recibir);
    }

    /** Manda al jugador su saldo actual. */
    public static void saldo(ServerPlayer p) {
        Cuenta c = p.getData(Registro.CUENTA);
        PacketDistributor.sendToPlayer(p, new Saldo(c.cobre(), c.plata(), c.oro()));
    }
}
