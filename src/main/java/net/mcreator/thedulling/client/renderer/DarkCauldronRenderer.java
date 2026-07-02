package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.ShadowTendrilGeoLayer;
import net.mcreator.thedulling.entity.DarkCauldronEntity;
import net.mcreator.thedulling.entity.layer.DarkCauldronLayer;
import net.mcreator.thedulling.entity.model.DarkCauldronModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DarkCauldronRenderer extends GeoEntityRenderer<DarkCauldronEntity> {
   public DarkCauldronRenderer(Context renderManager) {
      super(renderManager, new DarkCauldronModel());
      this.addRenderLayer(new ShadowTendrilGeoLayer(this));
      this.shadowRadius = 1.0F;
      this.addRenderLayer(new DarkCauldronLayer(this));
   }

   public RenderType getRenderType(DarkCauldronEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      DarkCauldronEntity entity,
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
