package com.bejota.engrasacoins;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.BundleContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(EngrasaCoins.MODID)
public class EngrasaCoins {
    public static final String MODID = "engrasacoins";

    public static final TagKey<Item> MONEDAS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(MODID, "monedas"));

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public static final DeferredItem<MonederoItem> MONEDERO = ITEMS.register("monedero",
            () -> new MonederoItem(new Item.Properties()
                    .stacksTo(1)
                    .component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY)));

    public EngrasaCoins(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        ITEMS.register(modBus);
        modBus.addListener(EngrasaCoins::pestanaCreativo);
    }

    private static void pestanaCreativo(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(MONEDERO.get());
        }
    }
}
