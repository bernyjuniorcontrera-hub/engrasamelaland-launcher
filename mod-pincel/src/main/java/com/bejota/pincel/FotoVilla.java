package com.bejota.pincel;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Solo para la nube: entra al mundo con la villa hecha y saca fotos y panoramas de 6 caras desde varios puntos. */
@EventBusSubscriber(modid = PincelMedieval.MODID, value = Dist.CLIENT)
public final class FotoVilla {
    private FotoVilla() {}
    private static final Logger LOG = LoggerFactory.getLogger("pincelmedieval");
    private static int t, n;
    private static long desde;
    private static int[] f;
    /** nombre, dx, dy, dz, hora: seis caras de 90 grados, cada una cargada del todo antes de la foto */
    private static final Object[][] TOMAS = {
        {"a", 16, 5, 6, 9500}, {"b", 22, 11, -14, 9500}, {"c", -16, 6, -12, 9500}, {"d", 13, 4, -9, 9500},
    };

    @SubscribeEvent
    public static void tic(ClientTickEvent.Post e) {
        if (!Boolean.getBoolean("pincel.panorama")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
        try {
            if (f == null) {
                String[] p = Files.readString(Path.of("fuente.txt")).trim().split(" ");
                f = new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
                orden("gamemode spectator @a"); orden("gamerule doDaylightCycle false"); orden("gamerule doWeatherCycle false"); orden("weather clear"); orden("gamerule doMobSpawning false");
                mc.options.hideGui = true;
                mc.options.pauseOnLostFocus = false;
            }
            if (mc.screen != null) mc.setScreen(null);
            if (n >= TOMAS.length * 6) { if (++t > 60) { LOG.info("FOTOS LISTAS"); mc.stop(); } return; }
            mc.gameRenderer.setPanoramicMode(true);
            Object[] o = TOMAS[n / 6];
            int k = n % 6;
            float giro = k < 4 ? k * 90f : 0f, alto = k == 4 ? -90f : k == 5 ? 90f : 0f;
            if (t++ == 0) {
                desde = System.currentTimeMillis();
                if (k == 0) {
                    orden("time set " + o[4]);
                    orden("tp @a " + (f[0] + (int) o[1] + 0.5) + " " + (f[1] + (int) o[2]) + " " + (f[2] + (int) o[3] + 0.5));
                }
            }
            mc.player.setYRot(giro); mc.player.setXRot(alto); mc.player.yRotO = giro; mc.player.xRotO = alto; mc.player.setYHeadRot(giro);
            long va = System.currentTimeMillis() - desde;
            if (va < (n == 0 ? 90000 : k == 0 ? 15000 : 7000) || va < 120000 && !mc.levelRenderer.hasRenderedAllSections()) return;
            File d = new File("fotos/" + o[0]);
            d.mkdirs();
            Screenshot.grab(d, "panorama_" + k + ".png", mc.getMainRenderTarget(), c -> {});
            LOG.info("FOTO {} {} a los {} ms", o[0], k, va);
            n++; t = 0;
        } catch (Throwable ex) { LOG.error("FOTO FALLO", ex); n = TOMAS.length * 6; }
    }

    private static void orden(String c) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c));
    }
}
