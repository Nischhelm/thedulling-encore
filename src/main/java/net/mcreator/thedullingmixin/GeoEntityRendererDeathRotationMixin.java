package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.client.DullCrumbleDeathUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mixin(
   value = {GeoEntityRenderer.class},
   remap = false
)
public abstract class GeoEntityRendererDeathRotationMixin {
   @Inject(
      method = {"getDeathMaxRotation"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$zeroDeathRotation(Entity animatable, CallbackInfoReturnable<Float> cir) {
      if (animatable instanceof LivingEntity living && DullCrumbleDeathUtil.shouldUseCrumble(living)) {
         cir.setReturnValue(0.0F);
      }
   }
}
