package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class FishingAncientHooks {
   private FishingAncientHooks() {
   }

   public static boolean hasIrresistibleLure(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else {
         return !(stack.getItem() instanceof FishingRodItem)
            ? false
            : EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.IRRESISTIBLE_LURE.get(), 0) > 0;
      }
   }

   public static boolean hasLuckOfTheSevenSeas(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else {
         return !(stack.getItem() instanceof FishingRodItem)
            ? false
            : EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.LUCK_OF_THE_SEVEN_SEAS.get(), 0) > 0;
      }
   }

   public static ItemStack getHeldIrresistibleLureRod(Player player) {
      if (player == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack main = player.getMainHandItem();
         if (hasIrresistibleLure(main)) {
            return main;
         } else {
            ItemStack off = player.getOffhandItem();
            return hasIrresistibleLure(off) ? off : ItemStack.EMPTY;
         }
      }
   }

   public static ItemStack getHeldLuckOfTheSevenSeasRod(Player player) {
      if (player == null) {
         return ItemStack.EMPTY;
      } else {
         ItemStack main = player.getMainHandItem();
         if (hasLuckOfTheSevenSeas(main)) {
            return main;
         } else {
            ItemStack off = player.getOffhandItem();
            return hasLuckOfTheSevenSeas(off) ? off : ItemStack.EMPTY;
         }
      }
   }

   public static boolean isAttractedAquatic(Mob mob) {
      return mob instanceof WaterAnimal || mob instanceof Turtle || mob instanceof Axolotl || mob instanceof Tadpole;
   }
}
