package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.JotunheimWalkerHooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.MagmaBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({MagmaBlock.class})
public class MagmaBlockMixin {
   @Redirect(
      method = {"stepOn"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;hasFrostWalker(Lnet/minecraft/world/entity/LivingEntity;)Z"
      )
   )
   private boolean thedulling$allowJotunheimWalkerMagmaImmunity(LivingEntity living) {
      return EnchantmentHelper.hasFrostWalker(living) || JotunheimWalkerHooks.hasJotunheimWalker(living);
   }
}
