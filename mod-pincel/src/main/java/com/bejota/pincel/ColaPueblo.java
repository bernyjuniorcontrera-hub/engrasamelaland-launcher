package com.bejota.pincel;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Un solo pueblo a la vez. Al pedirlo se avisa a todos (sale el cargador) y se construye dos ticks después,
 * para que el aviso llegue antes de que el servidor se quede ocupado construyendo.
 */
@EventBusSubscriber(modid = PincelMedieval.MODID)
public final class ColaPueblo {
    private ColaPueblo() {}

    private static boolean ocupado;
    private static int espera;
    private static ServerLevel nivel;
    private static ServerPlayer quien;
    private static BlockPos centro;
    private static long semilla;

    public static boolean ocupado() { return ocupado; }

    static void pedir(ServerLevel level, ServerPlayer p, BlockPos c, long s) {
        if (ocupado) {
            Bloques.aviso(p, "Ya se está construyendo un pueblo. Espera a que termine.", ChatFormatting.YELLOW);
            return;
        }
        ocupado = true; espera = 2; nivel = level; quien = p; centro = c; semilla = s;
        PacketDistributor.sendToAllPlayers(new Paquetes.CargaPueblo(true, p.getGameProfile().getName()));
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (!ocupado || --espera > 0) return;
        try {
            Pueblo.crear(nivel, quien, centro, semilla);
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().error("Pincel: falló la construcción del pueblo", ex);
            Bloques.aviso(quien, "No se pudo construir el pueblo: " + ex.getMessage(), ChatFormatting.YELLOW);
        } finally {
            ocupado = false; nivel = null; quien = null;
            PacketDistributor.sendToAllPlayers(new Paquetes.CargaPueblo(false, ""));
        }
    }
}
