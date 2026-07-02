package net.mcreator.thedulling.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class SharkStriderEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_shark_strider", item -> Enchantments.DEPTH_STRIDER.canEnchant(new ItemStack(item))
   );

   public SharkStriderEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.FEET});
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return enchantment != Enchantments.DEPTH_STRIDER && enchantment != Enchantments.FROST_WALKER ? super.checkCompatibility(enchantment) : false;
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }
}
