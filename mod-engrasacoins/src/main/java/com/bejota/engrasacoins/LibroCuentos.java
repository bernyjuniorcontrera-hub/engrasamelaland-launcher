package com.bejota.engrasacoins;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** El libro de cuentos: al abrirlo sentado junto a la hoguera, el cuento te lleva a su mazmorra. */
public class LibroCuentos extends Item {
    public LibroCuentos(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level nivel, Player p, InteractionHand mano) {
        if (nivel.isClientSide) ClienteCuentos.abrirLibro();
        else nivel.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(mano), nivel.isClientSide);
    }
}
