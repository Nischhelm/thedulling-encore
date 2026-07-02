package net.mcreator.thedulling.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class LuckOfTheSevenSeasEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_luck_of_the_seven_seas", item -> Enchantments.FISHING_LUCK.canEnchant(new ItemStack(item))
   );

   public LuckOfTheSevenSeasEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMinCost(int level) {
      return 45;
   }

   public int getMaxCost(int level) {
      return 95;
   }

   public int getMaxLevel() {
      return 1;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return enchantment != Enchantments.FISHING_LUCK && Enchantments.FISHING_LUCK.isCompatibleWith(enchantment);
   }

   public boolean canEnchant(ItemStack stack) {
      return Enchantments.FISHING_LUCK.canEnchant(stack);
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }
}
