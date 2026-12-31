package com.bejota.engrasacoins;

import com.bejota.engrasacoins.mixin.PantallaLogroMixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Los logros que los mods regalan solo por entrar al mundo (la portada de su pestaña y los que se cumplen solos)
 * no salen en pantalla ni en el chat. Siguen en la lista de progresos, y los que se ganan jugando avisan como siempre.
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
final class LogrosCallados {
    private LogrosCallados() {}

    @SubscribeEvent
    static void alArrancar(ServerStartedEvent e) { callar(e.getServer()); }

    /** Tras /reload los logros se leen de nuevo; este aviso llega antes de mandárselos a los jugadores. */
    @SubscribeEvent
    static void alRecargar(OnDatapackSyncEvent e) { callar(e.getPlayerList().getServer()); }

    private static void callar(MinecraftServer s) {
        for (AdvancementHolder h : s.getAdvancements().getAllAdvancements()) {
            if (h.id().getNamespace().equals("minecraft") || h.value().display().isEmpty()) continue;
            boolean solo = h.value().parent().isEmpty() || h.value().criteria().values().stream().anyMatch(c -> c.trigger() == CriteriaTriggers.TICK);
            if (!solo) continue;
            PantallaLogroMixin d = (PantallaLogroMixin) (Object) h.value().display().get();
            d.engrasacoins$aviso(false);
            d.engrasacoins$chat(false);
        }
    }
}
