package com.bejota.artefactos;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Cómo se mueve y se dibuja cada partícula propia. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ParticulasCliente {
    private ParticulasCliente() {}

    enum Tipo { BRASA, MAGMA, CHISPA, CENIZA, ARO, HUMO }

    static class Pixel extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final Tipo tipo;
        private final float base;

        Pixel(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, SpriteSet s, Tipo t) {
            super(l, x, y, z, vx, vy, vz);
            this.sprites = s; this.tipo = t;
            this.xd = vx; this.yd = vy; this.zd = vz;
            switch (t) {
                case BRASA -> { lifetime = 18 + random.nextInt(16); gravity = -0.03F; friction = 0.92F; quadSize = 0.07F + random.nextFloat() * 0.05F; }
                case MAGMA -> { lifetime = 20 + random.nextInt(12); gravity = 0.7F; friction = 0.96F; quadSize = 0.1F + random.nextFloat() * 0.06F; }
                case CHISPA -> { lifetime = 7 + random.nextInt(6); gravity = 0.25F; friction = 0.9F; quadSize = 0.05F + random.nextFloat() * 0.03F; }
                case CENIZA -> { lifetime = 30 + random.nextInt(20); gravity = 0.02F; friction = 0.95F; quadSize = 0.03F + random.nextFloat() * 0.025F; }
                case ARO -> { lifetime = 12; gravity = 0; friction = 1; quadSize = 0.25F; xd = yd = zd = 0; }
                case HUMO -> { lifetime = 26 + random.nextInt(14); gravity = -0.015F; friction = 0.94F; quadSize = 0.12F + random.nextFloat() * 0.06F; }
            }
            base = quadSize;
            hasPhysics = t == Tipo.MAGMA || t == Tipo.CENIZA;
            setSpriteFromAge(s);
        }

        @Override
        public void tick() {
            super.tick();
            if (!removed) setSpriteFromAge(sprites);
            float t = (float) age / lifetime;
            switch (tipo) {
                case ARO -> quadSize = base * (1F + t * 3.5F);
                case HUMO -> { quadSize = base * (1F + t * 0.8F); alpha = 1F - t; }
                case CENIZA -> { xd += Mth.sin((float) ((age + x) * 0.3)) * 0.004; zd += Mth.cos((float) ((age + z) * 0.3)) * 0.004; }
                default -> {}
            }
        }

        @Override
        public ParticleRenderType getRenderType() {
            return tipo == Tipo.HUMO ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
        }

        @Override
        protected int getLightColor(float pt) {
            return tipo == Tipo.CENIZA || tipo == Tipo.HUMO ? super.getLightColor(pt) : 0xF000F0;   // las brasas brillan solas
        }
    }

    record Fabrica(SpriteSet s, Tipo t) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType o, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new Pixel(l, x, y, z, vx, vy, vz, s, t);
        }
    }

    @SubscribeEvent
    public static void registrar(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(Particulas.BRASA.get(), s -> new Fabrica(s, Tipo.BRASA));
        e.registerSpriteSet(Particulas.MAGMA.get(), s -> new Fabrica(s, Tipo.MAGMA));
        e.registerSpriteSet(Particulas.CHISPA.get(), s -> new Fabrica(s, Tipo.CHISPA));
        e.registerSpriteSet(Particulas.CENIZA.get(), s -> new Fabrica(s, Tipo.CENIZA));
        e.registerSpriteSet(Particulas.ARO.get(), s -> new Fabrica(s, Tipo.ARO));
        e.registerSpriteSet(Particulas.HUMO.get(), s -> new Fabrica(s, Tipo.HUMO));
    }
}
