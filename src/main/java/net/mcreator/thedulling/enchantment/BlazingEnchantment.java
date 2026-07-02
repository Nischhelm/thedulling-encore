package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraft.world.level.ItemLike;

public class BlazingEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_blazing", item -> Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.ARM_CANNON.get())}).test(new ItemStack(item))
   );

   public BlazingEnchantment() {
      super(Rarity.UNCOMMON, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND});
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   public int getMaxLevel() {
      return 4;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment) && !List.of((Enchantment)ThedullingModEnchantments.COOLING.get()).contains(enchantment);
   }

   public boolean isTradeable() {
      return false;
   }
}
