package net.mcreator.thedulling.entity.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.EnragementClient;
import net.mcreator.thedulling.entity.ShamblingEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class ShamblingLayer extends GeoRenderLayer<ShamblingEntity> {
   private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/flattextglow.png");

   public ShamblingLayer(GeoRenderer<ShamblingEntity> entityRenderer) {
      super(entityRenderer);
   }

   public void render(
      PoseStack poseStack,
      ShamblingEntity animatable,
      BakedGeoModel bakedModel,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      float partialTick,
      int packedLight,
      int packedOverlay
   ) {
      RenderType glowRenderType = RenderType.eyes(LAYER);
      float red = 1.0F;
      float green = 1.0F;
      float blue = 1.0F;
      if (EnragementClient.isEnraged(animatable)) {
         red = 1.0F;
         green = 0.0F;
         blue = 0.0F;
      }

      this.getRenderer()
         .reRender(
            this.getDefaultBakedModel(animatable),
            poseStack,
            bufferSource,
            animatable,
            glowRenderType,
            bufferSource.getBuffer(glowRenderType),
            partialTick,
            packedLight,
            OverlayTexture.NO_OVERLAY,
            red,
            green,
            blue,
            1.0F
         );
   }
}
