package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ArcaneEnergyEntity;
import net.mcreator.thedulling.entity.layer.ArcaneEnergyLayer;
import net.mcreator.thedulling.entity.model.ArcaneEnergyModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ArcaneEnergyRenderer extends GeoEntityRenderer<ArcaneEnergyEntity> {
   public ArcaneEnergyRenderer(Context renderManager) {
      super(renderManager, new ArcaneEnergyModel());
      this.shadowRadius = 0.0F;
      this.addRenderLayer(new ArcaneEnergyLayer(this));
   }

   public RenderType getRenderType(ArcaneEnergyEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      ArcaneEnergyEntity entity,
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

   protected float getDeathMaxRotation(ArcaneEnergyEntity entityLivingBaseIn) {
      return 0.0F;
   }
}
