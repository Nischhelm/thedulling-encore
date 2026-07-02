package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.AdapticonFusionRenderType;
import net.mcreator.thedulling.entity.CycloneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class CycloneRenderer extends EntityRenderer<CycloneEntity> {
   private static final ResourceLocation DUMMY_TEXTURE = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png");

   public CycloneRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public boolean shouldRender(CycloneEntity entity, Frustum frustum, double x, double y, double z) {
      return frustum.isVisible(entity.getBoundingBox().inflate(4.0));
   }

   public void render(CycloneEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float visualScale = entity.getVisualScale(partialTicks);
      if (!(visualScale <= 0.001F)) {
         float height = entity.getMaxHeight() * visualScale;
         float topRadius = entity.getMaxRadius() * visualScale;
         float bottomRadius = topRadius * 0.12F;
         poseStack.pushPose();
         Matrix4f pose = poseStack.last().pose();
         Matrix3f normal = poseStack.last().normal();
         VertexConsumer vc = buffer.getBuffer(AdapticonFusionRenderType.fusionReaction());
         float time = (float)entity.tickCount + partialTicks;
         renderShell(
            vc, pose, normal, time, height, bottomRadius * 0.55F, topRadius * 0.18F, 1.0F, 1.0F, 1.0F, 0.24F, 0.1F, 0.04F, 0.14F, 0.05F, 12, 20, 0.45F, 0.55F
         );
         renderShell(
            vc, pose, normal, time, height, bottomRadius * 0.95F, topRadius * 0.34F, 0.78F, 0.9F, 1.0F, 0.18F, 0.18F, 0.08F, 0.22F, 0.1F, 14, 22, 0.7F, 0.75F
         );
         renderShell(
            vc,
            pose,
            normal,
            time,
            height,
            bottomRadius * 1.35F,
            topRadius * 0.54F,
            0.44F,
            0.72F,
            1.0F,
            0.16F,
            0.32F,
            0.15F,
            0.34F,
            0.16F,
            16,
            24,
            0.95F,
            0.95F
         );
         renderShell(
            vc, pose, normal, time, height, bottomRadius * 1.85F, topRadius * 0.76F, 0.2F, 0.55F, 1.0F, 0.14F, 0.46F, 0.22F, 0.5F, 0.22F, 18, 26, 1.2F, 1.15F
         );
         renderShell(
            vc, pose, normal, time, height, bottomRadius * 2.35F, topRadius * 0.98F, 0.12F, 0.42F, 1.0F, 0.12F, 0.72F, 0.34F, 0.76F, 0.3F, 20, 28, 1.55F, 1.4F
         );
         poseStack.popPose();
         super.render(entity, entityYaw, partialTicks, poseStack, buffer, 15728880);
      }
   }

   private static void renderShell(
      VertexConsumer vc,
      Matrix4f pose,
      Matrix3f normal,
      float time,
      float height,
      float bottomRadius,
      float topRadius,
      float r,
      float g,
      float b,
      float a,
      float bendAmt,
      float meanderAmt,
      float rippleAmt,
      float outerWaveAmt,
      int strips,
      int ySteps,
      float twistSpeed,
      float chaosSpeed
   ) {
      for (int strip = 0; strip < strips; strip++) {
         float a0 = (float)strip / (float)strips * (float) (Math.PI * 2);
         float a1 = (float)(strip + 1) / (float)strips * (float) (Math.PI * 2);

         for (int y = 0; y < ySteps; y++) {
            float t0 = (float)y / (float)ySteps;
            float t1 = (float)(y + 1) / (float)ySteps;
            CycloneRenderer.Vec3fEx p00 = computePoint(
               time, a0, t0, height, bottomRadius, topRadius, bendAmt, meanderAmt, rippleAmt, outerWaveAmt, twistSpeed, chaosSpeed
            );
            CycloneRenderer.Vec3fEx p10 = computePoint(
               time, a1, t0, height, bottomRadius, topRadius, bendAmt, meanderAmt, rippleAmt, outerWaveAmt, twistSpeed, chaosSpeed
            );
            CycloneRenderer.Vec3fEx p11 = computePoint(
               time, a1, t1, height, bottomRadius, topRadius, bendAmt, meanderAmt, rippleAmt, outerWaveAmt, twistSpeed, chaosSpeed
            );
            CycloneRenderer.Vec3fEx p01 = computePoint(
               time, a0, t1, height, bottomRadius, topRadius, bendAmt, meanderAmt, rippleAmt, outerWaveAmt, twistSpeed, chaosSpeed
            );
            putQuad(vc, pose, normal, p00, p10, p11, p01, r, g, b, a);
         }
      }
   }

   private static CycloneRenderer.Vec3fEx computePoint(
      float time,
      float baseAngle,
      float yN,
      float height,
      float bottomRadius,
      float topRadius,
      float bendAmt,
      float meanderAmt,
      float rippleAmt,
      float outerWaveAmt,
      float twistSpeed,
      float chaosSpeed
   ) {
      float smoothY = yN * yN * (3.0F - 2.0F * yN);
      float radius = Mth.lerp(smoothY, bottomRadius, topRadius);
      float twist = time * 0.16F * twistSpeed + yN * 7.5F;
      float meander = (float)Math.sin((double)(time * 0.22F * chaosSpeed + yN * 8.0F + baseAngle * 1.7F)) * meanderAmt;
      float angle = baseAngle + twist + meander;
      float bigBendX = (float)Math.sin((double)(time * 0.05F * chaosSpeed + yN * 4.5F + baseAngle * 0.7F)) * bendAmt * (0.2F + yN);
      float bigBendZ = (float)Math.cos((double)(time * 0.047F * chaosSpeed + yN * 4.0F + baseAngle * 0.9F)) * bendAmt * (0.2F + yN);
      float radialRipple = (float)Math.sin((double)(yN * 24.0F - time * 0.9F + baseAngle * 3.5F)) * rippleAmt
         + (float)Math.sin((double)(yN * 41.0F + time * 0.55F + baseAngle * 2.2F)) * rippleAmt * 0.5F
         + (float)Math.sin((double)(yN * 71.0F - time * 1.25F + baseAngle * 5.3F)) * outerWaveAmt * 0.35F;
      float currentRadius = Math.max(0.02F, radius + radialRipple);
      float x = Mth.cos(angle) * currentRadius + bigBendX;
      float z = Mth.sin(angle) * currentRadius + bigBendZ;
      float y = yN * height;
      return new CycloneRenderer.Vec3fEx(x, y, z);
   }

   private static void putQuad(
      VertexConsumer vc,
      Matrix4f pose,
      Matrix3f normal,
      CycloneRenderer.Vec3fEx p00,
      CycloneRenderer.Vec3fEx p10,
      CycloneRenderer.Vec3fEx p11,
      CycloneRenderer.Vec3fEx p01,
      float r,
      float g,
      float b,
      float a
   ) {
      vc.vertex(pose, p00.x, p00.y, p00.z).color(r, g, b, a).uv(0.0F, 0.0F).overlayCoords(0).uv2(15728880).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
      vc.vertex(pose, p10.x, p10.y, p10.z).color(r, g, b, a).uv(1.0F, 0.0F).overlayCoords(0).uv2(15728880).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
      vc.vertex(pose, p11.x, p11.y, p11.z).color(r, g, b, a).uv(1.0F, 1.0F).overlayCoords(0).uv2(15728880).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
      vc.vertex(pose, p01.x, p01.y, p01.z).color(r, g, b, a).uv(0.0F, 1.0F).overlayCoords(0).uv2(15728880).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
   }

   public ResourceLocation getTextureLocation(CycloneEntity entity) {
      return DUMMY_TEXTURE;
   }

   private static final class Vec3fEx {
      final float x;
      final float y;
      final float z;

      Vec3fEx(float x, float y, float z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }
}
