package com.bejota.engrasacoins;

import java.nio.file.Files;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Prueba automática (-Dengrasacoins.prueba=true): arranca, coloca NPC de un npcs.json de ejemplo, lee aldeas.json y se apaga. */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Prueba {
    private Prueba() {}

    private static final Logger LOG = LoggerFactory.getLogger(EngrasaCoins.MODID);

    @SubscribeEvent
    public static void alArrancar(ServerStartedEvent e) {
        if (!Boolean.getBoolean("engrasacoins.prueba")) return;
        MinecraftServer s = e.getServer();
        boolean ok = true;
        try {
            ServerLevel level = s.overworld();
            BlockPos sp = level.getSharedSpawnPos();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ());
            Path dir = Servidor.carpeta(s);
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("npcs.json"), "{\"dimension\":\"minecraft:overworld\",\"npcs\":["
                    + "{\"id\":\"banquero_1\",\"oficio\":\"banquero\",\"x\":" + sp.getX() + ",\"y\":" + y + ",\"z\":" + sp.getZ() + ",\"mira\":\"south\"},"
                    + "{\"id\":\"tabernero_2\",\"oficio\":\"tabernero\",\"x\":" + (sp.getX() + 3) + ",\"y\":" + y + ",\"z\":" + sp.getZ() + ",\"mira\":\"east\"}]}");
            Files.writeString(dir.resolve("aldeas.json"), "{\"aldeas\":[{\"id\":1,\"nombre\":\"la aldea\",\"dimension\":\"minecraft:overworld\",\"x\":" + sp.getX() + ",\"z\":" + sp.getZ() + ",\"radio\":60}]}");
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "npcs colocar");
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "npcs colocar"); // la segunda vez reemplaza, no duplica
            long n = level.getEntitiesOfClass(Villager.class, new AABB(sp).inflate(8), v -> v.getTags().contains("engrasa_npc")).size();
            Villager b = level.getEntitiesOfClass(Villager.class, new AABB(sp).inflate(8), v -> v.getTags().contains("engrasa_npc_banquero_1")).stream().findFirst().orElse(null);
            LOG.info("PRUEBA npcs en el mundo: {} (deben ser 2); ofertas del banquero: {}", n, b == null ? -1 : b.getOffers().size());
            if (n != 2 || b == null || b.getOffers().size() != 4) ok = false;
            boolean snd = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(Sonidos.ORO.get(5).getId()) && s.getCommands().getDispatcher().getRoot().getChild("sonidomoneda") != null;
            boolean esm = Sonidos.esMoneda(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));
            LOG.info("PRUEBA sonido de moneda registrado: {}; lingote no cuenta como moneda: {}", snd, !esm);
            if (!snd || esm) ok = false;
        } catch (Throwable ex) {
            ok = false;
            LOG.error("PRUEBA ENGRASACOINS FALLO", ex);
        }
        LOG.info(ok ? "PRUEBA ENGRASACOINS OK" : "PRUEBA ENGRASACOINS FALLO");
        s.halt(false);
    }
}
