package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;

public final class MaelstromHooks {
   private static final String DRY_DASH_COOLDOWN_UNTIL_TAG = "thedulling_maelstrom_dry_dash_until";
   private static final long DRY_DASH_COOLDOWN_TICKS = 80L;

   private MaelstromHooks() {
   }

   public static boolean hasMaelstrom(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.MAELSTROM.get(), 0) > 0
         : false;
   }

   public static boolean canUseDryDashNow(ItemStack stack, Level level) {
      if (stack == null || stack.isEmpty() || level == null) {
         return false;
      } else if (!hasMaelstrom(stack)) {
         return false;
      } else {
         long now = level.getGameTime();
         long readyAt = stack.getOrCreateTag().getLong("thedulling_maelstrom_dry_dash_until");
         return now >= readyAt;
      }
   }

   public static void consumeDryDash(ItemStack stack, Level level) {
      if (stack != null && !stack.isEmpty() && level != null) {
         if (hasMaelstrom(stack)) {
            stack.getOrCreateTag().putLong("thedulling_maelstrom_dry_dash_until", level.getGameTime() + 80L);
         }
      }
   }
}
