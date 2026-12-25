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

/**
 * Lo del servidor: aviso "Entrando a la aldea" al cruzar el borde (zonas de aldeas.json que escribe el pincel),
 * /pagar entre cuentas del banco, saldo al entrar y el registro del banco (engrasamelaland/banco.log).
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Servidor {
    private Servidor() {}

    // ----------------------------------------------------------------------------------------- aldeas
    private record Aldea(String nombre, String dim, int x, int z, int radio) {}

    private static List<Aldea> aldeas = List.of();
    private static long leidoEn = 0, modificado = -1;
    private static final Map<UUID, Integer> dentro = new HashMap<>();

    static Path carpeta(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("engrasamelaland");
    }

    private static void leerAldeas(MinecraftServer s) {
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
                    lista.add(new Aldea(o.has("nombre") ? o.get("nombre").getAsString() : "la aldea",
                            o.has("dimension") ? o.get("dimension").getAsString() : "minecraft:overworld",
                            o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("radio").getAsInt()));
                }
            }
            aldeas = lista;
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger(EngrasaCoins.MODID).warn("No se pudo leer aldeas.json", ex);
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer();
        if (s.getTickCount() % 10 != 0) return;
        if (s.getTickCount() - leidoEn >= 200) { leidoEn = s.getTickCount(); leerAldeas(s); }
        if (aldeas.isEmpty()) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            String dim = p.level().dimension().location().toString();
            int cual = -1;
            for (int i = 0; i < aldeas.size(); i++) {
                Aldea a = aldeas.get(i);
                if (!a.dim.equals(dim)) continue;
                double dx = p.getX() - a.x, dz = p.getZ() - a.z;
                if (dx * dx + dz * dz <= (double) a.radio * a.radio) { cual = i; break; }
            }
            Integer antes = dentro.get(p.getUUID());
            if (cual >= 0 && (antes == null || antes != cual)) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
                p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Engrasamelaland").withStyle(ChatFormatting.GRAY)));
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Entrando a " + aldeas.get(cual).nombre).withStyle(ChatFormatting.WHITE)));
            } else if (cual < 0 && antes != null) {
                p.displayClientMessage(Component.literal("Saliendo de " + aldeas.get(Math.min(antes, aldeas.size() - 1)).nombre).withStyle(ChatFormatting.GRAY), true);
            }
            if (cual >= 0) dentro.put(p.getUUID(), cual); else dentro.remove(p.getUUID());
        }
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
        if (e.getEntity() instanceof ServerPlayer p) Red.saldo(p);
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
