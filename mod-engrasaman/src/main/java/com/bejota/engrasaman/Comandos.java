package com.bejota.engrasaman;

import java.util.Collection;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * /engrasaman ponerme | quitarme          (cualquiera, para sí mismo)
 * /engrasaman poner | quitar <jugadores>  (admins)
 */
@EventBusSubscriber(modid = Engrasaman.MODID)
public final class Comandos {
    private Comandos() {}

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("engrasaman")
                .then(Commands.literal("ponerme").executes(c -> cambiar(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), true)))
                .then(Commands.literal("quitarme").executes(c -> cambiar(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), false)))
                .then(Commands.literal("poner").requires(s -> s.hasPermission(2)).then(Commands.argument("jugadores", EntityArgument.players())
                        .executes(c -> cambiar(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), true))))
                .then(Commands.literal("quitar").requires(s -> s.hasPermission(2)).then(Commands.argument("jugadores", EntityArgument.players())
                        .executes(c -> cambiar(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), false)))));
    }

    static int cambiar(CommandSourceStack src, Collection<ServerPlayer> jugadores, boolean poner) {
        for (ServerPlayer p : jugadores) {
            p.setData(Engrasaman.PUESTO.get(), poner);
            p.refreshDimensions();
            Red.avisarTodos(p);
            p.sendSystemMessage(Component.literal(poner ? "Ahora eres Engrasaman. Quítatelo con /engrasaman quitarme." : "Ya no eres Engrasaman.")
                    .withStyle(ChatFormatting.GREEN));
        }
        return jugadores.size();
    }

    @SubscribeEvent
    public static void entra(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Red.avisarA(p);
        p.refreshDimensions();
        if (p.getData(Engrasaman.PUESTO.get())) Red.avisarTodos(p);
    }

    @SubscribeEvent
    public static void reaparece(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.getData(Engrasaman.PUESTO.get())) Red.avisarTodos(p);
    }
}
