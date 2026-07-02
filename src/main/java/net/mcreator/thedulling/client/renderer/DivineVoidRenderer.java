package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.DivineVoidEntity;
import net.mcreator.thedulling.entity.model.DivineVoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DivineVoidRenderer extends GeoEntityRenderer<DivineVoidEntity> {
   public DivineVoidRenderer(Context renderManager) {
      super(renderManager, new DivineVoidModel());
      this.shadowRadius = 0.0F;
   }

   public RenderType getRenderType(DivineVoidEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      DivineVoidEntity entity,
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
      float s = Mth.lerp(partialTick, entity.getVoidScaleO(), entity.getVoidScale());
      poseStack.scale(s, s, s);
      this.scaleHeight = s;
      this.scaleWidth = s;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }

   protected float getDeathMaxRotation(DivineVoidEntity entityLivingBaseIn) {
      return 0.0F;
   }
}
