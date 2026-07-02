package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.DullwyrmBodyEntity;
import net.mcreator.thedulling.entity.layer.DullwyrmBodyLayer;
import net.mcreator.thedulling.entity.model.DullwyrmBodyModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DullwyrmBodyRenderer extends GeoEntityRenderer<DullwyrmBodyEntity> {
   public DullwyrmBodyRenderer(Context renderManager) {
      super(renderManager, new DullwyrmBodyModel());
      this.shadowRadius = 0.0F;
      this.addRenderLayer(new DullwyrmBodyLayer(this));
   }

   public RenderType getRenderType(DullwyrmBodyEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      DullwyrmBodyEntity entity,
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

   protected float getDeathMaxRotation(DullwyrmBodyEntity entityLivingBaseIn) {
      return 0.0F;
   }
}
