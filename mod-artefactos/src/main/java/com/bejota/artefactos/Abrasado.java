package com.bejota.artefactos;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Efecto "abrasado": brasas encima y un poco de daño cada segundo, sin el fuego de Minecraft. */
public class Abrasado extends MobEffect {
    public Abrasado() { super(MobEffectCategory.HARMFUL, 0xFF7A1F); }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duracion, int nivel) { return true; }

    @Override
    public boolean applyEffectTick(LivingEntity e, int nivel) {
        if (e.level() instanceof ServerLevel l) {
            if (e.tickCount % 3 == 0)
                l.sendParticles(Particulas.BRASA.get(), e.getX(), e.getY(0.3 + e.getRandom().nextDouble() * 0.6), e.getZ(), 1, e.getBbWidth() * 0.35, 0.1, e.getBbWidth() * 0.35, 0.01);
            if (e.tickCount % 20 == 0) {
                e.invulnerableTime = 0;
                e.hurt(e.damageSources().onFire(), 1.0F + nivel);
            }
        }
        return true;
    }
}
