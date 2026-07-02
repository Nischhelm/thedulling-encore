package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.render.HealingBeamRenderUtil;
import net.mcreator.thedulling.entity.DullHealerEntity;
import net.mcreator.thedulling.entity.layer.DullHealerLayer;
import net.mcreator.thedulling.entity.model.DullHealerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DullHealerRenderer extends GeoEntityRenderer<DullHealerEntity> {
   public DullHealerRenderer(Context renderManager) {
      super(renderManager, new DullHealerModel());
      this.shadowRadius = 1.0F;
      this.addRenderLayer(new DullHealerLayer(this));
   }

   public RenderType getRenderType(DullHealerEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void render(DullHealerEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      HealingBeamRenderUtil.render(entity, partialTick, poseStack, bufferSource);
   }

   public void preRender(
      PoseStack poseStack,
      DullHealerEntity entity,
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
