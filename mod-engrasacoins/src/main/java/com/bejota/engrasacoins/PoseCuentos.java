package com.bejota.engrasacoins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pose de los sentados durante el cuento (solo cliente):
 * primero estiran las manos hacia el fuego y se las frotan, y cuando se van cerrando los ojos
 * bajan los brazos y cabecean de sueño.
 */
public final class PoseCuentos {
    private PoseCuentos() {}

    private record Pose(long inicio, int ticks) {}
    private static final Map<Integer, Pose> POSES = new HashMap<>();

    static void empezar(List<Integer> ids, int ticks) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long ahora = mc.level.getGameTime();
        for (int id : ids) POSES.put(id, new Pose(ahora, ticks));
    }

    /** Ticks que lleva en la pose (con decimales), o -1 si no está en una. */
    public static float tiempo(LivingEntity e, float edad) {
        Pose p = POSES.get(e.getId());
        if (p == null || e.level() == null) return -1;
        float t = (e.level().getGameTime() - p.inicio) + (edad - (float) Math.floor(edad));
        if (t > p.ticks || !e.isPassenger()) { POSES.remove(e.getId()); return -1; }
        return t;
    }

    private static float suave(float a, float b, float x) {
        float k = Mth.clamp((x - a) / (b - a), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Llamado al final de PlayerModel.setupAnim. */
    public static void aplicar(PlayerModel<?> m, LivingEntity e, float edad) {
        if (POSES.isEmpty()) return;
        float t = tiempo(e, edad);
        if (t < 0) return;
        float manos = suave(0, 22, t);                  // suben las manos hacia el fuego
        float sueno = suave(Cuentos.NEGRO - 60, Cuentos.NEGRO - 5, t);   // se duerme
        float frotar = Mth.sin(t * 0.45f) * 0.09f * (1 - sueno);
        float k = manos * (1 - sueno * 0.75f);
        // brazos: hacia delante y un poco hacia dentro, con las palmas al fuego
        brazo(m.rightArm, k, -1.15f + frotar * 0.5f, -0.38f + frotar, 0.05f);
        brazo(m.leftArm, k, -1.15f - frotar * 0.5f, 0.38f + frotar, -0.05f);
        // dormidos: los brazos caen sobre las piernas
        if (sueno > 0) {
            m.rightArm.xRot = Mth.lerp(sueno, m.rightArm.xRot, -0.55f);
            m.leftArm.xRot = Mth.lerp(sueno, m.leftArm.xRot, -0.55f);
        }
        // cabeza: mira al fuego, y al dormirse cae y da cabezazos
        float cabeceo = sueno * (0.55f + 0.25f * Math.max(0, Mth.sin(t * 0.22f)));
        m.head.xRot = Mth.lerp(manos * 0.5f, m.head.xRot, 0.25f) + cabeceo;
        m.head.zRot += sueno * 0.12f * Mth.sin(t * 0.11f);
        m.body.xRot += manos * 0.08f + sueno * 0.12f;
        m.hat.copyFrom(m.head);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.jacket.copyFrom(m.body);
    }

    private static void brazo(ModelPart b, float k, float x, float y, float z) {
        b.xRot = Mth.lerp(k, b.xRot, x);
        b.yRot = Mth.lerp(k, b.yRot, y);
        b.zRot = Mth.lerp(k, b.zRot, z);
    }

    static boolean activo(int id) { return POSES.containsKey(id); }
}
