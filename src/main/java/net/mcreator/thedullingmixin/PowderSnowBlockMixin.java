package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.JotunheimWalkerHooks;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PowderSnowBlock.class})
public class PowderSnowBlockMixin {
   @Inject(
      method = {"canEntityWalkOnPowderSnow"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void thedulling$allowJotunheimWalker(Entity entity, CallbackInfoReturnable<Boolean> cir) {
      if (JotunheimWalkerHooks.hasJotunheimWalker(entity)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(
      method = {"entityInside"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$ignoreDullEntities(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
      if (thedulling$hasDullAttribute(entity)) {
         entity.setIsInPowderSnow(false);
         ci.cancel();
      }
   }

   private static boolean thedulling$hasDullAttribute(Entity entity) {
      if (entity instanceof LivingEntity living) {
         if (ThedullingModAttributes.DULL == null || ThedullingModAttributes.DULL.get() == null) {
            return false;
         } else if (living.getAttributes() == null) {
            return false;
         } else {
            return !living.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
               ? false
               : living.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
         }
      } else {
         return false;
      }
   }
}
