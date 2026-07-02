package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class ArcaneProtectionEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_arcane_protection", item -> Enchantments.PROJECTILE_PROTECTION.canEnchant(new ItemStack(item))
   );

   public ArcaneProtectionEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET});
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      if (enchantment == Enchantments.PROJECTILE_PROTECTION
         || enchantment == Enchantments.ALL_DAMAGE_PROTECTION
         || enchantment == Enchantments.FIRE_PROTECTION
         || enchantment == Enchantments.BLAST_PROTECTION) {
         return false;
      } else {
         return enchantment != ThedullingModEnchantments.DRACONIC_PROTECTION.get()
               && enchantment != ThedullingModEnchantments.BLAST_ABSORPTION.get()
               && enchantment != ThedullingModEnchantments.ADAPTIVE_PROTECTION.get()
            ? super.checkCompatibility(enchantment)
            : false;
      }
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }
}
