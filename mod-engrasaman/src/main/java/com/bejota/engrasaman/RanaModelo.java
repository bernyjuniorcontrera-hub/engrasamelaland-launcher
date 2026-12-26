package com.bejota.engrasaman;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * Modelo de la rana: la cabeza gira hacia donde mira el jugador que la lleva (hueso "head") y además las pupilas se
 * mueven solas hacia el jugador más cercano; si no hay nadie cerca, miran de un lado a otro despacio.
 */
public class RanaModelo extends DefaultedEntityGeoModel<RanaEntity> {
    public RanaModelo() {
        super(ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "engrasaman"), true);
    }

    @Override
    public void setCustomAnimations(RanaEntity rana, long id, AnimationState<RanaEntity> estado) {
        super.setCustomAnimations(rana, id, estado);
        float px, py;
        Player p = null; // el jugador más cercano que no sea el que lleva puesta la rana
        double mejor = 100;
        for (Player o : rana.level().players()) {
            if (o == rana.portador || o.isSpectator()) continue;
            double d2 = o.distanceToSqr(rana);
            if (d2 < mejor) { mejor = d2; p = o; }
        }
        if (p != null) {
            Vec3 d = p.getEyePosition().subtract(rana.getEyePosition());
            float hacia = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            float lado = Mth.wrapDegrees(hacia - rana.getYHeadRot());
            float arriba = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            float vert = arriba - rana.getXRot();
            px = -Mth.clamp(lado / 40f, -1f, 1f) * 0.8f;
            py = -Mth.clamp(vert / 40f, -1f, 1f) * 0.45f;
        } else {
            double t = rana.tickCount + estado.getPartialTick();
            px = (float) Math.sin(t * 0.04) * 0.7f;
            py = (float) Math.sin(t * 0.017) * 0.2f;
        }
        for (String n : new String[]{"pupil_l", "pupil_r"}) {
            GeoBone b = getAnimationProcessor().getBone(n);
            if (b != null) { b.setPosX(px); b.setPosY(py); }
        }
    }
}
