package com.bejota.engrasacoins;

import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.phys.Vec3;

/**
 * El libro de cuentos: al usarlo se abre en la mano (se le pasan las páginas y suelta motas de luz)
 * y luego sale la pantalla del cuento. Sentado junto a la hoguera, el cuento te lleva a su mazmorra.
 */
public class LibroCuentos extends Item {
    public static final int ABRIR = 16;   // ticks que tarda en abrirse

    public LibroCuentos(Properties p) {
        super(p);
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return ABRIR; }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player p, InteractionHand mano) {
        if (!nivel.isClientSide) nivel.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        p.startUsingItem(mano);
        return InteractionResultHolder.consume(p.getItemInHand(mano));
    }

    @Override
    public void onUseTick(Level nivel, LivingEntity e, ItemStack s, int quedan) {
        int t = ABRIR - quedan;
        if (nivel instanceof ServerLevel sl) {
            if (t == 8) sl.playSound(null, e.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1.15f);
            if (t >= 4 && t % 2 == 0) {
                Vec3 m = e.getEyePosition().add(e.getLookAngle().scale(0.6)).add(0, -0.35, 0);
                sl.sendParticles(Particulas.MOTA.get(), m.x, m.y, m.z, 2, 0.12, 0.08, 0.12, 0.02);
                if (t == 12) sl.sendParticles(Particulas.DESTELLO.get(), m.x, m.y + 0.1, m.z, 1, 0, 0, 0, 0);
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level nivel, LivingEntity e) {
        if (nivel.isClientSide && e instanceof Player p && p.isLocalPlayer()) ClienteCuentos.abrirLibro();
        return s;
    }

    /** Cuánto se ha abierto (0 a 1), para el modelo del libro en la mano. */
    public static float abriendo(ItemStack s, LivingEntity e) {
        if (e == null || !e.isUsingItem() || e.getUseItem() != s) return 0;
        return (ABRIR - e.getUseItemRemainingTicks()) / (float) ABRIR;
    }
}
