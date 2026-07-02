package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.WatchfulShamblerEntity;
import net.mcreator.thedulling.entity.layer.WatchfulShamblerLayer;
import net.mcreator.thedulling.entity.model.WatchfulShamblerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class WatchfulShamblerRenderer extends GeoEntityRenderer<WatchfulShamblerEntity> {
   public WatchfulShamblerRenderer(Context renderManager) {
      super(renderManager, new WatchfulShamblerModel());
      this.shadowRadius = 0.5F;
      this.addRenderLayer(new WatchfulShamblerLayer(this));
   }

   public RenderType getRenderType(WatchfulShamblerEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      WatchfulShamblerEntity entity,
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
