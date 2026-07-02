package net.mcreator.thedulling.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.ShadowOrbEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

public class ShadowOrbRenderer extends EntityRenderer<ShadowOrbEntity> {
   public ShadowOrbRenderer(Context context) {
      super(context);
   }

   public void render(ShadowOrbEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      VertexConsumer consumer = buffer.getBuffer(ShadowOrbRenderType.shadowOrb());
      int state = entity.getState();
      if (state == 0 || state == 1) {
         float radius = entity.getOrbVisualRadius(partialTick);
         if (radius > 0.001F) {
            this.renderOrb(entity, radius, partialTick, poseStack, consumer);
         }
      } else if (state == 2) {
         float radius = entity.getExplosionVisualRadius(partialTick);
         float alpha = entity.getExplosionVisualAlpha(partialTick);
         if (radius > 0.001F && alpha > 0.001F) {
            this.renderExplosion(entity, radius, alpha, partialTick, poseStack, consumer);
         }
      }

      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private void renderOrb(ShadowOrbEntity entity, float radius, float partialTick, PoseStack poseStack, VertexConsumer consumer) {
      float time = (float)entity.tickCount + partialTick;
      poseStack.pushPose();
      float corePulse = 1.0F + 0.035F * Mth.sin(time * 0.8F);
      drawSphere(poseStack, consumer, radius * 0.92F * corePulse, 0.02F, 0.02F, 0.02F, 0.95F, 10, 20);
      poseStack.popPose();
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 4.5F));
      poseStack.mulPose(Axis.XP.rotationDegrees(18.0F + time * 3.0F));
      drawSphere(poseStack, consumer, radius * 1.02F, 0.04F, 0.04F, 0.04F, 0.3F, 10, 20);
      poseStack.popPose();

      for (int i = 0; i < 5; i++) {
         float layerTime = time * (0.65F + (float)i * 0.13F) + (float)i * 9.0F;
         float pulse = 1.0F + 0.05F * Mth.sin(layerTime * 1.7F) + 0.025F * Mth.sin(layerTime * 3.3F + (float)i);
         float shellRadius = radius * (1.05F + (float)i * 0.085F) * pulse;
         float gray = 0.05F + (float)i * 0.012F;
         float alpha = Math.max(0.05F, 0.22F - (float)i * 0.03F);
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(layerTime * (6.0F + (float)i * 2.0F)));
         poseStack.mulPose(Axis.XP.rotationDegrees(layerTime * (3.5F + (float)i)));
         poseStack.mulPose(Axis.ZP.rotationDegrees(layerTime * (2.0F + (float)i * 1.4F)));
         drawSphere(poseStack, consumer, shellRadius, gray, gray, gray, alpha, 10, 20);
         poseStack.popPose();
      }
   }

   private void renderExplosion(ShadowOrbEntity entity, float radius, float alpha, float partialTick, PoseStack poseStack, VertexConsumer consumer) {
      float time = (float)entity.tickCount + partialTick;
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 7.0F));
      poseStack.mulPose(Axis.XP.rotationDegrees(time * 4.0F));
      drawSphere(poseStack, consumer, radius, 0.06F, 0.06F, 0.06F, 0.36F * alpha, 10, 20);
      poseStack.popPose();
      poseStack.pushPose();
      drawSphere(poseStack, consumer, radius * 0.78F, 0.03F, 0.03F, 0.03F, 0.24F * alpha, 10, 20);
      poseStack.popPose();

      for (int i = 0; i < 3; i++) {
         float pulse = 1.0F + 0.04F * Mth.sin(time * (1.4F + (float)i * 0.4F) + (float)i * 3.0F);
         float layerRadius = radius * (1.02F + (float)i * 0.1F) * pulse;
         float layerAlpha = Math.max(0.0F, (0.18F - (float)i * 0.04F) * alpha);
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(time * (10.0F + (float)i * 2.0F)));
         poseStack.mulPose(Axis.ZP.rotationDegrees(time * (5.0F + (float)i * 3.0F)));
         drawSphere(poseStack, consumer, layerRadius, 0.08F, 0.08F, 0.08F, layerAlpha, 10, 20);
         poseStack.popPose();
      }
   }

   private static void drawSphere(
      PoseStack poseStack, VertexConsumer consumer, float radius, float red, float green, float blue, float alpha, int latSteps, int lonSteps
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int lat = 0; lat < latSteps; lat++) {
         float v0 = (float)lat / (float)latSteps;
         float v1 = (float)(lat + 1) / (float)latSteps;
         float phi0 = (v0 - 0.5F) * (float) Math.PI;
         float phi1 = (v1 - 0.5F) * (float) Math.PI;
         float y0 = Mth.sin(phi0) * radius;
         float y1 = Mth.sin(phi1) * radius;
         float r0 = Mth.cos(phi0) * radius;
         float r1 = Mth.cos(phi1) * radius;

         for (int lon = 0; lon < lonSteps; lon++) {
            float u0 = (float)lon / (float)lonSteps;
            float u1 = (float)(lon + 1) / (float)lonSteps;
            float theta0 = u0 * (float) (Math.PI * 2);
            float theta1 = u1 * (float) (Math.PI * 2);
            float x00 = Mth.cos(theta0) * r0;
            float z00 = Mth.sin(theta0) * r0;
            float x01 = Mth.cos(theta1) * r0;
            float z01 = Mth.sin(theta1) * r0;
            float x10 = Mth.cos(theta0) * r1;
            float z10 = Mth.sin(theta0) * r1;
            float x11 = Mth.cos(theta1) * r1;
            float z11 = Mth.sin(theta1) * r1;
            addVertex(consumer, matrix, x00, y0, z00, red, green, blue, alpha);
            addVertex(consumer, matrix, x10, y1, z10, red, green, blue, alpha);
            addVertex(consumer, matrix, x11, y1, z11, red, green, blue, alpha);
            addVertex(consumer, matrix, x01, y0, z01, red, green, blue, alpha);
         }
      }
   }

   private static void addVertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, float red, float green, float blue, float alpha) {
      consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).endVertex();
   }

   public ResourceLocation getTextureLocation(ShadowOrbEntity entity) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
