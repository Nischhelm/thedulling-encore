package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ShadowSearcherEntity;
import net.mcreator.thedulling.entity.model.ShadowSearcherModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ShadowSearcherRenderer extends GeoEntityRenderer<ShadowSearcherEntity> {
   public ShadowSearcherRenderer(Context renderManager) {
      super(renderManager, new ShadowSearcherModel());
      this.shadowRadius = 1.0F;
   }

   public RenderType getRenderType(ShadowSearcherEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      ShadowSearcherEntity entity,
      BakedGeoModel model,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      float scale = entity.isBaby() ? 0.5F : 1.0F;
      this.scaleHeight = scale;
      this.scaleWidth = scale;
      this.shadowRadius = entity.isBaby() ? 0.5F : 1.0F;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
