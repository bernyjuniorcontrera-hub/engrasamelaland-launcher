package com.bejota.engrasacoins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import static com.bejota.engrasacoins.Particulas.*;

/** Parte del cliente de las partículas propias (solo existe en el juego, no en el servidor). */
public final class ClienteParticulas {
    private ClienteParticulas() {}

    /** Una partícula de sprites con su forma de moverse y si brilla. */
    static class Particula extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final boolean brilla, crece, animada;

        Particula(ClientLevel l, double x, double y, double z, double vx, double vy, double vz, SpriteSet s,
                  int vida, float tam, float gravedad, boolean brilla, boolean crece, boolean animada) {
            super(l, x, y, z, vx, vy, vz);
            this.sprites = s; this.brilla = brilla; this.crece = crece; this.animada = animada;
            this.xd = vx; this.yd = vy; this.zd = vz;
            this.lifetime = vida + random.nextInt(Math.max(1, vida / 3));
            this.quadSize = tam * (0.8f + random.nextFloat() * 0.4f);
            this.gravity = gravedad;
            this.friction = 0.96f;
            this.hasPhysics = false;
            if (animada) setSpriteFromAge(s); else pickSprite(s);
        }

        @Override
        public void tick() {
            super.tick();
            if (animada) setSpriteFromAge(sprites);
            float k = (float) age / lifetime;
            alpha = k < 0.7f ? 1f : 1f - (k - 0.7f) / 0.3f;
            if (crece) quadSize *= 1.012f;
        }

        @Override
        public ParticleRenderType getRenderType() {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }

        @Override
        protected int getLightColor(float pt) {
            return brilla ? 0xF000F0 : super.getLightColor(pt);   // brilla en la oscuridad
        }
    }

    public static void proveedores(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(CHISPA.get(), s -> (ParticleProvider<SimpleParticleType>) (t, l, x, y, z, vx, vy, vz) ->
                new Particula(l, x, y, z, vx, vy, vz, s, 22, 0.09f, -0.004f, true, false, true));
        e.registerSpriteSet(HUMO.get(), s -> (ParticleProvider<SimpleParticleType>) (t, l, x, y, z, vx, vy, vz) ->
                new Particula(l, x, y, z, vx, vy, vz, s, 55, 0.22f, -0.002f, false, true, true));
        e.registerSpriteSet(DESTELLO.get(), s -> (ParticleProvider<SimpleParticleType>) (t, l, x, y, z, vx, vy, vz) ->
                new Particula(l, x, y, z, vx, vy, vz, s, 10, 0.35f, 0f, true, false, false));
        e.registerSpriteSet(MOTA.get(), s -> (ParticleProvider<SimpleParticleType>) (t, l, x, y, z, vx, vy, vz) ->
                new Particula(l, x, y, z, vx, vy, vz, s, 40, 0.06f, -0.001f, true, false, false));
    }
}
