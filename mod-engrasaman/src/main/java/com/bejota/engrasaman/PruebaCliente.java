package com.bejota.engrasaman;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Prueba en la nube del juego de verdad (-Dengrasaman.pruebacliente=true): entra al mundo, se pone la rana, camina de
 * frente y de lado, se agacha, y saca capturas en run/screenshots; luego cierra el juego.
 */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class PruebaCliente {
    private PruebaCliente() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);
    private static int t = -1;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("engrasaman.pruebacliente")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (mc.screen != null) mc.setScreen(null);
        t++;
        if (t == 1) {
            LOG.info("PRUEBA CLIENTE: en el mundo");
            var srv = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                if (sp == null) return;
                sp.setData(Engrasaman.PUESTO.get(), true);
                sp.refreshDimensions();
                Red.avisarTodos(sp);
                var nivel = sp.serverLevel();
                nivel.setDayTime(6000);
                nivel.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, srv);
                nivel.setWeatherParameters(6000, 0, false, false);
                // plataforma de pasto en el aire, para que la cámara no choque con nada
                int bx = sp.getBlockX(), bz = sp.getBlockZ(), by = 200;
                for (int x = -25; x <= 25; x++) for (int z = -25; z <= 25; z++)
                    nivel.setBlockAndUpdate(new net.minecraft.core.BlockPos(bx + x, by, bz + z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                sp.teleportTo(bx + 0.5, by + 1, bz + 0.5);
            });
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.hideGui = true;
        }
        if (t >= 2 && t < 50) { mc.player.setYRot(0); mc.player.setXRot(15); }
        // de frente
        foto(t, 60, "1-quieto-frente");
        if (t == 70) mc.options.keyUp.setDown(true);
        for (int i = 0; i < 6; i++) foto(t, 90 + i * 2, "2-camina-frente-" + i);
        if (t == 105) mc.options.keyUp.setDown(false);
        // de lado (la rana girada 90 grados frente a la cámara)
        if (t == 110) DibujoJugador.giroPrueba = 90;
        foto(t, 125, "3-quieto-lado");
        if (t == 126) DibujoJugador.giroPrueba = -90;
        foto(t, 128, "3b-lado-baston");
        if (t == 129) DibujoJugador.giroPrueba = 90;
        if (t == 130) mc.options.keyUp.setDown(true);
        for (int i = 0; i < 8; i++) foto(t, 150 + i * 2, "4-camina-lado-" + i);
        if (t == 168) mc.options.keyUp.setDown(false);
        // agachado, de lado
        if (t == 175) mc.options.keyShift.setDown(true);
        foto(t, 190, "5-agachado-lado");
        if (t == 191) DibujoJugador.giroPrueba = -90;
        foto(t, 193, "5b-agachado-lado-baston");
        if (t == 194) DibujoJugador.giroPrueba = 0;
        foto(t, 196, "5c-agachado-frente");
        if (t == 197) DibujoJugador.giroPrueba = 90;
        if (t == 195) mc.options.keyUp.setDown(true);
        foto(t, 210, "6-agachado-camina-lado");
        if (t == 215) { mc.options.keyUp.setDown(false); mc.options.keyShift.setDown(false); }
        // de espaldas
        if (t == 220) DibujoJugador.giroPrueba = 180;
        foto(t, 235, "7-espalda");
        // primera persona: los brazos de la rana (quieto y dando un golpe)
        if (t == 245) { DibujoJugador.giroPrueba = 0; mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; mc.player.setXRot(20); }
        foto(t, 255, "8-primera-persona");
        if (t == 258) mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        foto(t, 260, "9-primera-persona-golpe");
        // mirando abajo, de lado, para la cabeza
        if (t == 265) { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.options.hideGui = true; DibujoJugador.giroPrueba = 90; }
        if (t >= 265) mc.player.setXRot(10);
        if (t == 266) DibujoJugador.pitchPrueba = 40;    // la rana mira abajo
        foto(t, 280, "a-mira-abajo-lado");
        if (t == 285) DibujoJugador.pitchPrueba = -40;   // la rana mira arriba
        foto(t, 295, "b-mira-arriba-lado");
        if (t == 297) DibujoJugador.pitchPrueba = Float.NaN;
        // de frente: la cabeza y las pupilas siguen la mirada
        if (t == 300) DibujoJugador.giroPrueba = 0;
        if (t == 301) DibujoJugador.yawPrueba = 40;
        foto(t, 310, "c-mira-a-su-derecha");
        if (t == 312) DibujoJugador.yawPrueba = -40;
        foto(t, 320, "d-mira-a-su-izquierda");
        if (t == 322) { DibujoJugador.yawPrueba = 0; DibujoJugador.pitchPrueba = -40; }
        foto(t, 330, "e-mira-arriba-frente");
        if (t == 332) DibujoJugador.pitchPrueba = 40;
        foto(t, 340, "f-mira-abajo-frente");
        // objetos en las manos: espada y antorcha, de frente, de lado y golpeando
        if (t == 345) {
            DibujoJugador.pitchPrueba = Float.NaN;
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                if (sp == null) return;
                sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
                sp.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
            });
        }
        foto(t, 355, "g-objetos-frente");
        if (t == 356) DibujoJugador.giroPrueba = -90;
        foto(t, 360, "h-objetos-lado-espada");
        if (t == 362) mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        foto(t, 364, "i-golpe-lado");
        if (t == 366) DibujoJugador.giroPrueba = 90;
        foto(t, 370, "j-objetos-lado-antorcha");
        // variante con bastón, tamaño pequeño y grande, objetos grandes
        if (t == 375) mc.player.connection.sendCommand("engrasaman variante baston");
        if (t == 376) { DibujoJugador.giroPrueba = 0; }
        foto(t, 385, "k-variante-baston-con-espada");
        if (t == 386) {
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) { sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); sp.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY); } });
        }
        foto(t, 395, "l-variante-baston");
        if (t == 396) mc.player.connection.sendCommand("engrasaman variante pipa");
        if (t == 398) mc.player.connection.sendCommand("engrasaman tamano 0.5");
        foto(t, 410, "m-tamano-0.5");
        if (t == 412) mc.player.connection.sendCommand("engrasaman tamano 2");
        foto(t, 425, "n-tamano-2");
        if (t == 427) {
            mc.player.connection.sendCommand("engrasaman tamano 1");
            mc.player.connection.sendCommand("engrasaman objeto 2");
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD)); });
        }
        foto(t, 440, "o-objeto-2");
        if (t == 441) LOG.info("PRUEBA CLIENTE tamaño final {}x{}", mc.player.getBbWidth(), mc.player.getBbHeight());
        // Embarraman: el mismo modelo en negativo
        if (t == 445) { mc.player.connection.sendCommand("engrasaman objeto 1"); mc.player.connection.sendCommand("engrasaman forma embarraman");
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); });
            DibujoJugador.giroPrueba = 0; }
        foto(t, 460, "p-embarraman-frente");
        if (t == 461) DibujoJugador.giroPrueba = 90;
        foto(t, 470, "q-embarraman-lado");
        if (t == 472) { DibujoJugador.giroPrueba = 0; mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; mc.player.setXRot(20); }
        foto(t, 482, "r-embarraman-primera-persona");
        if (t == 484) { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.options.hideGui = true; mc.player.connection.sendCommand("engrasaman forma engrasaman"); }
        foto(t, 495, "s-vuelve-engrasaman");
        if (t == 500) {
            LOG.info("PRUEBA CLIENTE OK: tamaño del jugador {}x{}, ojos a {}", mc.player.getBbWidth(), mc.player.getBbHeight(), mc.player.getEyeHeight());
            mc.stop();
        }
    }

    private static void foto(int t, int cuando, String nombre) {
        if (t != cuando) return;
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, nombre + ".png", mc.getMainRenderTarget(), c -> LOG.info("PRUEBA CLIENTE foto {}", nombre));
    }
}
