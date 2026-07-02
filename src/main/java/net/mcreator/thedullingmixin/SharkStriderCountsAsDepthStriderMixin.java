package net.mcreator.thedullingmixin;

import java.util.Map;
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
public class SharkStriderCountsAsDepthStriderMixin {
   private static final int SHARK_DEPTH_LEVEL = 3;

   @Inject(
      method = {"getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void thedulling$sharkCountsAsDepth(Enchantment enchantment, ItemStack stack, CallbackInfoReturnable<Integer> cir) {
      if (enchantment == Enchantments.DEPTH_STRIDER) {
         int vanilla = (Integer)cir.getReturnValue();
         if (vanilla < 3) {
            Map<Enchantment, Integer> ench = EnchantmentHelper.getEnchantments(stack);
            Integer sharkLvl = ench.get(ThedullingModEnchantments.SHARK_STRIDER.get());
            if (sharkLvl != null && sharkLvl > 0) {
               cir.setReturnValue(3);
            }
         }
      }
   }
}
