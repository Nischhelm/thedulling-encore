package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class JotunheimWalkerHooks {
   private JotunheimWalkerHooks() {
   }

   public static boolean hasJotunheimWalker(Entity entity) {
      if (entity instanceof LivingEntity living) {
         for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = living.getItemBySlot(slot);
            if (!stack.isEmpty() && EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.JOTUNHEIM_WALKER.get(), stack) > 0) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
