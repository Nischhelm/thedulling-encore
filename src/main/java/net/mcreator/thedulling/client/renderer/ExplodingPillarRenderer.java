package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ExplodingPillarEntity;
import net.mcreator.thedulling.entity.layer.ExplodingPillarLayer;
import net.mcreator.thedulling.entity.model.ExplodingPillarModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ExplodingPillarRenderer extends GeoEntityRenderer<ExplodingPillarEntity> {
   public ExplodingPillarRenderer(Context renderManager) {
      super(renderManager, new ExplodingPillarModel());
      this.shadowRadius = 0.0F;
      this.addRenderLayer(new ExplodingPillarLayer(this));
   }

   public RenderType getRenderType(ExplodingPillarEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      ExplodingPillarEntity entity,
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
      float scale = 1.0F;
      this.scaleHeight = scale;
      this.scaleWidth = scale;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }

   protected float getDeathMaxRotation(ExplodingPillarEntity entityLivingBaseIn) {
      return 0.0F;
   }
}
