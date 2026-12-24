package com.bejota.pincel.mixin;

import com.bejota.pincel.Noclip;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Noclip: justo después de que Player.tick decide si atraviesa bloques (solo en espectador), lo activa también con el modo noclip. */
@Mixin(Player.class)
public abstract class NoclipJugador {
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;noPhysics:Z", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void pincelmedieval$noclip(CallbackInfo ci) {
        Player p = (Player) (Object) this;
        if (!Noclip.activo(p)) return;
        p.noPhysics = true;
        p.setOnGround(false);
        p.fallDistance = 0;
        if (p.getAbilities().mayfly) p.getAbilities().flying = true;
    }
}
