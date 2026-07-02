package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class ArcaneAspectEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.WEAPON;

   public ArcaneAspectEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment) && !List.of((Enchantment)ThedullingModEnchantments.BANE_OF_THE_CHURCH.get()).contains(enchantment);
   }

   public boolean isTreasureOnly() {
      return true;
   }
}
