package net.mcreator.thedulling.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.DamageEnchantment;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class RazorSharpnessEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_razor_sharpness", item -> Enchantments.SHARPNESS.canEnchant(new ItemStack(item))
   );

   public RazorSharpnessEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
   }

   public int getMaxLevel() {
      return 1;
   }

   public float getDamageBonus(int level, MobType mobType) {
      return 4.0F;
   }

   protected boolean checkCompatibility(Enchantment other) {
      return super.checkCompatibility(other) && !(other instanceof DamageEnchantment);
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }
}
