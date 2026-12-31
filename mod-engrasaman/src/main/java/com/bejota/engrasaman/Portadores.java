package com.bejota.engrasaman;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** En el cliente: qué jugadores llevan puesta la rana y cómo (tamaño, objetos, variante). */
public final class Portadores {
    private Portadores() {}
    public static final Set<UUID> PUESTOS = ConcurrentHashMap.newKeySet();

    public record Datos(float escala, float objeto, int variante, boolean malo) {
        static final Datos NORMAL = new Datos(1f, 1f, 0, false);
    }

    public static final Map<UUID, Datos> DATOS = new ConcurrentHashMap<>();

    public static Datos de(UUID id) { return DATOS.getOrDefault(id, Datos.NORMAL); }
}
