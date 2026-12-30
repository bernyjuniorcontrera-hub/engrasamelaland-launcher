package com.bejota.artefactos;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Prueba en la nube (-Dartefactos.prueba=true): arranca el servidor, crea el mundo y se apaga. */
@EventBusSubscriber(modid = Artefactos.MODID)
public final class Prueba {
    private Prueba() {}
    private static int t = 0;

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post e) {
        if (!Boolean.getBoolean("artefactos.prueba")) return;
        if (++t == 20 && Boolean.getBoolean("artefactos.pista")) Pista.mundoDePuzzles(e.getServer());
        if (t == 60) {
            Artefactos.LOG.info("PRUEBA ARTEFACTOS OK: items {} {} {} {}", Artefactos.BOTAS.getId(), Artefactos.CAPA.getId(), Artefactos.GUANTE.getId(), Artefactos.ESCUDO.getId());
            e.getServer().halt(false);
        }
    }
}
