package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.VenomSpikeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class VenomSpikeRenderer extends EntityRenderer<VenomSpikeEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/venomspine.png");
   private static final float HALF_LENGTH = 2.0F;
   private static final float HALF_WIDTH = 0.5F;

   public VenomSpikeRenderer(Context context) {
      super(context);
   }

   public void render(VenomSpikeEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot()) - 90.0F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, entity.xRotO, entity.getXRot())));
      VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutout(this.getTextureLocation(entity)));
      poseStack.mulPose(Axis.XP.rotationDegrees(45.0F));
      this.renderSpikeQuad(poseStack, consumer, packedLight);
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
      this.renderSpikeQuad(poseStack, consumer, packedLight);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   private void renderSpikeQuad(PoseStack poseStack, VertexConsumer consumer, int packedLight) {
      Pose pose = poseStack.last();
      Matrix4f matrix4f = pose.pose();
      Matrix3f matrix3f = pose.normal();
      this.vertex(consumer, matrix4f, matrix3f, -2.0F, -0.5F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, 2.0F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, 2.0F, 0.5F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, -2.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, -2.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, 2.0F, 0.5F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, 2.0F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F, packedLight);
      this.vertex(consumer, matrix4f, matrix3f, -2.0F, -0.5F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F, packedLight);
   }

   private void vertex(
      VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light
   ) {
      consumer.vertex(pose, x, y, z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(normal, nx, ny, nz)
         .endVertex();
   }

   public ResourceLocation getTextureLocation(VenomSpikeEntity entity) {
      return TEXTURE;
   }
}
