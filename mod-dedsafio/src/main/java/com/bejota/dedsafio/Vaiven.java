package com.bejota.dedsafio;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/** Balanceo de péndulo del cuerpo entero al andar (máximo 0,4°), como PendulumSway del original. */
public final class Vaiven {
    private Vaiven() {}

    private static final float MAX = (float) Math.toRadians(0.4f);
    private static final Map<Integer, float[]> PESOS = new HashMap<>(); // {peso, últimoNanos como float de segundos}
    private static final Map<Integer, Long> TIEMPOS = new HashMap<>();

    public static float inclinacion(AbstractClientPlayer e, float parcial) {
        boolean vale = e.getPose() == Pose.STANDING && !e.isCrouching() && !e.isPassenger() && !e.isFallFlying()
                && !e.isVisuallySwimming() && !e.isAutoSpinAttack() && !e.isSleeping();
        float objetivo = vale ? Mth.clamp(e.walkAnimation.speed(parcial) / 0.15f, 0f, 1f) : 0f;
        float[] p = PESOS.get(e.getId());
        long ahora = System.nanoTime();
        if (p == null) {
            if (objetivo <= 0f) return 0f;
            p = new float[]{0f};
            PESOS.put(e.getId(), p);
            TIEMPOS.put(e.getId(), ahora);
            if (PESOS.size() > 32) { PESOS.clear(); TIEMPOS.clear(); PESOS.put(e.getId(), p); TIEMPOS.put(e.getId(), ahora); }
        }
        float dt = Mth.clamp((ahora - TIEMPOS.getOrDefault(e.getId(), ahora)) / 1.0E9f, 0f, 0.1f);
        TIEMPOS.put(e.getId(), ahora);
        float seg = objetivo > p[0] ? 0.45f : 0.7f;
        p[0] += (objetivo - p[0]) * (1f - (float) Math.exp(-dt / seg));
        if (objetivo <= 0f && p[0] < 0.002f) { PESOS.remove(e.getId()); TIEMPOS.remove(e.getId()); return 0f; }
        float w = p[0], suave = w * w * (3f - 2f * w);
        return MAX * Mth.sin(e.walkAnimation.position(parcial) * 0.53296f) * suave;
    }
}
