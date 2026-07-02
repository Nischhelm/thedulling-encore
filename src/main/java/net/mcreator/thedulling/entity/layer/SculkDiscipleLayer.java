package net.mcreator.thedulling.entity.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.EnragementClient;
import net.mcreator.thedulling.client.ThedullingRenderTypes;
import net.mcreator.thedulling.entity.SculkDiscipleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class SculkDiscipleLayer extends GeoRenderLayer<SculkDiscipleEntity> {
   private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/sculkshamblerglow.png");

   public SculkDiscipleLayer(GeoRenderer<SculkDiscipleEntity> entityRenderer) {
      super(entityRenderer);
   }

   public void render(
      PoseStack poseStack,
      SculkDiscipleEntity animatable,
      BakedGeoModel bakedModel,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      float partialTick,
      int packedLight,
      int packedOverlay
   ) {
      RenderType glowRenderType = ThedullingRenderTypes.emissiveAdditive(LAYER);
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
            1.0F,
            EnragementClient.isEnraged(animatable) ? 0.0F : 1.0F,
            EnragementClient.isEnraged(animatable) ? 0.0F : 1.0F,
            1.0F
         );
   }
}
