package com.bejota.dedsafio;

import java.util.HashMap;
import java.util.Map;

import dev.tr7zw.notenoughanimations.access.PlayerData;
import dev.tr7zw.notenoughanimations.api.BasicAnimation;
import dev.tr7zw.notenoughanimations.versionless.animations.BodyPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;

/** Andar, correr y quieto (LocomotionAnimation del original, con los mismos números). */
public class Andar extends BasicAnimation {
    private static final Map<Integer, Fase> FASES = new HashMap<>();
    private final BodyPart[] todas = {BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG, BodyPart.BODY, BodyPart.HEAD};
    private final BodyPart[] miembros = {BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG};

    @Override public boolean isEnabled() { return true; }

    @Override
    public boolean isValid(AbstractClientPlayer e, PlayerData data) {
        if (e.getPose() != Pose.STANDING || e.isCrouching() || e.getVehicle() != null || e.isFallFlying() || e.isSleeping() || e.onClimbable()) return false;
        return e.walkAnimation.speed() > 0.01f || quietoVale(e);
    }

    @Override
    public BodyPart[] getBodyParts(AbstractClientPlayer e, PlayerData data) {
        return e.walkAnimation.speed() > 0.01f ? todas : miembros;
    }

    @Override
    public int getPriority(AbstractClientPlayer e, PlayerData data) {
        return e.walkAnimation.speed() <= 0.35f && quietoVale(e) ? 4000 : 100;
    }

    private static boolean quietoVale(AbstractClientPlayer e) {
        return !e.isSprinting() && !e.isUsingItem();
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void apply(AbstractClientPlayer e, PlayerData data, PlayerModel model, BodyPart part, float delta, float tick) {
        float parcial = Mth.clamp(delta, 0f, 1f);
        float vel = e.walkAnimation.speed(parcial);
        float pos = e.walkAnimation.position(parcial);
        float fase = avanzar(e.getId(), pos, vel);
        float balanceo = Mth.cos(fase * 0.6662f) * vel;
        float it = Mth.clamp((vel - 0.2f) / 0.14999999f, 0f, 1f);
        float quieto = 1f - it * it * (3f - 2f * it);
        float vaiven = Mth.sin(tick * 0.11f) * 0.03f;
        HumanoidArm golpe = e.swinging ? e.getMainArm() : null;
        switch (part) {
            case RIGHT_ARM -> {
                if (golpe == HumanoidArm.RIGHT) break;
                float o = Objeto.brazo(e, true);
                model.rightArm.xRot = Mth.lerp(quieto, -balanceo * 1.05f + o, Mth.lerp(0.45f, model.rightArm.xRot, vaiven) + o);
                model.rightArm.yRot = Mth.lerp(quieto, model.rightArm.yRot, Mth.lerp(0.45f, model.rightArm.yRot, 0f));
                model.rightArm.zRot = Mth.lerp(quieto, 0.05f, Mth.lerp(0.45f, model.rightArm.zRot, 0.05f));
            }
            case LEFT_ARM -> {
                if (golpe == HumanoidArm.LEFT) break;
                float o = Objeto.brazo(e, false);
                model.leftArm.xRot = Mth.lerp(quieto, balanceo * 1.05f + o, Mth.lerp(0.45f, model.leftArm.xRot, -vaiven) + o);
                model.leftArm.yRot = Mth.lerp(quieto, model.leftArm.yRot, Mth.lerp(0.45f, model.leftArm.yRot, 0f));
                model.leftArm.zRot = Mth.lerp(quieto, -0.05f, Mth.lerp(0.45f, model.leftArm.zRot, -0.05f));
            }
            case RIGHT_LEG -> {
                model.rightLeg.xRot = Mth.lerp(quieto, balanceo * 0.78f, Mth.lerp(0.45f, model.rightLeg.xRot, 0f));
                model.rightLeg.yRot = Mth.lerp(quieto, model.rightLeg.yRot, Mth.lerp(0.45f, model.rightLeg.yRot, 0f));
                model.rightLeg.zRot = Mth.lerp(quieto, 0.0225f, Mth.lerp(0.45f, model.rightLeg.zRot, 0.05f));
            }
            case LEFT_LEG -> {
                model.leftLeg.xRot = Mth.lerp(quieto, -balanceo * 0.78f, Mth.lerp(0.45f, model.leftLeg.xRot, 0f));
                model.leftLeg.yRot = Mth.lerp(quieto, model.leftLeg.yRot, Mth.lerp(0.45f, model.leftLeg.yRot, 0f));
                model.leftLeg.zRot = Mth.lerp(quieto, -0.0225f, Mth.lerp(0.45f, model.leftLeg.zRot, -0.05f));
            }
            default -> {}
        }
    }

    private static float avanzar(int id, float pos, float vel) {
        long ahora = System.nanoTime();
        float escala = Mth.lerp(Mth.clamp((vel - 0.2f) / 0.1f, 0f, 1f), 0.7f, 0.8f);
        Fase f = FASES.get(id);
        if (f == null) {
            f = new Fase();
            f.fase = pos * escala;
            f.ultimaPos = pos;
            FASES.put(id, f);
            if (FASES.size() > 32) FASES.values().removeIf(x -> ahora - x.visto > 10_000_000_000L);
        } else {
            float paso = pos - f.ultimaPos;
            f.fase = Math.abs(paso) > 8f ? pos * escala : f.fase + paso * escala;
            f.ultimaPos = pos;
        }
        f.visto = ahora;
        return f.fase;
    }

    private static final class Fase { float fase, ultimaPos; long visto; }
}
