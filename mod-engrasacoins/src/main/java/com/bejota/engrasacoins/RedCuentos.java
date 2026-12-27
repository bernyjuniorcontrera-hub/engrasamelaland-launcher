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

    /** Al cliente: la cámara orbita alrededor de la hoguera durante 'ticks' (como el modo construcción del pincel). */
    public record Camara(net.minecraft.core.BlockPos fuego, int ticks) implements CustomPacketPayload {
        public static final Type<Camara> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_camara"));
        public static final StreamCodec<FriendlyByteBuf, Camara> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeBlockPos(m.fuego); b.writeVarInt(m.ticks); }, b -> new Camara(b.readBlockPos(), b.readVarInt()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Camara c, IPayloadContext ctx) {
            ctx.enqueueWork(() -> ClienteCuentos.camaraRitual(c.fuego, c.ticks));
        }
    }

    /** Al cliente: una frase en pantalla, letra a letra con bip (espera y duración en ticks). */
    public record Texto(String texto, int espera, int dura) implements CustomPacketPayload {
        public static final Type<Texto> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_texto"));
        public static final StreamCodec<FriendlyByteBuf, Texto> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUtf(m.texto); b.writeVarInt(m.espera); b.writeVarInt(m.dura); }, b -> new Texto(b.readUtf(), b.readVarInt(), b.readVarInt()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Texto m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> ClienteCuentos.texto(m.texto, m.espera, m.dura));
        }
    }

    static void registrar(PayloadRegistrar r) {
        r.playToClient(Texto.TYPE, Texto.CODEC, Texto::recibir);
        r.playToClient(Camara.TYPE, Camara.CODEC, Camara::recibir);
        r.playToServer(Accion.TYPE, Accion.CODEC, Accion::recibir);
        r.playToClient(Fundido.TYPE, Fundido.CODEC, Fundido::recibir);
    }
}
