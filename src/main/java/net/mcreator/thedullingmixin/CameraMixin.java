package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.SeamlessPortalCameraOverride;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class CameraMixin {
   @Shadow
   protected abstract void setPosition(Vec3 var1);

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(
      method = {"setup"},
      at = {@At("TAIL")}
   )
   private void thedulling$forcePortalCamera(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
      if (SeamlessPortalCameraOverride.isActive()) {
         this.setPosition(SeamlessPortalCameraOverride.getPosition());
         this.setRotation(SeamlessPortalCameraOverride.getYaw(), SeamlessPortalCameraOverride.getPitch());
      }
   }
}
