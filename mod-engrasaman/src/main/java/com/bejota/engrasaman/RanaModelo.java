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
        }
        float px, py;
        Player p = null; // el jugador más cercano que no sea el que lleva puesta la rana
        double mejor = 100;
        for (Player o : rana.level().players()) {
            if (o == rana.portador || o.isSpectator()) continue;
            double d2 = o.distanceToSqr(rana);
            if (d2 < mejor) { mejor = d2; p = o; }
        }
        if (p != null) {
            Vec3 d = p.getEyePosition().subtract(rana.getEyePosition());
            float hacia = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            float lado = Mth.wrapDegrees(hacia - rana.getYHeadRot());
            float arriba = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
            float vert = arriba - rana.getXRot();
            px = -Mth.clamp(lado / 40f, -1f, 1f) * 0.8f;
            py = -Mth.clamp(vert / 40f, -1f, 1f) * 0.45f;
        } else {
            double t = rana.tickCount + estado.getPartialTick();
            px = (float) Math.sin(t * 0.04) * 0.7f;
            py = (float) Math.sin(t * 0.017) * 0.2f;
        }
        // piernas y brazos al paso del jugador que la lleva (como el andar de vanilla)
        if (rana.portador != null) {
            float t = estado.getPartialTick();
            float pos = rana.portador.walkAnimation.position(t), vel = Math.min(1f, rana.portador.walkAnimation.speed(t));
            float c = Mth.cos(pos * 0.6662f), piernas = c * 1.1f * vel, brazos = c * 0.8f * vel;
            // piernas y cuerpo no tienen animación de quieto: se ponen en absoluto (sumar acumulaba el giro de cada fotograma)
            fijar("leg_l", piernas); fijar("leg_r", -piernas);
            fijar("body", rana.portador.isCrouching() ? -0.35f : 0f);
            // los brazos sí los pone la animación de quieto cada fotograma: ahí se suma el balanceo
            girar("arm_l", -brazos); girar("arm_r", brazos * 0.5f);
        }
        // el bastón siempre recto en la mano, aunque el brazo se balancee o el cuerpo se incline
        GeoBone baston = getAnimationProcessor().getBone("staff"), brazo = getAnimationProcessor().getBone("arm_r"), cuerpo = getAnimationProcessor().getBone("body");
        if (baston != null && brazo != null && cuerpo != null) { baston.setRotX(-(brazo.getRotX() + cuerpo.getRotX())); baston.setRotZ(-(brazo.getRotZ() + cuerpo.getRotZ())); }
        for (String n : new String[]{"pupil_l", "pupil_r"}) {
            GeoBone b = getAnimationProcessor().getBone(n);
            if (b != null) { b.setPosX(px); b.setPosY(py); }
        }
    }
}
