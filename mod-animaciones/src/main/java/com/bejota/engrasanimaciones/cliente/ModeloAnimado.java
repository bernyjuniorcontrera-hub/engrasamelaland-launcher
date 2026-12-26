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
        // movimiento al estilo DEDsafío 4
        boolean fase0 = true;
        float fase, ultimaPos;
        long agachadoDesde = -1;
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
        if (Estado.POR_DEFECTO.equals(conjunto)) {
            // del DEDsafío 4: golpe, nadar y agacharse (con la cabeza inclinada); andar, correr y quieto, los del video
            if (dedsafio(p, m, paso, cantidad, edad)) { copiarTodo(); return; }
        }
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

    private void copiarTodo() {
        hat.copyFrom(head);
        jacket.copyFrom(body);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        rightPants.copyFrom(rightLeg);
        leftPants.copyFrom(leftLeg);
        copiarCapas();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Movimiento como en DEDsafío Minecraft 4 (mismos números que el mod "DEDsafio Player Animations"):
    //  - andar/correr: brazos 1,05 y piernas 0,78 del balanceo, con un paso más pausado (0,7; 0,8 al correr),
    //    brazos abiertos 0,05 rad y piernas 0,0225; quieto, un vaivén muy suave de los brazos.
    //  - golpe: el cuerpo no gira y el brazo sube con una curva propia (sube rápido, aguanta y baja).
    //  - agacharse: la postura de Minecraft, pero entrando poco a poco (medio segundo) y con la cabeza
    //    inclinada junto con el torso (no se queda recta).
    //  - nadar: los brazos van por delante, como dando brazadas, y las piernas patalean más.
    private boolean dedsafio(AbstractClientPlayer p, Mezcla m, float pos, float vel, float edad) {
        boolean derechaPrincipal = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        // golpe
        if (attackTime > 0f) {
            float giro = body.yRot;
            body.yRot = 0f;
            ModelPart golpe = derechaPrincipal ? rightArm : leftArm, otro = derechaPrincipal ? leftArm : rightArm;
            otro.yRot -= giro;
            if (otro == leftArm) otro.xRot -= giro;
            rightArm.x = -5f; rightArm.z = 0f; leftArm.x = 5f; leftArm.z = 0f;
            golpe.yRot -= giro;
            float t = Math.max(0f, Math.min(1f, attackTime)), inv = 1f - t;
            float subida = 1.2f * net.minecraft.util.Mth.sin((1f - inv * inv * inv * inv) * (float) Math.PI);
            golpe.xRot += subida - 1.38f * golpeCurva(t);
        }
        var pose = p.getPose();
        // nadar
        if (pose == net.minecraft.world.entity.Pose.SWIMMING) {
            if (p.isInWater()) { leftLeg.xRot *= 2.4f; rightLeg.xRot *= 2.4f; }
            float prog = 0.5f - 0.5f * net.minecraft.util.Mth.cos(edad * 0.3f);
            float ang = net.minecraft.util.Mth.lerp(prog, 0.35f, 3.577925f);
            float baja = Math.max(-1f, Math.min(1f, -net.minecraft.util.Mth.cos(ang) / 0.5f)) * 0.22f;
            float vuelta = 1.5707964f + baja;
            rightArm.xRot = -(1.5707964f + ang + 0.2f); rightArm.yRot = vuelta; rightArm.zRot = -1.5707964f; rightArm.y = 1f;
            leftArm.xRot = -(1.5707964f + ang); leftArm.yRot = -vuelta; leftArm.zRot = 1.5707964f; leftArm.y = 0f;
            m.agachadoDesde = -1;
            return true;
        }
        // agacharse
        if (pose == net.minecraft.world.entity.Pose.CROUCHING && !riding && !p.isSleeping()) {
            long ahora = System.nanoTime();
            if (m.agachadoDesde < 0) m.agachadoDesde = ahora;
            float t = Math.min(1f, (ahora - m.agachadoDesde) / 5.0E8f);
            float suave = 1f - (1f - t) * (1f - t);
            if (suave < 1f) for (ModelPart q : new ModelPart[]{body, leftArm, rightArm, leftLeg, rightLeg}) {
                q.xRot *= suave; q.yRot *= suave; q.zRot *= suave;
            }
            // la cabeza se inclina con el torso (solo hacia delante: al mirar a un lado no se ladea)
            head.xRot += body.xRot;
            return true;
        }
        m.agachadoDesde = -1;
        if (USAR_ANDAR_DEDSAFIO) andarDedsafio(p, m, pos, vel, edad, derechaPrincipal);
        return USAR_ANDAR_DEDSAFIO;
    }

    /** El andar del mod de DEDsafío es casi el de Minecraft; se deja guardado pero se usan los del video. */
    private static final boolean USAR_ANDAR_DEDSAFIO = false;

    private void andarDedsafio(AbstractClientPlayer p, Mezcla m, float pos, float vel, float edad, boolean derechaPrincipal) {
        // andar, correr y quieto
        var pose = p.getPose();
        if (pose != net.minecraft.world.entity.Pose.STANDING || riding || p.isFallFlying() || p.isSleeping() || p.onClimbable()) return;
        boolean quietoVale = !p.isSprinting() && !p.isUsingItem();
        if (!(vel > 0.01f || quietoVale)) return;
        float escala = net.minecraft.util.Mth.lerp(Math.max(0f, Math.min(1f, (vel - 0.2f) / 0.1f)), 0.7f, 0.8f);
        if (m.fase0) { m.fase = pos * escala; m.ultimaPos = pos; m.fase0 = false; }
        else {
            float paso = pos - m.ultimaPos;
            m.fase = Math.abs(paso) > 8f ? pos * escala : m.fase + paso * escala;
            m.ultimaPos = pos;
        }
        float balanceo = net.minecraft.util.Mth.cos(m.fase * 0.6662f) * vel;
        float it = Math.max(0f, Math.min(1f, (vel - 0.2f) / 0.15f));
        float quieto = 1f - it * it * (3f - 2f * it);
        float vaiven = net.minecraft.util.Mth.sin(edad * 0.11f) * 0.03f;
        boolean golpeando = attackTime > 0f;
        if (!(golpeando && derechaPrincipal)) {
            float o = brazoConObjeto(p, true);
            rightArm.xRot = net.minecraft.util.Mth.lerp(quieto, -balanceo * 1.05f + o, net.minecraft.util.Mth.lerp(0.45f, rightArm.xRot, vaiven) + o);
            rightArm.yRot = net.minecraft.util.Mth.lerp(quieto, rightArm.yRot, net.minecraft.util.Mth.lerp(0.45f, rightArm.yRot, 0f));
            rightArm.zRot = net.minecraft.util.Mth.lerp(quieto, 0.05f, net.minecraft.util.Mth.lerp(0.45f, rightArm.zRot, 0.05f));
        }
        if (!(golpeando && !derechaPrincipal)) {
            float o = brazoConObjeto(p, false);
            leftArm.xRot = net.minecraft.util.Mth.lerp(quieto, balanceo * 1.05f + o, net.minecraft.util.Mth.lerp(0.45f, leftArm.xRot, -vaiven) + o);
            leftArm.yRot = net.minecraft.util.Mth.lerp(quieto, leftArm.yRot, net.minecraft.util.Mth.lerp(0.45f, leftArm.yRot, 0f));
            leftArm.zRot = net.minecraft.util.Mth.lerp(quieto, -0.05f, net.minecraft.util.Mth.lerp(0.45f, leftArm.zRot, -0.05f));
        }
        rightLeg.xRot = net.minecraft.util.Mth.lerp(quieto, balanceo * 0.78f, net.minecraft.util.Mth.lerp(0.45f, rightLeg.xRot, 0f));
        rightLeg.yRot = net.minecraft.util.Mth.lerp(quieto, rightLeg.yRot, net.minecraft.util.Mth.lerp(0.45f, rightLeg.yRot, 0f));
        rightLeg.zRot = net.minecraft.util.Mth.lerp(quieto, 0.0225f, net.minecraft.util.Mth.lerp(0.45f, rightLeg.zRot, 0.05f));
        leftLeg.xRot = net.minecraft.util.Mth.lerp(quieto, -balanceo * 0.78f, net.minecraft.util.Mth.lerp(0.45f, leftLeg.xRot, 0f));
        leftLeg.yRot = net.minecraft.util.Mth.lerp(quieto, leftLeg.yRot, net.minecraft.util.Mth.lerp(0.45f, leftLeg.yRot, 0f));
        leftLeg.zRot = net.minecraft.util.Mth.lerp(quieto, -0.0225f, net.minecraft.util.Mth.lerp(0.45f, leftLeg.zRot, -0.05f));
    }

    private static float brazoConObjeto(AbstractClientPlayer p, boolean derecho) {
        boolean principalDerecha = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
        boolean principal = !p.getMainHandItem().isEmpty(), secundaria = !p.getOffhandItem().isEmpty();
        boolean lleva = derecho ? (principalDerecha ? principal : secundaria) : (principalDerecha ? secundaria : principal);
        return lleva ? -0.28f : 0f;
    }

    private static float golpeCurva(float t) {
        if (t < 0.13f) { float u = t / 0.13f; return 1f - (1f - u) * (1f - u); }
        if (t < 0.18f) return 1f;
        if (t < 0.58f) { float u = (t - 0.18f) / 0.39999998f; return 1f - u * u; }
        return 0f;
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
