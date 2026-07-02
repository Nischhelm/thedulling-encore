package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class ArcaneInfinityHooks {
   private ArcaneInfinityHooks() {
   }

   public static boolean hasArcaneInfinity(ItemStack bowStack) {
      return bowStack != null && !bowStack.isEmpty()
         ? EnchantmentHelper.getEnchantments(bowStack).getOrDefault(ThedullingModEnchantments.ARCANE_INFINITY.get(), 0) > 0
         : false;
   }

   public static boolean shouldPreserveAmmo(ItemStack bowStack, ItemStack ammoStack, LivingEntity shooter) {
      if (shooter instanceof Player player) {
         if (!hasArcaneInfinity(bowStack)) {
            return false;
         } else if (ammoStack != null && !ammoStack.isEmpty()) {
            if (ammoStack.getItem() instanceof ArrowItem arrowItem) {
               if (ammoStack.is(Items.ARROW)) {
                  return true;
               } else {
                  return arrowItem.isInfinite(ammoStack, bowStack, player) ? true : shooter.getRandom().nextFloat() < 0.2F;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
