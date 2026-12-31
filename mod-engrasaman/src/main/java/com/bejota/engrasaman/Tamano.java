package com.bejota.engrasaman;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityEvent;

/** Quien lleva la rana mide lo que el modelo (1,4 bloques, ojos a 1,2) en lugar de 1,8. */
@EventBusSubscriber(modid = Engrasaman.MODID)
public final class Tamano {
    private Tamano() {}

    static boolean lleva(Player p) {
        return p.level().isClientSide ? Portadores.PUESTOS.contains(p.getUUID()) : p.getData(Engrasaman.PUESTO.get());
    }

    static float escala(Player p) {
        return p.level().isClientSide ? Portadores.de(p.getUUID()).escala() : p.getData(Engrasaman.ESCALA.get());
    }

    /** Embarraman es 4 píxeles más alto que su hermano. */
    static float alto(Player p) {
        return (p.level().isClientSide ? Portadores.de(p.getUUID()).malo() : p.getData(Engrasaman.MALO.get())) ? 0.25f : 0f;
    }

    @SubscribeEvent
    public static void tamano(EntityEvent.Size e) {
        if (!(e.getEntity() instanceof Player p) || !lleva(p)) return;
        Pose pose = e.getPose();
        float k = escala(p), a = alto(p);
        if (pose == Pose.STANDING) e.setNewSize(EntityDimensions.scalable(0.6f * k, (1.4f + a) * k).withEyeHeight((1.2f + a) * k));
        else if (pose == Pose.CROUCHING) e.setNewSize(EntityDimensions.scalable(0.6f * k, (1.2f + a) * k).withEyeHeight((1.0f + a) * k));
    }
}
