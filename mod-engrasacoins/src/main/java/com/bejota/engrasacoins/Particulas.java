package com.bejota.engrasacoins;

import java.util.function.Supplier;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Partículas propias de los cuentos: chispa plateada, humo plata, destello y mota dorada. Las de luz brillan en la oscuridad. */
public final class Particulas {
    private Particulas() {}

    public static final DeferredRegister<ParticleType<?>> TIPOS = DeferredRegister.create(Registries.PARTICLE_TYPE, EngrasaCoins.MODID);
    public static final Supplier<SimpleParticleType> CHISPA = TIPOS.register("chispa", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> HUMO = TIPOS.register("humo", () -> new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> DESTELLO = TIPOS.register("destello", () -> new SimpleParticleType(true));
    public static final Supplier<SimpleParticleType> MOTA = TIPOS.register("mota", () -> new SimpleParticleType(true));

    static void registrar(IEventBus bus) {
        TIPOS.register(bus);
    }

}
