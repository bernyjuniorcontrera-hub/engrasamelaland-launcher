package com.bejota.engrasacoins;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Lo del servidor: aviso "Entrando a la aldea" al cruzar el borde (zonas de aldeas.json que escribe el pincel),
 * /pagar entre cuentas del banco, saldo al entrar y el registro del banco (engrasamelaland/banco.log).
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Servidor {
    private Servidor() {}

    // ----------------------------------------------------------------------------------------- aldeas
    private record Aldea(String nombre, String dim, int x, int z, int radio, int[] fuente) {}

    private static List<Aldea> aldeas = List.of();
    private static long leidoEn = 0, modificado = -1;
    private static final Map<UUID, Integer> dentro = new HashMap<>();

    static Path carpeta(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("engrasamelaland");
    }

    static void leerAldeas(MinecraftServer s) {
        Path f = carpeta(s).resolve("aldeas.json");
        try {
            if (!Files.exists(f)) { aldeas = List.of(); return; }
            long m = Files.getLastModifiedTime(f).toMillis();
            if (m == modificado) return;
            modificado = m;
            List<Aldea> lista = new ArrayList<>();
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                JsonArray arr = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("aldeas");
                for (JsonElement el : arr) {
                    JsonObject o = el.getAsJsonObject();
                    lista.add(new Aldea(o.has("nombre") && !o.get("nombre").getAsString().equals("la aldea") ? o.get("nombre").getAsString() : "Villa Engrasa",
                            o.has("dimension") ? o.get("dimension").getAsString() : "minecraft:overworld",
                            o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("radio").getAsInt(),
                            o.has("fuente") ? new int[]{o.getAsJsonArray("fuente").get(0).getAsInt(), o.getAsJsonArray("fuente").get(1).getAsInt(), o.getAsJsonArray("fuente").get(2).getAsInt()} : null));
                }
            }
            aldeas = lista;
            PacketDistributor.sendToAllPlayers(paqueteMarcas());
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger(EngrasaCoins.MODID).warn("No se pudo leer aldeas.json", ex);
        }
    }

    /** ¿Está esta posición dentro de alguna aldea (círculo de aldeas.json)? */
    static boolean enAldea(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        String dim = level.dimension().location().toString();
        for (Aldea a : aldeas) {
            if (!a.dim().equals(dim)) continue;
            long dx = pos.getX() - a.x(), dz = pos.getZ() - a.z();
            if (dx * dx + dz * dz <= (long) a.radio() * a.radio()) return true;
        }
        return false;
    }

    // (el aviso en pantalla al entrar a la aldea se quitó)

    /** Waypoints dorados "Villa Engrasa" en la punta de la fuente de cada pueblo. */
    static Red.MarcasAldea paqueteMarcas() {
        List<Red.MarcaAldea> l = new ArrayList<>();
        for (Aldea a : aldeas) if (a.fuente() != null) l.add(new Red.MarcaAldea(a.nombre(), a.dim(), a.fuente()[0], a.fuente()[1], a.fuente()[2]));
        return new Red.MarcasAldea(l);
    }

    private static int cuentaTicks;

    @SubscribeEvent
    public static void tickAldeas(ServerTickEvent.Post e) {
        if (++cuentaTicks % 100 == 0) leerAldeas(e.getServer()); // relee aldeas.json si cambió
    }

    // ----------------------------------------------------------------------------------------- banco
    /** Una línea en engrasamelaland/banco.log por cada movimiento (por si alguien reclama). */
    static void registro(MinecraftServer s, String linea) {
        try {
            Path dir = carpeta(s);
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("banco.log"), LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "  " + linea + "\n",
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }

    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Red.saldo(p);
            leerAldeas(p.getServer());
            PacketDistributor.sendToPlayer(p, paqueteMarcas());
        }
    }

    private static final String[] NOMBRES = {"cobre", "plata", "oro"};

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        // /pagar <jugador> <cantidad> <cobre|plata|oro>: de tu cuenta del banco a la suya
        e.getDispatcher().register(Commands.literal("pagar")
                .then(Commands.argument("jugador", EntityArgument.player())
                        .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, 1_000_000))
                                .then(Commands.argument("moneda", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(NOMBRES, b))
                                        .executes(ctx -> {
                                            ServerPlayer de = ctx.getSource().getPlayerOrException();
                                            ServerPlayer a = EntityArgument.getPlayer(ctx, "jugador");
                                            int n = IntegerArgumentType.getInteger(ctx, "cantidad");
                                            String m = StringArgumentType.getString(ctx, "moneda").toLowerCase();
                                            int t = m.startsWith("co") ? 0 : m.startsWith("pl") ? 1 : m.startsWith("or") ? 2 : -1;
                                            if (t < 0) { de.sendSystemMessage(Component.literal("Moneda: cobre, plata u oro.").withStyle(ChatFormatting.GRAY)); return 0; }
                                            if (a == de) { de.sendSystemMessage(Component.literal("No puedes pagarte a ti mismo.").withStyle(ChatFormatting.GRAY)); return 0; }
                                            Cuenta cd = de.getData(Registro.CUENTA);
                                            if (cd.de(t) < n) {
                                                de.sendSystemMessage(Component.literal("No tienes " + n + " de " + NOMBRES[t] + " en el banco (tienes " + cd.de(t) + ").").withStyle(ChatFormatting.GRAY));
                                                return 0;
                                            }
                                            de.setData(Registro.CUENTA, cd.con(t, cd.de(t) - n));
                                            Cuenta ca = a.getData(Registro.CUENTA);
                                            a.setData(Registro.CUENTA, ca.con(t, (int) Math.min(Integer.MAX_VALUE >> 1, (long) ca.de(t) + n)));
                                            Red.saldo(de);
                                            Red.saldo(a);
                                            Sonidos.tocar(de, 0.6f);
                                            Sonidos.tocar(a, 0.8f);
                                            de.sendSystemMessage(Component.literal("Pagaste " + n + " de " + NOMBRES[t] + " a " + a.getScoreboardName() + "."));
                                            a.sendSystemMessage(Component.literal(de.getScoreboardName() + " te pagó " + n + " de " + NOMBRES[t] + " (está en tu cuenta del banco)."));
                                            registro(de.getServer(), "PAGO " + de.getScoreboardName() + " -> " + a.getScoreboardName() + ": " + n + " " + NOMBRES[t]);
                                            return 1;
                                        })))));
        // /saldo: ver tu cuenta en el chat
        e.getDispatcher().register(Commands.literal("saldo").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            Cuenta c = p.getData(Registro.CUENTA);
            p.sendSystemMessage(Component.literal("Banco: " + c.oro() + " oro, " + c.plata() + " plata, " + c.cobre() + " cobre (total " + c.valor() + " en cobre)."));
            return 1;
        }));
    }
}
