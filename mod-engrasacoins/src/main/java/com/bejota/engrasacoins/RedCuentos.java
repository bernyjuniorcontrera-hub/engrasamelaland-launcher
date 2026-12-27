package com.bejota.engrasacoins;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Mensajes de la hoguera de los cuentos. */
public final class RedCuentos {
    private RedCuentos() {}

    /** Del cliente: "empieza el cuento" (true) o "despiértame" (false). */
    public record Accion(boolean empezar) implements CustomPacketPayload {
        public static final Type<Accion> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_accion"));
        public static final StreamCodec<FriendlyByteBuf, Accion> CODEC = CustomPacketPayload.codec((m, b) -> b.writeBoolean(m.empezar), b -> new Accion(b.readBoolean()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Accion a, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer p)) return;
                if (a.empezar) Cuentos.empezar(p); else Cuentos.despertar(p);
            });
        }
    }

    /** Al cliente: la pantalla se funde a negro (entra, se queda, sale, en ticks) con un texto en medio. */
    public record Fundido(int entra, int negro, int sale, String texto) implements CustomPacketPayload {
        public static final Type<Fundido> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_fundido"));
        public static final StreamCodec<FriendlyByteBuf, Fundido> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeVarInt(m.entra); b.writeVarInt(m.negro); b.writeVarInt(m.sale); b.writeUtf(m.texto); },
                b -> new Fundido(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Fundido f, IPayloadContext ctx) {
            ctx.enqueueWork(() -> ClienteCuentos.fundido(f.entra, f.negro, f.sale, f.texto));
        }
    }

    static void registrar(PayloadRegistrar r) {
        r.playToServer(Accion.TYPE, Accion.CODEC, Accion::recibir);
        r.playToClient(Fundido.TYPE, Fundido.CODEC, Fundido::recibir);
    }
}
