package com.bejota.engrasaman;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * La rana sabia: pasea despacio alrededor de su sitio (radio 8), mira a los jugadores, no se puede matar ni se va.
 * Clic derecho: dice una frase de sabio y hace el gesto de hablar.
 */
public class RanaEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation QUIETO = RawAnimation.begin().thenLoop("animation.engrasaman.idle");
    private static final RawAnimation CAMINA = RawAnimation.begin().thenLoop("animation.engrasaman.walk");
    private static final RawAnimation HABLA = RawAnimation.begin().thenPlay("animation.engrasaman.talk");

    private static final String[] FRASES = {
            "Camarón que se duerme se lo lleva la corriente, mi hijo.",
            "El que madruga, Dios lo ayuda... y yo también, si me trae trigo.",
            "Ven acá, que los del pueblo tienen trabajitos pa' ti. Habla con ellos.",
            "Afuera de la muralla la noche es mala. No salgas sin espada.",
            "El que no oye consejo no llega a viejo. Y mírame a mí.",
            "Las Engrasacoins se ganan sudando, no llorando.",
            "Poco a poco se llega lejos, como la rana al charco.",
            "Más sabe el diablo por viejo que por diablo, croac."
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private BlockPos casa;

    public RanaEntity(EntityType<? extends PathfinderMob> tipo, Level level) {
        super(tipo, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 7f, 0.9f));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.7));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.55, 0.004f));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && casa == null) { casa = blockPosition(); restrictTo(casa, 8); }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource fuente) {
        return !fuente.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean removeWhenFarAway(double distancia) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected InteractionResult mobInteract(Player jugador, InteractionHand mano) {
        if (mano != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide) {
            getNavigation().stop();
            getLookControl().setLookAt(jugador, 30f, 30f);
            jugador.sendSystemMessage(Component.literal("<Engrasaman> ").withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(FRASES[random.nextInt(FRASES.length)]).withStyle(ChatFormatting.WHITE)));
            triggerAnim("main", "hablar");
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (casa != null) { tag.putInt("CasaX", casa.getX()); tag.putInt("CasaY", casa.getY()); tag.putInt("CasaZ", casa.getZ()); }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("CasaX")) { casa = new BlockPos(tag.getInt("CasaX"), tag.getInt("CasaY"), tag.getInt("CasaZ")); restrictTo(casa, 8); }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controladores) {
        controladores.add(new AnimationController<>(this, "main", 5, estado -> estado.setAndContinue(estado.isMoving() ? CAMINA : QUIETO))
                .triggerableAnim("hablar", HABLA));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
