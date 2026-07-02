package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.FishingAncientHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({FishingHook.class})
public abstract class FishingHookMixin {
   @Shadow
   private int timeUntilLured;
   @Shadow
   private int timeUntilHooked;
   @Shadow
   private int nibble;
   private static final String IRRESISTIBLE_LURE_EXTRA_APPLIED = "thedulling_irresistible_lure_extra_applied";

   @Shadow
   public abstract Player getPlayerOwner();

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void thedulling$irresistibleLureSafeLureX(CallbackInfo ci) {
      Object ob = this;
      FishingHook self = (FishingHook)ob;
      if (!self.level().isClientSide()) {
         Player player = this.getPlayerOwner();
         if (player != null && player.isAlive()) {
            ItemStack rod = FishingAncientHooks.getHeldIrresistibleLureRod(player);
            if (!rod.isEmpty()) {
               CompoundTag data = self.getPersistentData();
               if (!data.getBoolean("thedulling_irresistible_lure_extra_applied") && this.timeUntilLured > 0 && this.timeUntilHooked <= 0 && this.nibble <= 0) {
                  this.timeUntilLured = Math.max(1, this.timeUntilLured - 500);
                  data.putBoolean("thedulling_irresistible_lure_extra_applied", true);
               }
            }
         }
      }
   }
}
