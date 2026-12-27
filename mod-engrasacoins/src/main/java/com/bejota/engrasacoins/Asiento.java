package com.bejota.engrasacoins;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Asiento invisible de la hoguera de los cuentos: el jugador se sienta encima y desaparece cuando se levanta. */
public class Asiento extends Entity {
    public Asiento(EntityType<? extends Asiento> tipo, Level nivel) {
        super(tipo, nivel);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {}

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 2 && getPassengers().isEmpty()) discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;   // al salir del mundo nadie queda sentado
    }
}
