package com.bejota.engrasaman;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Prueba automática (-Dengrasaman.prueba=true): el comando existe y el modelo está registrado; luego se apaga. */
@EventBusSubscriber(modid = Engrasaman.MODID)
public final class Prueba {
    private Prueba() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);

    @SubscribeEvent
    public static void alArrancar(ServerStartedEvent e) {
        if (!Boolean.getBoolean("engrasaman.prueba")) return;
        MinecraftServer s = e.getServer();
        boolean ok;
        try {
            var raiz = s.getCommands().getDispatcher().getRoot().getChild("engrasaman");
            boolean cmd = raiz != null && raiz.getChild("ponerme") != null && raiz.getChild("quitarme") != null && raiz.getChild("poner") != null && raiz.getChild("forma") != null;
            var r = Engrasaman.RANA.get().create(s.overworld());
            LOG.info("PRUEBA comando /engrasaman: {}; cuerpo de la rana se crea: {}", cmd, r != null);
            ok = cmd && r != null;
        } catch (Throwable ex) {
            ok = false;
            LOG.error("PRUEBA ENGRASAMAN FALLO", ex);
        }
        LOG.info(ok ? "PRUEBA ENGRASAMAN OK" : "PRUEBA ENGRASAMAN FALLO");
        s.halt(false);
    }
}
