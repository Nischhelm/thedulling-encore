package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.client.render.HypernovaRenderTypes;
import net.mcreator.thedulling.entity.HypernovaExplosionEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public class HypernovaExplosionRenderer extends EntityRenderer<HypernovaExplosionEntity> {
   private static final RenderType RT = HypernovaRenderTypes.HYPERNOVA;
   private static final int LAT_SEGMENTS = 18;
   private static final int LON_SEGMENTS = 36;
   private static final float[][] UNIT_X = new float[19][37];
   private static final float[][] UNIT_Y = new float[19][37];
   private static final float[][] UNIT_Z = new float[19][37];
   private static final float[][] COLORS = new float[][]{
      {1.0F, 1.0F, 1.0F, 0.9F},
      {0.6F, 0.15F, 1.0F, 0.36F},
      {0.35F, 0.1F, 0.95F, 0.33F},
      {0.15F, 0.45F, 1.0F, 0.3F},
      {0.15F, 0.95F, 0.35F, 0.27F},
      {1.0F, 0.95F, 0.2F, 0.24F},
      {1.0F, 0.55F, 0.1F, 0.21F},
      {1.0F, 0.12F, 0.12F, 0.18F}
   };
   private static final float[] SHELL_FRACTIONS = new float[]{0.12F, 0.2F, 0.3F, 0.43F, 0.58F, 0.74F, 0.88F, 1.0F};

   public HypernovaExplosionRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(HypernovaExplosionEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      VertexConsumer vc = buffer.getBuffer(RT);
      float radius = entity.getVisualRadius(partialTick);
      float fade = entity.getVisualAlpha(partialTick);
      float time = (float)entity.tickCount + partialTick;
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.6F));
      poseStack.mulPose(Axis.XP.rotationDegrees(time * 0.9F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(time * 0.6F));

      for (int i = COLORS.length - 1; i >= 0; i--) {
         float[] c = COLORS[i];
         float pulse = 1.0F + 0.025F * Mth.sin(time * 0.4F + (float)i * 0.85F);
         float shellRadius = radius * SHELL_FRACTIONS[i] * pulse;
         float alpha = c[3] * fade;
         renderSphereShell(poseStack, vc, shellRadius, c[0], c[1], c[2], alpha);
      }

      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static void renderSphereShell(PoseStack poseStack, VertexConsumer vc, float radius, float r, float g, float b, float a) {
      Matrix4f m = poseStack.last().pose();

      for (int lat = 0; lat < 18; lat++) {
         for (int lon = 0; lon < 36; lon++) {
            float x00 = UNIT_X[lat][lon] * radius;
            float y00 = UNIT_Y[lat][lon] * radius;
            float z00 = UNIT_Z[lat][lon] * radius;
            float x01 = UNIT_X[lat][lon + 1] * radius;
            float y01 = UNIT_Y[lat][lon + 1] * radius;
            float z01 = UNIT_Z[lat][lon + 1] * radius;
            float x11 = UNIT_X[lat + 1][lon + 1] * radius;
            float y11 = UNIT_Y[lat + 1][lon + 1] * radius;
            float z11 = UNIT_Z[lat + 1][lon + 1] * radius;
            float x10 = UNIT_X[lat + 1][lon] * radius;
            float y10 = UNIT_Y[lat + 1][lon] * radius;
            float z10 = UNIT_Z[lat + 1][lon] * radius;
            addDoubleSidedQuad(m, vc, x00, y00, z00, x01, y01, z01, x11, y11, z11, x10, y10, z10, r, g, b, a);
         }
      }
   }

   private static void addDoubleSidedQuad(
      Matrix4f m,
      VertexConsumer vc,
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
      float r,
      float g,
      float b,
      float a
   ) {
      vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
      vc.vertex(m, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(m, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(m, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(m, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(m, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(m, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
   }

   public ResourceLocation getTextureLocation(HypernovaExplosionEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }

   static {
      for (int lat = 0; lat <= 18; lat++) {
         float v = (float)lat / 18.0F;
         double theta = (-Math.PI / 2) + Math.PI * (double)v;
         float cosTheta = (float)Math.cos(theta);
         float sinTheta = (float)Math.sin(theta);

         for (int lon = 0; lon <= 36; lon++) {
            float u = (float)lon / 36.0F;
            double phi = (Math.PI * 2) * (double)u;
            UNIT_X[lat][lon] = cosTheta * (float)Math.cos(phi);
            UNIT_Y[lat][lon] = sinTheta;
            UNIT_Z[lat][lon] = cosTheta * (float)Math.sin(phi);
         }
      }
   }
}
