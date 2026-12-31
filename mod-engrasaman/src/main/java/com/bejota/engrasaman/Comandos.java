package com.bejota.engrasaman;

import java.util.Collection;

import com.mojang.brigadier.arguments.FloatArgumentType;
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
 * /engrasaman tamano <0.25-3> [jugadores]  tamaño del modelo, del jugador y de la cámara (como /scale de Pehkui)
 * /engrasaman objeto <0.25-3> [jugadores]  tamaño de los objetos en las manos
 * /engrasaman variante pipa|baston [jugadores]
 * /engrasaman forma engrasaman|embarraman [jugadores]   Embarraman: el hermano malvado (mismo modelo en negativo)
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
                        .executes(c -> cambiar(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), false))))
                .then(Commands.literal("tamano").then(Commands.argument("tamano", FloatArgumentType.floatArg(0.25f, 3f))
                        .executes(c -> ajustar(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), Engrasaman.ESCALA.get(), FloatArgumentType.getFloat(c, "tamano"), "Tamaño"))
                        .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2))
                                .executes(c -> ajustar(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), Engrasaman.ESCALA.get(), FloatArgumentType.getFloat(c, "tamano"), "Tamaño")))))
                .then(Commands.literal("objeto").then(Commands.argument("tamano", FloatArgumentType.floatArg(0.25f, 3f))
                        .executes(c -> ajustar(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), Engrasaman.OBJETO.get(), FloatArgumentType.getFloat(c, "tamano"), "Tamaño de los objetos"))
                        .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2))
                                .executes(c -> ajustar(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), Engrasaman.OBJETO.get(), FloatArgumentType.getFloat(c, "tamano"), "Tamaño de los objetos")))))
                .then(Commands.literal("variante")
                        .then(Commands.literal("pipa").executes(c -> variante(java.util.List.of(c.getSource().getPlayerOrException()), 0))
                                .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2)).executes(c -> variante(EntityArgument.getPlayers(c, "jugadores"), 0))))
                        .then(Commands.literal("baston").executes(c -> variante(java.util.List.of(c.getSource().getPlayerOrException()), 1))
                                .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2)).executes(c -> variante(EntityArgument.getPlayers(c, "jugadores"), 1)))))
                .then(Commands.literal("forma")
                        .then(Commands.literal("engrasaman").executes(c -> forma(java.util.List.of(c.getSource().getPlayerOrException()), false))
                                .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2)).executes(c -> forma(EntityArgument.getPlayers(c, "jugadores"), false))))
                        .then(Commands.literal("embarraman").executes(c -> forma(java.util.List.of(c.getSource().getPlayerOrException()), true))
                                .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2)).executes(c -> forma(EntityArgument.getPlayers(c, "jugadores"), true))))));
    }

    static int cambiar(CommandSourceStack src, Collection<ServerPlayer> jugadores, boolean poner) {
        for (ServerPlayer p : jugadores) {
            p.setData(Engrasaman.PUESTO.get(), poner);
            p.refreshDimensions();
            Red.avisarTodos(p);
            String quien = p.getData(Engrasaman.MALO.get()) ? "Embarraman" : "Engrasaman";
            p.sendSystemMessage(Component.literal(poner ? "Ahora eres " + quien + ". Quítatelo con /engrasaman quitarme." : "Ya no eres " + quien + ".")
                    .withStyle(ChatFormatting.GREEN));
        }
        return jugadores.size();
    }

    static int ajustar(CommandSourceStack src, Collection<ServerPlayer> jugadores, net.neoforged.neoforge.attachment.AttachmentType<Float> tipo, float valor, String nombre) {
        for (ServerPlayer p : jugadores) {
            p.setData(tipo, valor);
            p.refreshDimensions();
            Red.avisarTodos(p);
            p.sendSystemMessage(Component.literal(nombre + ": " + valor).withStyle(ChatFormatting.GREEN));
        }
        return jugadores.size();
    }

    static int variante(Collection<ServerPlayer> jugadores, int v) {
        for (ServerPlayer p : jugadores) {
            p.setData(Engrasaman.VARIANTE.get(), v);
            Red.avisarTodos(p);
            p.sendSystemMessage(Component.literal(v == 0 ? "Engrasaman con pipa." : "Engrasaman con bastón.").withStyle(ChatFormatting.GREEN));
        }
        return jugadores.size();
    }

    /** Cambia entre Engrasaman y Embarraman; si no llevaba el modelo puesto, se lo pone. */
    static int forma(Collection<ServerPlayer> jugadores, boolean malo) {
        for (ServerPlayer p : jugadores) {
            p.setData(Engrasaman.MALO.get(), malo);
            p.setData(Engrasaman.PUESTO.get(), true);
            p.refreshDimensions();
            Red.avisarTodos(p);
            p.sendSystemMessage(Component.literal(malo ? "Ahora eres Embarraman." : "Ahora eres Engrasaman.").withStyle(ChatFormatting.GREEN));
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
