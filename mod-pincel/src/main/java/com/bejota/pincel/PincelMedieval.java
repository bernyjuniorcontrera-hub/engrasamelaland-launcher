package com.bejota.pincel;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Pincel Medieval: modo construcción (tecla B), como Axiom, para hacer la aldea del servidor. */
@Mod(PincelMedieval.MODID)
public class PincelMedieval {
    public static final String MODID = "pincelmedieval";


    public PincelMedieval(IEventBus modBus) {
        modBus.addListener(Paquetes::registrar);
        Proteccion.registrar();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) Obras.enviarA(p);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) Obras.enviarA(p);
        });
    }

}
