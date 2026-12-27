package com.bejota.engrasaman;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * Los bailes de Emotecraft bajan el cuerpo entero lo que hace falta para un jugador normal (piernas de 12 px); a quien
 * lleva el modelo de Engrasaman en Customizable Player Models (piernas de 4 px) se le reduce esa bajada a un tercio, para
 * que no se hunda en el suelo al sentarse o agacharse. Todo por reflexión: sin esos mods no hace nada.
 */
@EventBusSubscriber(modid = Engrasaman.MODID, value = Dist.CLIENT)
public final class SueloBailes {
    private SueloBailes() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);
    static final String MODELO = "bejota-engrasaman";
    static final float PIERNAS = 4f / 12f;

    private static boolean listo, hayBailes, hayCPM;
    private static Class<?> animado;
    private static Method getAnim, setTick, activo, transform, gy;
    private static Object POS, CERO;
    private static Object cargador;
    private static Method cargado;
    private static final Map<UUID, Long> comprobado = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> esRana = new ConcurrentHashMap<>();
    private static String ultimoId = "?";
    private static long ultimoAviso;
    private static final ThreadLocal<Boolean> empujado = ThreadLocal.withInitial(() -> false);

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void preparar() {
        listo = true;
        try {
            animado = Class.forName("dev.kosmx.playerAnim.impl.IAnimatedPlayer");
            getAnim = animado.getMethod("playerAnimator_getAnimation");
            Class<?> ap = getAnim.getReturnType();
            setTick = ap.getMethod("setTickDelta", float.class);
            activo = ap.getMethod("isActive");
            Class<?> tt = Class.forName("dev.kosmx.playerAnim.api.TransformType");
            Class<?> v3 = Class.forName("dev.kosmx.playerAnim.core.util.Vec3f");
            transform = ap.getMethod("get3DTransform", String.class, tt, v3);
            POS = Enum.valueOf((Class) tt, "POSITION");
            CERO = v3.getConstructor(float.class, float.class, float.class).newInstance(0f, 0f, 0f);
            gy = v3.getMethod("getY");
            hayBailes = true;
        } catch (Throwable t) { hayBailes = false; }
        try {
            Class<?> mca = Class.forName("com.tom.cpm.shared.MinecraftClientAccess");
            Object acc = mca.getMethod("get").invoke(null);
            cargador = mca.getMethod("getDefinitionLoader").invoke(acc);
            cargado = cargador.getClass().getMethod("getLoadedPlayer", Object.class);
            hayCPM = true;
        } catch (Throwable t) { hayCPM = false; }
        LOG.info("PRUEBA CPM suelo: bailes {} / Customizable Player Models {}", hayBailes, hayCPM);
    }

    /** Si el jugador lleva el modelo de Engrasaman en CPM (se mira como mucho una vez por segundo). */
    static boolean llevaRana(Player p) {
        if (!listo) preparar();
        if (!hayCPM) return false;
        long ahora = System.currentTimeMillis();
        Long antes = comprobado.get(p.getUUID());
        if (antes != null && ahora - antes < 1000) return esRana.getOrDefault(p.getUUID(), false);
        comprobado.put(p.getUUID(), ahora);
        boolean r = false;
        try {
            Object jugador = cargado.invoke(cargador, p.getGameProfile());
            if (jugador == null) ultimoId = "sin jugador cargado";
            if (jugador != null) {
                Object def = jugador.getClass().getMethod("getModelDefinition").invoke(jugador);
                if (def != null) {
                    Object anims = def.getClass().getMethod("getAnimations").invoke(def);
                    Object id = anims.getClass().getMethod("getProfileId").invoke(anims);
                    ultimoId = String.valueOf(id);
                    r = MODELO.equals(id);
                }
            }
        } catch (Throwable t) { r = false; }
        Boolean prev = esRana.put(p.getUUID(), r);
        if (prev == null || prev != r) LOG.info("PRUEBA CPM suelo: {} lleva la rana de CPM: {} (modelo {})", p.getName().getString(), r, ultimoId);
        return r;
    }

    // la última en ejecutarse: si otro cancela el dibujo antes, aquí no se empuja nada (y no queda la pila descuadrada)
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void antes(RenderPlayerEvent.Pre e) {
        if (!listo) preparar();
        if (!hayBailes || !hayCPM) return;
        Player p = e.getEntity();
        if (!animado.isInstance(p) || !llevaRana(p)) return;
        try {
            Object a = getAnim.invoke(p);
            if (a == null) return;
            setTick.invoke(a, e.getPartialTick());
            if (!(Boolean) activo.invoke(a)) return;
            float y = ((Number) gy.invoke(transform.invoke(a, "body", POS, CERO))).floatValue();
            if (System.currentTimeMillis() - ultimoAviso > 1000) { ultimoAviso = System.currentTimeMillis(); LOG.info("PRUEBA CPM suelo: el baile baja el cuerpo {}", y); }
            if (y == 0) return;
            e.getPoseStack().pushPose();
            e.getPoseStack().translate(0, -y * (1 - PIERNAS), 0);   // deja solo un tercio de la bajada del baile
            empujado.set(true);
        } catch (Throwable t) { /* sin corrección */ }
    }

    @SubscribeEvent
    public static void despues(RenderPlayerEvent.Post e) {
        if (empujado.get()) {
            e.getPoseStack().popPose();
            empujado.set(false);
        }
    }
}
