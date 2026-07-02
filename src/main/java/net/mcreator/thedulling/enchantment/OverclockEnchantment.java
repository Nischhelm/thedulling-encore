package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraft.world.level.ItemLike;

public class OverclockEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_overclock", item -> Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.ARM_CANNON.get())}).test(new ItemStack(item))
   );

   public OverclockEnchantment() {
      super(Rarity.COMMON, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   public int getMaxLevel() {
      return 5;
   }

   public boolean isTradeable() {
      return false;
   }
}
