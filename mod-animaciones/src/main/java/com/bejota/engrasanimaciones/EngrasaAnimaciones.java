package com.bejota.engrasanimaciones;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.function.Supplier;

@Mod(EngrasaAnimaciones.MODID)
public final class EngrasaAnimaciones {
    public static final String MODID = "engrasanimaciones";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<AttachmentType<?>> ADJUNTOS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);
    /** Conjunto de animaciones del jugador; se guarda con el jugador y sobrevive a la muerte. */
    public static final Supplier<AttachmentType<String>> CONJUNTO = ADJUNTOS.register("conjunto",
            () -> AttachmentType.builder(() -> Estado.POR_DEFECTO).serialize(Codec.STRING).copyOnDeath().build());

    public EngrasaAnimaciones(IEventBus bus) {
        ADJUNTOS.register(bus);
        bus.addListener(Red::registrar);
        NeoForge.EVENT_BUS.addListener(EngrasaAnimaciones::comandos);
        NeoForge.EVENT_BUS.addListener(EngrasaAnimaciones::entra);
        if (Boolean.getBoolean("engrasanimaciones.prueba")) Prueba.activar();
    }

    private static void entra(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer nuevo)) return;
        var server = nuevo.getServer();
        if (server == null) return;
        Red.Conjunto suyo = new Red.Conjunto(nuevo.getUUID(), nuevo.getData(CONJUNTO));
        for (ServerPlayer otro : server.getPlayerList().getPlayers()) {
            Red.enviar(otro, suyo); // los demás (y él mismo) saben cómo se mueve
            if (otro != nuevo) Red.enviar(nuevo, new Red.Conjunto(otro.getUUID(), otro.getData(CONJUNTO)));
        }
    }

    /** Pone un conjunto a unos jugadores y avisa a todos. Devuelve cuántos cambió. */
    public static int poner(Collection<ServerPlayer> jugadores, String conjunto) {
        for (ServerPlayer p : jugadores) {
            p.setData(CONJUNTO, conjunto);
            Red.Conjunto c = new Red.Conjunto(p.getUUID(), conjunto);
            for (ServerPlayer a : p.server.getPlayerList().getPlayers()) Red.enviar(a, c);
        }
        return jugadores.size();
    }

    private static void comandos(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        // /animacionengrasa si | no                      -> a ti mismo (cualquier jugador)
        // /animacionengrasa si | no <jugadores>          -> a otros (solo admins)
        // /animacionengrasa si <jugadores> <conjunto>    -> un conjunto propio de morpher/animations
        d.register(Commands.literal("animacionengrasa")
                .then(Commands.literal("si")
                        .executes(c -> responder(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), Estado.POR_DEFECTO))
                        .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2))
                                .executes(c -> responder(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), Estado.POR_DEFECTO))
                                .then(Commands.argument("conjunto", StringArgumentType.word())
                                        .executes(c -> responder(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), StringArgumentType.getString(c, "conjunto"))))))
                .then(Commands.literal("no")
                        .executes(c -> responder(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException()), Estado.NINGUNO))
                        .then(Commands.argument("jugadores", EntityArgument.players()).requires(s -> s.hasPermission(2))
                                .executes(c -> responder(c.getSource(), EntityArgument.getPlayers(c, "jugadores"), Estado.NINGUNO)))));
    }

    private static int responder(CommandSourceStack s, Collection<ServerPlayer> js, String conjunto) {
        int n = poner(js, conjunto.toLowerCase());
        s.sendSuccess(() -> Component.literal(Estado.NINGUNO.equals(conjunto)
                ? "Animaciones Engrasa desactivadas (" + n + " jugador(es))."
                : "Animaciones Engrasa activadas (" + n + " jugador(es))" + (Estado.POR_DEFECTO.equals(conjunto) ? "." : ": " + conjunto + ".")), true);
        return n;
    }
}
