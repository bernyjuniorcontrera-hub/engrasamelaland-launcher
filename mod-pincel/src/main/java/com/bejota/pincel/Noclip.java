package com.bejota.pincel;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.world.entity.player.Player;

/** Jugadores con el modo noclip (atravesar bloques volando). Lo usan el cliente y el servidor. */
public final class Noclip {
    private Noclip() {}

    private static final Set<UUID> ACTIVOS = ConcurrentHashMap.newKeySet();

    public static boolean activo(Player p) {
        return ACTIVOS.contains(p.getUUID()) && (p.isCreative() || p.isSpectator());
    }

    public static boolean activo(UUID id) {
        return ACTIVOS.contains(id);
    }

    public static void poner(UUID id, boolean on) {
        if (on) ACTIVOS.add(id);
        else ACTIVOS.remove(id);
    }
}
