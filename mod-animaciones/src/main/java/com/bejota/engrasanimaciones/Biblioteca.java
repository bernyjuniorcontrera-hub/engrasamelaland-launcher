package com.bejota.engrasanimaciones;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Todos los conjuntos de animaciones cargados. Un conjunto = un archivo
 * (player.animation.json -> conjunto "player"), con hasta 4 papeles:
 * quieto, andar, correr y sentado. Cada animación del archivo se asigna a un
 * papel por su nombre (idle/quieto, walk/andar, run/correr, sit/sentado).
 */
public final class Biblioteca {
    public static final String QUIETO = "quieto", ANDAR = "andar", CORRER = "correr", SENTADO = "sentado",
            AGACHADO = "agachado", AGACHADO_ANDAR = "agachado_andar", SALTO = "salto";

    public static volatile Biblioteca ACTUAL = new Biblioteca();

    private final Map<String, Map<String, Animacion>> conjuntos = new HashMap<>();

    public static String papel(String nombreAnim) {
        String s = nombreAnim.toLowerCase(Locale.ROOT);
        int p = s.lastIndexOf('.');
        String ultimo = p >= 0 ? s.substring(p + 1) : s;
        for (String t : new String[]{ultimo, s}) {
            boolean agacha = t.contains("sneak") || t.contains("crouch") || t.contains("agach");
            if (agacha && (t.contains("walk") || t.contains("andar") || t.contains("move") || t.contains("camin"))) return AGACHADO_ANDAR;
            if (agacha) return AGACHADO;
            if (t.contains("jump") || t.contains("salt") || t.contains("fall") || t.contains("caer")) return SALTO;
            if (t.contains("sit") || t.contains("sent") || t.contains("ride") || t.contains("montar")) return SENTADO;
            if (t.contains("run") || t.contains("sprint") || t.contains("corr")) return CORRER;
            if (t.contains("walk") || t.contains("andar") || t.contains("camin")) return ANDAR;
            if (t.contains("idle") || t.contains("quiet") || t.contains("stand") || t.contains("parado")) return QUIETO;
        }
        return null;
    }

    /** Lee un archivo .animation.json y lo añade (o reemplaza) como conjunto. Devuelve cuántas animaciones reconoció. */
    public int leer(String conjunto, Reader r) {
        JsonObject raiz = JsonParser.parseReader(r).getAsJsonObject();
        JsonObject anims = raiz.has("animations") ? raiz.getAsJsonObject("animations") : raiz;
        Map<String, Animacion> m = new HashMap<>();
        for (var e : anims.entrySet()) {
            if (!e.getValue().isJsonObject()) continue;
            String papel = papel(e.getKey());
            if (papel == null || m.containsKey(papel)) continue;
            Animacion a = Animacion.leer(e.getKey(), e.getValue().getAsJsonObject());
            if (a.numHuesos() > 0) m.put(papel, a);
        }
        if (!m.isEmpty()) conjuntos.put(conjunto.toLowerCase(Locale.ROOT), m);
        return m.size();
    }

    /** Carga todos los *.animation.json de una carpeta (si existe). */
    public void leerCarpeta(Path carpeta) {
        if (!Files.isDirectory(carpeta)) return;
        try (var s = Files.list(carpeta)) {
            for (Path f : (Iterable<Path>) s::iterator) {
                String n = f.getFileName().toString();
                if (!n.endsWith(".json")) continue;
                String conj = n.replace(".animation.json", "").replace(".json", "");
                try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                    int k = leer(conj, r);
                    EngrasaAnimaciones.LOG.info("Animaciones: {} -> conjunto '{}' ({} papeles)", n, conj, k);
                } catch (Exception ex) {
                    EngrasaAnimaciones.LOG.warn("Animaciones: no pude leer {}: {}", f, ex.toString());
                }
            }
        } catch (Exception ex) {
            EngrasaAnimaciones.LOG.warn("Animaciones: no pude abrir {}: {}", carpeta, ex.toString());
        }
    }

    public Animacion buscar(String conjunto, String papel) {
        Map<String, Animacion> m = conjuntos.get(conjunto);
        if (m == null) m = conjuntos.get("player");
        return m == null ? null : m.get(papel);
    }

    public boolean tiene(String conjunto) {
        return conjuntos.containsKey(conjunto);
    }

    public TreeSet<String> nombres() {
        return new TreeSet<>(conjuntos.keySet());
    }
}
