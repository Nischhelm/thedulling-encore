package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.TempestHooks;
import net.mcreator.thedulling.enchantment.WarpLoyaltyHooks;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ThrownTrident.class})
public abstract class ThrownTridentMixin {
   @Shadow
   protected abstract ItemStack getPickupItem();

   @Inject(
      method = {"onHitEntity"},
      at = {@At("TAIL")}
   )
   private void thedulling$tridentEntityHitHooks(EntityHitResult hitResult, CallbackInfo ci) {
      Object ob = this;
      ThrownTrident self = (ThrownTrident)ob;
      ItemStack pickup = this.getPickupItem();
      TempestHooks.onTridentHitEntity(self, hitResult, pickup);
      WarpLoyaltyHooks.tryWarpReturn(self, pickup);
   }

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void thedulling$tridentTickHooks(CallbackInfo ci) {
      Object ob = this;
      ThrownTrident self = (ThrownTrident)ob;
      if (!self.level().isClientSide()) {
         int inGroundTime = ((AbstractArrowAccessor)self).thedulling$getInGroundTime();
         if (inGroundTime == 1) {
            WarpLoyaltyHooks.tryWarpReturn(self, this.getPickupItem());
         }
      }
   }
}
