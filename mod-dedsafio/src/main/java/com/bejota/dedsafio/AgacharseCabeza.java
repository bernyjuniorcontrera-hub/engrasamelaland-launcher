package com.bejota.dedsafio;

import dev.tr7zw.notenoughanimations.access.PlayerData;
import dev.tr7zw.notenoughanimations.api.BasicAnimation;
import dev.tr7zw.notenoughanimations.versionless.animations.BodyPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Agachado: la cabeza gira junto con el torso (CrouchHeadRotationAnimation). */
public class AgacharseCabeza extends BasicAnimation {
    private final BodyPart[] partes = {BodyPart.HEAD};

    @Override public boolean isEnabled() { return true; }

    @Override
    public boolean isValid(AbstractClientPlayer e, PlayerData data) {
        return e.getPose() == Pose.CROUCHING && e.getVehicle() == null && !e.isSleeping();
    }

    @Override public BodyPart[] getBodyParts(AbstractClientPlayer e, PlayerData data) { return partes; }

    @Override public int getPriority(AbstractClientPlayer e, PlayerData data) { return 10000; }

    @Override
    @SuppressWarnings("rawtypes")
    public void apply(AbstractClientPlayer e, PlayerData data, PlayerModel model, BodyPart part, float delta, float tick) {
        if (part != BodyPart.HEAD) return;
        Quaternionf torso = new Quaternionf().rotationZYX(model.body.zRot, model.body.yRot, model.body.xRot);
        Quaternionf mira = new Quaternionf().rotationZYX(model.head.zRot, model.head.yRot, model.head.xRot);
        Vector3f v = torso.mul(mira).getEulerAnglesZYX(new Vector3f());
        model.head.xRot = v.x;
        model.head.yRot = v.y;
        model.head.zRot = v.z;
    }
}
