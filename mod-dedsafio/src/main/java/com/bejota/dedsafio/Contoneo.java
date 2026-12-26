package com.bejota.dedsafio;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

/**
 * Agachado andando como en DEDsafío: el torso se mece de lado a lado y gira un poco
 * con cada paso, los brazos se abren y la cabeza acompaña. Mecido sobre la cadera,
 * así que cabeza, torso y brazos se desplazan juntos para no separarse de las piernas.
 */
final class Contoneo {
    static final float LARGO_TORSO = 10.5f; // alto del torso inclinado (12 * cos 0.5)

    private Contoneo() {}

    /** {mecido (zRot), giro (yRot), apertura de brazos, intensidad 0..1} */
    static float[] calcular(AbstractClientPlayer e, float delta) {
        float p = Mth.clamp(delta, 0f, 1f);
        float vel = e.walkAnimation.speed(p);
        float pos = e.walkAnimation.position(p);
        float fuerza = Mth.clamp(vel / 0.25f, 0f, 1f);
        fuerza = fuerza * fuerza * (3f - 2f * fuerza);
        float s = Mth.sin(pos * 0.6662f);
        float c = Mth.cos(pos * 0.6662f);
        float mecido = s * 0.20f * fuerza;
        float giro = c * 0.14f * fuerza;
        float apertura = (0.10f + 0.10f * Math.abs(s)) * fuerza;
        return new float[]{mecido, giro, apertura, fuerza};
    }

    static float desplazamiento(float mecido) {
        return Mth.sin(mecido) * LARGO_TORSO;
    }
}
