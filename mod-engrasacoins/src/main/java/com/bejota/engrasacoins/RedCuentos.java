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

    /** Al cliente: estos jugadores (por id) hacen la pose del cuento durante 'ticks'. Vacío = se acaba. */
    public record Pose(java.util.List<Integer> ids, int ticks) implements CustomPacketPayload {
        public static final Type<Pose> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_pose"));
        public static final StreamCodec<FriendlyByteBuf, Pose> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeVarInt(m.ids.size()); for (int i : m.ids) b.writeVarInt(i); b.writeVarInt(m.ticks); },
                b -> { int n = b.readVarInt(); java.util.List<Integer> l = new java.util.ArrayList<>(); for (int i = 0; i < n; i++) l.add(b.readVarInt()); return new Pose(l, b.readVarInt()); });

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Pose p, IPayloadContext ctx) {
            ctx.enqueueWork(() -> PoseCuentos.empezar(p.ids, p.ticks));
        }
    }

    /** Al cliente: el cuento en cartelera ("" = ninguno) y hasta cuándo, para el aviso del HUD. */
    public record Cartel(String id, String acaba) implements CustomPacketPayload {
        public static final Type<Cartel> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_cartel"));
        public static final StreamCodec<FriendlyByteBuf, Cartel> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUtf(m.id); b.writeUtf(m.acaba); }, b -> new Cartel(b.readUtf(), b.readUtf()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Cartel c, IPayloadContext ctx) {
            ctx.enqueueWork(() -> { HudEngrasa.cartel = CatalogoCuentos.porId(c.id); HudEngrasa.acaba = c.acaba; HudEngrasa.mostrarUnRato(); });
        }
    }

    /** Entras (o reapareces) en un cuento: su niebla y sus motas. entrada: la niebla se va cerrando al llegar. */
    public record EnCuento(String id, boolean entrada) implements CustomPacketPayload {
        public static final Type<EnCuento> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "en_cuento"));
        public static final StreamCodec<FriendlyByteBuf, EnCuento> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUtf(m.id); b.writeBoolean(m.entrada); },
                b -> new EnCuento(b.readUtf(), b.readBoolean()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(EnCuento m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> NieblaCuento.entrar(m.id, m.entrada));
        }
    }

    /** Anillos de luz en el suelo alrededor de una hoguera, del color del cuento. */
    public record AnillosLuz(net.minecraft.core.BlockPos centro, String cuento, int ticks, boolean onda) implements CustomPacketPayload {
        public static final Type<AnillosLuz> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "anillos_luz"));
        public static final StreamCodec<FriendlyByteBuf, AnillosLuz> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeBlockPos(m.centro); b.writeUtf(m.cuento); b.writeVarInt(m.ticks); b.writeBoolean(m.onda); },
                b -> new AnillosLuz(b.readBlockPos(), b.readUtf(), b.readVarInt(), b.readBoolean()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(AnillosLuz m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> Anillos.empezar(m.centro, m.cuento, m.ticks, m.onda));
        }
    }

    /** Una línea de subtítulo del cuento (encima de la barra). */
    public record Subtitulo(String texto, int color, boolean cursiva, int ticks, boolean encolar) implements CustomPacketPayload {
        public static final Type<Subtitulo> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "subtitulo"));
        public static final StreamCodec<FriendlyByteBuf, Subtitulo> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUtf(m.texto); b.writeInt(m.color); b.writeBoolean(m.cursiva); b.writeVarInt(m.ticks); b.writeBoolean(m.encolar); },
                b -> new Subtitulo(b.readUtf(), b.readInt(), b.readBoolean(), b.readVarInt(), b.readBoolean()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Subtitulo m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> Subtitulos.decir(m.texto, m.color, m.cursiva, m.ticks, m.encolar));
        }
    }

    /** El silbato del grupo: dónde silbó alguien. */
    public record Llamada(String quien, double x, double y, double z, int ticks) implements CustomPacketPayload {
        public static final Type<Llamada> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "llamada"));
        public static final StreamCodec<FriendlyByteBuf, Llamada> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUtf(m.quien); b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeVarInt(m.ticks); },
                b -> new Llamada(b.readUtf(), b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Llamada m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> Llamadas.nueva(m.quien, m.x, m.y, m.z, m.ticks));
        }
    }

    /** El nombre del cuento como nombre de zona (centrado, con líneas a los lados). */
    public record Zona(String titulo, String linea, int color) implements CustomPacketPayload {
        public static final Type<Zona> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "titulo_zona"));
        public static final StreamCodec<FriendlyByteBuf, Zona> CODEC = CustomPacketPayload.codec(
                (m, b) -> { b.writeUtf(m.titulo); b.writeUtf(m.linea); b.writeInt(m.color); },
                b -> new Zona(b.readUtf(), b.readUtf(), b.readInt()));

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        static void recibir(Zona m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> TituloZona.mostrar(m.titulo, m.linea, m.color));
        }
    }

    static void registrar(PayloadRegistrar r) {
        r.playToClient(Zona.TYPE, Zona.CODEC, Zona::recibir);
        r.playToClient(Llamada.TYPE, Llamada.CODEC, Llamada::recibir);
        r.playToClient(Subtitulo.TYPE, Subtitulo.CODEC, Subtitulo::recibir);
        r.playToClient(AnillosLuz.TYPE, AnillosLuz.CODEC, AnillosLuz::recibir);
        r.playToClient(EnCuento.TYPE, EnCuento.CODEC, EnCuento::recibir);
        r.playToClient(Cartel.TYPE, Cartel.CODEC, Cartel::recibir);
        r.playToClient(Pose.TYPE, Pose.CODEC, Pose::recibir);
        r.playToClient(Camara.TYPE, Camara.CODEC, Camara::recibir);
        r.playToServer(Accion.TYPE, Accion.CODEC, Accion::recibir);
        r.playToClient(Fundido.TYPE, Fundido.CODEC, Fundido::recibir);
    }
}
