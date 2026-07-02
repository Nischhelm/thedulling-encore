package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.client.render.ShadowOrbRenderType;
import net.mcreator.thedulling.entity.NullifierCollapseVfxEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;

public class NullifierCollapseVfxRenderer extends EntityRenderer<NullifierCollapseVfxEntity> {
   private static final int LAT_STEPS = 18;
   private static final int LON_STEPS = 36;

   public NullifierCollapseVfxRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(NullifierCollapseVfxEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      VertexConsumer consumer = buffer.getBuffer(ShadowOrbRenderType.shadowOrb());
      int state = entity.getVisualState();
      if (state != 0 && state != 1) {
         float radius = entity.getExplosionVisualRadius(partialTick);
         float alpha = entity.getExplosionVisualAlpha(partialTick);
         if (radius > 0.001F && alpha > 0.001F) {
            this.renderViolentBurst(entity, radius, alpha, partialTick, poseStack, consumer);
         }
      } else {
         float radius = entity.getCoreVisualRadius(partialTick);
         if (radius > 0.001F) {
            this.renderFormlessOrb(entity, radius, partialTick, poseStack, consumer);
         }
      }

      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private void renderFormlessOrb(NullifierCollapseVfxEntity entity, float radius, float partialTick, PoseStack poseStack, VertexConsumer consumer) {
      float time = (float)entity.tickCount + partialTick;
      poseStack.pushPose();
      float corePulse = 1.0F + 0.025F * Mth.sin(time * 1.4F);
      drawRippleSphere(poseStack, consumer, radius * 0.78F * corePulse, 0.005F, 0.005F, 0.006F, 0.92F, time, 0.045F, 0.75F, 0.0F);
      poseStack.popPose();

      for (int i = 0; i < 6; i++) {
         float layer = (float)i / 5.0F;
         float layerTime = time * (1.35F + (float)i * 0.21F) + (float)i * 17.0F;
         float shellRadius = radius * (0.96F + (float)i * 0.055F);
         float gray = 0.018F + (float)i * 0.009F;
         float alpha = 0.34F - (float)i * 0.035F;
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(layerTime * (9.0F + (float)i * 2.0F)));
         poseStack.mulPose(Axis.XP.rotationDegrees(layerTime * (5.0F + (float)i * 1.5F)));
         poseStack.mulPose(Axis.ZP.rotationDegrees(layerTime * (3.0F + (float)i * 1.2F)));
         drawRippleSphere(poseStack, consumer, shellRadius, gray, gray, gray, alpha, layerTime, 0.105F + layer * 0.035F, 1.65F + layer * 0.35F, (float)i * 4.9F);
         poseStack.popPose();
      }

      for (int i = 0; i < 3; i++) {
         float layerTime = time * (2.0F + (float)i * 0.4F) + (float)i * 11.0F;
         float pulse = 1.0F + 0.035F * Mth.sin(layerTime * 2.2F);
         poseStack.pushPose();
         poseStack.mulPose(Axis.YP.rotationDegrees(-layerTime * (14.0F + (float)i * 3.0F)));
         poseStack.mulPose(Axis.ZP.rotationDegrees(layerTime * (8.0F + (float)i * 2.0F)));
         drawRippleSphere(
            poseStack,
            consumer,
            radius * (1.12F + (float)i * 0.08F) * pulse,
            0.055F,
            0.055F,
            0.06F,
            0.12F - (float)i * 0.025F,
            layerTime,
            0.19F + (float)i * 0.04F,
            2.6F + (float)i * 0.3F,
            30.0F + (float)i * 9.0F
         );
         poseStack.popPose();
      }
   }

   private void renderViolentBurst(
      NullifierCollapseVfxEntity entity, float radius, float alpha, float partialTick, PoseStack poseStack, VertexConsumer consumer
   ) {
      float time = (float)entity.tickCount + partialTick;
      float burstAge = time - 30.0F - 3.0F;
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 21.0F));
      poseStack.mulPose(Axis.XP.rotationDegrees(time * 13.0F));
      drawRippleSphere(poseStack, consumer, radius, 0.04F, 0.04F, 0.045F, 0.34F * alpha, time * 2.2F, 0.16F, 2.4F, 0.0F);
      poseStack.popPose();
      poseStack.pushPose();
      drawRippleSphere(poseStack, consumer, radius * 0.68F, 0.01F, 0.01F, 0.012F, 0.42F * alpha, time * 1.7F, 0.1F, 1.8F, 20.0F);
      poseStack.popPose();

      for (int i = 0; i < 4; i++) {
         float layerTime = time * (2.4F + (float)i * 0.35F) + (float)i * 8.0F;
         float layerRadius = radius * (1.0F + (float)i * 0.13F + burstAge * 0.015F);
         float layerAlpha = (0.2F - (float)i * 0.035F) * alpha;
         if (!(layerAlpha <= 0.001F)) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(layerTime * (18.0F + (float)i * 4.0F)));
            poseStack.mulPose(Axis.XP.rotationDegrees(-layerTime * (9.0F + (float)i * 2.0F)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(layerTime * (7.0F + (float)i * 2.5F)));
            drawRippleSphere(
               poseStack,
               consumer,
               layerRadius,
               0.065F,
               0.065F,
               0.07F,
               layerAlpha,
               layerTime,
               0.24F + (float)i * 0.035F,
               3.2F + (float)i * 0.4F,
               60.0F + (float)i * 13.0F
            );
            poseStack.popPose();
         }
      }
   }

   private static void drawRippleSphere(
      PoseStack poseStack,
      VertexConsumer consumer,
      float radius,
      float red,
      float green,
      float blue,
      float alpha,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int lat = 0; lat < 18; lat++) {
         float v0 = (float)lat / 18.0F;
         float v1 = (float)(lat + 1) / 18.0F;

         for (int lon = 0; lon < 36; lon++) {
            float u0 = (float)lon / 36.0F;
            float u1 = (float)(lon + 1) / 36.0F;
            addRippleVertex(consumer, matrix, radius, u0, v0, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
            addRippleVertex(consumer, matrix, radius, u0, v1, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
            addRippleVertex(consumer, matrix, radius, u1, v1, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
            addRippleVertex(consumer, matrix, radius, u1, v0, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
         }
      }
   }

   private static void addRippleVertex(
      VertexConsumer consumer,
      Matrix4f matrix,
      float baseRadius,
      float u,
      float v,
      float red,
      float green,
      float blue,
      float alpha,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      float phi = (v - 0.5F) * (float) Math.PI;
      float theta = u * (float) (Math.PI * 2);
      float normalX = Mth.cos(theta) * Mth.cos(phi);
      float normalY = Mth.sin(phi);
      float normalZ = Mth.sin(theta) * Mth.cos(phi);
      float rippleA = Mth.sin(theta * 7.0F + phi * 5.0F - time * rippleSpeed + seed);
      float rippleB = Mth.sin(theta * 13.0F - phi * 9.0F + time * rippleSpeed * 1.45F + seed * 0.37F);
      float rippleC = Mth.sin((normalX + normalY - normalZ) * 11.0F + time * rippleSpeed * 2.1F + seed);
      float ripple = (rippleA * 0.5F + rippleB * 0.32F + rippleC * 0.18F) * rippleStrength;
      float radius = baseRadius * (1.0F + ripple);
      float x = normalX * radius;
      float y = normalY * radius;
      float z = normalZ * radius;
      consumer.vertex(matrix, x, y, z).color(red, green, blue, alpha).endVertex();
   }

   public boolean shouldRender(NullifierCollapseVfxEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      return super.shouldRender(entity, frustum, camX, camY, camZ) || frustum.isVisible(entity.getBoundingBox().inflate(6.0));
   }

   public ResourceLocation getTextureLocation(NullifierCollapseVfxEntity entity) {
      return InventoryMenu.BLOCK_ATLAS;
   }
}
