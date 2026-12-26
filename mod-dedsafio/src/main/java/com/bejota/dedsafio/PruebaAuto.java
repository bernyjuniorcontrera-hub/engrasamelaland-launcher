package com.bejota.dedsafio;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Solo para pruebas en GitHub (variable DEDSAFIO_PRUEBA): crea un mundo plano, se agacha y camina
 * en tercera persona y saca capturas. Mismo guion que la prueba del mod original en Fabric 26.3.
 */
final class PruebaAuto {
    private static final List<Object> GUION = new ArrayList<>();
    private static int paso, espera, ticks;
    private static boolean mundoPedido;

    private PruebaAuto() {}

    static void activar() {
        if (System.getenv("DEDSAFIO_PRUEBA") == null) return;
        armarGuion();
        NeoForge.EVENT_BUS.addListener(PruebaAuto::tick);
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static void w(int t) { GUION.add(t); }
    private static void a(Runnable r) { GUION.add(r); }
    private static void foto(String n) { a(() -> Screenshot.grab(mc().gameDirectory, n + ".png", mc().getMainRenderTarget(), m -> {})); }
    private static void camara(CameraType c) { a(() -> mc().options.setCameraType(c)); }
    private static void tecla(String k, boolean abajo) {
        a(() -> {
            var o = mc().options;
            (switch (k) { case "shift" -> o.keyShift; case "der" -> o.keyRight; case "arr" -> o.keyUp; default -> o.keyDown; }).setDown(abajo);
        });
    }

    private static void armarGuion() {
        w(80);
        a(() -> { var p = mc().player; p.setYRot(0f); p.yRotO = 0f; p.setXRot(15f); p.xRotO = 15f; p.yBodyRot = 0f; p.yHeadRot = 0f; });
        camara(CameraType.THIRD_PERSON_BACK);
        w(5); foto("01_parado");
        tecla("shift", true); w(3); foto("02_agacha_3t"); w(12); foto("03_agacha_15t");
        tecla("der", true); for (int i = 0; i < 16; i++) { w(2); foto(String.format("10_lado_%02d", i)); }
        tecla("der", false); tecla("arr", true); for (int i = 0; i < 10; i++) { w(2); foto(String.format("20_atras_%02d", i)); }
        tecla("arr", false); camara(CameraType.THIRD_PERSON_FRONT); tecla("abj", true);
        for (int i = 0; i < 10; i++) { w(2); foto(String.format("30_frente_%02d", i)); }
        tecla("abj", false); tecla("shift", false); camara(CameraType.THIRD_PERSON_BACK); tecla("der", true);
        for (int i = 0; i < 10; i++) { w(2); foto(String.format("40_andar_lado_%02d", i)); }
        tecla("der", false); w(5);
        a(() -> { System.out.println("DEDSAFIO PRUEBA TERMINADA"); mc().stop(); });
    }

    private static void tick(ClientTickEvent.Post ev) {
        Minecraft mc = mc();
        mc.options.pauseOnLostFocus = false;
        if (mc.player == null || mc.level == null) {
            if (!mundoPedido && mc.screen instanceof TitleScreen && ++ticks > 40) {
                mundoPedido = true;
                LevelSettings ls = new LevelSettings("prueba", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("prueba", ls, new WorldOptions(12345L, false, false),
                        ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        mc.screen);
            }
            return;
        }
        if (mc.screen != null) mc.setScreen(null);
        if (espera > 0) { espera--; return; }
        while (paso < GUION.size()) {
            Object o = GUION.get(paso++);
            if (o instanceof Integer t) { espera = t - 1; return; }
            ((Runnable) o).run();
        }
    }
}
