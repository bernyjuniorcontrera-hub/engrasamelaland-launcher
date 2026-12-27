package com.bejota.engrasaman;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * El "cuerpo" de la rana que se dibuja en lugar del jugador que la lleva puesta. Solo existe en el cliente, nunca se
 * añade al mundo: cada fotograma copia la posición, el giro y el andar de su portador.
 */
public class RanaEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation QUIETO = RawAnimation.begin().thenLoop("animation.engrasaman.idle");
    private static final RawAnimation CAMINA = RawAnimation.begin().thenLoop("animation.engrasaman.walk");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** El jugador que lleva puesta la rana (sus pupilas miran a los demás, no a él). */
    public Player portador;
    /** El baile de Emotecraft que hace ahora quien la lleva (null si no baila). */
    public BailesRana.Baile baile;

    public RanaEntity(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controladores) {
        controladores.add(new AnimationController<>(this, "main", 5, estado -> estado.setAndContinue(portador == null && estado.isMoving() ? CAMINA : QUIETO)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
