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
        boolean soloVilla = Boolean.getBoolean("pincel.villa");
        MinecraftServer server = e.getServer();
        ServerLevel level = server.overworld();
        boolean ok = true;
        try {
            BlockPos spawn = level.getSharedSpawnPos();
            // el pueblo con construcciones reales, en dos sitios distintos
            for (int i = 0; i < (soloVilla ? 1 : 2); i++) {
                int x = spawn.getX() + i * 400, z = spawn.getZ();
                for (int cx = (x >> 4) - 12; cx <= (x >> 4) + 12; cx++) for (int cz = (z >> 4) - 12; cz <= (z >> 4) + 12; cz++) level.getChunk(cx, cz);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                long t0 = System.nanoTime();
                Pueblo.crear(level, null, new BlockPos(x, y, z), 777L + i);
                LOG.info("PRUEBA pueblo {} hecho en {} ms ({} plantillas cargadas)", i + 1, (System.nanoTime() - t0) / 1_000_000, com.bejota.pincel.nucleo.Plantillas.todas().size());                boolean centro = Proteccion.dentro(level, new BlockPos(x, y, z)), lejos = Proteccion.dentro(level, new BlockPos(x + 1000, y, z + 1000));
                LOG.info("PRUEBA proteccion pueblo {}: centro protegido={} lejos protegido={}", i + 1, centro, lejos);
                if (!centro || lejos) ok = false;
                var fuentes = DatosObras.de(level).fuentes.values();
                LOG.info("PRUEBA waypoint fuente: {}", fuentes.stream().map(java.util.Arrays::toString).toList());
                if (fuentes.size() != i + 1) ok = false;
            }
            if (soloVilla) {
                int[] c = DatosObras.de(level).fuentes.values().iterator().next();
                StringBuilder b = new StringBuilder(c[0] + " " + c[1] + " " + c[2] + "\n");
                java.nio.file.Files.writeString(java.nio.file.Path.of("fuente.txt"), b.toString());
                LOG.info("PRUEBA PINCEL OK");
                server.halt(false);
                return;
            }
            // el resto de herramientas, junto al punto de aparición
            int bx = spawn.getX() - 300, bz = spawn.getZ();
            for (int cx = (bx >> 4) - 6; cx <= (bx >> 4) + 6; cx++) for (int cz = (bz >> 4) - 6; cz <= (bz >> 4) + 6; cz++) level.getChunk(cx, cz);
            int k = 0;
            for (int pz = 0; pz < com.bejota.pincel.nucleo.Plantillas.todas().size(); pz++) {
                Adornos.pieza(level, null, new BlockPos(bx + (k % 8) * 32, 0, bz - 400 + (k / 8) * 32), pz, k % 4, 99L + k);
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
