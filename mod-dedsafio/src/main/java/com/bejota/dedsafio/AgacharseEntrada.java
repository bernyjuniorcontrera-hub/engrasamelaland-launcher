package com.bejota.dedsafio;

import java.util.Map;
import java.util.WeakHashMap;

import dev.tr7zw.notenoughanimations.access.PlayerData;
import dev.tr7zw.notenoughanimations.api.BasicAnimation;
import dev.tr7zw.notenoughanimations.versionless.animations.BodyPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/** Al agacharse, la postura entra poco a poco en medio segundo (CrouchEnterBlendAnimation). */
public class AgacharseEntrada extends BasicAnimation {
    private static final Map<AbstractClientPlayer, Long> INICIO = new WeakHashMap<>();
    private static final BodyPart[] PARTES = {BodyPart.BODY, BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG};

    @Override public boolean isEnabled() { return true; }

    @Override
    public boolean isValid(AbstractClientPlayer e, PlayerData data) {
        boolean vale = e.getPose() == Pose.CROUCHING && e.getVehicle() == null && !e.isSleeping();
        if (!vale) synchronized (INICIO) { INICIO.remove(e); }
        return vale;
    }

    @Override public BodyPart[] getBodyParts(AbstractClientPlayer e, PlayerData data) { return PARTES; }

    @Override public int getPriority(AbstractClientPlayer e, PlayerData data) { return 9000; }

    @Override
    @SuppressWarnings("rawtypes")
    public void apply(AbstractClientPlayer e, PlayerData data, PlayerModel model, BodyPart part, float delta, float tick) {
        long ahora = System.nanoTime(), inicio;
        synchronized (INICIO) { inicio = INICIO.computeIfAbsent(e, x -> ahora); }
        float t = Math.min(1f, (ahora - inicio) / 5.0E8f);
        float suave = 1f - (1f - t) * (1f - t);
        ModelPart p = switch (part) {
            case BODY -> model.body;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_LEG -> model.leftLeg;
            case RIGHT_LEG -> model.rightLeg;
            default -> null;
        };
        if (p == null) return;
        if (suave < 1f) {
            p.xRot *= suave;
            p.yRot *= suave;
            p.zRot *= suave;
        }
        float[] c = Contoneo.calcular(e, delta);
        float mecido = c[0] * suave, giro = c[1] * suave, abre = c[2] * suave;
        float dx = Contoneo.desplazamiento(mecido);
        // Valores absolutos: nunca sumar a posiciones, porque Minecraft no las reinicia cada cuadro
        // (sumar hacía que la cabeza y los brazos salieran volando).
        float sm = Mth.sin(mecido);
        boolean golpe = e.swinging;
        switch (part) {
            case BODY -> { model.body.zRot = mecido; if (!golpe) model.body.yRot = giro; model.body.x = dx; }
            case RIGHT_ARM -> { if (!golpe) { model.rightArm.zRot = mecido + abre; model.rightArm.x = -5f + dx; model.rightArm.z = giro * 5f; } model.rightArm.y = 5.2f - sm * 5f; }
            case LEFT_ARM -> { if (!golpe) { model.leftArm.zRot = mecido - abre; model.leftArm.x = 5f + dx; model.leftArm.z = -giro * 5f; } model.leftArm.y = 5.2f + sm * 5f; }
            case RIGHT_LEG -> model.rightLeg.zRot = 0.005f + 0.04f * c[3] * suave;
            case LEFT_LEG -> model.leftLeg.zRot = -0.005f - 0.04f * c[3] * suave;
            default -> {}
        }
    }
}
