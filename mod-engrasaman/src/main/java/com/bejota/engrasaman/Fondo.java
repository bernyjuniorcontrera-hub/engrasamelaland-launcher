package com.bejota.engrasaman;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Grabación del fondo del menú (-Dengrasaman.fondo=true): Engrasaman sentado en un tronco junto a la hoguera grande
 * (la de Engrasacoins, con /cuento plaza), leyendo el libro del cuento, de noche, con la cámara quieta.
 * El juego va a cámara lenta (/tick rate) y se saca una captura por tick: en run/screenshots/ quedan (fondo-fNNNN.png) los
 * fotogramas, que luego se juntan a 20 por segundo.
 */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class Fondo {
    private Fondo() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);
    /** Cuántos fotogramas (a 20 por segundo): 12 s, de los que salen 10 s en bucle. */
    static final int FOTOGRAMAS = Integer.getInteger("engrasaman.fondo.fotogramas", 240);
    private static int t = -1, grabados = -1, espera = 0;
    private static BlockPos plaza;
    private static ArmorStand camara;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("engrasaman.fondo")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            // el mundo viene de un servidor con mods: Minecraft pregunta si hacer copia; se carga sin copia
            if (mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen pc)
                for (var w : pc.children())
                    if (w instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                            && tc.getKey().equals("selectWorld.backupJoinSkipButton")) { LOG.info("FONDO cargar sin copia"); b.onPress(); break; }
            // mientras no entra al mundo: qué pantalla hay (para ver si algo lo detiene)
            if (++espera % 400 == 0) {
                LOG.info("FONDO esperando ({}): pantalla {}", espera, mc.screen == null ? "ninguna" : mc.screen.getClass().getName());
                if (espera <= 2400) foto(0, 0, "fondo-espera-" + espera);
            }
            return;
        }
        if (mc.screen != null) mc.setScreen(null);
        t++;
        var srv = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (t == 1) srv.execute(() -> {
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            sp.setData(Engrasaman.PUESTO.get(), true);
            sp.refreshDimensions();
            Red.avisarTodos(sp);
            var n = sp.serverLevel();
            n.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, srv);
            n.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, srv);
            n.setWeatherParameters(6000, 0, false, false);
            n.setDayTime(18000);
            int bx = sp.getBlockX(), bz = sp.getBlockZ();
            for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) {
                n.setBlockAndUpdate(new BlockPos(bx + x, 198, bz + z), Blocks.DIRT.defaultBlockState());
                n.setBlockAndUpdate(new BlockPos(bx + x, 199, bz + z), Blocks.DIRT.defaultBlockState());
                n.setBlockAndUpdate(new BlockPos(bx + x, 200, bz + z), Blocks.GRASS_BLOCK.defaultBlockState());
            }
            sp.teleportTo(bx + 0.5, 201, bz + 0.5);
            plaza = new BlockPos(bx, 200, bz);
            srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), "cuento plaza");
            // bosque alrededor del claro: más abetos detrás, para que no se vea el borde del mundo
            for (int i = 0; i < 26; i++) {
                double a = i * 0.83 + (i % 3) * 0.4, r = 12 + (i % 4) * 3.5;
                int x = bx + (int) Math.round(Math.cos(a) * r), z = bz + (int) Math.round(Math.sin(a) * r);
                srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4).withSuppressedOutput(),
                        "place feature minecraft:spruce " + x + " 201 " + z);
            }
            var libro = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("engrasacoins", "libro_cuentos"));
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(libro));
            LOG.info("FONDO plaza en {} libro {}", plaza, libro);
        });
        // sentarse en el tronco del norte (mira al fuego, hacia el sur)
        if (t == 30) srv.execute(() -> {
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            sp.connection.teleport(plaza.getX() + 0.5, 201, plaza.getZ() - 1.5, 180f, 0f);
        });
        if (t == 36 && plaza != null) {
            BlockPos tronco = plaza.above().relative(Direction.NORTH, 3);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(tronco).add(0, 0.3, 0), Direction.UP, tronco, false));
        }
        if (t == 44) {
            LOG.info("FONDO sentado: {} leyendo: {}", mc.player.isPassenger(), RanaModelo.leyendo(mc.player));
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camara.setInvisible(true);
            mc.setCameraEntity(camara);
        }
        if (camara != null && plaza != null) {
            Vec3 c = Vec3.atBottomCenterOf(plaza.above());
            double cx = Double.parseDouble(System.getProperty("engrasaman.fondo.cam", "5.2,2.0,0.6").split(",")[0]);
            double cy = Double.parseDouble(System.getProperty("engrasaman.fondo.cam", "5.2,2.0,0.6").split(",")[1]);
            double cz = Double.parseDouble(System.getProperty("engrasaman.fondo.cam", "5.2,2.0,0.6").split(",")[2]);
            mirar(c.add(cx, cy, cz), c.add(1.0, 0.9, -1.4));
        }
        // fotos fijas para ver el encuadre
        foto(t, 60, "fondo-encuadre");
        // cámara lenta y a grabar cuando la hoja del libro está a mitad del ciclo (pasa la hoja en medio del bucle)
        if (t == 62) srv.execute(() -> {
            ServerPlayer sp = srv.getPlayerList().getPlayer(id);
            srv.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "tick rate " + System.getProperty("engrasaman.fondo.tps", "3"));
        });
        if (t > 70 && grabados < 0 && mc.level.getGameTime() % 200 == 100) grabados = 0;
        if (grabados >= 0 && grabados < FOTOGRAMAS) {
            Screenshot.grab(mc.gameDirectory, String.format("fondo-f%04d.png", grabados), mc.getMainRenderTarget(), m -> {});
            grabados++;
            if (grabados == FOTOGRAMAS) LOG.info("FONDO grabados {}", grabados);
        }
        if (grabados >= FOTOGRAMAS || t > 4000) { LOG.info("FONDO fin"); mc.stop(); }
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
