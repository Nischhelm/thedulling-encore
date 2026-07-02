package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;

public class RadiantSmiteEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_radiant_smite", item -> Enchantments.SMITE.canEnchant(new ItemStack(item))
   );

   public RadiantSmiteEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, new EquipmentSlot[]{EquipmentSlot.MAINHAND});
   }

   public int getMaxLevel() {
      return 1;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment)
         && !List.of(
               Enchantments.BANE_OF_ARTHROPODS, Enchantments.SHARPNESS, Enchantments.SMITE, (Enchantment)ThedullingModEnchantments.SCOURGE_OF_ARACHNE.get()
            )
            .contains(enchantment);
   }

   public float getDamageBonus(int level, MobType mobType) {
      return 0.0F;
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
