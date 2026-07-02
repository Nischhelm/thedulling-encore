package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.ArrowStormHooks;
import net.mcreator.thedulling.enchantment.DivinePunchHooks;
import net.mcreator.thedulling.enchantment.OlympianFlameHooks;
import net.mcreator.thedulling.enchantment.VitalPiercingHooks;
import net.mcreator.thedulling.enchantment.VolantPowerHooks;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AbstractArrow.class})
public class AbstractArrowMixin {
   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void thedulling$ancientArrowHooks(CallbackInfo ci) {
      Object self = (Object)this;
      ArrowStormHooks.onAbstractArrowTick((AbstractArrow) self);
      VolantPowerHooks.onAbstractArrowTick((AbstractArrow) self);
      DivinePunchHooks.onAbstractArrowTick((AbstractArrow) self);
      OlympianFlameHooks.onAbstractArrowTick((AbstractArrow) self);
      VitalPiercingHooks.onAbstractArrowTick((AbstractArrow) self);
   }

   @Inject(
      method = {"onHitEntity"},
      at = {@At("TAIL")}
   )
   private void thedulling$arrowEntityHitHooks(EntityHitResult hitResult, CallbackInfo ci) {
      Object self = (Object)this;
      DivinePunchHooks.onAbstractArrowHitEntity((AbstractArrow) self, hitResult);
      OlympianFlameHooks.onAbstractArrowHitEntity((AbstractArrow) self, hitResult);
      VitalPiercingHooks.onAbstractArrowHitEntity((AbstractArrow) self, hitResult);
   }

   @Inject(
      method = {"onHitBlock"},
      at = {@At("TAIL")}
   )
   private void thedulling$arrowBlockHitHooks(BlockHitResult hitResult, CallbackInfo ci) {
      Object self = (Object)this;
      OlympianFlameHooks.onAbstractArrowHitBlock((AbstractArrow) self, hitResult);
   }
}
