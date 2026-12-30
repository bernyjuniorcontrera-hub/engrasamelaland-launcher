package com.bejota.artefactos;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Partículas propias, pixeladas y de colores planos (estilo Eufonia/DEDsafío), sin el fuego de Minecraft. */
public final class Particulas {
    private Particulas() {}

    public static final DeferredRegister<ParticleType<?>> TIPOS = DeferredRegister.create(Registries.PARTICLE_TYPE, Artefactos.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BRASA = TIPOS.register("brasa", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MAGMA = TIPOS.register("magma", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CHISPA = TIPOS.register("chispa", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CENIZA = TIPOS.register("ceniza", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARO = TIPOS.register("aro", () -> new SimpleParticleType(true));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HUMO = TIPOS.register("humo", () -> new SimpleParticleType(false));
}
