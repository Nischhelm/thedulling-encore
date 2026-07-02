package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.SpikeTrapEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class SpikeTrapRenderer extends EntityRenderer<SpikeTrapEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/spike_trap_entity.png");

   public SpikeTrapRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(SpikeTrapEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
      VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
      Matrix4f pose = poseStack.last().pose();
      Matrix3f normal = poseStack.last().normal();
      vertex(consumer, pose, normal, -0.5F, 0.0F, 0.0F, 0.0F, 1.0F, packedLight, 0.0F, 0.0F, 1.0F);
      vertex(consumer, pose, normal, -0.5F, 1.0F, 0.0F, 0.0F, 0.0F, packedLight, 0.0F, 0.0F, 1.0F);
      vertex(consumer, pose, normal, 0.5F, 1.0F, 0.0F, 1.0F, 0.0F, packedLight, 0.0F, 0.0F, 1.0F);
      vertex(consumer, pose, normal, 0.5F, 0.0F, 0.0F, 1.0F, 1.0F, packedLight, 0.0F, 0.0F, 1.0F);
      vertex(consumer, pose, normal, 0.0F, 0.0F, -0.5F, 0.0F, 1.0F, packedLight, 1.0F, 0.0F, 0.0F);
      vertex(consumer, pose, normal, 0.0F, 1.0F, -0.5F, 0.0F, 0.0F, packedLight, 1.0F, 0.0F, 0.0F);
      vertex(consumer, pose, normal, 0.0F, 1.0F, 0.5F, 1.0F, 0.0F, packedLight, 1.0F, 0.0F, 0.0F);
      vertex(consumer, pose, normal, 0.0F, 0.0F, 0.5F, 1.0F, 1.0F, packedLight, 1.0F, 0.0F, 0.0F);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   private static void vertex(
      VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float z, float u, float v, int packedLight, float nx, float ny, float nz
   ) {
      consumer.vertex(pose, x, y, z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(normal, nx, ny, nz)
         .endVertex();
   }

   public ResourceLocation getTextureLocation(SpikeTrapEntity entity) {
      return TEXTURE;
   }
}
