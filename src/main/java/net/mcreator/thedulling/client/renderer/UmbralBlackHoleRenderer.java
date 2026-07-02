package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.entity.UmbralBlackHoleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

public class UmbralBlackHoleRenderer extends EntityRenderer<UmbralBlackHoleEntity> {
   private static final float BASE_VISUAL_RADIUS = 5.0F;
   private static final int LAT_SEGMENTS = 10;
   private static final int LON_SEGMENTS = 16;
   private static final float[][] UNIT_X = new float[11][17];
   private static final float[][] UNIT_Y = new float[11][17];
   private static final float[][] UNIT_Z = new float[11][17];

   public UmbralBlackHoleRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(UmbralBlackHoleEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float scale = entity.getVisualScale(partialTicks);
      float outerRadius = 5.0F * scale;
      if (!(outerRadius <= 0.01F)) {
         poseStack.pushPose();
         float age = (float)entity.tickCount + partialTicks;
         poseStack.mulPose(Axis.YP.rotationDegrees(age * 0.9F));
         poseStack.mulPose(Axis.XP.rotationDegrees(age * 0.55F));
         poseStack.mulPose(Axis.ZP.rotationDegrees(age * 0.35F));
         Matrix4f mat = poseStack.last().pose();
         VertexConsumer vc = buffer.getBuffer(UmbralBlackHoleRenderType.sphere());
         renderSphereShell(mat, vc, packedLight, outerRadius * 1.0F, 0, 0, 0, 36);
         renderSphereShell(mat, vc, packedLight, outerRadius * 0.8F, 0, 0, 0, 68);
         renderSphereShell(mat, vc, packedLight, outerRadius * 0.58F, 0, 0, 0, 120);
         renderSphereShell(mat, vc, packedLight, outerRadius * 0.36F, 0, 0, 0, 190);
         poseStack.popPose();
         super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
      }
   }

   private static void renderSphereShell(Matrix4f mat, VertexConsumer vc, int packedLight, float radius, int r, int g, int b, int alpha) {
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
            addDoubleSidedQuad(vc, mat, packedLight, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, alpha);
         }
      }
   }

   private static void addDoubleSidedQuad(
      VertexConsumer vc,
      Matrix4f mat,
      int packedLight,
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
      vc.vertex(mat, x1, y1, z1).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, alpha).uv2(packedLight).endVertex();
      vc.vertex(mat, x1, y1, z1).color(r, g, b, alpha).uv2(packedLight).endVertex();
   }

   public boolean shouldRender(UmbralBlackHoleEntity entity, Frustum frustum, double camX, double camY, double camZ) {
      AABB box = entity.getBoundingBox().inflate(7.0);
      return frustum.isVisible(box);
   }

   public ResourceLocation getTextureLocation(UmbralBlackHoleEntity entity) {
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
