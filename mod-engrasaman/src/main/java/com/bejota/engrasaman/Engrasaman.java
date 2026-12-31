package com.bejota.engrasaman;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Engrasaman: el modelo de la rana sabia que se pone un jugador (/engrasaman ponerme). El tipo de entidad solo existe
 * para que GeckoLib la dibuje en lugar del jugador; no aparece en el mundo.
 */
@Mod(Engrasaman.MODID)
public final class Engrasaman {
    public static final String MODID = "engrasaman";

    public static final DeferredRegister<EntityType<?>> ENTIDADES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<AttachmentType<?>> ADJUNTOS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);

    public static final Supplier<EntityType<RanaEntity>> RANA = ENTIDADES.register("engrasaman",
            () -> EntityType.Builder.of(RanaEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).noSummon().clientTrackingRange(10).build("engrasaman"));

    /** Si el jugador lleva puesto el modelo de la rana (se guarda y sigue al morir). */
    public static final Supplier<AttachmentType<Boolean>> PUESTO = ADJUNTOS.register("puesto",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Tamaño del modelo y del jugador (como /scale de Pehkui): 1 = 1,4 bloques. */
    public static final Supplier<AttachmentType<Float>> ESCALA = ADJUNTOS.register("escala",
            () -> AttachmentType.builder(() -> 1f).serialize(Codec.FLOAT).copyOnDeath().build());
    /** Tamaño de los objetos en las manos. */
    public static final Supplier<AttachmentType<Float>> OBJETO = ADJUNTOS.register("objeto",
            () -> AttachmentType.builder(() -> 1f).serialize(Codec.FLOAT).copyOnDeath().build());
    /** Variante: 0 = con pipa, 1 = con bastón. */
    public static final Supplier<AttachmentType<Integer>> VARIANTE = ADJUNTOS.register("variante",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    /** Forma: false = Engrasaman, true = Embarraman (su hermano malvado, el mismo modelo en negativo). */
    public static final Supplier<AttachmentType<Boolean>> MALO = ADJUNTOS.register("malo",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    public Engrasaman(IEventBus bus) {
        ENTIDADES.register(bus);
        ADJUNTOS.register(bus);
        bus.addListener(Engrasaman::atributos);
        bus.addListener(Red::registrar);
    }

    private static void atributos(EntityAttributeCreationEvent e) {
        e.put(RANA.get(), RanaEntity.atributos().build());
    }
}
