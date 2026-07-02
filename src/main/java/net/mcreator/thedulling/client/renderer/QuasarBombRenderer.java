package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.QuasarBombEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

public class QuasarBombRenderer extends EntityRenderer<QuasarBombEntity> {
   private static final int LAT_SEGMENTS = 10;
   private static final int LON_SEGMENTS = 16;
   private static final float[][] UNIT_X = new float[11][17];
   private static final float[][] UNIT_Y = new float[11][17];
   private static final float[][] UNIT_Z = new float[11][17];

   public QuasarBombRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(QuasarBombEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float outerRadius = entity.getVisualOuterRadius(partialTick);
      float alphaScale = entity.getVisualAlphaScale(partialTick);
      if (!(outerRadius <= 0.01F) && !(alphaScale <= 0.001F)) {
         poseStack.pushPose();
         float age = (float)entity.tickCount + partialTick;
         poseStack.mulPose(Axis.YP.rotationDegrees(age * 3.5F));
         poseStack.mulPose(Axis.XP.rotationDegrees(age * 2.1F));
         poseStack.mulPose(Axis.ZP.rotationDegrees(age * 1.7F));
         Matrix4f mat = poseStack.last().pose();
         VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
         renderSphereShell(mat, vc, outerRadius * 1.0F, 220, 235, 255, scaledAlpha(28, alphaScale));
         renderSphereShell(mat, vc, outerRadius * 0.78F, 255, 255, 255, scaledAlpha(54, alphaScale));
         renderSphereShell(mat, vc, outerRadius * 0.56F, 255, 255, 255, scaledAlpha(96, alphaScale));
         renderSphereShell(mat, vc, outerRadius * 0.34F, 255, 255, 255, scaledAlpha(160, alphaScale));
         poseStack.popPose();
         super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
      }
   }

   private static int scaledAlpha(int alpha, float scale) {
      return Mth.clamp((int)((float)alpha * scale), 0, 255);
   }

   private static void renderSphereShell(Matrix4f mat, VertexConsumer vc, float radius, int r, int g, int b, int alpha) {
      for (int lat = 0; lat < 10; lat++) {
         for (int lon = 0; lon < 16; lon++) {
            float x1 = UNIT_X[lat][lon] * radius;
            float y1 = UNIT_Y[lat][lon] * radius;
            float z1 = UNIT_Z[lat][lon] * radius;
            float x2 = UNIT_X[lat + 1][lon] * radius;
            float y2 = UNIT_Y[lat + 1][lon] * radius;
            float z2 = UNIT_Z[lat + 1][lon] * radius;
            float x3 = UNIT_X[lat + 1][lon + 1] * radius;
            float y3 = UNIT_Y[lat + 1][lon + 1] * radius;
            float z3 = UNIT_Z[lat + 1][lon + 1] * radius;
            float x4 = UNIT_X[lat][lon + 1] * radius;
            float y4 = UNIT_Y[lat][lon + 1] * radius;
            float z4 = UNIT_Z[lat][lon + 1] * radius;
            addDoubleSidedQuad(vc, mat, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, alpha);
         }
      }
   }

   private static void addDoubleSidedQuad(
      VertexConsumer vc,
      Matrix4f mat,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int r,
      int g,
      int b,
      int alpha
   ) {
      vc.vertex(mat, x1, y1, z1).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, alpha).endVertex();
      vc.vertex(mat, x1, y1, z1).color(r, g, b, alpha).endVertex();
   }

   public boolean shouldRender(QuasarBombEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      AABB box = entity.getBoundingBox().inflate(16.25);
      return frustum.isVisible(box);
   }

   public ResourceLocation getTextureLocation(QuasarBombEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   static {
      for (int lat = 0; lat <= 10; lat++) {
         float phi = (float) Math.PI * (float)lat / 10.0F;
         float sinPhi = Mth.sin(phi);
         float cosPhi = Mth.cos(phi);

         for (int lon = 0; lon <= 16; lon++) {
            float theta = (float) (Math.PI * 2) * (float)lon / 16.0F;
            UNIT_X[lat][lon] = Mth.cos(theta) * sinPhi;
            UNIT_Y[lat][lon] = cosPhi;
            UNIT_Z[lat][lon] = Mth.sin(theta) * sinPhi;
         }
      }
   }
}
