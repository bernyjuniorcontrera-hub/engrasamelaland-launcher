package com.bejota.artefactos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que pasa en el servidor: vuelos y ondas de las botas, planeo, embestida del escudo y el agarre del guantelete. */
@EventBusSubscriber(modid = Artefactos.MODID)
public final class Servidor {
    private Servidor() {}

    private static final Map<UUID, Integer> VUELO = new HashMap<>();      // ticks desde el despegue de las botas
    private static final Map<UUID, Long> GRACIA = new HashMap<>();        // sin daño de caída hasta este tick
    private static final Set<UUID> PLANEANDO = new HashSet<>();

    // ---------- botas del salto de chispa ----------
    public static void salto(ServerPlayer p, int carga) {
        if (!Artefactos.lleva(p, Artefactos.BOTAS.get()) || carga < 15) return;
        VUELO.put(p.getUUID(), 0);
        ServerLevel l = p.serverLevel();
        l.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.3f);
        l.sendParticles(Particulas.BRASA.get(), p.getX(), p.getY() + 0.1, p.getZ(), 25, 0.35, 0.05, 0.35, 0.06);
        l.sendParticles(Particulas.MAGMA.get(), p.getX(), p.getY() + 0.2, p.getZ(), 5, 0.3, 0.05, 0.3, 0.08);
        l.sendParticles(Particulas.HUMO.get(), p.getX(), p.getY() + 0.1, p.getZ(), 4, 0.3, 0.05, 0.3, 0.01);
    }

    private static void onda(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        double x = p.getX(), y = p.getY() + 0.15, z = p.getZ();
        for (int a = 0; a < 360; a += 12) {
            double c = Math.cos(Math.toRadians(a)), s = Math.sin(Math.toRadians(a));
            l.sendParticles(Particulas.BRASA.get(), x + c * 1.2, y, z + s * 1.2, 1, 0, 0, 0, 0.0);
            l.sendParticles(Particulas.BRASA.get(), x + c * 2.4, y, z + s * 2.4, 1, c * 0.1, 0.02, s * 0.1, 0.0);
            if (a % 36 == 0) l.sendParticles(Particulas.CHISPA.get(), x + c * 3.5, y, z + s * 3.5, 2, 0.1, 0.05, 0.1, 0.01);
        }
        l.sendParticles(Particulas.MAGMA.get(), x, y + 0.2, z, 8, 0.6, 0.1, 0.6, 0.08);
        l.sendParticles(Particulas.HUMO.get(), x, y, z, 6, 0.8, 0.1, 0.8, 0.01);
        l.sendParticles(Particulas.ARO.get(), x, y + 0.3, z, 1, 0, 0, 0, 0);
        PacketDistributor.sendToPlayer(p, new Red.Efecto(1));
        l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.45f, 1.7f);
        l.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 0.8f);
        for (LivingEntity le : l.getEntitiesOfClass(LivingEntity.class, new AABB(x - 4, y - 2, z - 4, x + 4, y + 2, z + 4))) {
            if (le == p || le.distanceToSqr(p) > 16) continue;
            le.knockback(1.1, p.getX() - le.getX(), p.getZ() - le.getZ());
            le.hurtMarked = true;
        }
        Artefactos.LOG.info("PRUEBA S onda de fuego al aterrizar en {} {} {}", (int) x, (int) y, (int) z);
    }

    // ---------- capa de ceniza ----------
    public static void planeo(ServerPlayer p, boolean si) {
        if (si && Artefactos.lleva(p, Artefactos.CAPA.get())) PLANEANDO.add(p.getUUID()); else PLANEANDO.remove(p.getUUID());
    }

    // ---------- escudo de brasas: embestida ----------
    private static final Map<UUID, Integer> EMBISTE = new HashMap<>();   // ticks que le quedan a la embestida
    private static final Map<UUID, Long> ESPERA = new HashMap<>();       // no puede volver a embestir hasta este tick
    private static final Map<UUID, Set<Integer>> TUMBADOS = new HashMap<>();
    public static final int DURA = 8, RECARGA = 50;

    public static void embestida(ServerPlayer p) {
        long ahora = p.level().getGameTime();
        if (!(p.getUseItem().getItem() instanceof EscudoBrasas) || ESPERA.getOrDefault(p.getUUID(), 0L) > ahora) return;
        EMBISTE.put(p.getUUID(), DURA);
        ESPERA.put(p.getUUID(), ahora + RECARGA);
        TUMBADOS.put(p.getUUID(), new HashSet<>());
        p.getCooldowns().addCooldown(p.getUseItem().getItem(), RECARGA);   // se ve la recarga en la barra (el escudo sigue subido)
        ServerLevel l = p.serverLevel();
        l.playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.35f, 1.8f);
        l.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1f, 0.7f);
        Artefactos.LOG.info("PRUEBA S embestida");
    }

    /** Rompe la roca agrietada tocada y la que esté unida a ella (hasta 40 bloques). */
    static void romperRoca(ServerLevel l, net.minecraft.core.BlockPos inicio) {
        java.util.ArrayDeque<net.minecraft.core.BlockPos> cola = new java.util.ArrayDeque<>();
        Set<net.minecraft.core.BlockPos> vistos = new HashSet<>();
        cola.add(inicio); vistos.add(inicio);
        int rotos = 0;
        while (!cola.isEmpty() && rotos < 40) {
            net.minecraft.core.BlockPos b = cola.poll();
            if (!l.getBlockState(b).is(Artefactos.ROCA.get())) continue;
            l.destroyBlock(b, false);
            rotos++;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                net.minecraft.core.BlockPos v = b.relative(d);
                if (vistos.add(v)) cola.add(v);
            }
        }
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, inicio.getX() + 0.5, inicio.getY() + 0.5, inicio.getZ() + 0.5, 2, 0.5, 0.5, 0.5, 0);
        l.playSound(null, inicio, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
        Artefactos.LOG.info("PRUEBA S embestida rompe {} bloques de roca agrietada", rotos);
    }

    private static void embistiendo(ServerPlayer p, ServerLevel l, int quedan) {
        Vec3 dir = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z);
        if (dir.lengthSqr() < 1e-4) return;
        dir = dir.normalize();
        Vec3 frente = p.position().add(dir.scale(0.8)).add(0, 0.9, 0);
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 2, 0.2, 0.02, 0.2, 0.01);
        if (quedan % 2 == 0) l.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, frente.x, frente.y, frente.z, 3, 0.25, 0.3, 0.25, 0.05);
        // roca agrietada delante: la embestida la revienta (y la que esté pegada a ella)
        for (int alto = 0; alto <= 1; alto++) {
            net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(p.getX() + dir.x * 0.9, p.getY() + 0.5 + alto, p.getZ() + dir.z * 0.9);
            if (l.getBlockState(b).is(Artefactos.ROCA.get())) romperRoca(l, b);
        }
        Set<Integer> ya = TUMBADOS.computeIfAbsent(p.getUUID(), k -> new HashSet<>());
        for (LivingEntity le : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().expandTowards(dir.scale(0.8)).inflate(0.6, 0.2, 0.6))) {
            if (le == p || !ya.add(le.getId())) continue;
            le.invulnerableTime = 0;
            le.hurt(l.damageSources().playerAttack(p), 3f);
            le.knockback(1.6, -dir.x, -dir.z);
            le.setDeltaMovement(le.getDeltaMovement().add(0, 0.35, 0));
            le.hurtMarked = true;
            le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION, le.getX(), le.getY(0.5), le.getZ(), 1, 0, 0, 0, 0);
            l.playSound(null, le.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1f, 0.8f);
            l.playSound(null, le.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 1.3f);
            PacketDistributor.sendToPlayer(p, new Red.Efecto(4));
            Artefactos.LOG.info("PRUEBA S embestida tumba a {}", le.getType().toShortString());
        }
    }

    // ---------- cada tick del jugador ----------
    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        ServerLevel l = p.serverLevel();
        Integer t = VUELO.get(id);
        if (t != null) {
            p.fallDistance = 0;
            if (t % 2 == 0) {
                l.sendParticles(Particulas.BRASA.get(), p.getX(), p.getY() + 0.1, p.getZ(), 2, 0.12, 0.05, 0.12, 0.005);
                l.sendParticles(Particulas.CHISPA.get(), p.getX(), p.getY() + 0.3, p.getZ(), 1, 0.1, 0.1, 0.1, 0.005);
            }
            if (t > 4 && p.onGround()) { VUELO.remove(id); GRACIA.put(id, l.getGameTime() + 10); onda(p); }
            else if (t > 300) VUELO.remove(id);
            else VUELO.put(id, t + 1);
        }
        if (PLANEANDO.contains(id)) {
            if (p.onGround() || p.isInWater() || !Artefactos.lleva(p, Artefactos.CAPA.get())) PLANEANDO.remove(id);
            else {
                p.fallDistance = 0;
                spawn(l, Particulas.CENIZA.get(), p, 2, 0.4);
                if (l.getGameTime() % 4 == 0) spawn(l, Particulas.BRASA.get(), p, 1, 0.3);
            }
        }
        Integer em = EMBISTE.get(id);
        if (em != null) {
            if (em <= 0) EMBISTE.remove(id); else { embistiendo(p, l, em); EMBISTE.put(id, em - 1); }
        }
        // guantelete: agarrado a una pared de piedra no se acumula daño de caída
        if (Artefactos.lleva(p, Artefactos.GUANTE.get()) && Artefactos.paredEscalable(p) != null) p.fallDistance = 0;
    }

    private static void spawn(ServerLevel l, ParticleOptions o, Entity e, int n, double r) {
        l.sendParticles(o, e.getX(), e.getY() + 1.0, e.getZ(), n, r, 0.6, r, 0.01);
    }

    @SubscribeEvent
    public static void caida(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        Long g = GRACIA.get(id);
        if (VUELO.containsKey(id) || PLANEANDO.contains(id) || (g != null && p.level().getGameTime() <= g)) {
            e.setDistance(0);
            e.setDamageMultiplier(0);
        }
    }

    @SubscribeEvent
    public static void sale(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        VUELO.remove(id); GRACIA.remove(id); PLANEANDO.remove(id); EMBISTE.remove(id); ESPERA.remove(id); TUMBADOS.remove(id);
    }
}
