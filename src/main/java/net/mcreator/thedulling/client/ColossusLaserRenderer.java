package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.world.ColossusLaserManager;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ColossusLaserRenderer {
   private static final int RING_COUNT = 40;
   private static final int SIDE_COUNT = 20;
   private static final int[] ORB_COLORS = new int[]{9321984, 11949573, 14184460, 15768093, 16761165, 16770211, 16777215, 16777215};
   private static final float[] ORB_SCALES = new float[]{1.0F, 0.93F, 0.86F, 0.78F, 0.68F, 0.57F, 0.47F, 0.37F};
   private static final float[] ORB_ALPHAS = new float[]{0.08F, 0.1F, 0.12F, 0.14F, 0.16F, 0.18F, 0.22F, 0.28F};
   private static final int[] BEAM_COLORS = new int[]{9321984, 11949573, 14184460, 15768093, 16761165, 16777215};
   private static final float[] BEAM_SCALES = new float[]{1.0F, 0.88F, 0.76F, 0.63F, 0.5F, 0.36F};
   private static final float[] BEAM_ALPHAS = new float[]{0.08F, 0.1F, 0.12F, 0.14F, 0.17F, 0.22F};

   private ColossusLaserRenderer() {
   }

   public static void render(
      PoseStack poseStack,
      MultiBufferSource buffer,
      Vec3 origin,
      Vec3 lockedTargetPos,
      Vec3 fallbackLook,
      float age,
      int durationTicks,
      double maxRange,
      int seed
   ) {
      float intro = easeOutCubic(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
      float outro = easeOutCubic(Mth.clamp(((float)durationTicks - age) / 5.0F, 0.0F, 1.0F));
      float life = intro * outro;
      if (!(life <= 0.001F)) {
         float pulse = 1.0F + 0.05F * Mth.sin(age * 0.9F + (float)seed * 0.17F) + 0.03F * Mth.sin(age * 1.63F + (float)seed * 0.11F);
         float orbRadius = 0.75F * life * pulse;
         renderOrb(poseStack, buffer, origin, orbRadius);
         if (!(age < 5.0F) && !(age >= (float)(durationTicks - 5))) {
            float beamFade = 1.0F;
            float beamFadeStart = (float)durationTicks - 10.0F;
            if (age > beamFadeStart) {
               beamFade = 1.0F - Mth.clamp((age - beamFadeStart) / 5.0F, 0.0F, 1.0F);
            }

            if (!(beamFade <= 0.001F)) {
               float progress = durationTicks <= 1 ? 1.0F : Mth.clamp(age / (float)(durationTicks - 1), 0.0F, 1.0F);
               Vec3 direction = ColossusLaserManager.computeSweepDirection(origin, lockedTargetPos, progress, fallbackLook);
               float beamRadius = 0.375F * (0.98F + 0.02F * pulse);
               renderBeam(poseStack, buffer, origin, direction, maxRange, beamRadius, age, beamFade, seed);
            }
         }
      }
   }

   private static void renderOrb(PoseStack poseStack, MultiBufferSource buffer, Vec3 origin, float radius) {
      for (int i = 0; i < ORB_COLORS.length; i++) {
         float[] rgb = rgb(ORB_COLORS[i]);
         VfxSphereRenderer.renderSingleSphere(
            poseStack, buffer, origin.x, origin.y, origin.z, radius * ORB_SCALES[i], rgb[0], rgb[1], rgb[2], ORB_ALPHAS[i], 1.0F
         );
      }
   }

   private static void renderBeam(
      PoseStack poseStack, MultiBufferSource buffer, Vec3 origin, Vec3 axis, double length, float baseRadius, float age, float beamFade, int seed
   ) {
      for (int i = 0; i < BEAM_COLORS.length; i++) {
         float[] rgb = rgb(BEAM_COLORS[i]);
         renderBeamLayer(
            poseStack,
            buffer.getBuffer(VfxSphereRenderer.sphereRenderType()),
            origin,
            axis,
            length,
            baseRadius * BEAM_SCALES[i],
            rgb[0],
            rgb[1],
            rgb[2],
            BEAM_ALPHAS[i] * beamFade,
            age,
            (float)seed * 0.13F + (float)i * 0.71F
         );
      }

      Vec3 tip = origin.add(axis.scale(length));
      float[] amber = rgb(16761165);
      VfxSphereRenderer.renderSingleSphere(poseStack, buffer, tip.x, tip.y, tip.z, baseRadius * 0.7F, amber[0], amber[1], amber[2], 0.16F * beamFade, 1.0F);
      VfxSphereRenderer.renderSingleSphere(poseStack, buffer, tip.x, tip.y, tip.z, baseRadius * 0.42F, 1.0F, 1.0F, 1.0F, 0.24F * beamFade, 1.0F);
   }

   private static void renderBeamLayer(
      PoseStack poseStack,
      VertexConsumer vc,
      Vec3 origin,
      Vec3 axis,
      double length,
      float baseRadius,
      float red,
      float green,
      float blue,
      float alpha,
      float age,
      float phaseOffset
   ) {
      if (!(alpha <= 0.001F) && !(baseRadius <= 0.001F) && !(length <= 0.01)) {
         Vec3 nAxis = axis.normalize();
         Vec3 ref = Math.abs(nAxis.y) > 0.98 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 u = nAxis.cross(ref).normalize();
         Vec3 v = nAxis.cross(u).normalize();
         Matrix4f pose = poseStack.last().pose();

         for (int ring = 0; ring < 40; ring++) {
            float t0 = (float)ring / 40.0F;
            float t1 = (float)(ring + 1) / 40.0F;
            Vec3 c0 = origin.add(nAxis.scale(length * (double)t0));
            Vec3 c1 = origin.add(nAxis.scale(length * (double)t1));

            for (int side = 0; side < 20; side++) {
               float a0 = (float)((Math.PI * 2) * (double)side / 20.0);
               float a1 = (float)((Math.PI * 2) * (double)(side + 1) / 20.0);
               float r00 = beamRadiusAt(baseRadius, t0, a0, age, phaseOffset);
               float r01 = beamRadiusAt(baseRadius, t0, a1, age, phaseOffset);
               float r10 = beamRadiusAt(baseRadius, t1, a0, age, phaseOffset);
               float r11 = beamRadiusAt(baseRadius, t1, a1, age, phaseOffset);
               Vec3 p00 = ringPoint(c0, u, v, a0, r00);
               Vec3 p01 = ringPoint(c0, u, v, a1, r01);
               Vec3 p10 = ringPoint(c1, u, v, a0, r10);
               Vec3 p11 = ringPoint(c1, u, v, a1, r11);
               addDoubleSidedQuad(vc, pose, p00, p10, p11, p01, red, green, blue, alpha);
            }
         }
      }
   }

   private static float beamRadiusAt(float baseRadius, float t, float angle, float age, float phaseOffset) {
      float axialWave = 1.0F + 0.08F * Mth.sin(age * 1.25F - t * 22.0F + phaseOffset);
      float azimuthWave = 1.0F + 0.03F * Mth.sin(angle * 3.0F + age * 0.55F - t * 12.0F + phaseOffset);
      float tipTaper = 1.0F;
      if (t > 0.86F) {
         float q = (t - 0.86F) / 0.14F;
         tipTaper = 1.0F - 0.9F * q * q;
      }

      return baseRadius * axialWave * azimuthWave * Math.max(0.08F, tipTaper);
   }

   private static Vec3 ringPoint(Vec3 center, Vec3 u, Vec3 v, float angle, float radius) {
      double cos = Math.cos((double)angle);
      double sin = Math.sin((double)angle);
      return center.add(u.scale(cos * (double)radius)).add(v.scale(sin * (double)radius));
   }

   private static void addDoubleSidedQuad(VertexConsumer vc, Matrix4f pose, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float red, float green, float blue, float alpha) {
      putVertex(vc, pose, p0, red, green, blue, alpha);
      putVertex(vc, pose, p1, red, green, blue, alpha);
      putVertex(vc, pose, p2, red, green, blue, alpha);
      putVertex(vc, pose, p3, red, green, blue, alpha);
      putVertex(vc, pose, p3, red, green, blue, alpha);
      putVertex(vc, pose, p2, red, green, blue, alpha);
      putVertex(vc, pose, p1, red, green, blue, alpha);
      putVertex(vc, pose, p0, red, green, blue, alpha);
   }

   private static void putVertex(VertexConsumer vc, Matrix4f pose, Vec3 p, float red, float green, float blue, float alpha) {
      vc.vertex(pose, (float)p.x, (float)p.y, (float)p.z).color(red, green, blue, alpha).uv2(15728880).endVertex();
   }

   private static float[] rgb(int hex) {
      return new float[]{(float)(hex >> 16 & 0xFF) / 255.0F, (float)(hex >> 8 & 0xFF) / 255.0F, (float)(hex & 0xFF) / 255.0F};
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }
}
