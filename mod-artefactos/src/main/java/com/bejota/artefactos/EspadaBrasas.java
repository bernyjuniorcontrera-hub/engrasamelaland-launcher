package com.bejota.artefactos;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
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

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity blanco, LivingEntity quien) {
        if (quien instanceof ServerPlayer p) {
            boolean critico = p.fallDistance > 0 && !p.onGround() && !p.isInWater() && !p.onClimbable();
            var donde = blanco.position().add(0, blanco.getBbHeight() * 0.6, 0);
            Efectos.corte(p, donde, critico);
            blanco.igniteForSeconds(critico ? 5 : 2);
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
        tip.add(Component.translatable("tooltip.artefactos.espada_brasas").withStyle(ChatFormatting.GOLD));
    }
}
