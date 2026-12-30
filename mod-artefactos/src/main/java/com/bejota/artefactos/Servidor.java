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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que pasa en el servidor: vuelos, ondas, combos, calor del escudo. */
@EventBusSubscriber(modid = Artefactos.MODID)
public final class Servidor {
    private Servidor() {}

    private static final Map<UUID, Integer> VUELO = new HashMap<>();      // ticks desde el despegue de las botas
    private static final Map<UUID, Long> GRACIA = new HashMap<>();        // sin daño de caída hasta este tick
    private static final Set<UUID> PLANEANDO = new HashSet<>();
    private static final Map<UUID, long[]> COMBO = new HashMap<>();       // {golpes, tick del último}
    private static boolean guarda = false;                                 // para que el estallido no cuente como golpe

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

    // ---------- guantelete del tizón ----------
    public static void fallo(ServerPlayer p) {
        long[] c = COMBO.get(p.getUUID());
        if (c != null && c[0] > 0) { c[0] = 0; PacketDistributor.sendToPlayer(p, new Red.Combo(0, false)); }
    }

    @SubscribeEvent
    public static void golpe(LivingDamageEvent.Post e) {
        if (guarda || !(e.getSource().getDirectEntity() instanceof ServerPlayer p) || e.getSource().getEntity() != p) return;
        if (e.getNewDamage() <= 0 || !Artefactos.lleva(p, Artefactos.GUANTE.get())) return;
        long ahora = p.level().getGameTime();
        long[] c = COMBO.computeIfAbsent(p.getUUID(), k -> new long[2]);
        if (ahora - c[1] > 60) c[0] = 0;
        c[0]++; c[1] = ahora;
        if (c[0] >= 3) {
            c[0] = 0;
            estallido(p, e.getEntity());
            PacketDistributor.sendToPlayer(p, new Red.Combo(3, true));
        } else {
            PacketDistributor.sendToPlayer(p, new Red.Combo((int) c[0], false));
            p.serverLevel().sendParticles(Particulas.CHISPA.get(), e.getEntity().getX(), e.getEntity().getY(0.6), e.getEntity().getZ(), 5, 0.2, 0.2, 0.2, 0.02);
        }
    }

    private static void estallido(ServerPlayer p, LivingEntity blanco) {
        ServerLevel l = p.serverLevel();
        Vec3 c = blanco.position().add(0, blanco.getBbHeight() * 0.5, 0);
        l.sendParticles(Particulas.BRASA.get(), c.x, c.y, c.z, 45, 0.5, 0.5, 0.5, 0.14);
        l.sendParticles(Particulas.MAGMA.get(), c.x, c.y, c.z, 10, 0.4, 0.4, 0.4, 0.12);
        l.sendParticles(Particulas.HUMO.get(), c.x, c.y, c.z, 12, 0.4, 0.4, 0.4, 0.04);
        l.sendParticles(Particulas.ARO.get(), c.x, c.y, c.z, 1, 0, 0, 0, 0);
        l.playSound(null, blanco.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55f, 1.5f);
        l.playSound(null, blanco.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 1f);
        guarda = true;
        try {
            for (LivingEntity le : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(3))) {
                if (le == p || le.position().distanceToSqr(c) > 9) continue;
                le.invulnerableTime = 0;
                le.hurt(l.damageSources().playerAttack(p), 4f);
                Artefactos.abrasar(le, 60);
                le.knockback(0.5, c.x - le.getX(), c.z - le.getZ());
            }
        } finally { guarda = false; }
        Artefactos.LOG.info("PRUEBA S estallido del guantelete");
    }

    // ---------- escudo de brasas ----------
    @SubscribeEvent
    public static void bloqueo(LivingShieldBlockEvent e) {
        if (!e.getBlocked() || !(e.getEntity() instanceof Player p)) return;
        ItemStack s = p.getUseItem();
        if (!(s.getItem() instanceof EscudoBrasas)) return;
        int c = EscudoBrasas.calor(s) + 1;
        EscudoBrasas.poner(s, c);
        if (p.level() instanceof ServerLevel l) {
            var frente = p.position().add(p.getLookAngle().multiply(0.7, 0, 0.7)).add(0, 1.0, 0);   // delante del escudo, no en la cabeza
            l.sendParticles(Particulas.CHISPA.get(), frente.x, frente.y, frente.z, 3, 0.15, 0.2, 0.15, 0.01);
            if (c >= EscudoBrasas.MAX) l.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7f, 1.6f);
        }
    }

    public static void anillo(ServerLevel l, LivingEntity quien) {
        double x = quien.getX(), y = quien.getY() + 0.2, z = quien.getZ();
        for (double r = 1; r <= 4.5; r += 0.9)
            for (int a = 0; a < 360; a += 10) {
                double c = Math.cos(Math.toRadians(a)), s = Math.sin(Math.toRadians(a));
                l.sendParticles(r > 4 ? Particulas.CHISPA.get() : Particulas.BRASA.get(), x + c * r, y, z + s * r, 1, c * 0.05, 0.03, s * 0.05, 0.01);
            }
        l.sendParticles(Particulas.MAGMA.get(), x, y + 0.2, z, 12, 1.2, 0.2, 1.2, 0.1);
        l.sendParticles(Particulas.ARO.get(), x, y + 0.8, z, 1, 0, 0, 0, 0);
        if (quien instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, new Red.Efecto(2));
        l.playSound(null, quien.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.8f);
        l.playSound(null, quien.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1f, 0.7f);
        guarda = true;
        try {
            for (LivingEntity le : l.getEntitiesOfClass(LivingEntity.class, quien.getBoundingBox().inflate(4.5, 1.5, 4.5))) {
                if (le == quien || le.distanceToSqr(quien) > 4.5 * 4.5) continue;
                le.invulnerableTime = 0;
                le.hurt(quien instanceof Player pl ? l.damageSources().playerAttack(pl) : l.damageSources().mobAttack(quien), 3f);
                Artefactos.abrasar(le, 80);
                le.knockback(1.4, quien.getX() - le.getX(), quien.getZ() - le.getZ());
            }
        } finally { guarda = false; }
        Artefactos.LOG.info("PRUEBA S anillo de fuego del escudo");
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
                spawn(l, Particulas.CENIZA.get(), p, 6, 0.4);
                if (l.getGameTime() % 3 == 0) spawn(l, Particulas.CENIZA.get(), p, 3, 0.5);
            }
        }
        long[] c = COMBO.get(id);
        if (c != null && c[0] > 0 && l.getGameTime() - c[1] > 60) { c[0] = 0; PacketDistributor.sendToPlayer(p, new Red.Combo(0, false)); }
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
        VUELO.remove(id); GRACIA.remove(id); PLANEANDO.remove(id); COMBO.remove(id);
    }
}
