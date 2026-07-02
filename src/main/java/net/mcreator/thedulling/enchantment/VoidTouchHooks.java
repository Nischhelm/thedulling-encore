package net.mcreator.thedulling.enchantment;

import java.util.HashMap;
import java.util.Map;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

public final class VoidTouchHooks {
   private static final ThreadLocal<ServerPlayer> CONTEXT = new ThreadLocal<>();

   private VoidTouchHooks() {
   }

   public static void enterBreakContext(ServerPlayer player) {
      if (player == null) {
         CONTEXT.remove();
      } else {
         ItemStack tool = player.getMainHandItem();
         if (!hasVoidTouch(tool)) {
            CONTEXT.remove();
         } else {
            CONTEXT.set(player);
         }
      }
   }

   public static void exitBreakContext() {
      CONTEXT.remove();
   }

   public static boolean hasVoidTouch(ItemStack stack) {
      return stack != null && !stack.isEmpty()
         ? EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.VOID_TOUCH.get(), 0) > 0
         : false;
   }

   public static ItemStack makeSilkTouchDropTool(ItemStack original) {
      if (original == null || original.isEmpty()) {
         return original;
      } else if (!hasVoidTouch(original)) {
         return original;
      } else {
         ItemStack copy = original.copy();
         Map<Enchantment, Integer> ench = new HashMap<>(EnchantmentHelper.getEnchantments(copy));
         ench.remove(Enchantments.BLOCK_FORTUNE);
         ench.put(Enchantments.SILK_TOUCH, 1);
         EnchantmentHelper.setEnchantments(ench, copy);
         return copy;
      }
   }

   public static boolean shouldVacuumDrops() {
      return CONTEXT.get() != null;
   }

   public static ServerPlayer getCurrentPlayer() {
      return CONTEXT.get();
   }
}
