package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class DemonicReflectionEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_demonic_reflection", item -> Enchantments.THORNS.canEnchant(new ItemStack(item))
   );

   public DemonicReflectionEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMaxLevel() {
      return 1;
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment) && !List.of(Enchantments.THORNS).contains(enchantment);
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }
}
