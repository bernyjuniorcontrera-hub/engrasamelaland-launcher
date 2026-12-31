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
    /** nombre, dx, dy, dz, giro, inclinación, hora, panorama (1) o foto (0) */
    private static final Object[][] TOMAS = {
        {"p-plaza", 0, 7, 0, 0f, 0f, 1000, 1}, {"p-plaza-tarde", 0, 7, 0, 0f, 0f, 12300, 1},
        {"p-techos", 0, 24, 0, 0f, 0f, 1000, 1}, {"p-techos-tarde", 0, 24, 0, 0f, 0f, 12300, 1},
        {"p-calle", 14, 3, 0, 0f, 0f, 1000, 1},
        {"f-sur", 0, 50, -120, 0f, 22f, 1000, 0}, {"f-norte", 0, 50, 120, 180f, 22f, 1000, 0},
        {"f-este", -120, 50, 0, -90f, 22f, 1000, 0}, {"f-oeste", 120, 50, 0, 90f, 22f, 1000, 0},
        {"f-esquina", -95, 42, -95, -45f, 18f, 12300, 0}, {"f-esquina2", 95, 42, 95, 135f, 18f, 12300, 0},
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
            if (n >= TOMAS.length) { if (++t > 60) { LOG.info("FOTOS LISTAS"); mc.stop(); } return; }
            Object[] o = TOMAS[n];
            if (t++ == 0) {
                desde = System.currentTimeMillis();
                orden("time set " + o[6]);
                orden("tp @a " + (f[0] + (int) o[1] + 0.5) + " " + (f[1] + (int) o[2]) + " " + (f[2] + (int) o[3] + 0.5) + " " + o[4] + " " + o[5]);
            }
            long va = System.currentTimeMillis() - desde;
            if (va < (n == 0 ? 90000 : 12000) || va < 150000 && !mc.levelRenderer.hasRenderedAllSections()) return;
            File d = new File("fotos/" + o[0]);
            d.mkdirs();
            if ((int) o[7] == 1) { mc.grabPanoramixScreenshot(d, 1024, 1024); }
            else Screenshot.grab(d, "foto.png", mc.getMainRenderTarget(), c -> {});
            LOG.info("FOTO {} a los {} ms", o[0], va);
            n++; t = 0;
        } catch (Throwable ex) { LOG.error("FOTO FALLO", ex); n = TOMAS.length; }
    }

    private static void orden(String c) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c));
    }
}
