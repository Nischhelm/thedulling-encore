package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedulling.entity.EssenceRuneEntity;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class EssenceRuneRenderer extends EntityRenderer<EssenceRuneEntity> {
   private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/essence_rune.png");
   private static final double TWO_PI = Math.PI * 2;
   private static final int RED = 190;
   private static final int GREEN = 210;
   private static final int BLUE = 225;
   private static final RenderType VORTEX_RENDER_TYPE = RenderType.create(
      "thedulling_essence_rune_vortex",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      512,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$positionColorShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$translucentTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorDepthWrite())
         .createCompositeState(false)
   );

   public EssenceRuneRenderer(Context context) {
      super(context);
   }

   public void render(EssenceRuneEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      float age = (float)entity.tickCount + partialTick;
      float bob = Mth.sin(age * 0.08F) * 0.06F;
      poseStack.pushPose();
      poseStack.translate(0.0, 0.72 + (double)bob, 0.0);
      drawVortex(entity, age, poseStack, bufferSource);
      this.drawRuneBillboard(poseStack, bufferSource, packedLight, age);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
   }

   private void drawRuneBillboard(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, float age) {
      poseStack.pushPose();
      poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
      float pulse = 0.94F + 0.06F * Mth.sin(age * 0.12F);
      poseStack.scale(pulse, pulse, pulse);
      Matrix4f matrix = poseStack.last().pose();
      Matrix3f normal = poseStack.last().normal();
      VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(TEXTURE));
      float halfSize = 0.5F;
      int alpha = 235;
      addTexturedVertex(consumer, matrix, normal, -halfSize, -halfSize, 0.0F, 0.0F, 1.0F, packedLight, alpha);
      addTexturedVertex(consumer, matrix, normal, halfSize, -halfSize, 0.0F, 1.0F, 1.0F, packedLight, alpha);
      addTexturedVertex(consumer, matrix, normal, halfSize, halfSize, 0.0F, 1.0F, 0.0F, packedLight, alpha);
      addTexturedVertex(consumer, matrix, normal, -halfSize, halfSize, 0.0F, 0.0F, 0.0F, packedLight, alpha);
      poseStack.popPose();
   }

   private static void addTexturedVertex(
      VertexConsumer consumer, Matrix4f matrix, Matrix3f normal, float x, float y, float z, float u, float v, int packedLight, int alpha
   ) {
      consumer.vertex(matrix, x, y, z)
         .color(255, 255, 255, alpha)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(packedLight)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }

   private static void drawVortex(EssenceRuneEntity entity, float age, PoseStack poseStack, MultiBufferSource bufferSource) {
      VertexConsumer consumer = bufferSource.getBuffer(VORTEX_RENDER_TYPE);
      Matrix4f matrix = poseStack.last().pose();
      int ribbonCount = 12;

      for (int i = 0; i < ribbonCount; i++) {
         double seed = (double)i / (double)ribbonCount;
         double angleOffset = seed * (Math.PI * 2);
         double radius = 1.35 + 0.26 * Math.sin(seed * 17.0);
         double heightOffset = Math.sin(seed * 31.0) * 0.16;
         drawOneVortexRibbon(consumer, matrix, age, angleOffset, radius, heightOffset, seed);
      }
   }

   private static void drawOneVortexRibbon(
      VertexConsumer consumer, Matrix4f matrix, float age, double angleOffset, double outerRadius, double heightOffset, double seed
   ) {
      int segments = 14;
      EssenceRuneRenderer.Vec3Local[] left = new EssenceRuneRenderer.Vec3Local[segments + 1];
      EssenceRuneRenderer.Vec3Local[] right = new EssenceRuneRenderer.Vec3Local[segments + 1];
      int[] alpha = new int[segments + 1];
      double flow = ((double)age * 0.035 + seed) % 1.0;

      for (int i = 0; i <= segments; i++) {
         double t = (double)i / (double)segments;
         EssenceRuneRenderer.Vec3Local center = sampleVortexPath(t, age, angleOffset, outerRadius, heightOffset);
         EssenceRuneRenderer.Vec3Local before = sampleVortexPath(Math.max(0.0, t - 0.025), age, angleOffset, outerRadius, heightOffset);
         EssenceRuneRenderer.Vec3Local after = sampleVortexPath(Math.min(1.0, t + 0.025), age, angleOffset, outerRadius, heightOffset);
         EssenceRuneRenderer.Vec3Local tangent = after.subtract(before).normalize();
         EssenceRuneRenderer.Vec3Local side = new EssenceRuneRenderer.Vec3Local(-tangent.z, 0.0, tangent.x).normalize();
         if (side.lengthSqr() < 1.0E-5) {
            side = new EssenceRuneRenderer.Vec3Local(1.0, 0.0, 0.0);
         }

         double ribbonTip = Math.sin(t * Math.PI);
         double width = 0.035 * ribbonTip;
         EssenceRuneRenderer.Vec3Local offset = side.scale(width * 0.5);
         left[i] = center.add(offset);
         right[i] = center.subtract(offset);
         double pulseDistance = Math.abs(t - flow);
         double pulse = Mth.clamp(1.0 - pulseDistance / 0.22, 0.0, 1.0);
         double centerFade = Mth.clamp(1.0 - t * 0.18, 0.0, 1.0);
         alpha[i] = Mth.clamp((int)Math.round(88.0 * pulse * ribbonTip * centerFade), 0, 255);
      }

      for (int i = 0; i < segments; i++) {
         if (alpha[i] > 0 || alpha[i + 1] > 0) {
            addRibbonVertex(consumer, matrix, left[i], alpha[i]);
            addRibbonVertex(consumer, matrix, left[i + 1], alpha[i + 1]);
            addRibbonVertex(consumer, matrix, right[i + 1], alpha[i + 1]);
            addRibbonVertex(consumer, matrix, right[i], alpha[i]);
         }
      }
   }

   private static EssenceRuneRenderer.Vec3Local sampleVortexPath(double t, float age, double angleOffset, double outerRadius, double heightOffset) {
      t = Mth.clamp(t, 0.0, 1.0);
      double inward = 1.0 - t;
      double radius = outerRadius * inward;
      double spin = (double)age * 0.045;
      double angle = angleOffset + spin + t * Math.PI * 1.55;
      double x = Math.cos(angle) * radius;
      double z = Math.sin(angle) * radius;
      double y = heightOffset * inward + Math.sin((double)age * 0.08 + angleOffset + t * Math.PI * 2.0) * 0.08 * inward;
      return new EssenceRuneRenderer.Vec3Local(x, y, z);
   }

   private static void addRibbonVertex(VertexConsumer consumer, Matrix4f matrix, EssenceRuneRenderer.Vec3Local pos, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(190, 210, 225, alpha).endVertex();
   }

   public ResourceLocation getTextureLocation(EssenceRuneEntity entity) {
      return TEXTURE;
   }

   private static final class Vec3Local {
      private final double x;
      private final double y;
      private final double z;

      private Vec3Local(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }

      private EssenceRuneRenderer.Vec3Local add(EssenceRuneRenderer.Vec3Local other) {
         return new EssenceRuneRenderer.Vec3Local(this.x + other.x, this.y + other.y, this.z + other.z);
      }

      private EssenceRuneRenderer.Vec3Local subtract(EssenceRuneRenderer.Vec3Local other) {
         return new EssenceRuneRenderer.Vec3Local(this.x - other.x, this.y - other.y, this.z - other.z);
      }

      private EssenceRuneRenderer.Vec3Local scale(double scale) {
         return new EssenceRuneRenderer.Vec3Local(this.x * scale, this.y * scale, this.z * scale);
      }

      private double lengthSqr() {
         return this.x * this.x + this.y * this.y + this.z * this.z;
      }

      private EssenceRuneRenderer.Vec3Local normalize() {
         double length = Math.sqrt(this.lengthSqr());
         return length < 1.0E-5
            ? new EssenceRuneRenderer.Vec3Local(0.0, 0.0, 0.0)
            : new EssenceRuneRenderer.Vec3Local(this.x / length, this.y / length, this.z / length);
      }
   }
}
