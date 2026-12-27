package com.bejota.engrasaman;

import java.lang.reflect.Method;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.world.entity.player.Player;

/**
 * Lee el baile (emote) de Emotecraft que está haciendo un jugador, para que la rana que lleva puesta lo haga igual:
 * el giro de cada parte (cabeza, torso, brazos, piernas) y el movimiento del cuerpo entero. Todo por reflexión
 * (playerAnimator va dentro de Emotecraft): sin Emotecraft no hace nada.
 */
public final class BailesRana {
    private BailesRana() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);
    static final String[] PARTES = {"head", "torso", "rightArm", "leftArm", "rightLeg", "leftLeg"};

    /** El baile en este fotograma: giros por parte (NaN = esa parte no la mueve el baile) y el cuerpo entero. */
    public static final class Baile {
        public final float[][] giro = new float[PARTES.length][];
        public float cx, cy, cz;        // movimiento del cuerpo entero, en bloques (para un jugador normal)
        public float grx, gry, grz;     // giro del cuerpo entero, en radianes
    }

    private static boolean listo, hay;
    private static Class<?> animado;
    private static Method getAnim, setTick, activo, transform, gx, gy, gz;
    private static Object POS, ROT, NADA, CERO;
    private static long ultimoAviso;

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
            ROT = Enum.valueOf((Class) tt, "ROTATION");
            var c = v3.getConstructor(float.class, float.class, float.class);
            NADA = c.newInstance(Float.NaN, Float.NaN, Float.NaN);
            CERO = c.newInstance(0f, 0f, 0f);
            gx = v3.getMethod("getX"); gy = v3.getMethod("getY"); gz = v3.getMethod("getZ");
            hay = true;
        } catch (Throwable t) { hay = false; }
        LOG.info("PRUEBA C bailes de la rana: Emotecraft {}", hay);
    }

    private static float[] v(Object o) throws Exception {
        return new float[]{((Number) gx.invoke(o)).floatValue(), ((Number) gy.invoke(o)).floatValue(), ((Number) gz.invoke(o)).floatValue()};
    }

    /** El baile que hace ahora el jugador, o null si no está bailando. */
    public static Baile de(Player p, float pt) {
        if (!listo) preparar();
        if (!hay || !animado.isInstance(p)) return null;
        try {
            Object a = getAnim.invoke(p);
            if (a == null) return null;
            setTick.invoke(a, pt);
            if (!(Boolean) activo.invoke(a)) return null;
            Baile b = new Baile();
            for (int i = 0; i < PARTES.length; i++) {
                float[] r = v(transform.invoke(a, PARTES[i], ROT, NADA));
                b.giro[i] = Float.isNaN(r[0]) ? null : r;
            }
            float[] cp = v(transform.invoke(a, "body", POS, CERO));
            float[] cr = v(transform.invoke(a, "body", ROT, CERO));
            b.cx = cp[0]; b.cy = cp[1]; b.cz = cp[2];
            b.grx = cr[0]; b.gry = cr[1]; b.grz = cr[2];
            if (System.currentTimeMillis() - ultimoAviso > 2000) {
                ultimoAviso = System.currentTimeMillis();
                LOG.info("PRUEBA C la rana baila: cuerpo {} {} {} / brazo der {}", b.cx, b.cy, b.cz, b.giro[2] == null ? "-" : java.util.Arrays.toString(b.giro[2]));
            }
            return b;
        } catch (Throwable t) { return null; }
    }
}
