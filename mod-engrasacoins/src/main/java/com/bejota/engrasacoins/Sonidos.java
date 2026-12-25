package com.bejota.engrasacoins;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sonido propio de monedas (tintineo) para: recoger monedas del suelo, depositar/retirar
 * en el banco, recibir un pago y moverlas en el inventario (esto último con el mod Sounds).
 */
@EventBusSubscriber(modid = EngrasaCoins.MODID)
public final class Sonidos {
    private Sonidos() {}

    public static final DeferredRegister<SoundEvent> SONIDOS = DeferredRegister.create(Registries.SOUND_EVENT, EngrasaCoins.MODID);
    public static final DeferredHolder<SoundEvent, SoundEvent> MONEDA = SONIDOS.register("moneda",
            () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(EngrasaCoins.MODID, "moneda")));

    static void registrar(IEventBus bus) {
        SONIDOS.register(bus);
    }

    public static boolean esMoneda(ItemStack s) {
        if (s.isEmpty()) return false;
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals("treasure2") && (id.getPath().endsWith("coin") || id.getPath().equals("pouch"));
    }

    /** Tintineo que oyen el jugador y los de alrededor. */
    public static void tocar(Player p, float volumen) {
        float tono = 0.9f + p.getRandom().nextFloat() * 0.25f;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), MONEDA.get(), SoundSource.PLAYERS, volumen, tono);
    }

    @SubscribeEvent
    static void recoger(ItemEntityPickupEvent.Post e) {
        if (!(e.getPlayer() instanceof ServerPlayer p)) return;
        ItemStack antes = e.getOriginalStack();
        if (!esMoneda(antes)) return;
        if (e.getCurrentStack().getCount() >= antes.getCount()) return; // no recogió nada
        tocar(p, 0.7f);
    }
}
