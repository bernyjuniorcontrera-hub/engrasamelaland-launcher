package com.bejota.engrasacoins;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Brasa del regreso: se da al entrar en un cuento. Mantenerla pulsada 2 segundos (con chispas que suben)
 * despierta solo a quien la usa junto a la hoguera, antes de completar la mazmorra. Se gasta al usarla.
 */
public class BrasaRegreso extends Item {
    public static final int DURACION = 40;

    public BrasaRegreso(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player p, InteractionHand mano) {
        if (nivel.dimension() != Cuentos.DIM) {
            if (!nivel.isClientSide) p.displayClientMessage(net.minecraft.network.chat.Component.literal("La brasa solo sirve dentro de un cuento."), true);
            return InteractionResultHolder.fail(p.getItemInHand(mano));
        }
        p.startUsingItem(mano);
        if (!nivel.isClientSide) nivel.playSound(null, p.blockPosition(), Sonidos.BRASA_CARGA.get(), SoundSource.PLAYERS, 1f, 1f);
        return InteractionResultHolder.consume(p.getItemInHand(mano));
    }

    @Override
    public int getUseDuration(ItemStack s, LivingEntity e) {
        return DURACION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack s) {
        return UseAnim.BOW;
    }

    @Override
    public void onUseTick(Level nivel, LivingEntity e, ItemStack s, int quedan) {
        if (nivel instanceof ServerLevel sl && quedan % 2 == 0) {
            float k = 1f - quedan / (float) DURACION;
            // un anillo de llamas azules que sube alrededor del jugador (no por delante de la cara)
            for (int i = 0; i < 3; i++) {
                double a = (quedan * 0.4) + i * (Math.PI * 2 / 3);
                sl.sendParticles(Particulas.CHISPA.get(), e.getX() + Math.cos(a) * 0.9, e.getY() + 0.1 + k * 1.2, e.getZ() + Math.sin(a) * 0.9, 1, 0, 0.02, 0, 0.0);
            }
            if (quedan % 8 == 0) sl.sendParticles(Particulas.MOTA.get(), e.getX(), e.getY() + 0.8, e.getZ(), 2, 0.5, 0.5, 0.5, 0.01);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level nivel, LivingEntity e) {
        if (e instanceof ServerPlayer sp && nivel.dimension() == Cuentos.DIM) {
            ((ServerLevel) nivel).sendParticles(Particulas.DESTELLO.get(), sp.getX(), sp.getY() + 1, sp.getZ(), 5, 0.4, 0.6, 0.4, 0);
            ((ServerLevel) nivel).sendParticles(Particulas.CHISPA.get(), sp.getX(), sp.getY() + 1, sp.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
            Cuentos.despertar(sp, true);
            s.shrink(1);
        }
        return s;
    }
}
