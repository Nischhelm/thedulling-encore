package net.mcreator.thedulling.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.RadiationFieldEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

public class RadiationFieldRenderer extends EntityRenderer<RadiationFieldEntity> {
   public RadiationFieldRenderer(Context context) {
      super(context);
   }

   public void render(RadiationFieldEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float alphaScale = entity.getVisualAlpha(partialTick);
      if (alphaScale <= 0.001F) {
         super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
      } else {
         float outerRadius = entity.getOuterVisualRadius(partialTick);
         float innerRadius = entity.getInnerVisualRadius(partialTick);
         VertexConsumer consumer = buffer.getBuffer(RadiationFieldRenderType.radiationField());
         float time = (float)entity.tickCount + partialTick;
         float red = 0.48F;
         float green = 1.0F;
         float blue = 0.18F;
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.6F));
         poseStack.mulPose(Axis.XP.rotationDegrees(time * 1.2F));
         poseStack.mulPose(Axis.ZP.rotationDegrees(time * 0.8F));
         drawRippleSphere(poseStack, consumer, outerRadius, 0.14F, time, 0.0F, red, green, blue, 0.22F * alphaScale, 14, 28);
         poseStack.popPose();
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(-time * 3.1F));
         poseStack.mulPose(Axis.XP.rotationDegrees(23.0F + time * 1.8F));
         poseStack.mulPose(Axis.ZP.rotationDegrees(-11.0F - time * 1.1F));
         drawRippleSphere(poseStack, consumer, innerRadius, 0.11F, time, 2.7F, red, green, blue, 0.16F * alphaScale, 14, 28);
         poseStack.popPose();
         super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
      }
   }

   private static void drawRippleSphere(
      PoseStack poseStack,
      VertexConsumer consumer,
      float baseRadius,
      float rippleAmplitude,
      float time,
      float seed,
      float red,
      float green,
      float blue,
      float alpha,
      int latSteps,
      int lonSteps
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int lat = 0; lat < latSteps; lat++) {
         float v0 = (float)lat / (float)latSteps;
         float v1 = (float)(lat + 1) / (float)latSteps;
         float phi0 = (v0 - 0.5F) * (float) Math.PI;
         float phi1 = (v1 - 0.5F) * (float) Math.PI;

         for (int lon = 0; lon < lonSteps; lon++) {
            float u0 = (float)lon / (float)lonSteps;
            float u1 = (float)(lon + 1) / (float)lonSteps;
            float theta0 = u0 * (float) (Math.PI * 2);
            float theta1 = u1 * (float) (Math.PI * 2);
            float r00 = baseRadius + ripple(theta0, phi0, time, seed) * rippleAmplitude;
            float r01 = baseRadius + ripple(theta1, phi0, time, seed) * rippleAmplitude;
            float r10 = baseRadius + ripple(theta0, phi1, time, seed) * rippleAmplitude;
            float r11 = baseRadius + ripple(theta1, phi1, time, seed) * rippleAmplitude;
            float x00 = Mth.cos(theta0) * Mth.cos(phi0) * r00;
            float y00 = Mth.sin(phi0) * r00;
            float z00 = Mth.sin(theta0) * Mth.cos(phi0) * r00;
            float x01 = Mth.cos(theta1) * Mth.cos(phi0) * r01;
            float y01 = Mth.sin(phi0) * r01;
            float z01 = Mth.sin(theta1) * Mth.cos(phi0) * r01;
            float x10 = Mth.cos(theta0) * Mth.cos(phi1) * r10;
            float y10 = Mth.sin(phi1) * r10;
            float z10 = Mth.sin(theta0) * Mth.cos(phi1) * r10;
            float x11 = Mth.cos(theta1) * Mth.cos(phi1) * r11;
            float y11 = Mth.sin(phi1) * r11;
            float z11 = Mth.sin(theta1) * Mth.cos(phi1) * r11;
            addVertex(consumer, matrix, x00, y00, z00, red, green, blue, alpha);
            addVertex(consumer, matrix, x10, y10, z10, red, green, blue, alpha);
            addVertex(consumer, matrix, x11, y11, z11, red, green, blue, alpha);
            addVertex(consumer, matrix, x01, y01, z01, red, green, blue, alpha);
         }
      }
   }

   private static float ripple(float theta, float phi, float time, float seed) {
      float wave1 = Mth.sin(theta * 5.0F + time * 0.95F + seed);
      float wave2 = Mth.sin(phi * 7.0F - time * 1.2F + seed * 1.7F);
      float wave3 = Mth.sin((theta + phi) * 9.0F + time * 0.72F + seed * 2.9F);
      float wave4 = Mth.sin((theta * 2.0F - phi * 3.0F) * 2.6F - time * 1.55F + seed * 0.8F);
      return (wave1 + wave2 * 0.75F + wave3 * 0.55F + wave4 * 0.45F) / 2.75F;
   }

   private static void addVertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, float red, float green, float blue, float alpha) {
      consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).endVertex();
   }

   public ResourceLocation getTextureLocation(RadiationFieldEntity entity) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
