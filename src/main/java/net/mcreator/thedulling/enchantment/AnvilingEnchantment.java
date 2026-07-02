package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class AnvilingEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.WEAPON;

   public AnvilingEnchantment() {
      super(Rarity.UNCOMMON, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   public int getMaxLevel() {
      return 2;
   }

   public void doPostAttack(LivingEntity attacker, Entity target, int level) {
      super.doPostAttack(attacker, target, level);
      if (target instanceof LivingEntity victim) {
         if (!attacker.level().isClientSide) {
            if (ThedullingModMobEffects.ANVIL_CURSE.get() != null) {
               int amplifier = Math.max(0, level - 1);
               int duration = 100;
               victim.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ANVIL_CURSE.get(), duration, amplifier, false, true, true));
            }
         }
      }
   }

   protected boolean checkCompatibility(Enchantment other) {
      return super.checkCompatibility(other);
   }
}
