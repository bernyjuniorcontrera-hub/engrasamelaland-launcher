package com.bejota.engrasacoins;

import java.util.Collection;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Etiquetas de rango delante del nombre (encima de la cabeza, en Tab y en el chat):
 * MIEMBRO (amarilla) se le pone sola a todo el que entra; ADMIN (roja) se da con /rango admin <jugador>.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Rangos {
    private Rangos() {}

    private static final ResourceLocation FUENTE = ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "etiquetas");

    public enum Rango {
        MIEMBRO("miembro", "\ue001", ChatFormatting.WHITE),
        ADMIN("admin", "\ue002", ChatFormatting.WHITE),
        CREADOR("creador", "\ue003", ChatFormatting.WHITE);

        final String equipo, letra;
        final ChatFormatting color;

        Rango(String equipo, String letra, ChatFormatting color) {
            this.equipo = equipo;
            this.letra = letra;
            this.color = color;
        }
    }

    /** El equipo del rango, creado o puesto al día (etiqueta y color). */
    private static PlayerTeam equipo(MinecraftServer server, Rango r) {
        Scoreboard sb = server.getScoreboard();
        PlayerTeam t = sb.getPlayerTeam(r.equipo);
        if (t == null) t = sb.addPlayerTeam(r.equipo);
        MutableComponent prefijo = Component.literal(r.letra).withStyle(s -> s.withFont(FUENTE).withColor(ChatFormatting.WHITE));
        t.setPlayerPrefix(prefijo.append(Component.literal(" ").withStyle(s -> s.withFont(net.minecraft.network.chat.Style.DEFAULT_FONT))));
        t.setColor(r.color);
        return t;
    }

    private static void poner(ServerPlayer p, Rango r) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        server.getScoreboard().addPlayerToTeam(p.getScoreboardName(), equipo(server, r));
    }

    /** Todo el que entra sin rango queda como miembro (a los admins no se les toca). */
    @SubscribeEvent
    public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.getServer() == null) return;
        PlayerTeam actual = p.getServer().getScoreboard().getPlayersTeam(p.getScoreboardName());
        for (Rango r : Rango.values()) equipo(p.getServer(), r); // deja las etiquetas al día
        if (actual == null) poner(p, Rango.MIEMBRO);
    }

    /** /rango admin <jugador> · /rango miembro <jugador> (solo operadores; Tab completa los nombres). */
    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        var raiz = Commands.literal("rango").requires(s -> s.hasPermission(2));
        for (Rango r : Rango.values()) {
            raiz.then(Commands.literal(r.equipo).then(Commands.argument("jugadores", EntityArgument.players()).executes(ctx -> {
                Collection<ServerPlayer> js = EntityArgument.getPlayers(ctx, "jugadores");
                for (ServerPlayer p : js) {
                    poner(p, r);
                    p.sendSystemMessage(Component.literal("Ahora eres ").append(Component.literal(r.letra).withStyle(s -> s.withFont(FUENTE))));
                }
                ctx.getSource().sendSuccess(() -> Component.literal(js.size() == 1 ? js.iterator().next().getScoreboardName() + " ahora es " + r.equipo : js.size() + " jugadores ahora son " + r.equipo), true);
                return js.size();
            })));
        }
        d.register(raiz);
    }
}
