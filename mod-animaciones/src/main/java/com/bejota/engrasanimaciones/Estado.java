package com.bejota.engrasanimaciones;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Qué conjunto de animaciones usa cada jugador (lo manda el servidor). "ninguno" = movimientos normales de Minecraft. */
public final class Estado {
    private Estado() {}

    public static final String NINGUNO = "ninguno";
    public static final String POR_DEFECTO = "player";
    private static final Map<UUID, String> CONJUNTOS = new ConcurrentHashMap<>();

    public static String conjunto(UUID id) {
        return CONJUNTOS.getOrDefault(id, POR_DEFECTO);
    }

    public static void poner(UUID id, String conjunto) {
        CONJUNTOS.put(id, conjunto);
    }

    public static void limpiar() {
        CONJUNTOS.clear();
    }
}
