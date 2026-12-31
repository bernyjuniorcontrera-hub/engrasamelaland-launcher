package com.bejota.engrasaman;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameRules;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Prueba en la nube del modelo de Engrasaman en Customizable Player Models (-Dengrasaman.pruebacpm=true): carga el
 * proyecto run/player_models/Engrasaman.cpmproject con el editor de CPM, lo pone como en "Test in game", y saca capturas
 * desde una cámara aparte (de frente, de lado, caminando y con bailes de Emotecraft).
 */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class PruebaCPM {
    private PruebaCPM() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);
    private static int t = -1;
    private static ArmorStand camara;
    private static boolean camaraLibre = true;
    private static double angulo = 0;   // 0 = de frente, 90 = de lado
    private static Object editor;
    private static CompletableFuture<?> carga;
    private static String baile = "";

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("engrasaman.pruebacpm")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        if (mc.screen != null) mc.setScreen(null);
        t++;
        if (t == 1) {
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> {
                ServerPlayer sp = srv.getPlayerList().getPlayer(id);
                if (sp == null) return;
                var nivel = sp.serverLevel();
                nivel.setDayTime(6000);
                nivel.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, srv);
                nivel.setWeatherParameters(6000, 0, false, false);
                int bx = sp.getBlockX(), bz = sp.getBlockZ();
                for (int x = -25; x <= 25; x++) for (int z = -25; z <= 25; z++)
                    nivel.setBlockAndUpdate(new net.minecraft.core.BlockPos(bx + x, 200, bz + z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                sp.teleportTo(bx + 0.5, 201, bz + 0.5);
            });
            mc.options.hideGui = true;
        }
        if (t >= 2 && t < 60) { mc.player.setYRot(0); mc.player.setXRot(0); mc.player.yBodyRot = 0; mc.player.yHeadRot = 0; }
        if (t == 70) contarBailes();
        if (t == 60) mc.player.connection.sendCommand("engrasaman ponerme");   // la rana de GeckoLib de nuestro mod
        if (t == 62) {
            camara = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camara.setInvisible(true);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setCameraEntity(camara);
        }
        if (camara != null && camaraLibre) mirar(mc);
        foto(t, 100, "cpm-1-frente");
        if (t == 101) angulo = 90;
        foto(t, 106, "cpm-2-lado");
        if (t == 107) angulo = 180;
        foto(t, 112, "cpm-3-espalda");
        if (t == 113) angulo = 90;
        if (t >= 113 && t <= 116) { mc.options.keyShift.setDown(true); mc.player.setShiftKeyDown(true); mc.player.setPose(net.minecraft.world.entity.Pose.CROUCHING); }
        foto(t, 116, "cpm-7-agachado-lado");
        if (t == 117) { mc.options.keyShift.setDown(false); mc.player.setShiftKeyDown(false); mc.player.setPose(net.minecraft.world.entity.Pose.STANDING); }
        // para caminar la cámara vuelve al jugador (si no, Minecraft no lo deja moverse): vista de frente con F5
        if (t == 118) { mc.setCameraEntity(mc.player); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); camaraLibre = false; }
        if (t == 120) mc.options.keyUp.setDown(true);
        if (t == 121) angulo = 0;
        for (int i = 0; i < 6; i++) foto(t, 128 + i * 2, "cpm-4-camina-frente-" + i);
        if (t == 145) { mc.options.keyUp.setDown(false); mc.options.setCameraType(CameraType.FIRST_PERSON); mc.setCameraEntity(camara); camaraLibre = true; }
        // con espada en la mano: la pipa pasa a la boca y el brazo baja
        if (t == 147) { mano(mc, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD)); otraMano(mc, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH)); }
        if (t == 148) angulo = 0;
        foto(t, 152, "cpm-6-espada-frente");
        if (t == 153) angulo = 90;
        foto(t, 157, "cpm-6-espada-lado");
        if (t == 158) { mano(mc, net.minecraft.world.item.ItemStack.EMPTY); otraMano(mc, net.minecraft.world.item.ItemStack.EMPTY); }
        if (t == 158) angulo = 30;
        String[] bailes = {"Dab", "Take the L", "Orange Justice", "Hug", "Sit", "Naruto", "Twerk", "The floss"};
        for (int i = 0; i < bailes.length; i++) {
            int t0 = 165 + i * 40;
            if (t == t0) bailar(bailes[i]);
            if (t == t0 + 22) foto(t, t, "cpm-5-baile-" + i + "-" + bailes[i].replace(' ', '_'));
        }
        // bailes con la rana de otros tamaños y la antorcha en la mano izquierda
        int f = 165 + bailes.length * 40;
        if (t == f + 1) { mc.player.connection.sendCommand("engrasaman tamano 2"); angulo = 30; }
        if (t == f + 5) bailar("Sit");
        if (t == f + 27) foto(t, t, "cpm-8-grande-sit");
        if (t == f + 35) bailar("Dab");
        if (t == f + 57) foto(t, t, "cpm-8-grande-dab");
        if (t == f + 65) mc.player.connection.sendCommand("engrasaman tamano 0.5");
        if (t == f + 67) bailar("Sit");
        if (t == f + 89) foto(t, t, "cpm-8-chica-sit");
        if (t == f + 95) { mc.player.connection.sendCommand("engrasaman tamano 1"); otraMano(mc, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH)); angulo = -50; }
        foto(t, f + 101, "cpm-9-antorcha");
        // Embarraman, con su propio modelo (/engrasaman forma embarraman). Primero un baile corto: corta el "Sit", que se repite sin fin
        if (t == f + 103) { otraMano(mc, net.minecraft.world.item.ItemStack.EMPTY); mc.player.connection.sendCommand("engrasaman forma embarraman"); angulo = 30; bailar("Dab"); }
        foto(t, f + 125, "cpm-c-embarraman-dab");
        int ini = f + 175;
        if (t == ini) angulo = 0;
        foto(t, ini + 6, "cpm-a-embarraman-frente");
        if (t == ini + 7) angulo = 90;
        foto(t, ini + 12, "cpm-b-embarraman-lado");
        if (t == ini + 13) angulo = 30;
        foto(t, ini + 18, "cpm-c-embarraman-tres-cuartos");
        if (t == ini + 19) { DibujoJugador.yawPrueba = 45; angulo = 0; }
        foto(t, ini + 23, "cpm-c-embarraman-mira-lado");
        if (t == ini + 24) { DibujoJugador.yawPrueba = 0; angulo = 150; }
        foto(t, ini + 28, "cpm-c-embarraman-espalda");
        if (t == ini + 29) { angulo = 30; mano(mc, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD)); }
        foto(t, ini + 34, "cpm-c-embarraman-espada");
        // sentado de verdad (montado, como en la hoguera) leyendo un libro
        if (t == ini + 35) {
            mano(mc, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK));
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> {
                var sp = srv.getPlayerList().getPlayer(id);
                if (sp == null) return;
                var asiento = new net.minecraft.world.entity.decoration.ArmorStand(sp.serverLevel(), sp.getX(), sp.getY() - 1.7, sp.getZ());
                asiento.setInvisible(true); asiento.setNoGravity(true);
                sp.serverLevel().addFreshEntity(asiento);
                sp.startRiding(asiento, true);
            });
        }
        foto(t, ini + 45, "cpm-c-embarraman-sentado");
        if (t == ini + 46) {
            mano(mc, net.minecraft.world.item.ItemStack.EMPTY);
            var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
            srv.execute(() -> { var sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.stopRiding(); });
        }
        if (t == ini + 60) { mc.setCameraEntity(mc.player); camaraLibre = false; mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.options.keyUp.setDown(true); }
        for (int i = 0; i < 3; i++) foto(t, ini + 69 + i * 3, "cpm-c-embarraman-camina-" + i);
        if (t == ini + 77) mc.options.keyUp.setDown(false);
        if (t == ini + 80) { mc.options.setCameraType(CameraType.FIRST_PERSON); mc.options.hideGui = false; mc.player.setXRot(20); }
        foto(t, ini + 88, "cpm-d-embarraman-brazo");
        if (t == ini + 92) { LOG.info("PRUEBA CPM OK"); mc.stop(); }
    }

    /** La cámara (un soporte invisible) da vueltas alrededor del jugador a 3,2 bloques, mirándolo. */
    private static void mirar(Minecraft mc) {
        var p = mc.player;
        double a = Math.toRadians(p.yBodyRot + angulo);
        double dx = -Math.sin(a) * 3.2, dz = Math.cos(a) * 3.2;
        double x = p.getX() + dx, y = p.getY() + 0.2, z = p.getZ() + dz;
        camara.setPos(x, y, z);
        camara.xo = x; camara.yo = y; camara.zo = z; camara.xOld = x; camara.yOld = y; camara.zOld = z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-(p.getX() - x), p.getZ() - z)));
        camara.setYRot(yaw); camara.yRotO = yaw; camara.setYHeadRot(yaw); camara.yHeadRotO = yaw;
        camara.setXRot(8); camara.xRotO = 8;
    }

    private static Object ui() throws Exception {
        Class<?> ui = Class.forName("com.tom.cpl.gui.UI");
        return Proxy.newProxyInstance(ui.getClassLoader(), new Class<?>[]{ui}, (o, m, a) -> {
            String n = m.getName();
            if (n.equals("executeLater")) { ((Runnable) a[0]).run(); return null; }
            if (n.startsWith("i18n")) return String.valueOf(a[0]);
            if (n.equals("toString")) return "UIPrueba";
            if (n.equals("hashCode")) return 1;
            if (n.equals("equals")) return o == a[0];
            if (n.contains("Error") || n.contains("Exception") || n.contains("Message")) LOG.info("PRUEBA CPM ui {} {}", n, a == null ? "" : java.util.Arrays.toString(a));
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false;
            if (r == int.class || r == long.class || r == float.class || r == double.class) return 0;
            return null;
        });
    }

    private static Object uiObj;

    private static void cargar(Minecraft mc) {
        try {
            File f = new File(mc.gameDirectory, "player_models/Engrasaman.cpmproject");
            LOG.info("PRUEBA CPM proyecto {} existe {}", f, f.exists());
            uiObj = ui();
            Class<?> ed = Class.forName("com.tom.cpm.shared.editor.Editor");
            editor = ed.getConstructor().newInstance();
            ed.getMethod("setUI", Class.forName("com.tom.cpl.gui.UI")).invoke(editor, uiObj);
            carga = (CompletableFuture<?>) ed.getMethod("load", File.class).invoke(editor, f);
        } catch (Throwable ex) {
            LOG.error("PRUEBA CPM FALLO al cargar", ex);
        }
    }

    private static void ponerModelo() {
        try {
            if (carga != null) carga.get(20, java.util.concurrent.TimeUnit.SECONDS);
            Class<?> ed = Class.forName("com.tom.cpm.shared.editor.Editor");
            Object enc = ed.getField("animEnc").get(editor);
            if (enc == null) {
                Class<?> gf = Class.forName("com.tom.cpm.shared.editor.util.GetFreeSkinSlots");
                ed.getField("animEnc").set(editor, gf.getMethod("getDefault", ed).invoke(null, editor));
            }
            boolean ok = (Boolean) Class.forName("com.tom.cpm.shared.editor.Exporter")
                    .getMethod("exportTempModel", ed, Class.forName("com.tom.cpl.gui.UI")).invoke(null, editor, uiObj);
            Object cfg = Class.forName("com.tom.cpm.shared.config.ModConfig").getMethod("getCommonConfig").invoke(null);
            cfg.getClass().getMethod("setString", String.class, String.class).invoke(cfg, "selectedModel", ".temp.cpmmodel");
            cfg.getClass().getMethod("save").invoke(cfg);
            Class<?> mca = Class.forName("com.tom.cpm.shared.MinecraftClientAccess");
            Object acc = mca.getMethod("get").invoke(null);
            LOG.info("PRUEBA CPM exportado {} servidor {}", ok, mca.getMethod("getServerSideStatus").invoke(acc));
            mca.getMethod("sendSkinUpdate").invoke(acc);
        } catch (Throwable ex) {
            LOG.error("PRUEBA CPM FALLO al poner el modelo", ex);
        }
    }

    private static void contarBailes() {
        try {
            Class<?> api = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteAPI");
            java.util.List<String> n = new java.util.ArrayList<>();
            for (Object anim : (java.util.Collection<?>) api.getMethod("clientEmoteList").invoke(null))
                n.add(String.valueOf(((java.util.Map<?, ?>) anim.getClass().getField("extraData").get(anim)).get("name")).replace("\"", ""));
            LOG.info("PRUEBA CPM hay {} bailes: {}", n.size(), n);
        } catch (Throwable e) { LOG.info("PRUEBA CPM no pude contar los bailes: {}", e.toString()); }
    }

    private static void bailar(String nombre) {
        try {
            Class<?> api = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteAPI");
            for (Object anim : (java.util.Collection<?>) api.getMethod("clientEmoteList").invoke(null)) {
                Object extra = anim.getClass().getField("extraData").get(anim);
                String n = String.valueOf(((java.util.Map<?, ?>) extra).get("name")).replace("\"", "");
                if (n.equalsIgnoreCase(nombre)) {
                    boolean ok = (Boolean) api.getMethod("playEmote", Class.forName("dev.kosmx.playerAnim.core.data.KeyframeAnimation")).invoke(null, anim);
                    LOG.info("PRUEBA CPM baile {} -> {}", nombre, ok);
                    return;
                }
            }
            LOG.info("PRUEBA CPM baile {} no está en la lista", nombre);
        } catch (Throwable ex) {
            LOG.info("PRUEBA CPM sin bailes: {}", ex.toString());
        }
    }

    private static void mano(Minecraft mc, net.minecraft.world.item.ItemStack cosa) {
        var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, cosa); });
    }

    private static void otraMano(Minecraft mc, net.minecraft.world.item.ItemStack cosa) {
        var srv = mc.getSingleplayerServer(); var id = mc.player.getUUID();
        srv.execute(() -> { ServerPlayer sp = srv.getPlayerList().getPlayer(id); if (sp != null) sp.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, cosa); });
    }

    private static void foto(int t, int cuando, String nombre) {
        if (t != cuando) return;
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, nombre + ".png", mc.getMainRenderTarget(), c -> LOG.info("PRUEBA CPM foto {}", nombre));
    }
}
