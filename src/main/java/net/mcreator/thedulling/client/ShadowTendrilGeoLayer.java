package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class ShadowTendrilGeoLayer<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T> {
   private static final boolean DEBUG_ALWAYS_RENDER = true;

   public ShadowTendrilGeoLayer(GeoRenderer<T> entityRenderer) {
      super(entityRenderer);
   }

   public void render(
      PoseStack poseStack,
      T animatable,
      BakedGeoModel bakedModel,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      float partialTick,
      int packedLight,
      int packedOverlay
   ) {
      ShadowTendrilRenderer.renderTendrils(poseStack, bufferSource, packedLight, animatable, partialTick, (float)animatable.tickCount + partialTick, true);
   }
}
