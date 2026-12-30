package com.bejota.artefactos;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Partículas propias de cada artefacto (cada uno las suyas): suaves y brillantes, como las de Eufonia. */
public final class Particulas {
    private Particulas() {}

    public static final DeferredRegister<ParticleType<?>> TIPOS = DeferredRegister.create(Registries.PARTICLE_TYPE, Artefactos.MODID);

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> r(String n) { return TIPOS.register(n, () -> new SimpleParticleType(true)); }

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType>
            BOTAS_CHISPA = r("botas_chispa"), BOTAS_ARO = r("botas_aro"),
            CAPA_VIENTO = r("capa_viento"), CAPA_CENIZA = r("capa_ceniza"),
            GUANTE_GOLPE = r("guante_golpe"), GUANTE_ARO = r("guante_aro"),
            ESCUDO_ESTELA = r("escudo_estela"), ESCUDO_DESTELLO = r("escudo_destello"),
            ESPADA_CORTE = r("espada_corte"), ESPADA_BRASA = r("espada_brasa");
}
