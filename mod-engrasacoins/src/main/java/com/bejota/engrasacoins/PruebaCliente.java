package com.bejota.engrasacoins;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Prueba en la nube con el juego de verdad (-Dengrasacoins.pruebacliente=true): la hoguera de los cuentos, con capturas. */
@EventBusSubscriber(modid = EngrasaCoins.MODID, value = Dist.CLIENT)
public final class PruebaCliente {
    private PruebaCliente() {}

    private static final Logger LOG = LoggerFactory.getLogger(EngrasaCoins.MODID);
    private static int t = -1, espera = 0;
    private static ArmorStand camara;
    private static BlockPos fuego;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("engrasacoins.pruebacliente")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            // pantallas de aviso antes de entrar (p. ej. mundo con dimensiones de datapack): pulsar seguir
            espera++;
            if (mc.screen != null && espera % 40 == 0) {
                LOG.info("PRUEBA C pantalla antes de entrar: {} \"{}\"", mc.screen.getClass().getName(), mc.screen.getTitle().getString());
                for (var w : mc.screen.children()) {
                    if (w instanceof net.minecraft.client.gui.components.Button b) {
                        String m = b.getMessage().getString().toLowerCase();
                        LOG.info("PRUEBA C   botón: {}", m);
                        if (!m.contains("backup") && !m.contains("cancel") && !m.contains("back") && (m.contains("proceed") || m.contains("load") || m.contains("continue") || m.contains("yes") || m.contains("ok") || m.contains("i understand") || m.contains("know what"))) {
                            b.onPress();
                            break;
                        }
                    }
                }
            }
            return;
        }
        t++;
        var srv = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (t == 1) {
            if (mc.screen != null) mc.setScreen(null);
            srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                var n = sp.serverLevel();
                n.setDayTime(13200);
                n.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, srv);
                n.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, srv);
                n.setWeatherParameters(6000, 0, false, false);
                int bx = sp.getBlockX(), bz = sp.getBlockZ();
                for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) {
                    n.setBlockAndUpdate(new BlockPos(bx + x, 199, bz + z), Blocks.DIRT.defaultBlockState());
                    n.setBlockAndUpdate(new BlockPos(bx + x, 200, bz + z), Blocks.GRASS_BLOCK.defaultBlockState());
                }
                sp.teleportTo(bx + 0.5, 201, bz + 0.5);
                sp.setYRot(0);
                sp.connection.teleport(bx + 0.5, 201, bz + 0.5, 0f, 0f);
            });
        }
        if (t == 20) srv.execute(() -> {   // como admin (en un mundo sin trucos el jugador no puede usar el comando)
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "cuento prueba");
        });
        if (t == 26) {
            fuego = BlockPos.containing(mc.player.position()).relative(Direction.SOUTH, 5);
            LOG.info("PRUEBA C hoguera en {}: {}", fuego, mc.level.getBlockState(fuego));
            // acercarse al narrador
            Villager v = narrador(mc);
            if (v != null) srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                Vec3 a = v.position().add(-1.6, 0, 0);
                float yaw = (float) Math.toDegrees(Math.atan2(-(v.getX() - a.x), v.getZ() - a.z));
                sp.connection.teleport(a.x, a.y, a.z, yaw, 8f);
            });
        }
        if (t == 34) {
            Villager v = narrador(mc);
            LOG.info("PRUEBA C narrador: {}", v != null);
            if (v != null) mc.gameMode.interact(mc.player, v, InteractionHand.MAIN_HAND);
        }
        foto(t, 44, "cuento-1-narrador");
        if (t == 46) {
            boolean libro = mc.player.getMainHandItem().is(Registro.LIBRO.get());
            LOG.info("PRUEBA C libro en la mano: {} ({})", libro, mc.player.getMainHandItem());
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camara.setInvisible(true);
            mc.options.hideGui = true;
        }
        if (camara != null && t < 268) {
            mirar(new Vec3(fuego.getX() + 4.5, fuego.getY() + 2.4, fuego.getZ() + 4.0), Vec3.atCenterOf(fuego).add(0, -0.1, 0));
            if (t == 48) mc.setCameraEntity(camara);
        }
        foto(t, 56, "cuento-2-hoguera");
        if (t == 58) {   // al lado del tronco norte
            BlockPos tronco = fuego.relative(Direction.NORTH, 2);
            srv.execute(() -> srv.getPlayerList().getPlayer(id).connection.teleport(tronco.getX() + 0.5, tronco.getY(), tronco.getZ() - 0.8, 180f, 30f));
        }
        if (t == 64) {
            BlockPos tronco = fuego.relative(Direction.NORTH, 2);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(tronco).add(0, 0.5, 0), Direction.UP, tronco, false));
        }
        if (t == 74) LOG.info("PRUEBA C sentado: {}", mc.player.getVehicle() instanceof Asiento);
        foto(t, 76, "cuento-3-sentado");
        if (t == 80) {
            mc.setCameraEntity(mc.player);
            mc.options.hideGui = false;
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (t == 86) LOG.info("PRUEBA C pantalla del libro: {}", mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName());
        foto(t, 90, "cuento-4-libro");
        if (t == 94 && mc.screen instanceof ClienteCuentos.Libro l) l.irA(Cuentos.PAGINAS.size() - 1);
        foto(t, 100, "cuento-5-libro-final");
        if (t == 104) {
            if (mc.screen instanceof ClienteCuentos.Libro l) l.pulsarAccion();
            mc.setCameraEntity(camara);
            mc.options.hideGui = false;
        }
        if (t >= 110 && t <= 340 && (t % 6 == 0 || (t >= 196 && t <= 250 && t % 2 == 0) || (t >= 300 && t % 2 == 0))) foto(t, t, String.format("rit-%03d", t));
        if (t >= 366 && t <= 488 && t % 2 == 0) foto(t, t, String.format("vue-%03d", t));
        if (t == 268) { mc.setCameraEntity(mc.player); camara = null; }
        if (t == 300) LOG.info("PRUEBA C en la dimensión del cuento: {}", mc.level.dimension() == Cuentos.DIM);
        foto(t, 347, "cuento-7-dimension");
        if (t == 348) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        foto(t, 352, "cuento-7b-dimension-fuera");
        if (t == 354) { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND); }
        foto(t, 362, "cuento-8-despertar");
        if (t == 366 && mc.screen instanceof ClienteCuentos.Libro l) l.pulsarAccion();
        
        if (t == 470) LOG.info("PRUEBA C de vuelta: dimensión {}, sentado {}", mc.level.dimension().location(), mc.player.getVehicle() instanceof Asiento);
        if (t == 492) {
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camara.setInvisible(true);
            mc.options.hideGui = true;
            mc.setCameraEntity(camara);
        }
        if (t >= 492 && camara != null) mirar(new Vec3(fuego.getX() + 4.5, fuego.getY() + 2.4, fuego.getZ() + 4.0), Vec3.atCenterOf(fuego));
        foto(t, 506, "cuento-10-vuelta");
        if (t == 516) { LOG.info("PRUEBA C fin"); mc.stop(); }
    }

    private static Villager narrador(Minecraft mc) {
        for (var en : mc.level.entitiesForRendering()) if (en instanceof Villager v && v.hasCustomName() && v.getCustomName().getString().startsWith("Narrador")) return v;
        return null;
    }

    private static void mirar(Vec3 desde, Vec3 hacia) {
        camara.setPos(desde.x, desde.y, desde.z);
        camara.xo = desde.x; camara.yo = desde.y; camara.zo = desde.z; camara.xOld = desde.x; camara.yOld = desde.y; camara.zOld = desde.z;
        Vec3 d = hacia.subtract(desde);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        camara.setYRot(yaw); camara.yRotO = yaw; camara.setYHeadRot(yaw); camara.yHeadRotO = yaw;
        camara.setXRot(pitch); camara.xRotO = pitch;
    }

    private static void foto(int t, int cuando, String nombre) {
        if (t != cuando) return;
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, nombre + ".png", mc.getMainRenderTarget(), c -> {});
    }
}
