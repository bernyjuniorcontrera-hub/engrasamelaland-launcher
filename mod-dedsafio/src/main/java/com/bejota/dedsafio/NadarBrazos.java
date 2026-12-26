package com.bejota.dedsafio;

import dev.tr7zw.notenoughanimations.access.PlayerData;
import dev.tr7zw.notenoughanimations.api.BasicAnimation;
import dev.tr7zw.notenoughanimations.versionless.animations.BodyPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/** Nadar: brazadas por delante y piernas que patalean más (SwimArmsRaiseAnimation). */
public class NadarBrazos extends BasicAnimation {
    @Override public boolean isEnabled() { return true; }

    @Override public boolean isValid(AbstractClientPlayer e, PlayerData data) { return e.getPose() == Pose.SWIMMING; }

    @Override public BodyPart[] getBodyParts(AbstractClientPlayer e, PlayerData data) { return BodyPart.values(); }

    @Override public int getPriority(AbstractClientPlayer e, PlayerData data) { return 3700; }

    @Override
    @SuppressWarnings("rawtypes")
    public void apply(AbstractClientPlayer e, PlayerData data, PlayerModel model, BodyPart part, float delta, float tick) {
        if (part == BodyPart.LEFT_LEG || part == BodyPart.RIGHT_LEG) {
            if (!e.isInWater()) return;
            if (part == BodyPart.LEFT_LEG) model.leftLeg.xRot *= 2.4f; else model.rightLeg.xRot *= 2.4f;
            return;
        }
        if (part != BodyPart.LEFT_ARM && part != BodyPart.RIGHT_ARM) return;
        float prog = 0.5f - 0.5f * Mth.cos(tick * 0.3f);
        float ang = Mth.lerp(prog, 0.35f, 3.577925f);
        float baja = Mth.clamp(-Mth.cos(ang) / 0.5f, -1f, 1f) * 0.22f;
        float vuelta = 1.5707964f + baja;
        model.rightArm.xRot = -(1.5707964f + ang + 0.2f);
        model.rightArm.yRot = vuelta;
        model.rightArm.zRot = -1.5707964f;
        model.rightArm.y = 1f;
        model.leftArm.xRot = -(1.5707964f + ang);
        model.leftArm.yRot = -vuelta;
        model.leftArm.zRot = 1.5707964f;
        model.leftArm.y = 0f;
    }
}
