package com.bejota.engrasacoins;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sonido de oro de las monedas: al recogerlas del suelo, en el banco y en los pagos.
 * Hay 6 sonidos (a-f); el admin elige cuál con /sonidomoneda y se guarda con el mundo.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Sonidos {
    private Sonidos() {}

    public static final String[] LETRAS = {"a", "b", "c", "d", "e", "f"};
    public static final String[] NOMBRES = {"moneda de juego", "moneda que cae", "tintineo corto", "dos monedas", "monedas que chocan", "puñado de oro"};
    public static final DeferredRegister<SoundEvent> SONIDOS = DeferredRegister.create(Registries.SOUND_EVENT, EngrasaCoins.MODID);
    public static final List<DeferredHolder<SoundEvent, SoundEvent>> ORO = new ArrayList<>();

    static {
        for (String l : LETRAS) ORO.add(SONIDOS.register("oro_" + l,
                () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "oro_" + l))));
    }

    // sonidos propios de los cuentos (hechos para el mod)
    private static DeferredHolder<SoundEvent, SoundEvent> propio(String n) {
        return SONIDOS.register(n, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, n)));
    }
    public static final DeferredHolder<SoundEvent, SoundEvent> HOGUERA_ACTIVAR = propio("hoguera_activar");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOGUERA_CREPITAR = propio("hoguera_crepitar");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRASA_CARGA = propio("brasa_carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUENTO_DESPERTAR = propio("cuento_despertar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUENTO_VIAJE = propio("cuento_viaje");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUENTO_NARRACION = propio("cuento_narracion");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRUPO_SILBATO = propio("grupo_silbato");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMULETO_ROTO = propio("amuleto_roto");

    private static int elegido = 3; // "d": dos monedas

    static void registrar(IEventBus bus) {
        SONIDOS.register(bus);
    }

    private static Path archivo(MinecraftServer s) {
        return s.getWorldPath(LevelResource.ROOT).resolve("engrasamelaland").resolve("sonido-moneda.txt");
    }

    @SubscribeEvent
    static void arranque(ServerStartedEvent e) {
        try {
            Path f = archivo(e.getServer());
            if (Files.exists(f)) {
                int i = List.of(LETRAS).indexOf(Files.readString(f).trim().toLowerCase());
                if (i >= 0) elegido = i;
            }
        } catch (Exception ignored) {
        }
    }

    public static boolean esMoneda(ItemStack s) {
        if (s.isEmpty()) return false;
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals("treasure2") && (id.getPath().endsWith("coin") || id.getPath().equals("pouch"));
    }

    /** Sonido de oro que oyen el jugador y los de alrededor. */
    public static void tocar(Player p, float volumen) {
        float tono = 0.96f + p.getRandom().nextFloat() * 0.08f;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), ORO.get(elegido).get(), SoundSource.PLAYERS, volumen, tono);
    }

    static void avisar(ServerPlayer p) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Red.SonidoMoneda(elegido));
    }

    @SubscribeEvent
    static void entra(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) avisar(p);
    }

    private static String lista() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < LETRAS.length; i++) sb.append(i == 0 ? "" : ", ").append(LETRAS[i]).append(" (").append(NOMBRES[i]).append(")");
        return sb.toString();
    }

    @SubscribeEvent
    static void comandos(RegisterCommandsEvent e) {
        // /sonidomoneda             -> dice cuál está puesto y lo hace sonar
        // /sonidomoneda probar <x>  -> lo oyes solo tú (cualquier jugador)
        // /sonidomoneda <x>         -> lo pone para todos (admins)
        e.getDispatcher().register(Commands.literal("sonidomoneda")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.playNotifySound(ORO.get(elegido).get(), SoundSource.PLAYERS, 1f, 1f);
                    c.getSource().sendSuccess(() -> Component.literal("Sonido de monedas: " + LETRAS[elegido] + " (" + NOMBRES[elegido] + "). Hay: " + lista()), false);
                    return 1;
                })
                .then(Commands.literal("probar").then(Commands.argument("sonido", StringArgumentType.word())
                        .suggests((c, b) -> { for (String l : LETRAS) b.suggest(l); return b.buildFuture(); })
                        .executes(c -> {
                            int i = List.of(LETRAS).indexOf(StringArgumentType.getString(c, "sonido").toLowerCase());
                            if (i < 0) { c.getSource().sendFailure(Component.literal("Elige uno de: " + lista())); return 0; }
                            c.getSource().getPlayerOrException().playNotifySound(ORO.get(i).get(), SoundSource.PLAYERS, 1f, 1f);
                            return 1;
                        })))
                .then(Commands.argument("sonido", StringArgumentType.word()).requires(s -> s.hasPermission(2))
                        .suggests((c, b) -> { for (String l : LETRAS) b.suggest(l); return b.buildFuture(); })
                        .executes(c -> {
                            int i = List.of(LETRAS).indexOf(StringArgumentType.getString(c, "sonido").toLowerCase());
                            if (i < 0) { c.getSource().sendFailure(Component.literal("Elige uno de: " + lista())); return 0; }
                            elegido = i;
                            for (ServerPlayer o : c.getSource().getServer().getPlayerList().getPlayers()) avisar(o);
                            try {
                                Path f = archivo(c.getSource().getServer());
                                Files.createDirectories(f.getParent());
                                Files.writeString(f, LETRAS[i]);
                            } catch (Exception ignored) {
                            }
                            if (c.getSource().getEntity() instanceof ServerPlayer p) p.playNotifySound(ORO.get(i).get(), SoundSource.PLAYERS, 1f, 1f);
                            c.getSource().sendSuccess(() -> Component.literal("Sonido de monedas puesto: " + LETRAS[i] + " (" + NOMBRES[i] + ")."), true);
                            return 1;
                        })));
    }
}
