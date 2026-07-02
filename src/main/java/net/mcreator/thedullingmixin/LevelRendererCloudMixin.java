package net.mcreator.thedullingmixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mcreator.thedulling.SeamlessPortalClientRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LevelRenderer.class})
public abstract class LevelRendererCloudMixin {
   @Inject(
      method = {"renderClouds"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$skipPortalClouds(
      PoseStack poseStack, Matrix4f projectionMatrix, float partialTick, double cameraX, double cameraY, double cameraZ, CallbackInfo ci
   ) {
      if (SeamlessPortalClientRenderer.isRenderingPortalView()) {
         ci.cancel();
      }
   }
}
