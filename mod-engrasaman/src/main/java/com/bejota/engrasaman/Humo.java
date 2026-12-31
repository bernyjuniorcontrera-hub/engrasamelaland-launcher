package com.bejota.engrasaman;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Humito de la pipa de Engrasaman: sale de la cazoleta, en la mano o en la boca. Solo se ve (cliente). */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class Humo {
    private Humo() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        for (Player p : mc.level.players()) {
            if (!Portadores.PUESTOS.contains(p.getUUID()) || p.isInvisible()) continue;
            if ((p.tickCount + p.getId()) % 9 != 0) continue;
            if (Portadores.de(p.getUUID()).variante() != 0 || Portadores.de(p.getUUID()).malo()) continue;   // solo con la pipa (Embarraman no fuma)
            float k = Portadores.de(p.getUUID()).escala();
            // el humo es de tamaño fijo: en una rana pequeña le taparía la cara; y bailando la pipa no está donde se calcula
            if (k < 0.75f || BailesRana.de(p, 0f) != null) continue;
            boolean diestro = p.getMainArm() == HumanoidArm.RIGHT;
            boolean ocupada = !(diestro ? p.getMainHandItem() : p.getOffhandItem()).isEmpty();
            // posición de la cazoleta en el modelo (en píxeles): derecha, altura, delante
            double der = ocupada ? 4.0 : 6.5, alto = ocupada ? 14.9 : 17.0, del = ocupada ? 8.0 : 5.7;
            if (p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;   // no tapar la vista propia
            float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
            double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);       // delante
            double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);      // derecha
            double x = p.getX() + (rx * der + fx * del) * k / 16.0, y = p.getY() + alto * k / 16.0, z = p.getZ() + (rz * der + fz * del) * k / 16.0;
            mc.level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.015, 0);
        }
    }
}
