package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ShamblerEntity;
import net.mcreator.thedulling.entity.layer.ShamblerLayer;
import net.mcreator.thedulling.entity.model.ShamblerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ShamblerRenderer extends GeoEntityRenderer<ShamblerEntity> {
   public ShamblerRenderer(Context renderManager) {
      super(renderManager, new ShamblerModel());
      this.shadowRadius = 0.5F;
      this.addRenderLayer(new ShamblerLayer(this));
   }

   public RenderType getRenderType(ShamblerEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      ShamblerEntity entity,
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
