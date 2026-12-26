package com.bejota.dedsafio.mixin;

import com.bejota.dedsafio.Golpe;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Golpe del DEDsafío: el cuerpo y el otro brazo no se mueven y el brazo que pega sube con su curva (CancelVanillaSwingMixin). */
@Mixin(HumanoidModel.class)
public abstract class AtaqueMixin {
    @Unique private float[] ded$antes = new float[19];
    @Unique private boolean ded$derecha, ded$retocar, ded$jugador;
    @Unique private float ded$tiempo;

    @Inject(method = "setupAttackAnimation", at = @At("HEAD"))
    private void ded$guardar(LivingEntity e, float edad, CallbackInfo ci) {
        ded$jugador = e instanceof AbstractClientPlayer;
        if (!ded$jugador) return;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        float[] a = ded$antes;
        a[0] = m.body.xRot; a[1] = m.body.yRot; a[2] = m.body.zRot;
        a[3] = m.leftArm.xRot; a[4] = m.leftArm.yRot; a[5] = m.leftArm.zRot;
        a[6] = m.rightArm.xRot; a[7] = m.rightArm.yRot; a[8] = m.rightArm.zRot;
        a[9] = m.leftLeg.xRot; a[10] = m.leftLeg.yRot; a[11] = m.leftLeg.zRot;
        a[12] = m.rightLeg.xRot; a[13] = m.rightLeg.yRot; a[14] = m.rightLeg.zRot;
        a[15] = m.leftArm.x; a[16] = m.leftArm.z; a[17] = m.rightArm.x; a[18] = m.rightArm.z;
        ded$derecha = e.getMainArm() == HumanoidArm.RIGHT;
        ded$tiempo = m.attackTime;
        ded$retocar = e.swingingArm == InteractionHand.MAIN_HAND;
    }

    @Inject(method = "setupAttackAnimation", at = @At("TAIL"))
    private void ded$restaurar(LivingEntity e, float edad, CallbackInfo ci) {
        if (!ded$jugador) return;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        float[] a = ded$antes;
        float giro = m.body.yRot - a[1];
        m.body.xRot = a[0]; m.body.yRot = a[1]; m.body.zRot = a[2];
        m.leftLeg.xRot = a[9]; m.leftLeg.yRot = a[10]; m.leftLeg.zRot = a[11];
        m.rightLeg.xRot = a[12]; m.rightLeg.yRot = a[13]; m.rightLeg.zRot = a[14];
        if (ded$derecha) {
            m.leftArm.xRot = a[3]; m.leftArm.yRot = a[4]; m.leftArm.zRot = a[5];
            m.leftArm.x = a[15]; m.leftArm.z = a[16];
            m.rightArm.x = a[17]; m.rightArm.z = a[18];
            m.rightArm.yRot -= giro;
        } else {
            m.rightArm.xRot = a[6]; m.rightArm.yRot = a[7]; m.rightArm.zRot = a[8];
            m.rightArm.x = a[17]; m.rightArm.z = a[18];
            m.leftArm.x = a[15]; m.leftArm.z = a[16];
            m.leftArm.yRot -= giro;
        }
        if (ded$retocar && ded$tiempo > 0f) {
            ModelPart brazo = ded$derecha ? m.rightArm : m.leftArm;
            float t = Mth.clamp(ded$tiempo, 0f, 1f), inv = 1f - t;
            float subidaMc = 1.2f * Mth.sin((1f - inv * inv * inv * inv) * (float) Math.PI);
            brazo.xRot += subidaMc - 1.38f * Golpe.curva(t);
        }
    }
}
