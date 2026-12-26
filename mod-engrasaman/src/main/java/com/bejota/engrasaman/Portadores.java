package com.bejota.engrasaman;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** En el cliente: qué jugadores llevan puesta la rana. */
public final class Portadores {
    private Portadores() {}
    public static final Set<UUID> PUESTOS = ConcurrentHashMap.newKeySet();
}
