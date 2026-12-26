package com.bejota.engrasaman;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Engrasaman.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Cliente {
    private Cliente() {}

    @SubscribeEvent
    public static void renders(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Engrasaman.RANA.get(), RanaRender::new);
    }
}
