package com.bejota.pincel;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Mensajes entre el cliente (vista previa) y el servidor (construcción). */
public final class Paquetes {
    private Paquetes() {}

    private static ResourceLocation id(String n) {
        return ResourceLocation.fromNamespaceAndPath(PincelMedieval.MODID, n);
    }

    public static void registrar(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("9");
        r.playToServer(PintarCasilla.TYPE, PintarCasilla.CODEC, PintarCasilla::recibir);
        r.playToServer(AccionCasa.TYPE, AccionCasa.CODEC, AccionCasa::recibir);
        r.playToServer(Limpiar.TYPE, Limpiar.CODEC, Limpiar::recibir);
        r.playToServer(ConstruirCamino.TYPE, ConstruirCamino.CODEC, ConstruirCamino::recibir);
        r.playToServer(PonerPieza.TYPE, PonerPieza.CODEC, PonerPieza::recibir);
        r.playToServer(ConstruirTrazado.TYPE, ConstruirTrazado.CODEC, ConstruirTrazado::recibir);
        r.playToServer(CrearAldea.TYPE, CrearAldea.CODEC, CrearAldea::recibir);
        r.playToServer(PegarCasa.TYPE, PegarCasa.CODEC, PegarCasa::recibir);
        r.playToServer(Zona.TYPE, Zona.CODEC, Zona::recibir);
        r.playToClient(Casas.TYPE, Casas.CODEC, Casas::recibir);
        r.playToClient(CargaPueblo.TYPE, CargaPueblo.CODEC, CargaPueblo::recibir);
    }

    /** Pintar una casilla con la herramienta elegida (edificio, porche o marquesina). */
    public record PintarCasilla(int mx, int mz, int tipo, int base, int puerta, int tejado, long semilla, int edificio) implements CustomPacketPayload {
        public static final Type<PintarCasilla> TYPE = new Type<>(id("pintar_casilla"));
        public static final StreamCodec<FriendlyByteBuf, PintarCasilla> CODEC = CustomPacketPayload.codec(PintarCasilla::escribir, PintarCasilla::new);

        PintarCasilla(FriendlyByteBuf b) {
            this(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readLong(), b.readVarInt());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(mx); b.writeVarInt(mz); b.writeVarInt(tipo); b.writeVarInt(base); b.writeVarInt(puerta); b.writeVarInt(tejado); b.writeLong(semilla); b.writeVarInt(edificio);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(PintarCasilla m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Obras.pintar(sl, p, m.mx, m.mz, m.tipo, m.base, m.puerta, m.tejado, m.semilla, m.edificio);
            });
        }
    }

    /** Acciones sobre casas ya hechas, y deshacer. */
    public record AccionCasa(int tipo, int a, int b, long c) implements CustomPacketPayload {
        /** BORRAR: a, b = casilla. TEJADO: a = casa, b = tejado. PUERTA: a = casa. */
        public static final int BORRAR = 1, TEJADO = 2, DESHACER = 3, PUERTA = 4, BORRAR_CAMINO = 5, NOCLIP = 6, REHACER = 7;
        public static final Type<AccionCasa> TYPE = new Type<>(id("accion_casa"));
        public static final StreamCodec<FriendlyByteBuf, AccionCasa> CODEC = CustomPacketPayload.codec(AccionCasa::escribir, AccionCasa::new);

        AccionCasa(FriendlyByteBuf b) {
            this(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readLong());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(tipo); b.writeVarInt(this.a); b.writeVarInt(this.b); b.writeLong(this.c);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(AccionCasa m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl)) return;
                switch (m.tipo) {
                    case BORRAR -> Obras.borrar(sl, p, m.a, m.b);
                    case TEJADO -> Obras.cambiarTejado(sl, p, m.a, m.b, m.c);
                    case DESHACER -> Obras.deshacer(sl, p);
                    case REHACER -> Obras.rehacer(sl, p);
                    case PUERTA -> Obras.girarPuerta(sl, p, m.a);
                    case BORRAR_CAMINO -> Obras.borrarCamino(sl, p, m.a);
                    case NOCLIP -> {
                        boolean on = m.a == 1 && (p.isCreative() || p.hasPermissions(2));
                        Noclip.poner(p.getUUID(), on);
                        if (on && p.getAbilities().mayfly) { p.getAbilities().flying = true; p.onUpdateAbilities(); }
                        Bloques.aviso(p, on ? "Noclip activado: atraviesas los bloques (N para quitarlo)" : "Noclip desactivado", net.minecraft.ChatFormatting.GOLD);
                    }
                    default -> { }
                }
            });
        }
    }

    /** Quitar maleza y árboles en un círculo. */
    public record Limpiar(BlockPos centro, int radio) implements CustomPacketPayload {
        public static final Type<Limpiar> TYPE = new Type<>(id("limpiar"));
        public static final StreamCodec<FriendlyByteBuf, Limpiar> CODEC = CustomPacketPayload.codec(Limpiar::escribir, Limpiar::new);

        Limpiar(FriendlyByteBuf b) {
            this(b.readBlockPos(), b.readVarInt());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeBlockPos(centro);
            b.writeVarInt(radio);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(Limpiar m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Obras.limpiar(sl, p, m.centro, m.radio);
            });
        }
    }

    /** Construir un camino por los puntos marcados en el cliente. */
    public record ConstruirCamino(List<BlockPos> puntos, int estilo, long semilla) implements CustomPacketPayload {
        public static final Type<ConstruirCamino> TYPE = new Type<>(id("construir_camino"));
        public static final StreamCodec<FriendlyByteBuf, ConstruirCamino> CODEC = CustomPacketPayload.codec(ConstruirCamino::escribir, ConstruirCamino::new);

        ConstruirCamino(FriendlyByteBuf b) {
            this(leer(b), b.readVarInt(), b.readLong());
        }

        static List<BlockPos> leer(FriendlyByteBuf b) {
            int n = Math.min(b.readVarInt(), 64);
            List<BlockPos> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(b.readBlockPos());
            return l;
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(puntos.size());
            for (BlockPos p : puntos) b.writeBlockPos(p);
            b.writeVarInt(estilo);
            b.writeLong(semilla);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(ConstruirCamino m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Caminos.construir(sl, p, m.puntos, m.estilo, m.semilla);
            });
        }
    }

    /** Poner una pieza de Decorar (pozo, farola, huerto...). */
    public record PonerPieza(BlockPos centro, int pieza, int giro, long semilla) implements CustomPacketPayload {
        public static final Type<PonerPieza> TYPE = new Type<>(id("poner_pieza"));
        public static final StreamCodec<FriendlyByteBuf, PonerPieza> CODEC = CustomPacketPayload.codec(PonerPieza::escribir, PonerPieza::new);

        PonerPieza(FriendlyByteBuf b) {
            this(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readLong());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeBlockPos(centro); b.writeVarInt(pieza); b.writeVarInt(giro); b.writeLong(semilla);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(PonerPieza m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Adornos.pieza(sl, p, m.centro, m.pieza, m.giro, m.semilla);
            });
        }
    }

    /** Muralla, empalizada, cerca o seto por los puntos marcados. */
    public record ConstruirTrazado(List<BlockPos> puntos, int estilo, long semilla) implements CustomPacketPayload {
        public static final Type<ConstruirTrazado> TYPE = new Type<>(id("construir_trazado"));
        public static final StreamCodec<FriendlyByteBuf, ConstruirTrazado> CODEC = CustomPacketPayload.codec(ConstruirTrazado::escribir, ConstruirTrazado::new);

        ConstruirTrazado(FriendlyByteBuf b) {
            this(ConstruirCamino.leer(b), b.readVarInt(), b.readLong());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(puntos.size());
            for (BlockPos p : puntos) b.writeBlockPos(p);
            b.writeVarInt(estilo);
            b.writeLong(semilla);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(ConstruirTrazado m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Adornos.trazado(sl, p, new ArrayList<>(m.puntos), m.estilo, m.semilla);
            });
        }
    }

    /** Crear una aldea entera alrededor de un punto. */
    public record CrearAldea(BlockPos centro, int tamano, int estiloCamino, int tejado, long semilla, int opciones) implements CustomPacketPayload {
        public static final Type<CrearAldea> TYPE = new Type<>(id("crear_aldea"));
        public static final StreamCodec<FriendlyByteBuf, CrearAldea> CODEC = CustomPacketPayload.codec(CrearAldea::escribir, CrearAldea::new);

        CrearAldea(FriendlyByteBuf b) {
            this(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readLong(), b.readVarInt());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeBlockPos(centro); b.writeVarInt(tamano); b.writeVarInt(estiloCamino); b.writeVarInt(tejado); b.writeLong(semilla); b.writeVarInt(opciones);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(CrearAldea m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) ColaPueblo.pedir(sl, p, m.centro, m.semilla);
            });
        }
    }

    /** Empieza o termina la construcción de un pueblo: el cliente muestra el cargador mientras tanto. */
    public record CargaPueblo(boolean activo, String quien) implements CustomPacketPayload {
        public static final Type<CargaPueblo> TYPE = new Type<>(id("carga_pueblo"));
        public static final StreamCodec<FriendlyByteBuf, CargaPueblo> CODEC = CustomPacketPayload.codec(CargaPueblo::escribir, CargaPueblo::new);

        CargaPueblo(FriendlyByteBuf b) {
            this(b.readBoolean(), b.readUtf(64));
        }

        void escribir(FriendlyByteBuf b) {
            b.writeBoolean(activo); b.writeUtf(quien, 64);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(CargaPueblo m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> CargadorPueblo.poner(m.activo, m.quien));
        }
    }

    /** Pegar una casa copiada: casillas relativas, girada. */
    public record PegarCasa(int mx, int mz, int giro, int puerta, long semilla, int tejado, int edificio, Map<Long, int[]> casillas) implements CustomPacketPayload {
        public static final Type<PegarCasa> TYPE = new Type<>(id("pegar_casa"));
        public static final StreamCodec<FriendlyByteBuf, PegarCasa> CODEC = CustomPacketPayload.codec(PegarCasa::escribir, PegarCasa::new);

        PegarCasa(FriendlyByteBuf b) {
            this(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readLong(), b.readVarInt(), b.readVarInt(), leerCasillas(b));
        }

        private static Map<Long, int[]> leerCasillas(FriendlyByteBuf b) {
            int n = Math.min(b.readVarInt(), 64);
            Map<Long, int[]> m = new LinkedHashMap<>();
            for (int i = 0; i < n; i++) m.put(b.readLong(), new int[]{b.readVarInt(), b.readVarInt()});
            return m;
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(mx); b.writeVarInt(mz); b.writeVarInt(giro); b.writeVarInt(puerta); b.writeLong(semilla); b.writeVarInt(tejado); b.writeVarInt(edificio);
            b.writeVarInt(casillas.size());
            for (Map.Entry<Long, int[]> e : casillas.entrySet()) { b.writeLong(e.getKey()); b.writeVarInt(e.getValue()[0]); b.writeVarInt(e.getValue()[1]); }
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(PegarCasa m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Obras.pegar(sl, p, m.mx, m.mz, m.giro, m.puerta, m.semilla, m.tejado, m.edificio, m.casillas);
            });
        }
    }

    /** Pinceles de zona: allanar terreno o plantar bosque. */
    public record Zona(int tipo, BlockPos centro, int radio, long semilla) implements CustomPacketPayload {
        public static final Type<Zona> TYPE = new Type<>(id("zona"));
        public static final StreamCodec<FriendlyByteBuf, Zona> CODEC = CustomPacketPayload.codec(Zona::escribir, Zona::new);

        Zona(FriendlyByteBuf b) {
            this(b.readVarInt(), b.readBlockPos(), b.readVarInt(), b.readLong());
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(tipo); b.writeBlockPos(centro); b.writeVarInt(radio); b.writeLong(semilla);
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(Zona m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl) Zonas.usar(sl, p, m.tipo, m.centro, m.radio, m.semilla);
            });
        }
    }

    /** Una casa vista desde el cliente: su altura de suelo y sus casillas {pisos, tipo}. */
    public record CasaInfo(int base, int puerta, long semilla, int tejado, int edificio, Map<Long, int[]> casillas) {
    }

    /** Las casas del mundo, para dibujar el contorno de la casilla bajo la mira. */
    public record Casas(Map<Integer, CasaInfo> casas, Map<Integer, long[]> caminos) implements CustomPacketPayload {
        public static final Type<Casas> TYPE = new Type<>(id("casas"));
        public static final StreamCodec<FriendlyByteBuf, Casas> CODEC = CustomPacketPayload.codec(Casas::escribir, Casas::new);

        Casas(FriendlyByteBuf b) {
            this(leer(b), leerCaminos(b));
        }

        private static Map<Integer, long[]> leerCaminos(FriendlyByteBuf b) {
            Map<Integer, long[]> m = new LinkedHashMap<>();
            int n = b.readVarInt();
            for (int i = 0; i < n; i++) {
                int id = b.readVarInt();
                m.put(id, b.readLongArray());
            }
            return m;
        }

        private static Map<Integer, CasaInfo> leer(FriendlyByteBuf b) {
            Map<Integer, CasaInfo> m = new LinkedHashMap<>();
            int n = b.readVarInt();
            for (int i = 0; i < n; i++) {
                int id = b.readVarInt(), base = b.readVarInt(), puerta = b.readVarInt();
                long semilla = b.readLong();
                int tejado = b.readVarInt(), edificio = b.readVarInt(), nc = b.readVarInt();
                Map<Long, int[]> cs = new LinkedHashMap<>();
                for (int j = 0; j < nc; j++) cs.put(b.readLong(), new int[]{b.readVarInt(), b.readVarInt()});
                m.put(id, new CasaInfo(base, puerta, semilla, tejado, edificio, cs));
            }
            return m;
        }

        void escribir(FriendlyByteBuf b) {
            b.writeVarInt(casas.size());
            for (Map.Entry<Integer, CasaInfo> e : casas.entrySet()) {
                b.writeVarInt(e.getKey());
                b.writeVarInt(e.getValue().base());
                b.writeVarInt(e.getValue().puerta());
                b.writeLong(e.getValue().semilla());
                b.writeVarInt(e.getValue().tejado());
                b.writeVarInt(e.getValue().edificio());
                b.writeVarInt(e.getValue().casillas().size());
                for (Map.Entry<Long, int[]> c : e.getValue().casillas().entrySet()) {
                    b.writeLong(c.getKey());
                    b.writeVarInt(c.getValue()[0]);
                    b.writeVarInt(c.getValue()[1]);
                }
            }
            b.writeVarInt(caminos.size());
            for (Map.Entry<Integer, long[]> e : caminos.entrySet()) {
                b.writeVarInt(e.getKey());
                b.writeLongArray(e.getValue());
            }
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void recibir(Casas m, IPayloadContext ctx) {
            ctx.enqueueWork(() -> PlanosCliente.poner(m.casas, m.caminos));
        }
    }
}
