package net.mcreator.thedulling.enchantment;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraft.world.level.Level;

public class WoodeningEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.WEAPON;

   public WoodeningEnchantment() {
      super(Rarity.UNCOMMON, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   public int getMaxLevel() {
      return 3;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment) && !List.of(Enchantments.FIRE_ASPECT).contains(enchantment);
   }

   public boolean isTreasureOnly() {
      return false;
   }

   public boolean isDiscoverable() {
      return true;
   }

   public boolean isTradeable() {
      return true;
   }

   public void doPostAttack(LivingEntity user, Entity target, int level) {
      Level levelObj = user.level();
      if (!levelObj.isClientSide && target != null && level > 0) {
         RandomSource rng = user.getRandom();
         float chance = 0.05F * (float)level;
         if (rng.nextFloat() < chance) {
            ServerLevel slevel = (ServerLevel)levelObj;
            ItemEntity drop = new ItemEntity(slevel, target.getX(), target.getY() + 0.5, target.getZ(), new ItemStack(Items.BIRCH_LOG, 1));
            drop.setDefaultPickUpDelay();
            slevel.addFreshEntity(drop);
         }
      }

      super.doPostAttack(user, target, level);
   }
}
