package com.bejota.engrasacoins;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La hoguera de los cuentos (prueba): un NPC narrador da el libro, te sientas en los troncos de la hoguera y al abrir
 * el libro el fuego se vuelve azul, el humo sube en remolino, se narra el cuento y todos los sentados viajan a la
 * dimensión del cuento. Desde allí el libro te despierta sentado junto a la hoguera.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Cuentos {
    private Cuentos() {}

    public static final ResourceKey<Level> DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "cuento_prueba"));
    public static final String NARRADOR = "engrasa_narrador";
    private static final org.slf4j.Logger LOG_CADENA = com.mojang.logging.LogUtils.getLogger();

    /** Los cuentos (título, narración, epílogo) están en CatalogoCuentos. */

    public static final int RADIO = 4;
    private static final Map<BlockPos, Ritual> RITUALES = new HashMap<>();
    private static final List<Viaje> VIAJES = new ArrayList<>();
    private record Sentar(ServerPlayer p, BlockPos tronco, int cuando) {}
    private static final List<Sentar> SENTAR = new ArrayList<>();

    private static final class Ritual {
        final ServerLevel nivel;
        final BlockPos fuego;
        final BlockState original;
        final List<ServerPlayer> grupo;   // los que estaban sentados al abrir el libro
        CatalogoCuentos.Cuento cuento = CatalogoCuentos.TODOS.get(0);
        int t;
        Ritual(ServerLevel nivel, BlockPos fuego, List<ServerPlayer> grupo) { this.nivel = nivel; this.fuego = fuego; this.original = nivel.getBlockState(fuego); this.grupo = grupo; }
    }

    /** Despertar: espera a que la pantalla esté negra y lleva al jugador de vuelta a su asiento. */
    private record Viaje(ServerPlayer p, int cuando) {}

    // ---------- sentarse ----------

    /** Solo las hogueras de los cuentos (las de la aldea, puestas por un admin), no cualquier fogata. */
    public static final class Hogueras extends net.minecraft.world.level.saveddata.SavedData {
        final java.util.Set<String> lista = new java.util.HashSet<>();

        static Hogueras de(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Hogueras::new, (t, r) -> {
                Hogueras h = new Hogueras();
                var l = t.getList("hogueras", net.minecraft.nbt.Tag.TAG_STRING);
                for (int i = 0; i < l.size(); i++) h.lista.add(l.getString(i));
                return h;
            }, null), "engrasacoins_hogueras_cuentos");
        }

        @Override
        public CompoundTag save(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) {
            var l = new net.minecraft.nbt.ListTag();
            for (String x : lista) l.add(net.minecraft.nbt.StringTag.valueOf(x));
            t.put("hogueras", l);
            return t;
        }

        static String clave(Level n, BlockPos b) { return n.dimension().location() + "|" + b.getX() + "," + b.getY() + "," + b.getZ(); }
        boolean es(Level n, BlockPos b) { return lista.contains(clave(n, b)); }
        void poner(Level n, BlockPos b) { lista.add(clave(n, b)); setDirty(); }
        boolean quitar(Level n, BlockPos b) { boolean r = lista.remove(clave(n, b)); setDirty(); return r; }
    }

    /** El cuento "en cartelera": el que da el narrador. Lo elige un admin, como los banners de los juegos gacha. */
    public static final class Cartelera extends net.minecraft.world.level.saveddata.SavedData {
        String id = "";
        long fin = 0;   // hora en que se acaba (ms), 0 = sin fecha

        static Cartelera de(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(new Factory<>(Cartelera::new, (t, r) -> {
                Cartelera c = new Cartelera();
                c.id = t.getString("id"); c.fin = t.getLong("fin");
                return c;
            }, null), "engrasacoins_cartelera_cuentos");
        }

        @Override
        public CompoundTag save(CompoundTag t, net.minecraft.core.HolderLookup.Provider r) {
            t.putString("id", id); t.putLong("fin", fin);
            return t;
        }

        CatalogoCuentos.Cuento actual() {
            if (fin > 0 && System.currentTimeMillis() > fin) return null;
            return CatalogoCuentos.porId(id);
        }

        String cuandoAcaba() {
            if (fin <= 0) return null;
            var f = java.time.Instant.ofEpochMilli(fin).atZone(java.time.ZoneId.of("America/Santo_Domingo"));
            return f.format(java.time.format.DateTimeFormatter.ofPattern("d/M 'a las' h:mm a"));
        }
    }

    /** Anuncio a todos de un cuento nuevo (subtítulo, sonido y mensaje en el chat). */
    static void anunciar(MinecraftServer s, CatalogoCuentos.Cuento c, String acaba) {
        for (ServerPlayer sp : s.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(sp, new RedCuentos.Zona(c.titulo(), "Nuevo cuento en la hoguera", c.luz2()));
            sp.playNotifySound(Sonidos.HOGUERA_ACTIVAR.get(), SoundSource.MASTER, 1f, 1f);
            avisoCartel(sp, c, acaba);
        }
    }

    static void avisoCartel(ServerPlayer sp, CatalogoCuentos.Cuento c, String acaba) {
        sp.sendSystemMessage(Component.literal("✦ ").withStyle(ChatFormatting.WHITE)
                .append(Component.literal("En la hoguera de Villa Engrasa: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(c.titulo()).withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC))
                .append(Component.literal(acaba != null ? " (hasta el " + acaba + ")" : "").withStyle(ChatFormatting.DARK_GRAY)));
    }

    /** Al entrar, se avisa del cuento en cartelera. */
    @SubscribeEvent
    public static void avisoAlEntrar(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        Cartelera c = Cartelera.de(sp.server);
        PacketDistributor.sendToPlayer(sp, new RedCuentos.Cartel(c.actual() == null ? "" : c.actual().id(), c.cuandoAcaba() == null ? "" : c.cuandoAcaba()));
        if (sp.level().dimension() == DIM) return;
        if (c.actual() != null) avisoCartel(sp, c.actual(), c.cuandoAcaba());
    }

    /** La hoguera propia de los cuentos o una fogata normal. */
    static boolean esFuego(BlockState s) {
        return s.getBlock() instanceof HogueraCuentos || s.getBlock() instanceof CampfireBlock;
    }

    /** En el cliente no se sabe cuáles están registradas: se acepta cualquier fogata y el servidor decide. */
    public static BlockPos hoguera(Level nivel, BlockPos cerca) {
        Hogueras h = nivel instanceof ServerLevel sl ? Hogueras.de(sl.getServer()) : null;
        for (BlockPos b : BlockPos.betweenClosed(cerca.offset(-RADIO, -2, -RADIO), cerca.offset(RADIO, 2, RADIO)))
            if (esFuego(nivel.getBlockState(b)) && (h == null || h.es(nivel, b))) return b.immutable();
        return null;
    }

    @SubscribeEvent
    public static void sentarse(PlayerInteractEvent.RightClickBlock e) {
        var p = e.getEntity();
        if (p.isShiftKeyDown() || e.getHand() != InteractionHand.MAIN_HAND || p.isPassenger()) return;
        if (!p.getMainHandItem().isEmpty() && !p.getMainHandItem().is(Registro.LIBRO.get())) return;   // con la mano vacía o con el libro
        BlockPos b = e.getPos();
        Level nivel = e.getLevel();
        if (!esAsiento(nivel.getBlockState(b)) || !nivel.getBlockState(b.above()).isAir()) return;
        if (hoguera(nivel, b) == null) return;   // en el cliente vale cualquier fogata; el servidor solo acepta las de los cuentos
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!nivel.isClientSide) sentar((ServerPlayer) p, b);
    }

    /** Donde uno se puede sentar junto a la hoguera: un tronco cualquiera o el tronco tumbado. */
    static boolean esAsiento(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(BlockTags.LOGS) || s.getBlock() instanceof TroncoAsiento;
    }

    static void sentar(ServerPlayer p, BlockPos tronco) {
        Asiento a = Registro.ASIENTO.get().create(p.serverLevel());
        if (a == null) return;
        a.moveTo(tronco.getX() + 0.5, tronco.getY() + (p.level().getBlockState(tronco).getBlock() instanceof TroncoAsiento ? TroncoAsiento.ALTO : 1.0), tronco.getZ() + 0.5);
        p.serverLevel().addFreshEntity(a);
        p.startRiding(a, true);
        // mirando al fuego
        BlockPos f = hoguera(p.level(), tronco);
        if (f != null) {
            float yaw = (float) Math.toDegrees(Math.atan2(-(f.getX() - tronco.getX()), f.getZ() - tronco.getZ()));
            p.setYRot(yaw); p.setYHeadRot(yaw);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, 10f);
        }
    }

    // ---------- el NPC narrador ----------

    @SubscribeEvent
    public static void hablar(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getTarget() instanceof Villager v) || !v.getTags().contains(NARRADOR)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND) return;
        var p = (ServerPlayer) e.getEntity();
        boolean tiene = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Registro.LIBRO.get())) tiene = true;
        String hoy = java.time.LocalDate.now(java.time.ZoneId.of("America/Santo_Domingo")).toString();
        CompoundTag d = datos(p);
        CatalogoCuentos.Cuento cartel = Cartelera.de(p.server).actual();
        if (cartel == null) {
            decir(p, "El fuego no tiene ninguna historia ahora mismo. Vuelve cuando arda un cuento nuevo.");
            return;
        }
        if (UNA_VEZ_AL_DIA && !tiene && hoy.equals(d.getString("dia_cuento"))) {   // el cuento es una vez al día
            decir(p, "Ya te di el cuento de hoy. Vuelve mañana, guerrero.");
            return;
        }
        decir(p, "Guerrero, ¿has oído hablar de " + cartel.titulo() + "? Toma este grimorio.");
        decir(p, "Siéntate en un tronco junto a la hoguera y ábrelo. Los que estén sentados viajarán contigo dentro del cuento.");
        if (!tiene) {
            p.getInventory().placeItemBackInInventory(CatalogoCuentos.grimorio(cartel));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.9f);
            d.putString("dia_cuento", hoy);
        }
    }

    /** Datos que sobreviven a la muerte (la vuelta a la hoguera y el día del último cuento). */
    private static CompoundTag datos(ServerPlayer p) {
        CompoundTag per = p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, per);
        CompoundTag d = per.getCompound("engrasacoins_cuentos");
        per.put("engrasacoins_cuentos", d);
        return d;
    }

    /** Un cuento por día y jugador. Apagado mientras estamos en pruebas. */
    public static final boolean UNA_VEZ_AL_DIA = false;

    public static final String NOMBRE_NARRADOR = "Tizón, el guardián del fuego";

    private static void decir(ServerPlayer p, String texto) {
        p.sendSystemMessage(Component.literal("<Tizón> ").withStyle(ChatFormatting.GRAY).append(Component.literal(texto).withStyle(ChatFormatting.WHITE)));
    }

    // ---------- /cuento prueba: hoguera con troncos y el narrador ----------

    @SubscribeEvent
    public static void comandos(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("cuento").requires(s -> s.hasPermission(2))
                .then(Commands.literal("plaza").executes(ctx -> {   // la hoguera grande con sus troncos en un claro, a tus pies
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    PlazaHoguera.construir(p.serverLevel(), p.blockPosition().below());
                    ctx.getSource().sendSuccess(() -> Component.literal("Hoguera puesta con sus cuatro troncos."), true);
                    return 1;
                }))
                .then(Commands.literal("hoguera").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    BlockPos f = fogataCerca(p);
                    if (f == null) { ctx.getSource().sendFailure(Component.literal("Ponte a menos de 4 bloques de una fogata.")); return 0; }
                    Hogueras.de(p.server).poner(p.level(), f);
                    ctx.getSource().sendSuccess(() -> Component.literal("Esta fogata ahora es una hoguera de los cuentos: sus troncos son asientos."), true);
                    return 1;
                }))
                .then(Commands.literal("quitar").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    BlockPos f = fogataCerca(p);
                    boolean ok = f != null && Hogueras.de(p.server).quitar(p.level(), f);
                    ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Ya no es una hoguera de los cuentos." : "No hay ninguna hoguera de los cuentos cerca."), true);
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("cartel")
                        .then(Commands.literal("quitar").executes(ctx -> {
                            Cartelera c = Cartelera.de(ctx.getSource().getServer());
                            c.id = ""; c.fin = 0; c.setDirty();
                            PacketDistributor.sendToAllPlayers(new RedCuentos.Cartel("", ""));
                            ctx.getSource().sendSuccess(() -> Component.literal("Ya no hay ningún cuento en cartelera."), true);
                            return 1;
                        }))
                        .then(Commands.argument("cuento", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(CatalogoCuentos.TODOS.stream().map(CatalogoCuentos.Cuento::id), b))
                                .executes(ctx -> ponerCartel(ctx.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "cuento"), 0))
                                .then(Commands.argument("dias", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 365))
                                        .executes(ctx -> ponerCartel(ctx.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "cuento"),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "dias"))))))
                .then(Commands.literal("prueba").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    Direction d = p.getDirection();
                    BlockPos c = p.blockPosition().relative(d, 5);
                    construirPrueba(p.serverLevel(), c, d.getOpposite());
                    Cartelera ca = Cartelera.de(p.server);
                    if (ca.actual() == null) { ca.id = "cripta"; ca.fin = 0; ca.setDirty(); PacketDistributor.sendToAllPlayers(new RedCuentos.Cartel("cripta", "")); }
                    ctx.getSource().sendSuccess(() -> Component.literal("Hoguera de los cuentos de prueba colocada."), true);
                    return 1;
                })));
    }

    private static int ponerCartel(net.minecraft.commands.CommandSourceStack src, String id, int dias) {
        CatalogoCuentos.Cuento cu = CatalogoCuentos.porId(id);
        if (cu == null) { src.sendFailure(Component.literal("No existe el cuento '" + id + "'.")); return 0; }
        Cartelera c = Cartelera.de(src.getServer());
        c.id = id; c.fin = dias > 0 ? System.currentTimeMillis() + dias * 86_400_000L : 0; c.setDirty();
        anunciar(src.getServer(), cu, c.cuandoAcaba());
        PacketDistributor.sendToAllPlayers(new RedCuentos.Cartel(id, c.cuandoAcaba() == null ? "" : c.cuandoAcaba()));
        src.sendSuccess(() -> Component.literal("En cartelera: " + cu.titulo() + (dias > 0 ? " durante " + dias + " días." : " (sin fecha de fin).")), true);
        return 1;
    }

    private static BlockPos fogataCerca(ServerPlayer p) {
        BlockPos c = p.blockPosition(), mejor = null;
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-RADIO, -2, -RADIO), c.offset(RADIO, 2, RADIO)))
            if (esFuego(p.level().getBlockState(b)) && (mejor == null || b.distSqr(c) < mejor.distSqr(c))) mejor = b.immutable();
        return mejor;
    }

    public static void construirPrueba(ServerLevel nivel, BlockPos c, Direction haciaJugador) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            nivel.setBlockAndUpdate(c.offset(x, -1, z), (Math.abs(x) + Math.abs(z)) <= 3 ? Blocks.COARSE_DIRT.defaultBlockState() : nivel.getBlockState(c.offset(x, -1, z)));
            for (int y = 0; y <= 2; y++) nivel.setBlockAndUpdate(c.offset(x, y, z), Blocks.AIR.defaultBlockState());
        }
        nivel.setBlockAndUpdate(c, Registro.HOGUERA.get().defaultBlockState());
        Hogueras.de(nivel.getServer()).poner(nivel, c);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction.Axis eje = d.getClockWise().getAxis();   // troncos tumbados alrededor, como bancos
            BlockPos t = c.relative(d, 2);
            nivel.setBlockAndUpdate(t, Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, eje));
        }
        nivel.getEntitiesOfClass(Villager.class, new AABB(c).inflate(16), v -> v.getTags().contains(NARRADOR)).forEach(v -> v.discard());
        Villager v = EntityType.VILLAGER.create(nivel);
        if (v == null) return;
        BlockPos np = c.relative(haciaJugador, 2).relative(haciaJugador.getClockWise(), 3);
        v.moveTo(np.getX() + 0.5, np.getY(), np.getZ() + 0.5);
        v.setNoAi(true);
        v.setInvulnerable(true);
        v.setSilent(true);
        v.setPersistenceRequired();
        v.addTag(NARRADOR);
        v.addTag("engrasa_npc");
        v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.LIBRARIAN).setLevel(5));
        v.setCustomName(Component.literal(NOMBRE_NARRADOR + " (prueba)").withStyle(ChatFormatting.WHITE));
        v.setCustomNameVisible(true);
        float yaw = (float) Math.toDegrees(Math.atan2(-(c.getX() - np.getX()), c.getZ() - np.getZ()));
        v.setYRot(yaw); v.setYHeadRot(yaw); v.yBodyRot = yaw;
        nivel.addFreshEntity(v);
    }

    // ---------- empezar el cuento ----------

    /** Jugadores sentados alrededor de la hoguera. */
    private static List<ServerPlayer> sentados(ServerLevel nivel, BlockPos fuego) {
        List<ServerPlayer> l = new ArrayList<>();
        for (Asiento a : nivel.getEntitiesOfClass(Asiento.class, new AABB(fuego).inflate(RADIO + 1)))
            if (a.getFirstPassenger() instanceof ServerPlayer sp) l.add(sp);
        return l;
    }

    public static void empezar(ServerPlayer p) {
        if (!(p.getVehicle() instanceof Asiento)) { decir(p, "Siéntate junto a la hoguera para que el cuento te lleve."); return; }
        BlockPos fuego = hoguera(p.level(), p.getVehicle().blockPosition());
        if (fuego == null || RITUALES.containsKey(fuego)) return;
        Ritual r = new Ritual(p.serverLevel(), fuego, sentados(p.serverLevel(), fuego));
        RITUALES.put(fuego, r);
        // el libro se gasta: se cierra y se va en humo
        ItemStack libro = p.getMainHandItem().is(Registro.LIBRO.get()) ? p.getMainHandItem() : p.getOffhandItem();
        if (!libro.is(Registro.LIBRO.get())) for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Registro.LIBRO.get())) { libro = p.getInventory().getItem(i); break; }
        if (libro.is(Registro.LIBRO.get())) { r.cuento = CatalogoCuentos.de(libro); libro.shrink(1); }
        r.nivel.sendParticles(Particulas.HUMO.get(), p.getX(), p.getEyeY() - 0.3, p.getZ(), 6, 0.2, 0.1, 0.2, 0.01);
        // la cámara se separa y gira alrededor de la hoguera, como en el modo construcción del pincel
        for (ServerPlayer sp : r.grupo) PacketDistributor.sendToPlayer(sp, new RedCuentos.Camara(fuego, DURACION + 5));
        // los sentados se calientan las manos y luego cabecean (lo ven todos los que están cerca)
        PacketDistributor.sendToPlayersNear(r.nivel, null, fuego.getX() + 0.5, fuego.getY(), fuego.getZ() + 0.5, 96,
                new RedCuentos.Pose(r.grupo.stream().map(ServerPlayer::getId).toList(), NEGRO + 5));
        // el fuego se vuelve blanco y plata (una fogata normal se cambia por la hoguera propia mientras dura)
        r.nivel.setBlockAndUpdate(fuego, Registro.HOGUERA.get().defaultBlockState().setValue(HogueraCuentos.CUENTO, true).setValue(HogueraCuentos.BRILLO, 15).setValue(HogueraCuentos.TONO, r.cuento == null ? 0 : r.cuento.indice() & 3));
        r.nivel.playSound(null, fuego, Sonidos.HOGUERA_ACTIVAR.get(), SoundSource.BLOCKS, 1.3f, 1f);
        if (r.nivel.dimension() == net.minecraft.world.level.Level.OVERWORLD) ObjetosDiarios.Hogueras.de(r.nivel.getServer()).poner(fuego);
        // anillos de luz en el suelo mientras se cuenta la historia (con una onda grande al empezar)
        PacketDistributor.sendToPlayersNear(r.nivel, null, fuego.getX() + 0.5, fuego.getY(), fuego.getZ() + 0.5, 96,
                new RedCuentos.AnillosLuz(fuego, r.cuento == null ? "cripta" : r.cuento.id(), DURACION, true));
        r.nivel.sendParticles(Particulas.DESTELLO.get(), fuego.getX() + 0.5, fuego.getY() + 0.9, fuego.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0);
    }

    /** Una frase cada LINEA ticks; los ojos se cierran después de la última. */
    public static final int LINEA = 50, NEGRO = 3 * LINEA + 50, DURACION = NEGRO + 30;

    /** Humo de hoguera de Minecraft (el alto, que se ve de lejos) saliendo de cada hoguera de los cuentos. */
    private static void humo(MinecraftServer srv) {
        for (String k : Hogueras.de(srv).lista) {
            int bar = k.indexOf('|');
            if (bar < 0) continue;
            ServerLevel n = srv.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(k.substring(0, bar))));
            if (n == null) continue;
            String[] c = k.substring(bar + 1).split(",");
            BlockPos b = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
            if (!n.isLoaded(b) || !(n.getBlockState(b).getBlock() instanceof HogueraCuentos)) continue;
            // muchísimo humo de señal (el de la fogata sobre una bala de heno: sube muy alto y se ve desde lejos)
            for (int veces = 0; veces < 3; veces++) {
                double x = b.getX() + 0.5 + n.random.nextGaussian() * 0.3, y = b.getY() + 0.9 + n.random.nextDouble() * 0.5, z = b.getZ() + 0.5 + n.random.nextGaussian() * 0.3;
                var tipo = n.random.nextFloat() < 0.8f ? net.minecraft.core.particles.ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE;
                for (ServerPlayer sp : n.players())
                    if (sp.blockPosition().distSqr(b) < 256 * 256)
                        n.sendParticles(sp, tipo, true, x, y, z, 0, 0, 0.07, 0, 1.0);
            }
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        humo(e.getServer());
        for (Iterator<Ritual> it = RITUALES.values().iterator(); it.hasNext(); ) {
            Ritual r = it.next();
            r.t++;
            efectos(r);
            List<ServerPlayer> sentadosAhora = sentados(r.nivel, r.fuego);
            List<ServerPlayer> s = r.grupo.stream().filter(sentadosAhora::contains).toList();   // si se levanta, se queda
            if (r.t % LINEA == 1 && r.t / LINEA < r.cuento.narracion().length) {
                int i = r.t / LINEA;
                for (ServerPlayer sp : s) subtitulo(sp, r.cuento.narracion()[i], 0xFFFFFF, true, LINEA - 2, false);
            }
            if (r.t == NEGRO - 40) for (ServerPlayer sp : s) PacketDistributor.sendToPlayer(sp, new RedCuentos.Fundido(40, 45, 50, ""));
            if (r.t >= DURACION) {
                for (ServerPlayer sp : s) viajar(sp, r);
                r.nivel.setBlockAndUpdate(r.fuego, r.original.getBlock() instanceof HogueraCuentos ? r.original.setValue(HogueraCuentos.CUENTO, false).setValue(HogueraCuentos.BRILLO, 14).setValue(HogueraCuentos.ALTURA, 0) : r.original);
                it.remove();
            }
            if (s.isEmpty() && r.t < DURACION) { r.nivel.setBlockAndUpdate(r.fuego, r.original.getBlock() instanceof HogueraCuentos ? r.original.setValue(HogueraCuentos.CUENTO, false).setValue(HogueraCuentos.BRILLO, 14).setValue(HogueraCuentos.ALTURA, 0) : r.original); it.remove(); }   // todos se levantaron
        }
        for (Iterator<Aviso> it = AVISOS.iterator(); it.hasNext(); ) {
            Aviso x = it.next();
            if (x.p.getServer().getTickCount() < x.cuando) continue;
            if (!x.p.hasDisconnected()) {
                boolean dentro = x.p.level().dimension() == DIM;
                CatalogoCuentos.Cuento cu = CatalogoCuentos.porId(datos(x.p).getString("cuento"));
                int tono = cu != null ? cu.luz2() : 0xD8DEE8;
                // al entrar en el sueño, el cartel con el título del cuento; al salir solo suena el aviso de cuento completado
                if (dentro) PacketDistributor.sendToPlayer(x.p, new RedCuentos.Zona(x.titulo, x.texto, tono));
                else {
                    PacketDistributor.sendToPlayer(x.p, new RedCuentos.Zona(x.titulo, x.texto, tono));   // "Cuento completado"
                    x.p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.7f, 1f);
                }
            }
            it.remove();
        }
        for (Iterator<Sentar> it = SENTAR.iterator(); it.hasNext(); ) {
            Sentar x = it.next();
            if (x.p.getServer().getTickCount() < x.cuando) continue;
            if (!x.p.hasDisconnected() && !x.p.isPassenger() && esAsiento(x.p.level().getBlockState(x.tronco))) sentar(x.p, x.tronco);
            it.remove();
        }
        for (Iterator<Viaje> it = VIAJES.iterator(); it.hasNext(); ) {
            Viaje v = it.next();
            if (v.p.getServer().getTickCount() < v.cuando) continue;
            if (!v.p.hasDisconnected()) volver(v.p);
            it.remove();
        }
    }

    private static void efectos(Ritual r) {
        ServerLevel n = r.nivel;
        double cx = r.fuego.getX() + 0.5, cy = r.fuego.getY() + 0.6, cz = r.fuego.getZ() + 0.5;
        float k = Math.min(1f, r.t / (float) NEGRO);
        // humo alto
        if (r.t % 3 == 0) n.sendParticles(Particulas.HUMO.get(), cx, cy + 0.5, cz, 1, 0.15, 0.1, 0.15, 0.01);
        if (r.t > LINEA && r.t % 2 == 0) n.sendParticles(Particulas.CHISPA.get(), cx, cy + 0.3, cz, (int) (1 + k * 2), 0.4, 0.2, 0.4, 0.03);
        // luz que parpadea
        if (r.t % 3 == 0 && n.getBlockState(r.fuego).getBlock() instanceof HogueraCuentos)
            n.setBlock(r.fuego, n.getBlockState(r.fuego).setValue(HogueraCuentos.BRILLO, 11 + n.random.nextInt(5)), 2);
        if (r.t % 50 == 10) n.playSound(null, r.fuego, Sonidos.HOGUERA_CREPITAR.get(), SoundSource.BLOCKS, 1.0f, 0.95f + n.random.nextFloat() * 0.1f);
        if (r.t == 5) n.playSound(null, r.fuego, Sonidos.CUENTO_NARRACION.get(), SoundSource.BLOCKS, 0.9f, 1f);   // campanas de fondo mientras se cuenta la historia
        
        // las llamas crecen con la historia y estallan en el viaje
        if (r.t == LINEA) altura(r, 1);
        if (r.t == 2 * LINEA) altura(r, 2);
        if (r.t == NEGRO + 14) altura(r, 2);
        if (r.t == NEGRO) {
            altura(r, 3);
            n.sendParticles(Particulas.CHISPA.get(), cx, cy + 1, cz, 50, 0.5, 1.0, 0.5, 0.08);
            n.sendParticles(Particulas.DESTELLO.get(), cx, cy + 1, cz, 6, 0.6, 0.6, 0.6, 0);
            n.setBlock(r.fuego, n.getBlockState(r.fuego).setValue(HogueraCuentos.BRILLO, 15), 2);
            n.playSound(null, r.fuego, Sonidos.CUENTO_VIAJE.get(), SoundSource.BLOCKS, 1.5f, 1f);
        }
    }

    private static void altura(Ritual r, int a) {
        BlockState b = r.nivel.getBlockState(r.fuego);
        if (b.getBlock() instanceof HogueraCuentos) r.nivel.setBlock(r.fuego, b.setValue(HogueraCuentos.ALTURA, a), 2);
    }

    /** Una línea de subtítulo encima de la barra (el texto del cuento va así, no en títulos grandes). */
    static void subtitulo(ServerPlayer p, String texto, int color, boolean cursiva, int ticks, boolean encolar) {
        PacketDistributor.sendToPlayer(p, new RedCuentos.Subtitulo(texto, color, cursiva, ticks, encolar));
    }

    /** Un aviso que sale cuando ya se abrieron los ojos. */
    private record Aviso(ServerPlayer p, int cuando, String titulo, String texto) {}
    private static final List<Aviso> AVISOS = new ArrayList<>();

    private static void viajar(ServerPlayer p, Ritual r) {
        Asiento a = p.getVehicle() instanceof Asiento x ? x : null;
        CompoundTag d = new CompoundTag();
        d.putString("dim", p.level().dimension().location().toString());
        BlockPos asiento = a != null ? BlockPos.containing(a.getX(), a.getY() - 0.5, a.getZ()) : p.blockPosition();
        d.putInt("x", asiento.getX()); d.putInt("y", asiento.getY()); d.putInt("z", asiento.getZ());
        datos(p).put("vuelta", d);
        datos(p).putString("cuento", r.cuento.id());
        // mientras dura el cuento, su punto de reaparición es la hoguera del inicio (se guarda el de antes y se devuelve al salir)
        CompoundTag antes = new CompoundTag();
        if (p.getRespawnPosition() != null) {
            antes.putString("dim", p.getRespawnDimension().location().toString());
            antes.putLong("pos", p.getRespawnPosition().asLong());
            antes.putFloat("ang", p.getRespawnAngle());
            antes.putBoolean("forzado", p.isRespawnForced());
        }
        datos(p).put("reaparicion", antes);
        p.setRespawnPosition(DIM, new BlockPos(0, 65, 0), 180f, true, false);
        p.stopRiding();
        ServerLevel cuento = p.server.getLevel(DIM);
        if (cuento == null) { decir(p, "La dimensión del cuento no está cargada."); return; }
        plataforma(cuento, r.cuento);
        p.teleportTo(cuento, 0.5 + (p.getRandom().nextInt(3) - 1), 65, 0.5, 180f, 0f);
        PacketDistributor.sendToPlayer(p, new RedCuentos.EnCuento(r.cuento.id(), true));
        PacketDistributor.sendToPlayersNear(cuento, null, 0.5, 65, -2.5, 96, new RedCuentos.AnillosLuz(new BlockPos(0, 65, -3), r.cuento.id(), 90, true));
        AVISOS.add(new Aviso(p, p.server.getTickCount() + 25, r.cuento.titulo(), "Encuentra la última hoja del cuento para despertar"));
        if (!p.getInventory().contains(new ItemStack(Registro.BRASA.get()))) p.getInventory().placeItemBackInInventory(new ItemStack(Registro.BRASA.get()));
    }

    /** En la prueba no hay mazmorra: una plataforma con un fuego azul y unas tumbas, en la oscuridad. Al norte, el puzzle
     *  de ejemplo de cada cuento, con el atril al otro lado: Bosque = muro de roca agrietada (escudo), Barco = caja pesada que
     *  se echa al hoyo a puñetazos (guantelete), Volcán = abismo sobre lava (botas). La Cripta no pide nada. */
    static void plataforma(ServerLevel n, CatalogoCuentos.Cuento c) {
        BlockPos o = new BlockPos(0, 64, 0);
        // la hoguera del inicio: la misma del pueblo, con el fuego del color del cuento; aquí reaparece quien muere dentro
        n.setBlockAndUpdate(o.offset(0, 1, -3), Registro.HOGUERA.get().defaultBlockState().setValue(HogueraCuentos.CUENTO, true).setValue(HogueraCuentos.BRILLO, 15).setValue(HogueraCuentos.TONO, c == null ? 0 : c.indice() & 3));
        if (!n.getBlockState(o).is(Blocks.POLISHED_DEEPSLATE)) {
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                if (x * x + z * z > 38) continue;
                n.setBlockAndUpdate(o.offset(x, 0, z), (x + z) % 3 == 0 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
            n.setBlockAndUpdate(o, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            for (int i = -1; i <= 1; i++) {
                n.setBlockAndUpdate(o.offset(i * 2, 1, -5), Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState());
                n.setBlockAndUpdate(o.offset(i * 2, 2, -5), Blocks.SKELETON_SKULL.defaultBlockState());
            }
            n.setBlockAndUpdate(o.offset(-4, 1, -2), Blocks.SOUL_LANTERN.defaultBlockState());
            n.setBlockAndUpdate(o.offset(4, 1, -2), Blocks.SOUL_LANTERN.defaultBlockState());
        }
        puzzle(n, o, c == null ? "cripta" : c.id());
    }

    private static void puzzle(ServerLevel n, BlockPos o, String id) {
        BlockState aire = Blocks.AIR.defaultBlockState(), suelo = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState muro = Blocks.DEEPSLATE_TILES.defaultBlockState(), atril = Registro.ATRIL.get().defaultBlockState().setValue(AtrilCuento.FACING, Direction.SOUTH);
        // limpiar el puzzle anterior (zona al norte de la plataforma) y el atril de la cripta
        for (int x = -4; x <= 4; x++) for (int z = -20; z <= -7; z++) for (int y = -4; y <= 10; y++) n.setBlockAndUpdate(o.offset(x, y, z), aire);
        n.setBlockAndUpdate(o.offset(3, 1, -3), aire);
        if (id.equals("cripta")) { n.setBlockAndUpdate(o.offset(3, 1, -3), atril); return; }
        if (id.equals("volcan")) {
            // abismo de 6 bloques con lava al fondo: solo se cruza con el salto de las botas
            for (int x = -2; x <= 2; x++) for (int z = -12; z <= -7; z++) n.setBlockAndUpdate(o.offset(x, -3, z), Blocks.LAVA.defaultBlockState());
            for (int x = -2; x <= 2; x++) for (int z = -16; z <= -13; z++) n.setBlockAndUpdate(o.offset(x, 0, z), suelo);
            n.setBlockAndUpdate(o.offset(0, 1, -15), atril);
            return;
        }
        // pasillo de 3 de ancho hacia el atril
        for (int z = -16; z <= -7; z++) for (int x = -2; x <= 2; x++) {
            n.setBlockAndUpdate(o.offset(x, 0, z), suelo);
            if (Math.abs(x) == 2) for (int y = 1; y <= 4; y++) n.setBlockAndUpdate(o.offset(x, y, z), muro);
        }
        if (id.equals("bosque")) {
            // muro de roca agrietada: solo lo rompe la embestida del escudo
            BlockState roca = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("artefactos:roca_agrietada"))
                    .map(b -> b.defaultBlockState()).orElse(Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState());
            for (int x = -1; x <= 1; x++) for (int y = 1; y <= 4; y++) n.setBlockAndUpdate(o.offset(x, y, -10), roca);
            n.setBlockAndUpdate(o.offset(0, 1, -15), atril);
        } else if (id.equals("barco")) {
            // pasillo de 1 con techo: la caja pesada tapa el paso; a puñetazos (guantelete) se echa al hoyo
            for (int z = -16; z <= -7; z++) for (int y = 1; y <= 2; y++) { n.setBlockAndUpdate(o.offset(-1, y, z), muro); n.setBlockAndUpdate(o.offset(1, y, z), muro); }
            for (int z = -16; z <= -7; z++) for (int x = -1; x <= 1; x++) n.setBlockAndUpdate(o.offset(x, 3, z), Blocks.GLASS.defaultBlockState());
            BlockState caja = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("artefactos:caja_pesada"))
                    .map(b -> b.defaultBlockState()).orElse(Blocks.BARREL.defaultBlockState());
            n.setBlockAndUpdate(o.offset(0, 1, -9), caja);
            n.setBlockAndUpdate(o.offset(0, 0, -14), aire);
            n.setBlockAndUpdate(o.offset(0, -1, -14), aire);
            n.setBlockAndUpdate(o.offset(0, 1, -16), atril);
        }
    }

    // ---------- despertar ----------

    /** Todo el grupo despierta al leer la última hoja (que se gasta). */
    public static void despertar(ServerPlayer p) {
        if (p.level().dimension() != DIM) return;
        boolean ok = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(Registro.HOJA.get())) { p.getInventory().getItem(i).shrink(1); ok = true; break; }
        if (!ok) return;
        CatalogoCuentos.Cuento c = CatalogoCuentos.porId(datos(p).getString("cuento"));
        String fin = c != null ? c.epilogo() : "...y despertaste junto a la hoguera";
        String premio = c == null ? null : CatalogoCuentos.premio(c.id());
        for (ServerPlayer sp : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(48))) {
            if (VIAJES.stream().anyMatch(v -> v.p == sp)) continue;
            COMPLETADOS.add(sp.getUUID());
            darArtefacto(sp, premio);
        }
        despertar(p, false, fin, 48);
    }

    /** El artefacto del cuento, una sola vez por jugador (lo necesita para el puzzle del cuento siguiente). */
    static void darArtefacto(ServerPlayer sp, String id) {
        if (id == null) return;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null);
        if (item == null) return;                                   // sin el mod de artefactos no se da nada
        net.minecraft.nbt.ListTag dados = datos(sp).getList("artefactos", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < dados.size(); i++) if (dados.getString(i).equals(id)) return;
        dados.add(net.minecraft.nbt.StringTag.valueOf(id));
        datos(sp).put("artefactos", dados);
        ItemStack st = new ItemStack(item);
        sp.getInventory().placeItemBackInInventory(st.copy());
        sp.sendSystemMessage(Component.literal("El cuento te deja un regalo: ").withStyle(ChatFormatting.GRAY)
                .append(st.getHoverName().copy().withStyle(ChatFormatting.GOLD))
                .append(Component.literal(". Lo necesitarás en el siguiente cuento.").withStyle(ChatFormatting.GRAY)));
        LOG_CADENA.info("PRUEBA cadena: {} recibe {}", sp.getName().getString(), id);
    }

    /** Los que acaban el cuento: al volver ven "Cuento completado". */
    private static final java.util.Set<java.util.UUID> COMPLETADOS = new java.util.HashSet<>();

    /** La última hoja del cuento está en el atril (en la mazmorra de verdad, al final). */
    @SubscribeEvent
    public static void atril(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().dimension() != DIM || !(e.getLevel().getBlockState(e.getPos()).getBlock() instanceof AtrilCuento)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getLevel().isClientSide || e.getHand() != InteractionHand.MAIN_HAND) return;
        ServerPlayer p = (ServerPlayer) e.getEntity();
        if (p.getInventory().contains(st -> st.is(Registro.HOJA.get()))) return;
        CatalogoCuentos.Cuento cu = CatalogoCuentos.porId(datos(p).getString("cuento"));
        ItemStack hoja = new ItemStack(Registro.HOJA.get());
        if (cu != null) { CompoundTag t = new CompoundTag(); t.putString("cuento", cu.id()); hoja.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t)); }
        p.getInventory().placeItemBackInInventory(hoja);
        ServerLevel n = p.serverLevel();
        double x = e.getPos().getX() + 0.5, y = e.getPos().getY() + 1.1, z = e.getPos().getZ() + 0.5;
        n.sendParticles(Particulas.DESTELLO.get(), x, y, z, 2, 0.1, 0.1, 0.1, 0);
        n.sendParticles(Particulas.MOTA.get(), x, y, z, 12, 0.3, 0.3, 0.3, 0.02);
        n.playSound(null, e.getPos(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1.2f);
        p.displayClientMessage(Component.literal("La última hoja del cuento. Léela para despertar.").withStyle(ChatFormatting.GRAY), true);
    }

    /** soloEl: sale antes de tiempo con la Brasa del regreso; el resto del grupo sigue en el cuento. */
    public static void despertar(ServerPlayer p, boolean soloEl) {
        despertar(p, soloEl, "...y despertaste junto a la hoguera", 12);
    }

    private static void despertar(ServerPlayer p, boolean soloEl, String frase, double radio) {
        if (p.level().dimension() != DIM) return;
        List<ServerPlayer> quienes = soloEl ? List.of(p) : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(radio));
        for (ServerPlayer sp : quienes) {
            if (VIAJES.stream().anyMatch(v -> v.p == sp)) continue;
            PacketDistributor.sendToPlayer(sp, new RedCuentos.Fundido(35, 30, 55, ""));
            // al salir también: la cámara se separa y gira hasta que se cierran los ojos
            PacketDistributor.sendToPlayer(sp, new RedCuentos.Camara(sp.blockPosition(), 60));   // la cámara se aleja girando alrededor del jugador
            sp.serverLevel().playSound(null, sp.blockPosition(), Sonidos.CUENTO_DESPERTAR.get(), SoundSource.PLAYERS, 1f, 1f);
            VIAJES.add(new Viaje(sp, sp.getServer().getTickCount() + 45));
        }
    }

    /** Si alguien se desconecta dentro del cuento, al volver a entrar despierta junto a la hoguera. */
    @SubscribeEvent
    public static void entrar(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && sp.level().dimension() == DIM) VIAJES.add(new Viaje(sp, sp.server.getTickCount() + 20));
    }

    /** Quien muere dentro del cuento lo apunta, para reaparecer en la hoguera del inicio del cuento. */
    @SubscribeEvent
    public static void morir(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && sp.level().dimension() == DIM && datos(sp).contains("vuelta"))
            datos(sp).putBoolean("murio_dentro", true);
    }

    /** Si muere dentro del cuento, reaparece en la hoguera del inicio del cuento (no en su cama ni en el pueblo). */
    @SubscribeEvent
    public static void reaparecer(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) {
        if (e.isEndConquered() || !(e.getEntity() instanceof ServerPlayer sp)) return;
        if (!datos(sp).contains("vuelta")) return;
        ServerLevel cuento = sp.server.getLevel(DIM);
        if (datos(sp).getBoolean("murio_dentro") && cuento != null) {
            datos(sp).remove("murio_dentro");
            if (sp.level() != cuento) sp.teleportTo(cuento, 0.5 + (sp.getRandom().nextInt(3) - 1), 65, 0.5, 180f, 0f);
            PacketDistributor.sendToPlayer(sp, new RedCuentos.EnCuento(datos(sp).getString("cuento"), false));
            PacketDistributor.sendToPlayer(sp, new RedCuentos.Fundido(0, 4, 14, "La hoguera te devuelve al cuento"));
            cuento.sendParticles(Particulas.DESTELLO.get(), 0.5, 66, -2.5, 2, 0.2, 0.2, 0.2, 0);
            PacketDistributor.sendToPlayersNear(cuento, null, 0.5, 65, -2.5, 96, new RedCuentos.AnillosLuz(new BlockPos(0, 65, -3), datos(sp).getString("cuento"), 60, true));
            cuento.playSound(null, new BlockPos(0, 65, -3), Sonidos.HOGUERA_ACTIVAR.get(), SoundSource.BLOCKS, 0.8f, 1.2f);
            if (!sp.getInventory().contains(st -> st.is(Registro.BRASA.get()))) sp.getInventory().placeItemBackInInventory(new ItemStack(Registro.BRASA.get()));
            return;
        }
        VIAJES.add(new Viaje(sp, sp.server.getTickCount() + 2));
    }

    /** Al salir del cuento, el punto de reaparición vuelve a ser el de antes (su cama, o ninguno). */
    private static void devolverReaparicion(ServerPlayer p) {
        CompoundTag a = datos(p).getCompound("reaparicion");
        datos(p).remove("reaparicion");
        if (a.contains("pos"))
            p.setRespawnPosition(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(a.getString("dim"))), BlockPos.of(a.getLong("pos")), a.getFloat("ang"), a.getBoolean("forzado"), false);
        else if (p.getRespawnDimension() == DIM) p.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, null, 0f, false, false);
    }

    private static void volver(ServerPlayer p) {
        CompoundTag d = datos(p).getCompound("vuelta");
        MinecraftServer s = p.server;
        ServerLevel n = d.contains("dim") ? s.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(d.getString("dim")))) : null;
        if (n == null) n = s.overworld();
        BlockPos b = d.contains("x") ? new BlockPos(d.getInt("x"), d.getInt("y"), d.getInt("z")) : n.getSharedSpawnPos();
        p.teleportTo(n, b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, p.getYRot(), 0f);
        datos(p).remove("vuelta");
        devolverReaparicion(p);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(Registro.BRASA.get()) || p.getInventory().getItem(i).is(Registro.HOJA.get())) p.getInventory().setItem(i, ItemStack.EMPTY);   // solo sirven dentro
        CatalogoCuentos.Cuento hecho = CatalogoCuentos.porId(datos(p).getString("cuento"));
        if (COMPLETADOS.remove(p.getUUID()) && hecho != null) {
            AVISOS.add(new Aviso(p, s.getTickCount() + 70, hecho.titulo(), "Cuento completado"));
            ObjetosDiarios.premioCuento(p, hecho.id());   // la primera vez: un corazón de brasa
        }
        if (esAsiento(n.getBlockState(b))) SENTAR.add(new Sentar(p, b, s.getTickCount() + 4));   // despierta sentado en su tronco (tras llegar del todo)
    }
}
