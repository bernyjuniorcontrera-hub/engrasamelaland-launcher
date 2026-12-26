package com.bejota.dedsafio;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;

/** El brazo que lleva algo en la mano va un poco hacia delante (HeldItemArmOffset). */
final class Objeto {
    private Objeto() {}

    static float brazo(AbstractClientPlayer e, boolean derecho) {
        boolean principalDerecha = e.getMainArm() == HumanoidArm.RIGHT;
        boolean principal = !e.getMainHandItem().isEmpty(), secundaria = !e.getOffhandItem().isEmpty();
        boolean lleva = derecho ? (principalDerecha ? principal : secundaria) : (principalDerecha ? secundaria : principal);
        return lleva ? -0.28f : 0f;
    }
}
