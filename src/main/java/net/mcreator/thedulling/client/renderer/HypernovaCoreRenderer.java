package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.mcreator.thedulling.client.render.HypernovaRenderTypes;
import net.mcreator.thedulling.entity.HypernovaCoreEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class HypernovaCoreRenderer extends EntityRenderer<HypernovaCoreEntity> {
   private static final RenderType RT = HypernovaRenderTypes.HYPERNOVA;
   private static final float[][] COLORS = new float[][]{
      {1.0F, 1.0F, 1.0F, 0.8F},
      {0.6F, 0.15F, 1.0F, 0.3F},
      {0.35F, 0.1F, 0.95F, 0.28F},
      {0.15F, 0.45F, 1.0F, 0.26F},
      {0.15F, 0.95F, 0.35F, 0.24F},
      {1.0F, 0.95F, 0.2F, 0.22F},
      {1.0F, 0.55F, 0.1F, 0.2F},
      {1.0F, 0.12F, 0.12F, 0.18F}
   };
   private static final float[] SHELLS = new float[]{0.16F, 0.26F, 0.38F, 0.52F, 0.67F, 0.81F, 0.92F, 1.0F};
   private static final float[] CONNECTOR_THICKNESS = new float[]{0.03F, 0.045F, 0.06F, 0.075F, 0.09F, 0.105F, 0.12F, 0.135F};

   public HypernovaCoreRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(HypernovaCoreEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      VertexConsumer vc = buffer.getBuffer(RT);
      float time = (float)entity.tickCount + partialTick;
      float intro = entity.getVisualScale(partialTick);
      float outerHalf = 2.0F * intro;
      float fold = 0.5F + 0.5F * Mth.sin(time * 0.22F);
      float innerMultiplier = Mth.lerp(fold, 0.24F, 1.18F);
      float ghostPulseA = 1.0F + 0.08F * Mth.sin(time * 0.31F);
      float ghostPulseB = 1.0F + 0.06F * Mth.sin(time * 0.43F + 1.8F);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.1F));
      poseStack.mulPose(Axis.XP.rotationDegrees(time * 1.4F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(time * 0.9F));
      renderRainbowCubeSet(poseStack, vc, outerHalf * ghostPulseA * 1.05F, 0.25F);
      renderRainbowCubeSet(poseStack, vc, outerHalf * ghostPulseB * 0.92F, 0.18F);
      renderRainbowCubeSet(poseStack, vc, outerHalf, 0.8F);
      renderRainbowCubeSet(poseStack, vc, outerHalf * innerMultiplier, 0.95F);
      renderCornerConnectors(poseStack, vc, outerHalf * 0.98F, outerHalf * innerMultiplier * 0.98F, 0.85F);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static void renderRainbowCubeSet(PoseStack poseStack, VertexConsumer vc, float halfSize, float alphaScale) {
      Matrix4f m = poseStack.last().pose();

      for (int i = COLORS.length - 1; i >= 0; i--) {
         float shellHalf = halfSize * SHELLS[i];
         float[] c = COLORS[i];
         renderBox(m, vc, -shellHalf, -shellHalf, -shellHalf, shellHalf, shellHalf, shellHalf, c[0], c[1], c[2], c[3] * alphaScale);
      }
   }

   private static void renderCornerConnectors(PoseStack poseStack, VertexConsumer vc, float outerHalf, float innerHalf, float alphaScale) {
      for (int sx = -1; sx <= 1; sx += 2) {
         for (int sy = -1; sy <= 1; sy += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
               Vec3 outer = new Vec3((double)((float)sx * outerHalf), (double)((float)sy * outerHalf), (double)((float)sz * outerHalf));
               Vec3 inner = new Vec3((double)((float)sx * innerHalf), (double)((float)sy * innerHalf), (double)((float)sz * innerHalf));

               for (int i = COLORS.length - 1; i >= 0; i--) {
                  float[] c = COLORS[i];
                  renderPrismBetween(poseStack, vc, inner, outer, CONNECTOR_THICKNESS[i], c[0], c[1], c[2], c[3] * alphaScale);
               }
            }
         }
      }
   }

   private static void renderPrismBetween(PoseStack poseStack, VertexConsumer vc, Vec3 from, Vec3 to, float thickness, float r, float g, float b, float a) {
      Vec3 delta = to.subtract(from);
      float len = (float)delta.length();
      if (!(len <= 1.0E-4F)) {
         Vec3 mid = from.add(to).scale(0.5);
         float nx = (float)(delta.x / (double)len);
         float ny = (float)(delta.y / (double)len);
         float nz = (float)(delta.z / (double)len);
         Quaternionf q = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, nx, ny, nz);
         poseStack.pushPose();
         poseStack.translate(mid.x, mid.y, mid.z);
         poseStack.mulPose(q);
         poseStack.scale(thickness, len, thickness);
         renderBox(poseStack.last().pose(), vc, -0.5F, -0.5F, -0.5F, 0.5F, 0.5F, 0.5F, r, g, b, a);
         poseStack.popPose();
      }
   }

   private static void renderBox(
      Matrix4f m, VertexConsumer vc, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float r, float g, float b, float a
   ) {
      quad(m, vc, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
      quad(m, vc, maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
      quad(m, vc, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
      quad(m, vc, maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
      quad(m, vc, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ, r, g, b, a);
      quad(m, vc, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
   }

   private static void quad(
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
   }

   public ResourceLocation getTextureLocation(HypernovaCoreEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
