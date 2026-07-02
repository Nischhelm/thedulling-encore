package net.mcreator.thedullingmixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.DullCrumbleDeathUtil;
import net.mcreator.thedulling.client.DullingRiseSpawnUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mixin(
   value = {GeoEntityRenderer.class},
   remap = false
)
public abstract class GeoEntityRendererCrumbleMixin {
   @Inject(
      method = {"renderRecursively"},
      at = {@At("HEAD")}
   )
   private void thedulling$applyPerBoneDullAnims(
      PoseStack poseStack,
      Entity animatable,
      GeoBone bone,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha,
      CallbackInfo ci
   ) {
      if (animatable instanceof LivingEntity living) {
         DullingRiseSpawnUtil.applyBoneRise(poseStack, living, bone, partialTick);
         DullCrumbleDeathUtil.applyBoneCrumble(poseStack, living, bone, partialTick);
      }
   }
}
