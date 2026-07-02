package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.NebulaChargeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class NebulaChargeRenderer extends EntityRenderer<NebulaChargeEntity> {
   public NebulaChargeRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public boolean shouldRender(NebulaChargeEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      double scale = Math.max(1.0, (double)entity.getNebulaSize());
      AABB box = entity.getBoundingBox().inflate(2.5 * scale);
      return frustum.isVisible(box);
   }

   public void render(NebulaChargeEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float age = (float)entity.tickCount + partialTick;
      float intro = Mth.clamp(age / 5.0F, 0.0F, 1.0F);
      float introScale = easeOutCubic(intro);
      float size = entity.getNebulaSize();
      float s = introScale * size;
      float spin = age * 11.0F;
      int r = entity.getOuterRed();
      int g = entity.getOuterGreen();
      int b = entity.getOuterBlue();
      int darkR = scaleColor(r, 0.48F);
      int darkG = scaleColor(g, 0.48F);
      int darkB = scaleColor(b, 0.48F);
      VertexConsumer vc = buffer.getBuffer(NebulaChargeRenderer.NebulaRenderType.nebula());
      poseStack.pushPose();
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, 0.16F * s, 10, 16, 255, 255, 255, 235);
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, 0.25F * s, 10, 16, 255, 255, 255, 170);
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, 0.36F * s, 12, 20, r, g, b, 115);
      NebulaChargeRenderer.NebulaGeometry.renderSphere(poseStack, vc, 0.47F * s, 12, 20, darkR, darkG, darkB, 70);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(spin * 1.85F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(28.0F));
      NebulaChargeRenderer.NebulaGeometry.renderTorus(poseStack, vc, 0.62F * s, 0.045F * s, 26, 12, 255, 255, 255, 145);
      NebulaChargeRenderer.NebulaGeometry.renderTorus(poseStack, vc, 0.68F * s, 0.032F * s, 26, 12, r, g, b, 95);
      poseStack.popPose();
      poseStack.pushPose();
      poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
      poseStack.mulPose(Axis.YP.rotationDegrees(-spin * 1.55F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(-24.0F));
      NebulaChargeRenderer.NebulaGeometry.renderTorus(poseStack, vc, 0.58F * s, 0.043F * s, 26, 12, 255, 255, 255, 140);
      NebulaChargeRenderer.NebulaGeometry.renderTorus(poseStack, vc, 0.64F * s, 0.03F * s, 26, 12, darkR, darkG, darkB, 90);
      poseStack.popPose();
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   public ResourceLocation getTextureLocation(NebulaChargeEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   public static float easeOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static int scaleColor(int value, float scale) {
      return Math.max(0, Math.min(255, (int)((float)value * scale)));
   }

   public static class NebulaGeometry {
      public static void renderSphere(PoseStack poseStack, VertexConsumer vc, float radius, int stacks, int slices, int r, int g, int b, int a) {
         Matrix4f mat = poseStack.last().pose();

         for (int i = 0; i < stacks; i++) {
            float v0 = (float)i / (float)stacks;
            float v1 = (float)(i + 1) / (float)stacks;
            float phi0 = (v0 - 0.5F) * (float) Math.PI;
            float phi1 = (v1 - 0.5F) * (float) Math.PI;
            float y0 = Mth.sin(phi0) * radius;
            float y1 = Mth.sin(phi1) * radius;
            float r0 = Mth.cos(phi0) * radius;
            float r1 = Mth.cos(phi1) * radius;

            for (int j = 0; j < slices; j++) {
               float u0 = (float)j / (float)slices;
               float u1 = (float)(j + 1) / (float)slices;
               float th0 = u0 * (float) (Math.PI * 2);
               float th1 = u1 * (float) (Math.PI * 2);
               Vector3f p00 = new Vector3f(Mth.cos(th0) * r0, y0, Mth.sin(th0) * r0);
               Vector3f p10 = new Vector3f(Mth.cos(th1) * r0, y0, Mth.sin(th1) * r0);
               Vector3f p11 = new Vector3f(Mth.cos(th1) * r1, y1, Mth.sin(th1) * r1);
               Vector3f p01 = new Vector3f(Mth.cos(th0) * r1, y1, Mth.sin(th0) * r1);
               addQuad(mat, vc, p00, p10, p11, p01, r, g, b, a);
            }
         }
      }

      public static void renderTorus(
         PoseStack poseStack, VertexConsumer vc, float majorRadius, float minorRadius, int majorSegments, int minorSegments, int r, int g, int b, int a
      ) {
         Matrix4f mat = poseStack.last().pose();

         for (int i = 0; i < majorSegments; i++) {
            float u0 = (float)i / (float)majorSegments * (float) (Math.PI * 2);
            float u1 = (float)(i + 1) / (float)majorSegments * (float) (Math.PI * 2);

            for (int j = 0; j < minorSegments; j++) {
               float v0 = (float)j / (float)minorSegments * (float) (Math.PI * 2);
               float v1 = (float)(j + 1) / (float)minorSegments * (float) (Math.PI * 2);
               Vector3f p00 = torusPoint(majorRadius, minorRadius, u0, v0);
               Vector3f p10 = torusPoint(majorRadius, minorRadius, u1, v0);
               Vector3f p11 = torusPoint(majorRadius, minorRadius, u1, v1);
               Vector3f p01 = torusPoint(majorRadius, minorRadius, u0, v1);
               addQuad(mat, vc, p00, p10, p11, p01, r, g, b, a);
            }
         }
      }

      private static Vector3f torusPoint(float majorRadius, float minorRadius, float u, float v) {
         float cosU = Mth.cos(u);
         float sinU = Mth.sin(u);
         float cosV = Mth.cos(v);
         float sinV = Mth.sin(v);
         float ring = majorRadius + minorRadius * cosV;
         float x = ring * cosU;
         float y = minorRadius * sinV;
         float z = ring * sinU;
         return new Vector3f(x, y, z);
      }

      private static void addQuad(Matrix4f mat, VertexConsumer vc, Vector3f p00, Vector3f p10, Vector3f p11, Vector3f p01, int r, int g, int b, int a) {
         addTri(mat, vc, p00, p10, p11, r, g, b, a);
         addTri(mat, vc, p00, p11, p01, r, g, b, a);
      }

      private static void addTri(Matrix4f mat, VertexConsumer vc, Vector3f p0, Vector3f p1, Vector3f p2, int r, int g, int b, int a) {
         vc.vertex(mat, p0.x, p0.y, p0.z).color(r, g, b, a).endVertex();
         vc.vertex(mat, p1.x, p1.y, p1.z).color(r, g, b, a).endVertex();
         vc.vertex(mat, p2.x, p2.y, p2.z).color(r, g, b, a).endVertex();
      }
   }

   public static final class NebulaRenderType extends RenderType {
      private static final RenderType NEBULA = RenderType.create(
         "thedulling_nebula_fx",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.TRIANGLES,
         262144,
         false,
         true,
         CompositeState.builder()
            .setShaderState(POSITION_COLOR_SHADER)
            .setTextureState(NO_TEXTURE)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setLightmapState(NO_LIGHTMAP)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)
      );

      private NebulaRenderType(
         String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }

      public static RenderType nebula() {
         return NEBULA;
      }
   }
}
