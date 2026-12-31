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

    private static final ResourceLocation TEX_MALO = ResourceLocation.fromNamespaceAndPath(Engrasaman.MODID, "textures/entity/embarraman.png");

    /** Embarraman (el hermano malvado) usa el mismo modelo con la textura en negativo. */
    @Override
    public ResourceLocation getTextureResource(RanaEntity rana) {
        if (rana.portador != null && Portadores.de(rana.portador.getUUID()).malo()) return TEX_MALO;
        return super.getTextureResource(rana);
    }

    private void fijar(String hueso, float rad) {
        GeoBone b = getAnimationProcessor().getBone(hueso);
        if (b != null) b.setRotX(rad);
    }

    private void girar(String hueso, float rad) {
        GeoBone b = getAnimationProcessor().getBone(hueso);
        if (b != null) b.setRotX(b.getRotX() + rad);
    }

    /** Si el que lleva la rana tiene un libro en la mano (para la pose de lectura sentado). */
    public static boolean leyendo(net.minecraft.world.entity.player.Player p) {
        for (var st : new net.minecraft.world.item.ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
            if (st.isEmpty()) continue;
            if (st.is(net.minecraft.world.item.Items.BOOK) || st.is(net.minecraft.world.item.Items.WRITTEN_BOOK) || st.is(net.minecraft.world.item.Items.WRITABLE_BOOK)) return true;
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
            if (id.contains("libro") || id.contains("grimorio")) return true;
        }
        return false;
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
        // sentado (en la hoguera): piernas hacia delante; con un libro en la mano lo lee abierto, con la pipa en la boca
        boolean sentado = rana.portador != null && rana.portador.isPassenger() && rana.baile == null;
        boolean lee = sentado && leyendo(rana.portador);
        GeoBone libro = getAnimationProcessor().getBone("libro"), hoja = getAnimationProcessor().getBone("hoja");
        if (libro != null) libro.setHidden(!lee);
        if (hoja != null) hoja.setHidden(!lee);
        if (sentado) {
            fijar("leg_l", 1.35f); fijar("leg_r", 1.35f);
            GeoBone pl = getAnimationProcessor().getBone("leg_l"), pr = getAnimationProcessor().getBone("leg_r");
            if (pl != null) pl.setRotY(-0.25f);
            if (pr != null) pr.setRotY(0.25f);
        }
        if (lee) {
            float t = (rana.level().getGameTime() % 24000L) + estado.getPartialTick();
            float resp = Mth.sin(t * 0.08f) * 0.03f;   // respira despacio
            fijar("arm_r", 0.95f + resp); fijar("arm_l", 0.95f + resp);
            GeoBone ar = getAnimationProcessor().getBone("arm_r"), al = getAnimationProcessor().getBone("arm_l");
            if (ar != null) { ar.setRotY(0.45f); ar.setRotZ(0f); }
            if (al != null) { al.setRotY(-0.45f); al.setRotZ(0f); }
            if (cabeza != null) cabeza.setRotX(-0.32f + resp);
            px = 0; py = -0.45f;   // los ojos en las páginas
            GeoBone pipa = getAnimationProcessor().getBone("pipe"), pipaBoca = getAnimationProcessor().getBone("pipe_mouth"), baston = getAnimationProcessor().getBone("staff");
            if (pipa != null) pipa.setHidden(true);
            if (pipaBoca != null) pipaBoca.setHidden(false);
            if (baston != null) baston.setHidden(true);
            if (libro != null) { libro.setRotX(-0.55f + resp); libro.setPosY(resp * 4f); }
            // cada 10 s pasa una hoja de derecha a izquierda (1,2 s)
            if (hoja != null) {
                float ciclo = (t % 200f) / 24f;
                float k = Mth.clamp(ciclo, 0f, 1f);
                k = k * k * (3f - 2f * k);
                hoja.setRotZ(-0.17f + k * (Mth.PI + 0.34f));
                hoja.setHidden(ciclo > 1.05f);   // al terminar, la hoja ya es parte de la página de la izquierda
            }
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
