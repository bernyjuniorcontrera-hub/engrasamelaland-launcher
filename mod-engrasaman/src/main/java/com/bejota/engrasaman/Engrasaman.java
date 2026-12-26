package com.bejota.engrasaman;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Engrasaman: la rana sabia de Villa Engrasa (modelo y animaciones con GeckoLib). */
@Mod(Engrasaman.MODID)
public final class Engrasaman {
    public static final String MODID = "engrasaman";

    public static final DeferredRegister<EntityType<?>> ENTIDADES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final Supplier<EntityType<RanaEntity>> RANA = ENTIDADES.register("engrasaman",
            () -> EntityType.Builder.of(RanaEntity::new, MobCategory.CREATURE).sized(0.9f, 1.5f).clientTrackingRange(10).build("engrasaman"));

    public static final Supplier<Item> HUEVO = ITEMS.register("engrasaman_spawn_egg",
            () -> new DeferredSpawnEggItem(RANA, 0x5CAA3C, 0x2E467A, new Item.Properties()));

    public Engrasaman(IEventBus bus) {
        ENTIDADES.register(bus);
        ITEMS.register(bus);
        bus.addListener(Engrasaman::atributos);
        bus.addListener(Engrasaman::pestana);
    }

    private static void atributos(EntityAttributeCreationEvent e) {
        e.put(RANA.get(), RanaEntity.atributos().build());
    }

    private static void pestana(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(HUEVO.get());
    }
}
