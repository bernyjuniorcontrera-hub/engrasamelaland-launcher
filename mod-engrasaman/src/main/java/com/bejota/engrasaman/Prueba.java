package com.bejota.engrasaman;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Prueba automática (-Dengrasaman.prueba=true): pone a Engrasaman, le pega y comprueba que sigue ahí; luego se apaga. */
@EventBusSubscriber(modid = Engrasaman.MODID)
public final class Prueba {
    private Prueba() {}

    private static final Logger LOG = LoggerFactory.getLogger(Engrasaman.MODID);

    @SubscribeEvent
    public static void alArrancar(ServerStartedEvent e) {
        if (!Boolean.getBoolean("engrasaman.prueba")) return;
        MinecraftServer s = e.getServer();
        boolean ok = true;
        try {
            ServerLevel level = s.overworld();
            BlockPos sp = level.getSharedSpawnPos();
            BlockPos pos = new BlockPos(sp.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getX(), sp.getZ()), sp.getZ());
            RanaEntity r = Engrasaman.RANA.get().spawn(level, pos, MobSpawnType.COMMAND);
            if (r == null) { ok = false; LOG.error("PRUEBA no se pudo poner a Engrasaman"); }
            else {
                r.hurt(level.damageSources().generic(), 100f);
                for (int i = 0; i < 40; i++) r.tick();
                long n = level.getEntitiesOfClass(RanaEntity.class, new AABB(pos).inflate(16)).size();
                LOG.info("PRUEBA Engrasaman en el mundo: {}, vida {} de {}", n, r.getHealth(), r.getMaxHealth());
                if (n != 1 || !r.isAlive() || r.getHealth() < r.getMaxHealth()) ok = false;
            }
        } catch (Throwable ex) {
            ok = false;
            LOG.error("PRUEBA ENGRASAMAN FALLO", ex);
        }
        LOG.info(ok ? "PRUEBA ENGRASAMAN OK" : "PRUEBA ENGRASAMAN FALLO");
        s.halt(false);
    }
}
