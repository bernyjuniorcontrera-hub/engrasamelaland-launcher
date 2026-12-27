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

    /** Qué sonido de oro eligió el admin (para que el cliente lo toque al recibir monedas). */
    public record SonidoMoneda(int indice) implements CustomPacketPayload {
        public static final Type<SonidoMoneda> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "sonido_moneda"));
        public static final StreamCodec<FriendlyByteBuf, SonidoMoneda> CODEC = CustomPacketPayload.codec((m, b) -> b.writeVarInt(m.indice), b -> new SonidoMoneda(b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(SonidoMoneda m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> HudMonedas.sonido = m.indice);
        }
    }

    public record MarcaAldea(String nombre, String dim, int x, int y, int z) {}

    /** Waypoints de las aldeas (dorados), del servidor a todos. */
    public record MarcasAldea(java.util.List<MarcaAldea> marcas) implements CustomPacketPayload {
        public static final Type<MarcasAldea> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "marcas_aldea"));
        public static final StreamCodec<FriendlyByteBuf, MarcasAldea> CODEC = CustomPacketPayload.codec((m, b) -> {
            b.writeVarInt(m.marcas.size());
            for (MarcaAldea a : m.marcas) { b.writeUtf(a.nombre()); b.writeUtf(a.dim()); b.writeInt(a.x()); b.writeInt(a.y()); b.writeInt(a.z()); }
        }, b -> {
            int n = b.readVarInt();
            java.util.List<MarcaAldea> l = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new MarcaAldea(b.readUtf(), b.readUtf(), b.readInt(), b.readInt(), b.readInt()));
            return new MarcasAldea(l);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(MarcasAldea m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> Marcas.aldeas = m.marcas);
        }
    }

    static void registrar(RegisterPayloadHandlersEvent e) {
        // opcional: un cliente sin esta versión del mod puede seguir entrando
        var r = e.registrar("3").optional();
        r.playToClient(Saldo.TYPE, Saldo.CODEC, Saldo::recibir);
        r.playToClient(SonidoMoneda.TYPE, SonidoMoneda.CODEC, SonidoMoneda::recibir);
        r.playToClient(MarcasAldea.TYPE, MarcasAldea.CODEC, MarcasAldea::recibir);
        RedCuentos.registrar(r);
    }

    /** Manda al jugador su saldo actual. */
    public static void saldo(ServerPlayer p) {
        Cuenta c = p.getData(Registro.CUENTA);
        PacketDistributor.sendToPlayer(p, new Saldo(c.cobre(), c.plata(), c.oro()));
    }
}
