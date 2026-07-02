package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public abstract class MuffledVibrationMixin {
   @Inject(
      method = {"dampensVibrations"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$muffledDampensVibrations(CallbackInfoReturnable<Boolean> cir) {
      Entity self = (Entity)this;
      if (self instanceof LivingEntity le && le.hasEffect((MobEffect)ThedullingModMobEffects.MUFFLED.get())) {
         cir.setReturnValue(true);
      }
   }
}
