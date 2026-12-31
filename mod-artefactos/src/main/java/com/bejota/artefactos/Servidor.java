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
    private static final Set<UUID> ANUNCIADO = new java.util.HashSet<>();  // a quién ya se le dijo a los demás que planea
    private static final Map<UUID, Double> PICO = new HashMap<>();        // altura máxima del vuelo (para medir la caída)
    private static final java.util.Set<UUID> EN_AIRE = new java.util.HashSet<>(); // ya se vio despegado del suelo (la onda sale al volver al suelo, no al despegar)
    private static final Map<UUID, Long> GRACIA = new HashMap<>();        // sin daño de caída hasta este tick
    private static final Set<UUID> PLANEANDO = new HashSet<>();

    // ---------- botas del salto de chispa ----------
    public static void salto(ServerPlayer p, int carga) {
        if (!Artefactos.lleva(p, Artefactos.BOTAS.get())) return;
        if (carga < 0) { p.fallDistance = 0; Efectos.dobleSalto(p); return; }   // doble salto en el aire
        if (carga < 15) return;
        VUELO.put(p.getUUID(), 0);
        EN_AIRE.remove(p.getUUID());
        PICO.put(p.getUUID(), p.getY());
        Efectos.despegue(p);
    }

    private static void onda(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        double x = p.getX(), y = p.getY() + 0.15, z = p.getZ();
        Double pico = PICO.remove(p.getUUID());
        float fuerza = (float) Math.max(0.2, Math.min(1.0, ((pico == null ? p.getY() : pico) - p.getY()) / 14.0));   // según lo alto que cayó
        Efectos.aterrizaje(p, fuerza);
        double radio = 1.5 + 2.5 * fuerza;
        for (LivingEntity le : l.getEntitiesOfClass(LivingEntity.class, new AABB(x - radio, y - 2, z - radio, x + radio, y + 2, z + radio))) {
            if (le == p || le.distanceToSqr(p) > radio * radio) continue;
            le.knockback(0.4 + 0.7 * fuerza, p.getX() - le.getX(), p.getZ() - le.getZ());
            le.hurtMarked = true;
        }
        Artefactos.LOG.info("PRUEBA S onda al aterrizar en {} {} {} fuerza {}", (int) x, (int) y, (int) z, String.format("%.2f", fuerza));
    }

    // ---------- guantelete del tizón: puñetazo cargado ----------
    public static void puno(ServerPlayer p, int carga) {
        if (!Artefactos.lleva(p, Artefactos.GUANTE.get()) || !p.getMainHandItem().isEmpty() || carga < ClienteArte.PUNO_LLENO) return;
        ServerLevel l = p.serverLevel();
        Vec3 ojo = p.getEyePosition(), mira = p.getLookAngle(), fin = ojo.add(mira.scale(4.0));
        // primero un mob delante
        net.minecraft.world.phys.EntityHitResult golpe = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(l, p, ojo, fin,
                p.getBoundingBox().expandTowards(mira.scale(4.0)).inflate(1.0), e -> e instanceof LivingEntity && e != p && e.isPickable());
        if (golpe != null && golpe.getEntity() instanceof LivingEntity le) {
            le.invulnerableTime = 0;
            le.hurt(l.damageSources().playerAttack(p), 6f);
            Vec3 h = new Vec3(mira.x, 0, mira.z).normalize();
            le.setDeltaMovement(h.x * 2.2, 0.55, h.z * 2.2);
            le.hurtMarked = true;
            Efectos.puno(p, le.position().add(0, le.getBbHeight() * 0.5, 0));
            Artefactos.LOG.info("PRUEBA S puñetazo lanza a {}", le.getType().toShortString());
            return;
        }
        // si no, un bloque: la caja pesada se empuja
        net.minecraft.world.phys.BlockHitResult b = l.clip(new net.minecraft.world.level.ClipContext(ojo, fin, net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (b.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            Efectos.puno(p, b.getLocation());
            if (l.getBlockState(b.getBlockPos()).is(Artefactos.CAJA.get())) empujarCaja(l, b.getBlockPos(), mira);
        } else Efectos.puno(p, ojo.add(mira.scale(1.5)));
    }

    /** Empuja la caja pesada hasta 3 bloques en la dirección del golpe; si queda en el aire, cae. */
    static void empujarCaja(ServerLevel l, net.minecraft.core.BlockPos desde, Vec3 mira) {
        net.minecraft.core.Direction d = net.minecraft.core.Direction.getNearest(mira.x, 0, mira.z);
        net.minecraft.world.level.block.state.BlockState caja = l.getBlockState(desde);
        net.minecraft.core.BlockPos pos = desde;
        int movidos = 0;
        for (int i = 0; i < 3; i++) {
            net.minecraft.core.BlockPos sig = pos.relative(d);
            if (!l.getBlockState(sig).canBeReplaced()) break;
            pos = sig; movidos++;
            while (l.getBlockState(pos.below()).canBeReplaced() && pos.getY() > l.getMinBuildHeight()) pos = pos.below();
        }
        if (movidos == 0) return;
        l.setBlockAndUpdate(desde, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        l.setBlockAndUpdate(pos, caja);
        l.playSound(null, pos, Sonidos.CAJA_EMPUJE.get(), SoundSource.BLOCKS, 1f, 1f);
        Artefactos.LOG.info("PRUEBA S caja empujada {} bloques hasta {}", movidos, pos);
    }

    // ---------- capa de ceniza ----------
    public static void planeo(ServerPlayer p, boolean si) {
        if (si && Artefactos.lleva(p, Artefactos.CAPA.get())) { if (PLANEANDO.add(p.getUUID())) Efectos.abrirCapa(p); } else PLANEANDO.remove(p.getUUID());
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
        Efectos.embestida(p);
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
        l.sendParticles(Particulas.ESCUDO_DESTELLO.get(), inicio.getX() + 0.5, inicio.getY() + 0.5, inicio.getZ() + 0.5, 16, 0.6, 0.8, 0.6, 0.2);
        l.playSound(null, inicio, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
        Artefactos.LOG.info("PRUEBA S embestida rompe {} bloques de roca agrietada", rotos);
    }

    private static void embistiendo(ServerPlayer p, ServerLevel l, int quedan) {
        Vec3 dir = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z);
        if (dir.lengthSqr() < 1e-4) return;
        dir = dir.normalize();
        Vec3 frente = p.position().add(dir.scale(0.8)).add(0, 0.9, 0);
        Efectos.embistiendo(p, dir);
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
            Efectos.tumba(p, le.position().add(0, le.getBbHeight() * 0.5, 0));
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
            if (t % 2 == 0) Efectos.estelaVuelo(p);
            PICO.merge(id, p.getY(), Math::max);
            if (!p.onGround()) EN_AIRE.add(id);
            if (EN_AIRE.contains(id) && p.onGround()) { VUELO.remove(id); EN_AIRE.remove(id); GRACIA.put(id, l.getGameTime() + 10); onda(p); }
            else if (t > 300) { VUELO.remove(id); EN_AIRE.remove(id); }
            else VUELO.put(id, t + 1);
        }
        boolean pl = PLANEANDO.contains(id);
        if (pl != ANUNCIADO.contains(id)) {
            if (pl) ANUNCIADO.add(id); else ANUNCIADO.remove(id);
            PacketDistributor.sendToPlayersTrackingEntity(p, new Red.Planea(p.getId(), pl));
        }
        if (PLANEANDO.contains(id)) {
            if (p.onGround() || p.isInWater() || !Artefactos.lleva(p, Artefactos.CAPA.get())) PLANEANDO.remove(id);
            else {
                p.fallDistance = 0;
                Efectos.planeo(p);
            }
        }
        Integer em = EMBISTE.get(id);
        if (em != null) {
            if (em <= 0) EMBISTE.remove(id); else { embistiendo(p, l, em); EMBISTE.put(id, em - 1); }
        }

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
        ANUNCIADO.remove(id); VUELO.remove(id); EN_AIRE.remove(id); PICO.remove(id); GRACIA.remove(id); PLANEANDO.remove(id); EMBISTE.remove(id); ESPERA.remove(id); TUMBADOS.remove(id);
    }
}
