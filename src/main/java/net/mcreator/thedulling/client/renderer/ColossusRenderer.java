package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.ColossusEntity;
import net.mcreator.thedulling.entity.layer.ColossusLayer;
import net.mcreator.thedulling.entity.model.ColossusModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ColossusRenderer extends GeoEntityRenderer<ColossusEntity> {
   public ColossusRenderer(Context renderManager) {
      super(renderManager, new ColossusModel());
      this.shadowRadius = 1.0F;
      this.addRenderLayer(new ColossusLayer(this));
   }

   public Color getRenderColor(ColossusEntity animatable, float partialTick, int packedLight) {
      float a = animatable.getFadeAlpha(partialTick);
      return Color.ofRGBA(1.0F, 1.0F, 1.0F, a);
   }

   public RenderType getRenderType(ColossusEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void render(ColossusEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      if (!(entity.getFadeAlpha(partialTick) <= 0.01F)) {
         super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      }
   }

   public void preRender(
      PoseStack poseStack,
      ColossusEntity entity,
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
}
