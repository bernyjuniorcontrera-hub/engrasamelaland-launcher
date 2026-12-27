package com.bejota.engrasaman;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * Modelo de la rana: la cabeza gira hacia donde mira el jugador que la lleva (hueso "head") y además las pupilas se
 * mueven solas hacia el jugador más cercano; si no hay nadie cerca, miran de un lado a otro despacio.
 */
public class RanaModelo extends DefaultedEntityGeoModel<RanaEntity> {
    public RanaModelo() {
        super(ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "engrasaman"), true);
    }

    private void fijar(String hueso, float rad) {
        GeoBone b = getAnimationProcessor().getBone(hueso);
        if (b != null) b.setRotX(rad);
    }

    private void girar(String hueso, float rad) {
        GeoBone b = getAnimationProcessor().getBone(hueso);
        if (b != null) b.setRotX(b.getRotX() + rad);
    }

    @Override
    public void setCustomAnimations(RanaEntity rana, long id, AnimationState<RanaEntity> estado) {
        super.setCustomAnimations(rana, id, estado);
        // GeckoLib gira la cabeza al revés en vertical con este modelo (mirabas abajo y la rana miraba arriba): se invierte y se limita
        // cabeza arriba/abajo con la mirada, calculado aquí mismo (más suave que el jugador y con tope)
        GeoBone cabeza = getAnimationProcessor().getBone("head");
        if (cabeza != null) {
            float pitch = Float.isNaN(DibujoJugador.pitchPrueba) ? Mth.lerp(estado.getPartialTick(), rana.xRotO, rana.getXRot()) : DibujoJugador.pitchPrueba;
            cabeza.setRotX(Mth.clamp(-pitch * Mth.DEG_TO_RAD * 0.6f, -0.4f, 0.4f));
            // la barba sigue colgando recta aunque la cabeza (o el cuerpo al agacharse) se incline: así no se mete en el pecho
            GeoBone barba = getAnimationProcessor().getBone("beard");
            GeoBone cuerpo = getAnimationProcessor().getBone("body");
            float inclinado = cabeza.getRotX();   // al agacharse se inclina la rana entera (DibujoJugador), no solo el cuerpo
            if (barba != null) barba.setRotX(barba.getRotX() - inclinado);
        }
        // pupilas negras que miran hacia donde mira el que lleva la rana (además del giro de la cabeza)
        float px = 0, py = 0;
        if (rana.portador != null) {
            float t0 = estado.getPartialTick();
            float lado = Mth.wrapDegrees(Mth.lerp(t0, rana.yHeadRotO, rana.yHeadRot) - Mth.lerp(t0, rana.yBodyRotO, rana.yBodyRot)) + DibujoJugador.yawPrueba;
            float vert = Float.isNaN(DibujoJugador.pitchPrueba) ? Mth.lerp(t0, rana.xRotO, rana.getXRot()) : DibujoJugador.pitchPrueba;
            px = -Mth.clamp(lado / 45f, -1f, 1f) * 0.5f;   // la raya de la pupila no se sale del iris
            py = -Mth.clamp(vert / 40f, -1f, 1f) * 0.5f;
        }
        // piernas y brazos al paso del jugador que la lleva (como el andar de vanilla)
        if (rana.portador != null) {
            float t = estado.getPartialTick();
            float pos = rana.portador.walkAnimation.position(t), vel = Math.min(1f, rana.portador.walkAnimation.speed(t));
            float c = Mth.cos(pos * 0.6662f), piernas = c * 1.1f * vel, brazos = c * 0.8f * vel;
            // piernas y cuerpo no tienen animación de quieto: se ponen en absoluto (sumar acumulaba el giro de cada fotograma)
            fijar("leg_l", piernas); fijar("leg_r", -piernas);
            fijar("body", 0f);   // el cuerpo no se dobla solo: al agacharse y al caminar se mueve la rana entera (DibujoJugador)
            // los brazos sí los pone la animación de quieto cada fotograma: ahí se suma el balanceo
            girar("arm_l", -brazos);   // el derecho agarra el bastón y no se balancea
            boolean diestro = rana.portador.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
            boolean ocupada = !(diestro ? rana.portador.getMainHandItem() : rana.portador.getOffhandItem()).isEmpty();
            boolean conBaston = Portadores.de(rana.portador.getUUID()).variante() == 1;
            // con algo en la mano derecha, el brazo lo sostiene hacia delante; con bastón, el brazo baja a agarrarlo
            if (ocupada) fijar("arm_r", 0.87f);
            else if (conBaston) fijar("arm_r", 0.87f);
            // golpe al atacar o usar: el brazo de la mano principal baja de golpe, como el jugador
            float golpe = rana.portador.getAttackAnim(t);
            if (golpe > 0) girar(diestro ? "arm_r" : "arm_l", Mth.sin(Mth.sqrt(golpe) * Mth.PI) * 1.3f);
            GeoBone pipa = getAnimationProcessor().getBone("pipe"), pipaBoca = getAnimationProcessor().getBone("pipe_mouth"),
                    brazoD = getAnimationProcessor().getBone("arm_r"), baston = getAnimationProcessor().getBone("staff");
            if (pipa != null && brazoD != null) {
                pipa.setHidden(ocupada || conBaston);
                pipa.setRotX(-brazoD.getRotX());   // la pipa queda derecha en el puño aunque el brazo esté levantado
            }
            if (pipaBoca != null) pipaBoca.setHidden(!ocupada || conBaston);
            if (baston != null) baston.setHidden(ocupada || !conBaston);
        }
        // bailes de Emotecraft: cada parte del jugador mueve el hueso de la rana que le toca (vanilla → GeckoLib: x y y al revés)
        if (rana.baile != null) {
            String[] huesos = {"head", "body", "arm_r", "arm_l", "leg_r", "leg_l"};
            for (int i = 0; i < huesos.length; i++) {
                float[] g = rana.baile.giro[i];
                GeoBone b = getAnimationProcessor().getBone(huesos[i]);
                if (g == null || b == null) continue;
                b.setRotX(-g[0]); b.setRotY(-g[1]); b.setRotZ(g[2]);
            }
            GeoBone pipa = getAnimationProcessor().getBone("pipe"), brazoD = getAnimationProcessor().getBone("arm_r");
            if (pipa != null && brazoD != null && rana.baile.giro[2] != null) pipa.setRotX(0);   // en el baile la pipa sigue al brazo
        }
        for (String n : new String[]{"pupil_l", "pupil_r"}) {
            GeoBone b = getAnimationProcessor().getBone(n);
            if (b != null) { b.setPosX(px); b.setPosY(py); }
        }
    }
}
