package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.mcreator.thedulling.entity.LegatusTetherEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class LegatusTetherRenderer extends EntityRenderer<LegatusTetherEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/geltether.png");
   private static final float WIDTH = 0.1F;
   private static final double SEGMENT_LENGTH = 0.5;

   public LegatusTetherRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public ResourceLocation getTextureLocation(LegatusTetherEntity entity) {
      return TEXTURE;
   }

   public boolean shouldRender(LegatusTetherEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      return true;
   }

   public void render(LegatusTetherEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      Vec3 base = entity.getPosition(partialTick);
      Vec3 owner = entity.getRenderStartPos(partialTick);
      Vec3 start = owner.subtract(base);
      Vec3 end = Vec3.ZERO;
      if (start.distanceToSqr(end) > 1.0E-4) {
         poseStack.pushPose();
         VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
         Pose pose = poseStack.last();
         renderCrossedRibbon(pose.pose(), pose.normal(), consumer, start, end, packedLight);
         poseStack.popPose();
      }

      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static void renderCrossedRibbon(Matrix4f pose, Matrix3f normal, VertexConsumer consumer, Vec3 start, Vec3 end, int packedLight) {
      Vec3 axis = end.subtract(start);
      double length = axis.length();
      if (!(length < 1.0E-4)) {
         Vec3 dir = axis.scale(1.0 / length);
         Vec3 up = Math.abs(dir.y) > 0.98 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 rightA = dir.cross(up).normalize().scale(0.1F);
         Vec3 rightB = dir.cross(rightA).normalize().scale(0.0800000011920929);
         int segments = Math.max(1, Mth.ceil(length / 0.5));

         for (int i = 0; i < segments; i++) {
            double t0 = (double)i / (double)segments;
            double t1 = (double)(i + 1) / (double)segments;
            Vec3 p0 = start.add(axis.scale(t0));
            Vec3 p1 = start.add(axis.scale(t1));
            emitQuad(pose, normal, consumer, p0.subtract(rightA), p0.add(rightA), p1.add(rightA), p1.subtract(rightA), packedLight);
            emitQuad(pose, normal, consumer, p0.subtract(rightB), p0.add(rightB), p1.add(rightB), p1.subtract(rightB), packedLight);
         }
      }
   }

   private static void emitQuad(Matrix4f pose, Matrix3f normal, VertexConsumer consumer, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int packedLight) {
      vertex(pose, normal, consumer, a, 0.0F, 1.0F, packedLight);
      vertex(pose, normal, consumer, b, 1.0F, 1.0F, packedLight);
      vertex(pose, normal, consumer, c, 1.0F, 0.0F, packedLight);
      vertex(pose, normal, consumer, d, 0.0F, 0.0F, packedLight);
   }

   private static void vertex(Matrix4f pose, Matrix3f normal, VertexConsumer consumer, Vec3 pos, float u, float v, int packedLight) {
      consumer.vertex(pose, (float)pos.x, (float)pos.y, (float)pos.z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }
}
