package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EyeOfEnder.class})
public abstract class EyeOfEnderMixin {
   @Shadow
   private boolean surviveAfterDeath;

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void thedulling$forceDropForCustomEyes(CallbackInfo ci) {
      EyeOfEnder self = (EyeOfEnder)(Object)this;
      ItemStack stack = self.getItem();
      if (!stack.isEmpty()
         && (
            stack.getItem() == ThedullingModItems.EYE_OF_THE_DARK_FORTRESS.get()
               || stack.getItem() == ThedullingModItems.EYE_OF_DEVASTATION.get()
               || stack.getItem() == ThedullingModItems.EYE_OF_THE_MATRIARCH.get()
         )) {
         this.surviveAfterDeath = true;
      }
   }
}
