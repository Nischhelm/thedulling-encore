package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.mcreator.thedulling.entity.PlasmaSphereEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class PlasmaSphereRenderer extends EntityRenderer<PlasmaSphereEntity> {
   private static final float HALF_WIDTH = 0.5F;
   private static final float HALF_HEIGHT = 0.5F;

   public PlasmaSphereRenderer(Context context) {
      super(context);
   }

   public void render(PlasmaSphereEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      ResourceLocation texture = this.getTextureLocation(entity);
      poseStack.pushPose();
      poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
      Pose pose = poseStack.last();
      Matrix4f poseMatrix = pose.pose();
      Matrix3f flatNormalMatrix = new Matrix3f();
      VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
      vertex(consumer, poseMatrix, flatNormalMatrix, -0.5F, -0.5F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, 0.5F, -0.5F, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, 0.5F, 0.5F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, -0.5F, 0.5F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, -0.5F, 0.5F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, 0.5F, 0.5F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, 0.5F, -0.5F, 1.0F, 1.0F, 0.0F, 1.0F, 0.0F);
      vertex(consumer, poseMatrix, flatNormalMatrix, -0.5F, -0.5F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float u, float v, float nx, float ny, float nz) {
      consumer.vertex(pose, x, y, 0.0F)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(normal, nx, ny, nz)
         .endVertex();
   }

   protected int getBlockLightLevel(PlasmaSphereEntity entity, BlockPos pos) {
      return 15;
   }

   protected int getSkyLightLevel(PlasmaSphereEntity entity, BlockPos pos) {
      return 15;
   }

   public ResourceLocation getTextureLocation(PlasmaSphereEntity entity) {
      return entity.getTextureResource();
   }
}
