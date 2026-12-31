package com.bejota.engrasacoins.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.advancements.DisplayInfo;

@Mixin(DisplayInfo.class)
public interface PantallaLogroMixin {
    @Mutable @Accessor("showToast") void engrasacoins$aviso(boolean v);
    @Mutable @Accessor("announceChat") void engrasacoins$chat(boolean v);
}
