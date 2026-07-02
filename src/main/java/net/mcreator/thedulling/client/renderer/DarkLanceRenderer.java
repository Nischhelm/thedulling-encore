package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.KerAttackRenderTypes;
import net.mcreator.thedulling.entity.DarkLanceEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class DarkLanceRenderer extends EntityRenderer<DarkLanceEntity> {
   private static final int RADIAL = 20;
   private static final int LENGTH_SEGMENTS = 48;

   public DarkLanceRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(DarkLanceEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      Vec3 dir = Vec3.directionFromRotation(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()));
      if (dir.lengthSqr() < 1.0E-6) {
         dir = new Vec3(0.0, 1.0, 0.0);
      }

      dir = dir.normalize();
      float age = (float)entity.tickCount + partialTick;
      float intro = smooth(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
      float outro = 1.0F;
      if (entity.isImpactOutro()) {
         outro = 1.0F - smooth(Mth.clamp(((float)entity.getOutroTicks() + partialTick) / 5.0F, 0.0F, 1.0F));
      }

      float fade = intro * outro;
      if (!(fade <= 0.001F)) {
         float scale = entity.getRenderScale();
         float length = 7.25F * scale;
         poseStack.pushPose();
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)dir.x, (float)dir.y, (float)dir.z);
         poseStack.mulPose(rotation);
         VertexConsumer vc = bufferSource.getBuffer(KerAttackRenderTypes.kerEnergy());
         float time = (float)entity.tickCount + partialTick;
         long seed = (long)entity.getId() * 73428767L + (long)entity.getDarkLanceIndex() * 91815541L;
         renderDarkLanceLayer(poseStack, vc, length, 0.135F * scale, 0.3F, 0.02F, 0.62F, 0.32F * fade, time, seed, 1.0F);
         renderDarkLanceLayer(poseStack, vc, length, 0.096F * scale, 0.58F, 0.1F, 1.0F, 0.52F * fade, time + 5.0F, seed + 3L, 0.88F);
         renderDarkLanceLayer(poseStack, vc, length, 0.058F * scale, 0.82F, 0.55F, 1.0F, 0.76F * fade, time + 11.0F, seed + 7L, 0.72F);
         renderDarkLanceLayer(poseStack, vc, length, 0.026F * scale, 1.0F, 0.96F, 1.0F, 1.0F * fade, time + 17.0F, seed + 11L, 0.42F);
         poseStack.popPose();
         super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      }
   }

   private static void renderDarkLanceLayer(
      PoseStack poseStack, VertexConsumer vc, float length, float baseRadius, float r, float g, float b, float a, float time, long seed, float twistStrength
   ) {
      if (!(a <= 0.001F) && !(baseRadius <= 0.001F) && !(length <= 0.01F)) {
         Matrix4f matrix = poseStack.last().pose();
         float half = length * 0.5F;

         for (int z = 0; z < 48; z++) {
            float t0 = (float)z / 48.0F;
            float t1 = (float)(z + 1) / 48.0F;
            float z0 = Mth.lerp(t0, -half, half);
            float z1 = Mth.lerp(t1, -half, half);

            for (int i = 0; i < 20; i++) {
               float u0 = (float)i / 20.0F;
               float u1 = (float)(i + 1) / 20.0F;
               addDarkLanceVertex(matrix, vc, length, half, baseRadius, u0, t0, z0, r, g, b, a, time, seed, twistStrength);
               addDarkLanceVertex(matrix, vc, length, half, baseRadius, u1, t0, z0, r, g, b, a, time, seed, twistStrength);
               addDarkLanceVertex(matrix, vc, length, half, baseRadius, u1, t1, z1, r, g, b, a, time, seed, twistStrength);
               addDarkLanceVertex(matrix, vc, length, half, baseRadius, u0, t1, z1, r, g, b, a, time, seed, twistStrength);
            }
         }
      }
   }

   private static void addDarkLanceVertex(
      Matrix4f matrix,
      VertexConsumer vc,
      float length,
      float half,
      float baseRadius,
      float u,
      float t,
      float z,
      float r,
      float g,
      float b,
      float a,
      float time,
      long seed,
      float twistStrength
   ) {
      float centerTaper = Mth.sin((float) Math.PI * t);
      centerTaper = (float)Math.pow((double)Math.max(0.0F, centerTaper), 0.72);
      float tipDistance = Math.min(t, 1.0F - t);
      float sharpTip = smooth(Mth.clamp(tipDistance / 0.18F, 0.0F, 1.0F));
      float angle = u * (float) (Math.PI * 2);
      float handedness = (seed & 1L) == 0L ? 1.0F : -1.0F;
      float helix = angle * 3.0F + t * (float) (Math.PI * 2) * 7.5F * handedness - time * 0.72F;
      float counter = angle * 5.0F - t * (float) (Math.PI * 2) * 4.0F * handedness + time * 0.38F;
      float ridge = Mth.sin(helix + (float)(seed % 97L) * 0.07F);
      float fine = Mth.sin(counter + (float)(seed % 41L) * 0.11F);
      float radiusRipple = 1.0F + ridge * 0.26F * twistStrength + fine * 0.075F * twistStrength;
      float twistAngle = angle + handedness * (t * (float) (Math.PI * 2) * 2.85F + time * 0.16F) + ridge * 0.08F * twistStrength;
      float radius = baseRadius * centerTaper * sharpTip * radiusRipple;
      float x = Mth.cos(twistAngle) * radius;
      float y = Mth.sin(twistAngle) * radius;
      float crest = Mth.clamp(ridge, 0.0F, 1.0F);
      float finalR = Mth.clamp(r + crest * 0.12F, 0.0F, 1.0F);
      float finalG = Mth.clamp(g + crest * 0.05F, 0.0F, 1.0F);
      float finalB = Mth.clamp(b + crest * 0.16F, 0.0F, 1.0F);
      vc.vertex(matrix, x, y, z).color(finalR, finalG, finalB, a).endVertex();
   }

   private static float smooth(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   public ResourceLocation getTextureLocation(DarkLanceEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
