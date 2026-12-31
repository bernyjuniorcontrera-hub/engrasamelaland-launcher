package com.bejota.artefactos;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Partículas, sonidos y efectos de pantalla de cada artefacto (cada uno los suyos). */
public final class Efectos {
    private Efectos() {}

    private static void p(ServerLevel l, ParticleOptions o, Vec3 c, int n, double dx, double dy, double dz, double v) {
        l.sendParticles(o, c.x, c.y, c.z, n, dx, dy, dz, v);
    }

    private static void aroSuelo(ServerLevel l, ParticleOptions o, Vec3 c, double r, int n, double vel) {
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, cx = Math.cos(a), sz = Math.sin(a);
            l.sendParticles(o, c.x + cx * r, c.y, c.z + sz * r, 0, cx * vel, 0.02, sz * vel, 1.0);
        }
    }

    // ---------- botas ----------
    public static void despegue(ServerPlayer pl) {
        ServerLevel l = pl.serverLevel(); Vec3 c = pl.position().add(0, 0.1, 0);
        p(l, Particulas.BOTAS_ARO.get(), c, 1, 0, 0, 0, 0);
        aroSuelo(l, Particulas.BOTAS_CHISPA.get(), c, 0.4, 16, 0.25);
        p(l, Particulas.BOTAS_CHISPA.get(), c, 12, 0.2, 0.05, 0.2, 0.15);
        l.playSound(null, pl.blockPosition(), Sonidos.BOTAS_SALTO.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    public static void dobleSalto(ServerPlayer pl) {
        ServerLevel l = pl.serverLevel(); Vec3 c = pl.position();
        p(l, Particulas.BOTAS_ARO.get(), c, 1, 0, 0, 0, 0);
        aroSuelo(l, Particulas.BOTAS_CHISPA.get(), c, 0.3, 10, 0.18);
        l.playSound(null, pl.blockPosition(), Sonidos.BOTAS_DOBLE.get(), SoundSource.PLAYERS, 0.9f, 1.1f);
    }

    public static void estelaVuelo(ServerPlayer pl) {
        p(pl.serverLevel(), Particulas.BOTAS_CHISPA.get(), pl.position().add(0, 0.2, 0), 2, 0.15, 0.1, 0.15, 0.02);
    }

    /** Al caer del salto de las botas: aros de luz en el suelo como los de la hoguera (más rápidos), la tierra que se levanta
     *  (como el mazo) y el sonido del mazo al caer. */
    /** Aterrizaje de las botas: polvo del bloque donde caes, unas chispas y llamitas en los pies, un aro corto y el golpe del mazo.
     *  Todo crece con la fuerza (0.2 = salto pequeño, 1 = caída grande). */
    public static void aterrizaje(ServerPlayer pl, float f) {
        ServerLevel l = pl.serverLevel();
        net.minecraft.core.BlockPos bajo = pl.blockPosition().below();
        net.minecraft.world.level.block.state.BlockState suelo = l.getBlockState(bajo);
        if (suelo.isAir()) suelo = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        var polvo = new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.DUST_PILLAR, suelo);
        int n = (int) (8 + 16 * f);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, r = 0.5 + l.random.nextDouble() * (0.6 + 1.2 * f);
            l.sendParticles(polvo, pl.getX() + Math.cos(a) * r, pl.getY() + 0.05, pl.getZ() + Math.sin(a) * r, 0, 0, 0.3 + 0.4 * f, 0, 1.0);
        }
        l.sendParticles(Particulas.BOTAS_CHISPA.get(), pl.getX(), pl.getY() + 0.1, pl.getZ(), (int) (4 + 6 * f), 0.4, 0.05, 0.4, 0.08);
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME, pl.getX(), pl.getY() + 0.1, pl.getZ(), (int) (2 + 4 * f), 0.3, 0.02, 0.3, 0.01);
        l.playSound(null, pl.blockPosition(), f > 0.75f ? net.minecraft.sounds.SoundEvents.MACE_SMASH_GROUND_HEAVY : net.minecraft.sounds.SoundEvents.MACE_SMASH_GROUND,
                SoundSource.PLAYERS, 0.4f + 0.6f * f, 1.1f - 0.2f * f);
        PacketDistributor.sendToPlayersNear(l, null, pl.getX(), pl.getY(), pl.getZ(), 48, new Red.Anillo(pl.getX(), pl.getY() + 0.02, pl.getZ(), f));
        PacketDistributor.sendToPlayer(pl, new Red.Efecto(100 + Math.round(f * 100)));
    }

    public static void cargaBotas(Level l, Player pl) {
        l.addParticle(Particulas.BOTAS_CHISPA.get(), pl.getX() + (pl.getRandom().nextDouble() - 0.5) * 0.7, pl.getY() + 0.05,
                pl.getZ() + (pl.getRandom().nextDouble() - 0.5) * 0.7, 0, 0.06, 0);
    }

    // ---------- capa ----------
    public static void abrirCapa(ServerPlayer pl) {
        ServerLevel l = pl.serverLevel(); Vec3 c = pl.position().add(0, 1.0, 0);
        p(l, Particulas.CAPA_VIENTO.get(), c, 14, 0.8, 0.4, 0.8, 0.1);
        p(l, Particulas.CAPA_CENIZA.get(), c, 20, 0.7, 0.4, 0.7, 0.05);
        l.playSound(null, pl.blockPosition(), Sonidos.CAPA_ABRIR.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    public static void planeo(ServerPlayer pl) {
        ServerLevel l = pl.serverLevel(); Vec3 c = pl.position().add(0, 1.0, 0);
        Vec3 atras = pl.getDeltaMovement().scale(-0.5);
        l.sendParticles(Particulas.CAPA_VIENTO.get(), c.x + (l.random.nextDouble() - 0.5) * 1.6, c.y + (l.random.nextDouble() - 0.5), c.z + (l.random.nextDouble() - 0.5) * 1.6, 0, atras.x, atras.y, atras.z, 1.0);
        if (l.getGameTime() % 2 == 0) p(l, Particulas.CAPA_CENIZA.get(), c, 1, 0.5, 0.3, 0.5, 0.01);
    }

    // ---------- guantelete ----------
    public static void puno(ServerPlayer pl, Vec3 donde) {
        ServerLevel l = pl.serverLevel();
        p(l, Particulas.GUANTE_GOLPE.get(), donde, 1, 0, 0, 0, 0);
        p(l, Particulas.GUANTE_ARO.get(), donde, 1, 0, 0, 0, 0);
        p(l, Particulas.GUANTE_GOLPE.get(), donde, 6, 0.4, 0.4, 0.4, 0);
        l.playSound(null, net.minecraft.core.BlockPos.containing(donde), Sonidos.GUANTE_GOLPE.get(), SoundSource.PLAYERS, 1f, 1f);
        PacketDistributor.sendToPlayer(pl, new Red.Efecto(5));
    }

    // ---------- escudo ----------
    public static void embestida(ServerPlayer pl) {
        pl.serverLevel().playSound(null, pl.blockPosition(), Sonidos.ESCUDO_EMBESTIDA.get(), SoundSource.PLAYERS, 1f, 1f);
    }

    public static void embistiendo(ServerPlayer pl, Vec3 dir) {
        ServerLevel l = pl.serverLevel();
        Vec3 c = pl.position().add(0, 0.9, 0), atras = dir.scale(-0.6);
        for (int i = 0; i < 4; i++)
            l.sendParticles(Particulas.ESCUDO_ESTELA.get(), c.x + (l.random.nextDouble() - 0.5) * 1.2, c.y + (l.random.nextDouble() - 0.5) * 1.4, c.z + (l.random.nextDouble() - 0.5) * 1.2, 0, atras.x, 0, atras.z, 1.0);
        p(l, Particulas.ESCUDO_DESTELLO.get(), c.add(dir.scale(0.8)), 2, 0.3, 0.4, 0.3, 0.02);
    }

    public static void tumba(ServerPlayer pl, Vec3 donde) {
        ServerLevel l = pl.serverLevel();
        p(l, Particulas.ESCUDO_DESTELLO.get(), donde, 10, 0.4, 0.4, 0.4, 0.15);
        p(l, Particulas.GUANTE_ARO.get(), donde, 0, 0, 0, 0, 0);
        l.playSound(null, net.minecraft.core.BlockPos.containing(donde), Sonidos.ESCUDO_GOLPE.get(), SoundSource.PLAYERS, 1f, 1f);
        PacketDistributor.sendToPlayer(pl, new Red.Efecto(4));
    }

    // ---------- espada ----------
    public static void corte(ServerPlayer pl, Vec3 donde, boolean especial) {
        ServerLevel l = pl.serverLevel();
        p(l, Particulas.ESPADA_CORTE.get(), donde, 1, 0, 0, 0, 0);
        p(l, Particulas.ESPADA_BRASA.get(), donde, especial ? 24 : 8, 0.4, 0.4, 0.4, especial ? 0.12 : 0.05);
        if (especial) {
            p(l, Particulas.GUANTE_ARO.get(), donde, 1, 0, 0, 0, 0);
            l.playSound(null, net.minecraft.core.BlockPos.containing(donde), Sonidos.ESPADA_ESPECIAL.get(), SoundSource.PLAYERS, 1f, 1f);
            PacketDistributor.sendToPlayer(pl, new Red.Efecto(6));
        } else l.playSound(null, net.minecraft.core.BlockPos.containing(donde), Sonidos.ESPADA_CORTE.get(), SoundSource.PLAYERS, 0.7f, 0.9f + l.random.nextFloat() * 0.2f);
    }

    /** La espada pasa a una fase más caliente: unas brasas, y el golpe de fuego al quedar ígnea. */
    public static void espadaSube(ServerPlayer pl, Vec3 donde, int fase) {
        ServerLevel l = pl.serverLevel();
        p(l, Particulas.ESPADA_BRASA.get(), donde, 6 * fase, 0.3, 0.3, 0.3, 0.06);
        l.playSound(null, pl.blockPosition(), fase == 3 ? Sonidos.ESPADA_ESPECIAL.get() : net.minecraft.sounds.SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, fase == 3 ? 0.9f : 0.35f, 0.8f + 0.15f * fase);
    }
}
