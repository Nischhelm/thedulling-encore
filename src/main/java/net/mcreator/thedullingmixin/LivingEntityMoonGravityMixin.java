package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public abstract class LivingEntityMoonGravityMixin {
   @Inject(
      method = {"getGravity"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$modifyGravity(CallbackInfoReturnable<Double> cir) {
      LivingEntity self = (LivingEntity)this;
      if (self instanceof Player player) {
         if (!player.getAbilities().flying && !player.isFallFlying() && !player.isPassenger()) {
            AttributeInstance inst = player.getAttribute((Attribute)ThedullingModAttributes.GRAVITY_SCALE.get());
            if (inst != null) {
               double scale = inst.getValue();
               if (!(Math.abs(scale - 1.0) < 1.0E-4)) {
                  cir.setReturnValue((Double)cir.getReturnValue() * scale);
               }
            }
         }
      }
   }
}
