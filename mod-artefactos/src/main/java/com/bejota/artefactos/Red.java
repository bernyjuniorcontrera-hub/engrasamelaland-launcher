package com.bejota.artefactos;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Mensajes entre el cliente (teclas, movimiento) y el servidor (daño, partículas). */
public final class Red {
    private Red() {}

    public static void registrar(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToServer(Salto.TYPE, Salto.CODEC, Salto::recibir);
        r.playToServer(Planeo.TYPE, Planeo.CODEC, Planeo::recibir);
        r.playToClient(Planea.TYPE, Planea.CODEC, Planea::recibir);
        r.playToServer(Embestida.TYPE, Embestida.CODEC, Embestida::recibir);
        r.playToServer(Puno.TYPE, Puno.CODEC, Puno::recibir);
        r.playToClient(Anillo.TYPE, Anillo.CODEC, Anillo::recibir);
        r.playToClient(Combo.TYPE, Combo.CODEC, Combo::recibir);
        r.playToClient(Efecto.TYPE, Efecto.CODEC, Efecto::recibir);
    }

    /** Del cliente: salió disparado con las botas (carga en ticks). */
    public record Salto(int carga) implements CustomPacketPayload {
        public static final Type<Salto> TYPE = new Type<>(Artefactos.id("salto"));
        public static final StreamCodec<FriendlyByteBuf, Salto> CODEC = CustomPacketPayload.codec((m, b) -> b.writeVarInt(m.carga), b -> new Salto(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Salto s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> { if (ctx.player() instanceof ServerPlayer p) Servidor.salto(p, s.carga); });
        }
    }

    /** Del cliente: empieza (true) o deja (false) de planear con la capa. */
    public record Planeo(boolean si) implements CustomPacketPayload {
        public static final Type<Planeo> TYPE = new Type<>(Artefactos.id("planeo"));
        public static final StreamCodec<FriendlyByteBuf, Planeo> CODEC = CustomPacketPayload.codec((m, b) -> b.writeBoolean(m.si), b -> new Planeo(b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Planeo s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> { if (ctx.player() instanceof ServerPlayer p) Servidor.planeo(p, s.si); });
        }
    }

    /** Del servidor: otro jugador abrió o cerró la túnica para planear (para dibujarlo planeando). */
    public record Planea(int id, boolean si) implements CustomPacketPayload {
        public static final Type<Planea> TYPE = new Type<>(Artefactos.id("planea"));
        public static final StreamCodec<FriendlyByteBuf, Planea> CODEC = CustomPacketPayload.codec((m, b) -> { b.writeVarInt(m.id); b.writeBoolean(m.si); }, b -> new Planea(b.readVarInt(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Planea s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> ClienteArte.otroPlanea(s.id, s.si));
        }
    }

    /** Del cliente: subió el escudo de brasas corriendo (embestida). */
    public record Embestida(int nada) implements CustomPacketPayload {
        public static final Type<Embestida> TYPE = new Type<>(Artefactos.id("embestida"));
        public static final StreamCodec<FriendlyByteBuf, Embestida> CODEC = CustomPacketPayload.codec((m, b) -> b.writeVarInt(0), b -> new Embestida(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Embestida s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> { if (ctx.player() instanceof ServerPlayer p) Servidor.embestida(p); });
        }
    }

    /** Al cliente: cuántos golpes lleva el combo del guantelete y si estalló. */
    public record Combo(int n, boolean estallo) implements CustomPacketPayload {
        public static final Type<Combo> TYPE = new Type<>(Artefactos.id("combo"));
        public static final StreamCodec<FriendlyByteBuf, Combo> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeVarInt(m.n); b.writeBoolean(m.estallo); }, b -> new Combo(b.readVarInt(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Combo c, IPayloadContext ctx) {
            ctx.enqueueWork(() -> ClienteArte.combo(c.n, c.estallo));
        }
    }

    /** Al cliente: efecto en pantalla (1 = onda de las botas, 2 = anillo del escudo, 3 = estallido del guantelete). */
    public record Efecto(int tipo) implements CustomPacketPayload {
        public static final Type<Efecto> TYPE = new Type<>(Artefactos.id("efecto"));
        public static final StreamCodec<FriendlyByteBuf, Efecto> CODEC = CustomPacketPayload.codec((m, b) -> b.writeVarInt(m.tipo), b -> new Efecto(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Efecto e, IPayloadContext ctx) {
            ctx.enqueueWork(() -> ClienteArte.efecto(e.tipo));
        }
    }

    /** Del cliente: soltó el puñetazo cargado del guantelete. */
    public record Puno(int carga) implements CustomPacketPayload {
        public static final Type<Puno> TYPE = new Type<>(Artefactos.id("puno"));
        public static final StreamCodec<FriendlyByteBuf, Puno> CODEC = CustomPacketPayload.codec((m, b) -> b.writeVarInt(m.carga), b -> new Puno(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Puno s, IPayloadContext ctx) {
            ctx.enqueueWork(() -> { if (ctx.player() instanceof ServerPlayer p) Servidor.puno(p, s.carga); });
        }
    }

    /** Al cliente: aros de luz en el suelo donde cayó alguien con las botas. */
    public record Anillo(double x, double y, double z, float f) implements CustomPacketPayload {
        public static final Type<Anillo> TYPE = new Type<>(Artefactos.id("anillo"));
        public static final StreamCodec<FriendlyByteBuf, Anillo> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeFloat(m.f); }, b -> new Anillo(b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
        static void recibir(Anillo a, IPayloadContext ctx) {
            ctx.enqueueWork(() -> AnillosSuelo.empezar(a.x, a.y, a.z, a.f));
        }
    }
}
