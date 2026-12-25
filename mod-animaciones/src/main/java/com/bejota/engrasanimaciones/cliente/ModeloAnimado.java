package com.bejota.engrasanimaciones.cliente;

import com.bejota.engrasanimaciones.Animacion;
import com.bejota.engrasanimaciones.Biblioteca;
import com.bejota.engrasanimaciones.Estado;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * El modelo del jugador de siempre (con su skin, capa y armadura), pero con las
 * animaciones del conjunto puestas encima: quieto, andar, correr y sentado.
 * Nadar, planear, dormir, agacharse, golpear y usar objetos siguen siendo los de Minecraft.
 */
public class ModeloAnimado<T extends LivingEntity> extends PlayerModel<T> {
    /** Distancia de pasos (limbSwing) de un ciclo completo de andar en Minecraft. */
    private static final float CICLO = (float) (2 * Math.PI / 0.6662);
    private static final float MEZCLA_TICKS = 4f;

    private final Map<UUID, Mezcla> mezclas = new HashMap<>();
    private final Map<String, ModelPart> partes = new HashMap<>();

    private static final class Mezcla {
        String estado = "";
        float desde;
        Map<String, float[]> anterior;
        Map<String, float[]> ultima;
        float ultimaEdad;
        float enSueloEdad;
    }

    public ModeloAnimado(ModelPart raiz, boolean fino) {
        super(raiz, fino);
        partes.put("head", head);
        partes.put("body", body);
        partes.put("rightarm", rightArm);
        partes.put("leftarm", leftArm);
        partes.put("rightleg", rightLeg);
        partes.put("leftleg", leftLeg);
        partes.put("rightshin", rightLeg.getChild(Malla.ESPINILLA));
        partes.put("leftshin", leftLeg.getChild(Malla.ESPINILLA));
        partes.put("rightforearm", rightArm.getChild(Malla.ANTEBRAZO));
        partes.put("leftforearm", leftArm.getChild(Malla.ANTEBRAZO));
    }

    private void enderezar() {
        for (String k : new String[]{"rightshin", "leftshin", "rightforearm", "leftforearm"}) partes.get(k).resetPose();
        copiarCapas();
    }

    private void copiarCapas() {
        rightPants.getChild(Malla.ESPINILLA).copyFrom(rightLeg.getChild(Malla.ESPINILLA));
        leftPants.getChild(Malla.ESPINILLA).copyFrom(leftLeg.getChild(Malla.ESPINILLA));
        rightSleeve.getChild(Malla.ANTEBRAZO).copyFrom(rightArm.getChild(Malla.ANTEBRAZO));
        leftSleeve.getChild(Malla.ANTEBRAZO).copyFrom(leftArm.getChild(Malla.ANTEBRAZO));
    }

    @Override
    public void setupAnim(T ent, float paso, float cantidad, float edad, float yaw, float pitch) {
        super.setupAnim(ent, paso, cantidad, edad, yaw, pitch);
        enderezar(); // rodillas y codos rectos salvo que una animación los doble
        if (!(ent instanceof AbstractClientPlayer p)) return;
        if (edad == 0f) return; // brazo en primera persona: no se toca
        String conjunto = Estado.conjunto(p.getUUID());
        if (Estado.NINGUNO.equals(conjunto)) return;
        Biblioteca b = Biblioteca.ACTUAL;
        Mezcla m = mezclas.computeIfAbsent(p.getUUID(), k -> new Mezcla());
        if (edad < m.ultimaEdad - 40f) { m.estado = ""; m.enSueloEdad = edad; }
        boolean vuela = p.getAbilities().flying;
        boolean enSuelo = p.onGround() || p.isInWater() || p.onClimbable() || riding || vuela;
        if (enSuelo) m.enSueloEdad = edad;
        Animacion agachado = b.buscar(conjunto, Biblioteca.AGACHADO);
        if (swimAmount > 0f || p.isSleeping() || p.isFallFlying() || p.isAutoSpinAttack() || p.isVisuallySwimming()
                || (crouching && agachado == null)) {
            m.estado = "minecraft";
            m.ultima = null;
            return;
        }
        float seg = edad / 20f;
        String estado;
        Map<String, float[]> pose = new HashMap<>();
        Animacion salto = b.buscar(conjunto, Biblioteca.SALTO);
        float enAire = edad - m.enSueloEdad;
        if (riding) {
            estado = Biblioteca.SENTADO;
            Animacion a = b.buscar(conjunto, Biblioteca.SENTADO);
            if (a == null) return;
            a.muestrear(seg, 1f, pose);
        } else if (crouching) {
            estado = Biblioteca.AGACHADO;
            Animacion andarAg = b.buscar(conjunto, Biblioteca.AGACHADO_ANDAR);
            float w = andarAg == null ? 0f : Math.min(1f, cantidad * 2.2f);
            agachado.muestrear(seg, 1f - w, pose);
            if (w > 0f) andarAg.muestrear(paso / CICLO * Math.max(0.05f, andarAg.largo), w, pose);
        } else if (salto != null && !enSuelo && enAire > 3f) {
            estado = Biblioteca.SALTO;
            salto.muestrear((enAire - 3f) / 20f, 1f, pose);
        } else {
            Animacion quieto = b.buscar(conjunto, Biblioteca.QUIETO);
            Animacion andar = b.buscar(conjunto, Biblioteca.ANDAR);
            Animacion correr = b.buscar(conjunto, Biblioteca.CORRER);
            if (correr == null) correr = andar;
            boolean corre = !vuela && p.isSprinting() && cantidad > 0.25f && correr != null;
            estado = corre ? Biblioteca.CORRER : Biblioteca.ANDAR;
            if (corre) {
                correr.muestrear(paso / CICLO * Math.max(0.05f, correr.largo) * 0.8f, 1f, pose);
            } else {
                float w = andar == null || vuela ? 0f : Math.min(1f, cantidad * 1.6f);
                if (quieto != null) quieto.muestrear(seg, 1f - w, pose);
                if (andar != null && w > 0f) andar.muestrear(paso / CICLO * Math.max(0.05f, andar.largo), w, pose);
                if (quieto == null && w == 0f) return;
            }
        }

        // transición suave al cambiar de estado (andar -> correr, de pie -> sentado...)
        if (!estado.equals(m.estado)) {
            m.anterior = m.ultima;
            m.desde = edad;
            m.estado = estado;
        }
        float f = Math.min(1f, (edad - m.desde) / MEZCLA_TICKS);
        if (m.anterior != null && f < 1f) pose = mezclar(m.anterior, pose, f * f * (3 - 2 * f));
        m.ultima = pose;
        m.ultimaEdad = edad;

        // guarda los brazos de Minecraft si está golpeando, comiendo, con arco/ballesta...
        boolean brazosMc = attackTime > 0f || p.isUsingItem() || rightArmPose.isTwoHanded() || leftArmPose.isTwoHanded()
                || rightArmPose == HumanoidModel.ArmPose.BLOCK || leftArmPose == HumanoidModel.ArmPose.BLOCK;
        float[] der = brazosMc ? copia(rightArm) : null, izq = brazosMc ? copia(leftArm) : null;

        for (var e : partes.entrySet()) {
            ModelPart parte = e.getValue();
            parte.resetPose();
            float[] v = pose.get(e.getKey());
            if (v == null) continue;
            parte.xRot += (float) Math.toRadians(-v[0]);
            parte.yRot += (float) Math.toRadians(-v[1]);
            parte.zRot += (float) Math.toRadians(v[2]);
            parte.x += v[3];
            parte.y -= v[4];
            parte.z -= v[5];
        }
        // la cabeza sigue mirando hacia donde miras
        head.yRot += yaw * ((float) Math.PI / 180f);
        head.xRot += pitch * ((float) Math.PI / 180f);
        if (der != null) {
            poner(rightArm, der); poner(leftArm, izq);
            partes.get("rightforearm").resetPose(); partes.get("leftforearm").resetPose();
        }
        // brazo con objeto en la mano: un poco hacia delante, como en Minecraft
        if (!brazosMc) {
            if (rightArmPose == HumanoidModel.ArmPose.ITEM) rightArm.xRot -= 0.3f;
            if (leftArmPose == HumanoidModel.ArmPose.ITEM) leftArm.xRot -= 0.3f;
        }

        hat.copyFrom(head);
        jacket.copyFrom(body);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        rightPants.copyFrom(rightLeg);
        leftPants.copyFrom(leftLeg);
        copiarCapas();
    }

    private static Map<String, float[]> mezclar(Map<String, float[]> a, Map<String, float[]> b, float f) {
        Map<String, float[]> r = new HashMap<>();
        for (String k : new String[]{"head", "body", "rightarm", "leftarm", "rightleg", "leftleg", "rightshin", "leftshin", "rightforearm", "leftforearm"}) {
            float[] va = a.get(k), vb = b.get(k);
            if (va == null && vb == null) continue;
            float[] o = new float[6];
            for (int i = 0; i < 6; i++) o[i] = (va == null ? 0f : va[i]) * (1 - f) + (vb == null ? 0f : vb[i]) * f;
            r.put(k, o);
        }
        return r;
    }

    private static float[] copia(ModelPart p) {
        return new float[]{p.xRot, p.yRot, p.zRot, p.x, p.y, p.z};
    }

    private static void poner(ModelPart p, float[] v) {
        p.xRot = v[0]; p.yRot = v[1]; p.zRot = v[2]; p.x = v[3]; p.y = v[4]; p.z = v[5];
    }
}
