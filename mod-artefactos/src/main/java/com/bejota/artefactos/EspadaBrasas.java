package com.bejota.artefactos;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** Espada de brasas: pega más que la de netherite (10 de daño) y los golpes críticos sueltan un tajo de brasas. */
public class EspadaBrasas extends SwordItem {
    public static final Tier BRASA = new Tier() {
        @Override public int getUses() { return 2500; }
        @Override public float getSpeed() { return 9.0F; }
        @Override public float getAttackDamageBonus() { return 6.0F; }      // netherite: 4
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.BLAZE_POWDER); }
    };

    public EspadaBrasas(Properties p) { super(BRASA, p.attributes(SwordItem.createAttributes(BRASA, 3, -2.4F)).fireResistant()); }

    /** Golpes para cada fase: fría, tibia, al rojo e ígnea. Al daño de cada una se suma el 1 de la mano (netherite: 8 en total). */
    public static final int[] GOLPES = {0, 4, 8, 12};
    private static final double[] DANO = {9, 10, 11.5, 13};   // 10, 11, 12.5 y 14
    private static final int MAX = 15, ESPERA = 120, ENFRIA = 20;   // tras 6 s sin pegar pierde un golpe de calor por segundo

    public static int calor(ItemStack s) {
        var d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getInt("calor");
    }

    public static int fase(ItemStack s) {
        int c = calor(s), f = 0;
        for (int i = 1; i < GOLPES.length; i++) if (c >= GOLPES[i]) f = i;
        return f;
    }

    /** Cambia el calor y, si pasa de fase, el daño. Devuelve true si subió de fase. */
    private static boolean calentar(ItemStack s, int calor, long cuando) {
        int antes = fase(s);
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { t.putInt("calor", Math.max(0, Math.min(MAX, calor))); t.putLong("golpe", cuando); });
        int f = fase(s);
        if (f != antes) {
            if (f == 0) s.set(DataComponents.ATTRIBUTE_MODIFIERS, SwordItem.createAttributes(BRASA, 3, -2.4F));
            else s.set(DataComponents.ATTRIBUTE_MODIFIERS, SwordItem.createAttributes(BRASA, (float) (DANO[f] - BRASA.getAttackDamageBonus()), -2.4F));
        }
        return f > antes;
    }

    /** Se enfría sola, la lleves en la mano o guardada. */
    @Override
    public void inventoryTick(ItemStack s, Level nivel, Entity quien, int casilla, boolean enMano) {
        if (nivel.isClientSide || nivel.getGameTime() % ENFRIA != 0 || calor(s) == 0) return;
        long ultimo = s.get(DataComponents.CUSTOM_DATA).copyTag().getLong("golpe");
        if (nivel.getGameTime() - ultimo >= ESPERA || nivel.getGameTime() < ultimo) calentar(s, calor(s) - 1, Math.min(ultimo, nivel.getGameTime()));
    }

    /** Que el cambio de calor no haga el gesto de sacar la espada otra vez. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack viejo, ItemStack nuevo, boolean otraCasilla) { return otraCasilla || !viejo.is(nuevo.getItem()); }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity blanco, LivingEntity quien) {
        if (quien instanceof ServerPlayer p) {
            boolean critico = p.fallDistance > 0 && !p.onGround() && !p.isInWater() && !p.onClimbable();
            var donde = blanco.position().add(0, blanco.getBbHeight() * 0.6, 0);
            boolean sube = calentar(stack, calor(stack) + 1, p.serverLevel().getGameTime());
            int fase = fase(stack);
            Efectos.corte(p, donde, critico);
            if (sube) Efectos.espadaSube(p, donde, fase);
            if (sube) Artefactos.LOG.info("PRUEBA S espada fase {} con {} golpes", fase, calor(stack));
            blanco.igniteForSeconds(critico ? 5 : 2 + fase);
            if (critico) {   // tajo de brasas: también a los de alrededor
                for (LivingEntity le : p.serverLevel().getEntitiesOfClass(LivingEntity.class, blanco.getBoundingBox().inflate(2.5))) {
                    if (le == p || le == blanco) continue;
                    le.hurt(p.serverLevel().damageSources().playerAttack(p), 5f);
                    le.igniteForSeconds(4);
                    le.knockback(0.6, p.getX() - le.getX(), p.getZ() - le.getZ());
                }
                Artefactos.LOG.info("PRUEBA S tajo de brasas");
            }
        }
        return super.hurtEnemy(stack, blanco, quien);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        int f = fase(stack);
        tip.add(Component.translatable("tooltip.artefactos.espada_fase_" + f).withStyle(new ChatFormatting[] {ChatFormatting.GRAY, ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.RED}[f]));
        tip.add(Component.translatable("tooltip.artefactos.espada_brasas").withStyle(ChatFormatting.GOLD));
    }
}
