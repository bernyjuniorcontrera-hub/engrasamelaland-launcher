package com.bejota.engrasanimaciones;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Una animación de GeckoLib/Blockbench (formato Bedrock "animation.json").
 * Solo se usan los huesos del jugador: cabeza, cuerpo, brazos y piernas.
 * Valores: rotación en grados y posición en píxeles, como en Blockbench.
 */
public final class Animacion {
    public final String nombre;
    public final float largo;
    public final boolean bucle;
    /** hueso normalizado -> {rotación, posición} */
    final Map<String, Canal[]> huesos = new HashMap<>();

    static final class Canal {
        float[] tiempos;
        float[][] valores;
        boolean[] suave;

        float[] en(float t) {
            int n = tiempos.length;
            if (n == 1 || t <= tiempos[0]) return valores[0];
            if (t >= tiempos[n - 1]) return valores[n - 1];
            int i = 0;
            while (i < n - 2 && t > tiempos[i + 1]) i++;
            float a = tiempos[i], b = tiempos[i + 1];
            float f = b > a ? (t - a) / (b - a) : 0f;
            float[] r = new float[3];
            if (suave[i] || suave[i + 1]) {
                float[] p0 = valores[Math.max(0, i - 1)], p1 = valores[i], p2 = valores[i + 1], p3 = valores[Math.min(n - 1, i + 2)];
                float f2 = f * f, f3 = f2 * f;
                for (int k = 0; k < 3; k++) {
                    r[k] = 0.5f * ((2 * p1[k]) + (-p0[k] + p2[k]) * f + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * f2
                            + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * f3);
                }
            } else {
                for (int k = 0; k < 3; k++) r[k] = valores[i][k] + (valores[i + 1][k] - valores[i][k]) * f;
            }
            return r;
        }
    }

    Animacion(String nombre, float largo, boolean bucle) {
        this.nombre = nombre;
        this.largo = largo;
        this.bucle = bucle;
    }

    /** Suma esta animación en el momento t (segundos), multiplicada por peso. Salida: hueso -> {rx,ry,rz,px,py,pz}. */
    public void muestrear(float t, float peso, Map<String, float[]> salida) {
        if (largo > 0) t = bucle ? ((t % largo) + largo) % largo : Math.min(t, largo);
        for (var e : huesos.entrySet()) {
            float[] o = salida.computeIfAbsent(e.getKey(), k -> new float[6]);
            Canal[] c = e.getValue();
            for (int j = 0; j < 2; j++) {
                if (c[j] == null) continue;
                float[] v = c[j].en(t);
                for (int k = 0; k < 3; k++) o[j * 3 + k] += v[k] * peso;
            }
        }
    }

    public int numHuesos() {
        return huesos.size();
    }

    // ---------- lectura ----------

    /** Nombre de hueso de cualquier modelo (RightArm, right_arm, bipedRightArm, armRight...) a uno de los 6 del jugador. */
    public static String hueso(String n) {
        String s = n.toLowerCase().replaceAll("[^a-z]", "").replace("biped", "");
        if (s.equals("head") || s.equals("cabeza")) return "head";
        if (s.equals("body") || s.equals("torso") || s.equals("cuerpo") || s.equals("chest")) return "body";
        boolean der = s.contains("right") || s.contains("der");
        boolean izq0 = s.contains("left") || s.contains("izq");
        boolean bajo = s.contains("lower") || s.contains("knee") || s.contains("shin") || s.contains("calf") || s.contains("espinilla")
                || s.contains("rodilla") || s.contains("forearm") || s.contains("elbow") || s.contains("antebrazo") || s.contains("codo")
                || s.contains("bottom") || s.endsWith("2");
        boolean esPierna = s.contains("leg") || s.contains("pierna") || s.contains("knee") || s.contains("shin") || s.contains("calf")
                || s.contains("espinilla") || s.contains("rodilla");
        boolean esBrazo = s.contains("arm") || s.contains("brazo") || s.contains("elbow") || s.contains("codo");
        if (bajo && esPierna && der) return "rightshin";
        if (bajo && esPierna && izq0) return "leftshin";
        if (bajo && esBrazo && der) return "rightforearm";
        if (bajo && esBrazo && izq0) return "leftforearm";
        boolean izq = s.contains("left") || s.contains("izq");
        boolean brazo = s.contains("arm") || s.contains("brazo");
        boolean pierna = s.contains("leg") || s.contains("pierna");
        if (der && brazo && !s.contains("lower")) return "rightarm";
        if (izq && brazo && !s.contains("lower")) return "leftarm";
        if (der && pierna && !s.contains("lower")) return "rightleg";
        if (izq && pierna && !s.contains("lower")) return "leftleg";
        return null;
    }

    static Animacion leer(String nombre, JsonObject o) {
        float largo = o.has("animation_length") ? o.get("animation_length").getAsFloat() : 0f;
        boolean bucle = o.has("loop") && o.get("loop").isJsonPrimitive()
                && (o.get("loop").getAsJsonPrimitive().isBoolean() ? o.get("loop").getAsBoolean() : "true".equals(o.get("loop").getAsString()));
        Animacion a = new Animacion(nombre, largo, bucle);
        float maxT = 0f;
        if (o.has("bones") && o.get("bones").isJsonObject()) {
            for (var e : o.getAsJsonObject("bones").entrySet()) {
                String h = hueso(e.getKey());
                if (h == null || !e.getValue().isJsonObject()) continue;
                JsonObject b = e.getValue().getAsJsonObject();
                Canal rot = canal(b.get("rotation"));
                Canal pos = canal(b.get("position"));
                if (rot == null && pos == null) continue;
                Canal[] previo = a.huesos.get(h);
                if (previo != null) { // dos huesos con el mismo destino: se queda el primero que tenga datos
                    if (previo[0] == null) previo[0] = rot;
                    if (previo[1] == null) previo[1] = pos;
                } else a.huesos.put(h, new Canal[]{rot, pos});
                for (Canal c : new Canal[]{rot, pos}) if (c != null) maxT = Math.max(maxT, c.tiempos[c.tiempos.length - 1]);
            }
        }
        if (largo <= 0f) {
            Animacion b = new Animacion(nombre, maxT, bucle);
            b.huesos.putAll(a.huesos);
            return b;
        }
        return a;
    }

    private static Canal canal(JsonElement e) {
        if (e == null || e.isJsonNull()) return null;
        Canal c = new Canal();
        float[] fijo = vector(e);
        if (fijo != null) {
            c.tiempos = new float[]{0f};
            c.valores = new float[][]{fijo};
            c.suave = new boolean[]{false};
            return c;
        }
        if (!e.isJsonObject()) return null;
        TreeMap<Float, JsonElement> claves = new TreeMap<>();
        for (var k : e.getAsJsonObject().entrySet()) {
            try {
                claves.put(Float.parseFloat(k.getKey()), k.getValue());
            } catch (NumberFormatException ignored) {
            }
        }
        if (claves.isEmpty()) return null;
        List<Float> ts = new ArrayList<>();
        List<float[]> vs = new ArrayList<>();
        List<Boolean> sv = new ArrayList<>();
        for (var k : claves.entrySet()) {
            JsonElement v = k.getValue();
            float[] vec = vector(v);
            boolean suave = false;
            if (vec == null && v.isJsonObject()) {
                JsonObject vo = v.getAsJsonObject();
                if (vo.has("post")) vec = vector(vo.get("post"));
                if (vec == null && vo.has("pre")) vec = vector(vo.get("pre"));
                if (vec == null && vo.has("vector")) vec = vector(vo.get("vector"));
                String modo = vo.has("lerp_mode") ? vo.get("lerp_mode").getAsString() : vo.has("easing") ? vo.get("easing").getAsString() : "";
                suave = modo.toLowerCase().contains("catmull");
            }
            if (vec == null) continue;
            ts.add(k.getKey());
            vs.add(vec);
            sv.add(suave);
        }
        if (ts.isEmpty()) return null;
        c.tiempos = new float[ts.size()];
        c.valores = new float[ts.size()][];
        c.suave = new boolean[ts.size()];
        for (int i = 0; i < ts.size(); i++) {
            c.tiempos[i] = ts.get(i);
            c.valores[i] = vs.get(i);
            c.suave[i] = sv.get(i);
        }
        return c;
    }

    private static float[] vector(JsonElement e) {
        if (e.isJsonPrimitive()) {
            float f = numero(e);
            return new float[]{f, f, f};
        }
        if (!e.isJsonArray()) return null;
        JsonArray a = e.getAsJsonArray();
        float[] r = new float[3];
        for (int i = 0; i < 3 && i < a.size(); i++) r[i] = numero(a.get(i));
        return r;
    }

    private static float numero(JsonElement e) {
        try {
            if (e.getAsJsonPrimitive().isNumber()) return e.getAsFloat();
            return Float.parseFloat(e.getAsString().trim());
        } catch (Exception ex) {
            return 0f; // expresiones molang no soportadas
        }
    }
}
