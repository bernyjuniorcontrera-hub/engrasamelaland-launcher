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

/** Cómo se mueve cada partícula: brillan solas (luz completa), se desvanecen y algunas crecen. */
@EventBusSubscriber(modid = Artefactos.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ParticulasCliente {
    private ParticulasCliente() {}

    enum Tipo { CHISPA, ARO, VIENTO, COPO, GOLPE, ESTELA, DESTELLO, CORTE, BRASA }

    static class Brillo extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final Tipo tipo;
        private final float base;

        Brillo(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, SpriteSet s, Tipo t) {
            super(l, x, y, z, vx, vy, vz);
            sprites = s; tipo = t;
            xd = vx; yd = vy; zd = vz;
            switch (t) {
                case CHISPA -> { lifetime = 10 + random.nextInt(8); gravity = 0.15F; friction = 0.88F; quadSize = 0.12F + random.nextFloat() * 0.1F; }
                case ARO -> { lifetime = 12; gravity = 0; friction = 1; quadSize = 0.5F; xd = yd = zd = 0; }
                case VIENTO -> { lifetime = 8 + random.nextInt(6); gravity = 0; friction = 0.95F; quadSize = 0.35F + random.nextFloat() * 0.2F; }
                case COPO -> { lifetime = 30 + random.nextInt(20); gravity = 0.02F; friction = 0.96F; quadSize = 0.08F + random.nextFloat() * 0.05F; }
                case GOLPE -> { lifetime = 7; gravity = 0; friction = 1; quadSize = 0.7F; xd = yd = zd = 0; }
                case ESTELA -> { lifetime = 6 + random.nextInt(4); gravity = 0; friction = 0.9F; quadSize = 0.4F; }
                case DESTELLO -> { lifetime = 8 + random.nextInt(6); gravity = -0.01F; friction = 0.9F; quadSize = 0.15F + random.nextFloat() * 0.12F; }
                case CORTE -> { lifetime = 6; gravity = 0; friction = 1; quadSize = 0.9F; xd = yd = zd = 0; }
                case BRASA -> { lifetime = 16 + random.nextInt(12); gravity = -0.03F; friction = 0.92F; quadSize = 0.07F + random.nextFloat() * 0.05F; }
            }
            base = quadSize;
            hasPhysics = t == Tipo.CHISPA || t == Tipo.COPO;
            setSpriteFromAge(s);
        }

        @Override
        public void tick() {
            super.tick();
            if (!removed) setSpriteFromAge(sprites);
            float t = (float) age / lifetime;
            alpha = tipo == Tipo.ARO || tipo == Tipo.GOLPE || tipo == Tipo.CORTE ? 1F - t * t : 1F - t * 0.7F;
            switch (tipo) {
                case ARO -> quadSize = base * (1F + t * 4F);
                case GOLPE -> quadSize = base * (1F + t * 1.5F);
                case COPO -> { xd += Mth.sin((float) ((age + x) * 0.3)) * 0.003; zd += Mth.cos((float) ((age + z) * 0.3)) * 0.003; }
                default -> {}
            }
        }

        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
        @Override protected int getLightColor(float pt) { return 0xF000F0; }
    }

    record Fabrica(SpriteSet s, Tipo t) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType o, ClientLevel l, double x, double y, double z, double vx, double vy, double vz) {
            return new Brillo(l, x, y, z, vx, vy, vz, s, t);
        }
    }

    @SubscribeEvent
    public static void registrar(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(Particulas.BOTAS_CHISPA.get(), s -> new Fabrica(s, Tipo.CHISPA));
        e.registerSpriteSet(Particulas.BOTAS_ARO.get(), s -> new Fabrica(s, Tipo.ARO));
        e.registerSpriteSet(Particulas.CAPA_VIENTO.get(), s -> new Fabrica(s, Tipo.VIENTO));
        e.registerSpriteSet(Particulas.CAPA_CENIZA.get(), s -> new Fabrica(s, Tipo.COPO));
        e.registerSpriteSet(Particulas.GUANTE_GOLPE.get(), s -> new Fabrica(s, Tipo.GOLPE));
        e.registerSpriteSet(Particulas.GUANTE_ARO.get(), s -> new Fabrica(s, Tipo.ARO));
        e.registerSpriteSet(Particulas.ESCUDO_ESTELA.get(), s -> new Fabrica(s, Tipo.ESTELA));
        e.registerSpriteSet(Particulas.ESCUDO_DESTELLO.get(), s -> new Fabrica(s, Tipo.DESTELLO));
        e.registerSpriteSet(Particulas.ESPADA_CORTE.get(), s -> new Fabrica(s, Tipo.CORTE));
        e.registerSpriteSet(Particulas.ESPADA_BRASA.get(), s -> new Fabrica(s, Tipo.BRASA));
    }
}
