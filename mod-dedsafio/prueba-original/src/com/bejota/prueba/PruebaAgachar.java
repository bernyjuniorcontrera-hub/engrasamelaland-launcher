package com.bejota.prueba;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Mismo guion que PruebaAuto del port NeoForge, con el mod original en Fabric 26.3. */
public class PruebaAgachar implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext c) {
        try (TestSingleplayerContext sp = c.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            c.waitTicks(80);
            c.getInput().lookAt(0f, 15f);
            c.runOnClient(m -> m.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            c.waitTicks(5); c.takeScreenshot("01_parado");
            c.getInput().holdKey(o -> o.keyShift);
            c.waitTicks(3); c.takeScreenshot("02_agacha_3t"); c.waitTicks(12); c.takeScreenshot("03_agacha_15t");
            c.getInput().holdKey(o -> o.keyRight);
            for (int i = 0; i < 16; i++) { c.waitTicks(2); c.takeScreenshot(String.format("10_lado_%02d", i)); }
            c.getInput().releaseKey(o -> o.keyRight); c.getInput().holdKey(o -> o.keyUp);
            for (int i = 0; i < 10; i++) { c.waitTicks(2); c.takeScreenshot(String.format("20_atras_%02d", i)); }
            c.getInput().releaseKey(o -> o.keyUp);
            c.runOnClient(m -> m.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            c.getInput().holdKey(o -> o.keyDown);
            for (int i = 0; i < 10; i++) { c.waitTicks(2); c.takeScreenshot(String.format("30_frente_%02d", i)); }
            c.getInput().releaseKey(o -> o.keyDown); c.getInput().releaseKey(o -> o.keyShift);
            c.runOnClient(m -> m.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            c.getInput().holdKey(o -> o.keyRight);
            for (int i = 0; i < 10; i++) { c.waitTicks(2); c.takeScreenshot(String.format("40_andar_lado_%02d", i)); }
            c.getInput().releaseKey(o -> o.keyRight);
        }
    }
}
