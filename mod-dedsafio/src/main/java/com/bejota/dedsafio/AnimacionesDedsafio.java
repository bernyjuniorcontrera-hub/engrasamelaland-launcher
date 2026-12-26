package com.bejota.dedsafio;

import dev.tr7zw.notenoughanimations.api.NotEnoughAnimationsApi;
import dev.tr7zw.notenoughanimations.versionless.NEABaseMod;
import dev.tr7zw.notenoughanimations.versionless.animations.HoldUpModes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Port a NeoForge 1.21.1 de "DEDsafio Player Animations" (Justin!, licencia MIT), que copia las animaciones
 * del jugador de DEDsafío Minecraft 4 sobre Not Enough Animations.
 */
@Mod(value = AnimacionesDedsafio.MODID, dist = Dist.CLIENT)
public final class AnimacionesDedsafio {
    public static final String MODID = "dedsafioanimaciones";

    public AnimacionesDedsafio(IEventBus bus) {
        bus.addListener(FMLClientSetupEvent.class, e -> e.enqueueWork(AnimacionesDedsafio::registrar));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AnimacionesDedsafio::antesDePintar);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AnimacionesDedsafio::despuesDePintar);
    }

    // nadando en el agua, tu propio cuerpo sigue a la cámara (SwimBodyFollowCameraMixin del original)
    private static float guardadoRot = Float.NaN, guardadoRotO;

    private static void antesDePintar(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre ev) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var p = ev.getEntity();
        if (mc.player == null || p != mc.player || p.getPose() != net.minecraft.world.entity.Pose.SWIMMING || !p.isInWater()) return;
        float yaw = mc.gameRenderer.getMainCamera().getYRot();
        if (mc.options.getCameraType().isMirrored()) yaw += 180f;
        guardadoRot = p.yBodyRot; guardadoRotO = p.yBodyRotO;
        p.yBodyRot = yaw; p.yBodyRotO = yaw;
    }

    private static void despuesDePintar(net.neoforged.neoforge.client.event.RenderPlayerEvent.Post ev) {
        if (Float.isNaN(guardadoRot)) return;
        ev.getEntity().yBodyRot = guardadoRot; ev.getEntity().yBodyRotO = guardadoRotO;
        guardadoRot = Float.NaN;
    }

    private static void registrar() {
        if (NEABaseMod.config != null) {
            NEABaseMod.config.holdUpItemsMode = HoldUpModes.NONE;
            NEABaseMod.config.burningAnimation = false;
            NEABaseMod.config.animateLanterns = false;
            NEABaseMod.config.enableLadderAnimation = false;
            NEABaseMod.config.enableRotateToLadder = false;
        }
        NotEnoughAnimationsApi.registerAnimation(new Andar());
        NotEnoughAnimationsApi.registerAnimation(new AgacharseEntrada());
        // la cabeza girando con el torso se veía rota en 1.21.1: se queda la de Minecraft
        // NotEnoughAnimationsApi.registerAnimation(new AgacharseCabeza());
        NotEnoughAnimationsApi.registerAnimation(new NadarBrazos());
        NotEnoughAnimationsApi.refreshEnabledAnimations();
        com.mojang.logging.LogUtils.getLogger().info("DEDSAFIO ANIMACIONES REGISTRADAS");
    }
}
