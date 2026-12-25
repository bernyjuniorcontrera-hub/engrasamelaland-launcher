package com.bejota.pincel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Prueba automática: con -Dpincel.prueba=true, al arrancar el servidor construye aldeas de cada tamaño en terreno de verdad,
 * escribe npcs.json y aldeas.json, mide el tiempo y apaga el servidor. La usa GitHub Actions para revisar cada versión.
 */
@EventBusSubscriber(modid = PincelMedieval.MODID)
public final class Prueba {
    private Prueba() {}

    private static final Logger LOG = LoggerFactory.getLogger("pincelmedieval");

    @SubscribeEvent
    public static void alArrancar(ServerStartedEvent e) {
        if (!Boolean.getBoolean("pincel.prueba")) return;
        MinecraftServer server = e.getServer();
        ServerLevel level = server.overworld();
        boolean ok = true;
        try {
            BlockPos spawn = level.getSharedSpawnPos();
            int i = 0;
            for (com.bejota.pincel.nucleo.PlanAldea.Tamano t : com.bejota.pincel.nucleo.PlanAldea.Tamano.values()) {
                int x = spawn.getX() + i * 400, z = spawn.getZ();
                i++;
                for (int cx = (x >> 4) - 10; cx <= (x >> 4) + 10; cx++) for (int cz = (z >> 4) - 10; cz <= (z >> 4) + 10; cz++) level.getChunk(cx, cz);
                LOG.info("PRUEBA terreno cargado para la aldea {}", t.nombre);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                long t0 = System.nanoTime();
                int casasAntes = DatosObras.de(level).casas.size();
                Aldeas.crear(level, null, new BlockPos(x, y, z), t.ordinal(), 0, 0, 12345L + i, t.ordinal() >= 2 ? Aldeas.MURALLA : 0);
                long ms = (System.nanoTime() - t0) / 1_000_000;
                int hechas = DatosObras.de(level).casas.size() - casasAntes;
                LOG.info("PRUEBA aldea {}: {} edificios en {} ms", t.nombre, hechas, ms);
            }
            // el resto de herramientas, junto al punto de aparición
            int bx = spawn.getX() - 300, bz = spawn.getZ();
            for (int cx = (bx >> 4) - 6; cx <= (bx >> 4) + 6; cx++) for (int cz = (bz >> 4) - 6; cz <= (bz >> 4) + 6; cz++) level.getChunk(cx, cz);
            int k = 0;
            for (com.bejota.pincel.nucleo.Piezas.Pieza pz : com.bejota.pincel.nucleo.Piezas.Pieza.values()) {
                Adornos.pieza(level, null, new BlockPos(bx + (k % 6) * 14, 0, bz + (k / 6) * 14), pz.ordinal(), k % 4, 99L + k);
                k++;
            }
            for (com.bejota.pincel.nucleo.Trazados.Estilo es : com.bejota.pincel.nucleo.Trazados.Estilo.values())
                Adornos.trazado(level, null, java.util.List.of(new BlockPos(bx, 0, bz + 60 + es.ordinal() * 8), new BlockPos(bx + 40, 0, bz + 64 + es.ordinal() * 8)), es.ordinal(), 7L);
            for (com.bejota.pincel.nucleo.GeneradorCaminos.Estilo es : com.bejota.pincel.nucleo.GeneradorCaminos.Estilo.values())
                Caminos.construir(level, null, java.util.List.of(new BlockPos(bx - 60, 0, bz + es.ordinal() * 9), new BlockPos(bx - 20, 0, bz + 4 + es.ordinal() * 9)), es.ordinal(), 3L);
            Zonas.usar(level, null, Zonas.ALLANAR, new BlockPos(bx, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz - 50), bz - 50), 12, 5L);
            Zonas.usar(level, null, Zonas.BOSQUE, new BlockPos(bx + 40, 0, bz - 50), 16, 6L);
            LOG.info("PRUEBA piezas, trazados, caminos, allanar y bosque hechos");
            Obras.sincronizar(level);
            LOG.info("PRUEBA npcs.json y aldeas.json escritos en {}", server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("engrasamelaland"));
        } catch (Throwable ex) {
            ok = false;
            LOG.error("PRUEBA PINCEL FALLO", ex);
        }
        LOG.info(ok ? "PRUEBA PINCEL OK" : "PRUEBA PINCEL FALLO");
        server.halt(false);
    }
}
