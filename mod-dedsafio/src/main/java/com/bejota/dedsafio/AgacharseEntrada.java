package com.bejota.dedsafio;

import java.util.Map;
import java.util.WeakHashMap;

import dev.tr7zw.notenoughanimations.access.PlayerData;
import dev.tr7zw.notenoughanimations.api.BasicAnimation;
import dev.tr7zw.notenoughanimations.versionless.animations.BodyPart;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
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
        if (p == null || suave >= 1f) return;
        p.xRot *= suave;
        p.yRot *= suave;
        p.zRot *= suave;
    }
}
