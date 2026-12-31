package com.bejota.engrasacoins.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Pickup Notifications toma por objeto nuevo cada cambio de calor de los artefactos: ese aviso no se manda. */
@Pseudo
@Mixin(targets = "me.roundaround.pickupnotifications.server.network.ServerNetworking", remap = false)
abstract class AvisoRecogidaMixin {
    @Inject(method = "sendItemAdded", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void engrasacoins$sinCalor(ServerPlayer jugador, ItemStack s, CallbackInfo ci) {
        if (!BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("artefactos")) return;
        var d = s.get(DataComponents.CUSTOM_DATA);
        if (d != null && d.contains("calor")) ci.cancel();
    }
}
