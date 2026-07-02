package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EnchantmentHelper.class})
public class EnchantmentHelperMixin {
   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$everlastingCountsAsUnbreaking(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.UNBREAKING) {
         if (stack != null && !stack.isEmpty()) {
            int ever = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.EVERLASTING.get(), 0);
            if (ever > 0 && (Integer)cir.getReturnValue() < 5) {
               cir.setReturnValue(5);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$irresistibleLureCountsAsLure(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.FISHING_SPEED) {
         if (stack != null && !stack.isEmpty()) {
            int irresistible = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.IRRESISTIBLE_LURE.get(), 0);
            if (irresistible > 0 && (Integer)cir.getReturnValue() < 5) {
               cir.setReturnValue(5);
            }
         }
      }
   }

   @Inject(
      method = {"getFishingSpeedBonus(Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$irresistibleLureCountsAsFishingSpeedBonus(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack != null && !stack.isEmpty()) {
         int irresistible = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.IRRESISTIBLE_LURE.get(), 0);
         if (irresistible > 0 && (Integer)cir.getReturnValue() < 5) {
            cir.setReturnValue(5);
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$luckOfTheSevenSeasCountsAsFishingLuck(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.FISHING_LUCK) {
         if (stack != null && !stack.isEmpty()) {
            int sevenSeas = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.LUCK_OF_THE_SEVEN_SEAS.get(), 0);
            if (sevenSeas > 0 && (Integer)cir.getReturnValue() < 5) {
               cir.setReturnValue(5);
            }
         }
      }
   }

   @Inject(
      method = {"getFishingLuckBonus(Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$luckOfTheSevenSeasCountsAsFishingLuckBonus(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack != null && !stack.isEmpty()) {
         int sevenSeas = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.LUCK_OF_THE_SEVEN_SEAS.get(), 0);
         if (sevenSeas > 0 && (Integer)cir.getReturnValue() < 5) {
            cir.setReturnValue(5);
         }
      }
   }

   @Inject(
      method = {"getRiptide(Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$maelstromCountsAsRiptide(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (stack != null && !stack.isEmpty()) {
         int maelstrom = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.MAELSTROM.get(), 0);
         if (maelstrom > 0 && (Integer)cir.getReturnValue() < 5) {
            cir.setReturnValue(5);
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$whalingCountsAsImpaling(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.IMPALING) {
         if (stack != null && !stack.isEmpty()) {
            int whaling = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.WHALING.get(), 0);
            if (whaling > 0 && (Integer)cir.getReturnValue() < 10) {
               cir.setReturnValue(10);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$olympianFlameCountsAsFlame(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.FLAMING_ARROWS) {
         if (stack != null && !stack.isEmpty()) {
            int olympian = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.OLYMPIAN_FLAME.get(), 0);
            if (olympian > 0 && (Integer)cir.getReturnValue() < 1) {
               cir.setReturnValue(1);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$divinePunchCountsAsPunch(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.PUNCH_ARROWS) {
         if (stack != null && !stack.isEmpty()) {
            int divine = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.DIVINE_PUNCH.get(), 0);
            if (divine > 0 && (Integer)cir.getReturnValue() < 3) {
               cir.setReturnValue(3);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$tantivyCountsAsQuickCharge(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.QUICK_CHARGE) {
         if (stack != null && !stack.isEmpty()) {
            int tantivy = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.TANTIVY.get(), 0);
            if (tantivy > 0 && (Integer)cir.getReturnValue() < 4) {
               cir.setReturnValue(4);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$vitalPiercingCountsAsPiercing(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.PIERCING) {
         if (stack != null && !stack.isEmpty()) {
            int vital = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.VITAL_PIERCING.get(), 0);
            if (vital > 0 && (Integer)cir.getReturnValue() < 5) {
               cir.setReturnValue(5);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$volantPowerCountsAsPower(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.POWER_ARROWS) {
         if (stack != null && !stack.isEmpty()) {
            int volant = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.VOLANT_POWER.get(), 0);
            if (volant > 0 && (Integer)cir.getReturnValue() < 7) {
               cir.setReturnValue(7);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$industrialEfficiencyCountsAsEfficiency(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.BLOCK_EFFICIENCY) {
         if (stack != null && !stack.isEmpty()) {
            int industrial = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.INDUSTRIAL_EFFICIENCY.get(), 0);
            if (industrial > 0 && (Integer)cir.getReturnValue() < 10) {
               cir.setReturnValue(10);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$gloriousFortuneCountsAsFortune(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.BLOCK_FORTUNE) {
         if (stack != null && !stack.isEmpty()) {
            int glorious = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.GLORIOUS_FORTUNE.get(), 0);
            if (glorious > 0 && (Integer)cir.getReturnValue() < 5) {
               cir.setReturnValue(5);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$arcaneInfinityCountsAsInfinity(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.INFINITY_ARROWS) {
         if (stack != null && !stack.isEmpty()) {
            int arcane = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.ARCANE_INFINITY.get(), 0);
            if (arcane > 0 && (Integer)cir.getReturnValue() < 1) {
               cir.setReturnValue(1);
            }
         }
      }
   }

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$arrowStormCountsAsMultishot(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.MULTISHOT) {
         if (stack != null && !stack.isEmpty()) {
            int arrowStorm = EnchantmentHelper.getEnchantments(stack).getOrDefault(ThedullingModEnchantments.ARROW_STORM.get(), 0);
            if (arrowStorm > 0 && (Integer)cir.getReturnValue() < 1) {
               cir.setReturnValue(1);
            }
         }
      }
   }
}
