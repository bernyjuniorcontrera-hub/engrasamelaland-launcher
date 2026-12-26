package com.bejota.dedsafio.mixin;

import com.bejota.dedsafio.Golpe;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Golpe nadando o planeando con élitros (AttackOverlay del original), después de Not Enough Animations. */
@Mixin(value = PlayerModel.class, priority = 2000)
public abstract class AtaqueNadoMixin {
    /** En 1.21.1 Minecraft no reinicia estas partes cada cuadro (en 26.3 sí, con resetPose); sin esto la cabeza se tuerce acumulando. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void ded$reiniciar(LivingEntity e, float a, float b, float c, float d, float f, CallbackInfo ci) {
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        m.head.x = 0f;
        m.head.zRot = 0f;
        m.body.x = 0f;
        m.body.zRot = 0f;
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void ded$golpeNadando(LivingEntity e, float a, float b, float c, float d, float f, CallbackInfo ci) {
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        boolean nada = e.getPose() == Pose.SWIMMING;
        if (!nada && !e.isFallFlying()) return;
        if (m.attackTime <= 0f || e.swingingArm != InteractionHand.MAIN_HAND) return;
        float curva = Golpe.curva(Mth.clamp(m.attackTime, 0f, 1f));
        if (curva <= 0f) return;
        boolean derecha = e.getMainArm() == HumanoidArm.RIGHT;
        ModelPart brazo = derecha ? m.rightArm : m.leftArm;
        if (!nada) { brazo.xRot -= 1.38f * curva; return; }
        float desfase = derecha ? 0.2f : 0f;
        float actual = -brazo.xRot - 1.5707964f;
        brazo.xRot = -(1.5707964f + Mth.lerp(curva, actual, (float) Math.PI + desfase));
        brazo.yRot = Mth.lerp(curva, brazo.yRot, derecha ? 1.5707964f : -1.5707964f);
    }
}
