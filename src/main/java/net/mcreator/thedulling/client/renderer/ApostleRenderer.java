package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ApostleEntity;
import net.mcreator.thedulling.entity.layer.ApostleLayer;
import net.mcreator.thedulling.entity.model.ApostleModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ApostleRenderer extends GeoEntityRenderer<ApostleEntity> {
   public ApostleRenderer(Context renderManager) {
      super(renderManager, new ApostleModel());
      this.shadowRadius = 0.5F;
      this.addRenderLayer(new ApostleLayer(this));
   }

   public RenderType getRenderType(ApostleEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      ApostleEntity entity,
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
      float scale = entity.getMergeScale();
      this.scaleHeight = scale;
      this.scaleWidth = scale;
      this.shadowRadius = 0.5F * scale;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }
}
