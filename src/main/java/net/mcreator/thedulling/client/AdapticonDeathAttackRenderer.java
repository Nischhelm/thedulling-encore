package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class AdapticonDeathAttackRenderer {
   private static final float[] LAYER_SCALES = new float[]{1.1F, 0.94F, 0.79F, 0.64F, 0.48F, 0.28F};
   private static final int[][] SUN_COLORS = new int[][]{{255, 150, 18}, {255, 190, 48}, {255, 220, 108}, {255, 238, 170}, {255, 248, 222}, {255, 255, 255}};
   private static final int MERGE_ORB_COUNT = 260;

   private AdapticonDeathAttackRenderer() {
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            if (!AdapticonDeathAttackClient.getActive().isEmpty()) {
               ResourceLocation currentDim = level.dimension().location();
               Vec3 camPos = event.getCamera().getPosition();
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer consumer = buffer.getBuffer(AdapticonFusionRenderType.fusionReaction());
               PoseStack poseStack = event.getPoseStack();

               for (AdapticonDeathAttackClient.ActiveVisual visual : AdapticonDeathAttackClient.getActive()) {
                  if (visual.dimensionId.equals(currentDim)) {
                     renderVisual(poseStack, consumer, camPos, visual);
                  }
               }

               buffer.endBatch(AdapticonFusionRenderType.fusionReaction());
            }
         }
      }
   }

   private static void renderVisual(PoseStack poseStack, VertexConsumer consumer, Vec3 camPos, AdapticonDeathAttackClient.ActiveVisual visual) {
      int age = visual.age;
      poseStack.pushPose();
      poseStack.translate(visual.origin.x - camPos.x, visual.origin.y - camPos.y, visual.origin.z - camPos.z);
      if (age < 1200) {
         float buildupRadius = getBuildupRadius(age);
         renderCentralSun(poseStack, consumer, buildupRadius, age);
         renderMergingOrbs(poseStack, consumer, visual, buildupRadius, age);
      } else {
         int blastAge = age - 1200;
         float explosionRadius = getExplosionRadius(blastAge);
         float explosionAlpha = getExplosionAlpha(blastAge);
         renderExplosionSphere(poseStack, consumer, explosionRadius, explosionAlpha, blastAge);
         renderExplosionTorus(poseStack, consumer, explosionRadius, explosionAlpha, blastAge);
      }

      poseStack.popPose();
   }

   private static float getBuildupRadius(int age) {
      int implodeStart = 1180;
      if (age < implodeStart) {
         float progress = (float)age / (float)implodeStart;
         float growth = easeInOutSine(progress);
         float pulse = 1.0F + 0.035F * Mth.sin((float)age * 0.17F) + 0.022F * Mth.sin((float)age * 0.59F);
         return (3.25F + 60.75F * growth) * pulse;
      } else {
         float implodeProgress = (float)(age - implodeStart) / 20.0F;
         float violentPulse = 1.0F + 0.12F * Mth.sin((float)age * 2.1F) + 0.07F * Mth.sin((float)age * 0.95F);
         return Mth.lerp(easeInCubic(implodeProgress), 64.0F, 3.25F) * violentPulse;
      }
   }

   private static float getExplosionRadius(int blastAge) {
      if (blastAge <= 140) {
         float expansionProgress = Mth.clamp((float)blastAge / 140.0F, 0.0F, 1.0F);
         return 240.0F * easeOutQuint(expansionProgress);
      } else {
         float fadeProgress = Mth.clamp((float)(blastAge - 140) / 120.0F, 0.0F, 1.0F);
         return 240.0F + 28.0F * easeOutCubic(fadeProgress);
      }
   }

   private static float getExplosionAlpha(int blastAge) {
      if (blastAge <= 140) {
         float expansionProgress = Mth.clamp((float)blastAge / 140.0F, 0.0F, 1.0F);
         return Mth.lerp(expansionProgress, 1.0F, 0.46F);
      } else {
         float fadeProgress = Mth.clamp((float)(blastAge - 140) / 120.0F, 0.0F, 1.0F);
         return 0.46F * (1.0F - easeInOutSine(fadeProgress));
      }
   }

   private static void renderCentralSun(PoseStack poseStack, VertexConsumer consumer, float radius, int age) {
      float alphaMul = 0.98F;
      renderLayeredSphere(poseStack, consumer, radius * 1.05F, alphaMul * 0.52F);
      renderLayeredSphere(poseStack, consumer, radius, alphaMul);
      float whiteCorePulse = 1.0F + 0.1F * Mth.sin((float)age * 0.6F) + 0.04F * Mth.sin((float)age * 1.25F);
      renderSphere(poseStack, consumer, radius * 0.19F * whiteCorePulse, sphereRingsFor(radius), sphereSlicesFor(radius), 255, 255, 255, 220);
   }

   private static void renderExplosionSphere(PoseStack poseStack, VertexConsumer consumer, float radius, float alpha, int blastAge) {
      float outerShellAlpha = alpha * 0.55F;
      renderLayeredSphere(poseStack, consumer, radius * 1.03F, outerShellAlpha);
      renderLayeredSphere(poseStack, consumer, radius, alpha);
      float coreScale = 0.12F + 0.04F * Mth.sin((float)blastAge * 0.42F);
      renderSphere(
         poseStack, consumer, Math.max(2.0F, radius * coreScale), sphereRingsFor(radius), sphereSlicesFor(radius), 255, 255, 255, (int)(220.0F * alpha)
      );
   }

   private static void renderExplosionTorus(PoseStack poseStack, VertexConsumer consumer, float radius, float alpha, int blastAge) {
      float majorRadius = radius * 1.02F;
      float minorRadius = Math.max(7.5F, radius * 0.18F);

      for (int i = 0; i < LAYER_SCALES.length; i++) {
         int[] c = SUN_COLORS[i];
         float layerScale = 0.9F + (float)i * 0.05F;
         float tubeScale = 1.05F - (float)i * 0.1F;
         int a = (int)((float)(95 + i * 22) * alpha);
         renderTorus(poseStack, consumer, majorRadius * layerScale, minorRadius * tubeScale, 36, 14, c[0], c[1], c[2], a);
      }

      float whiteFlash = 1.0F + 0.04F * Mth.sin((float)blastAge * 0.55F);
      renderTorus(poseStack, consumer, majorRadius, minorRadius * 0.24F * whiteFlash, 36, 8, 255, 255, 255, (int)(120.0F * alpha));
   }

   private static void renderMergingOrbs(
      PoseStack poseStack, VertexConsumer consumer, AdapticonDeathAttackClient.ActiveVisual visual, float coreRadius, int age
   ) {
      long seedA = visual.id.getMostSignificantBits();
      long seedB = visual.id.getLeastSignificantBits();
      float buildupProgress = Mth.clamp((float)age / 1180.0F, 0.0F, 1.0F);

      for (int i = 0; i < 260; i++) {
         long seed = mix(seedA + (long)i * -7046029254386353131L, seedB ^ (long)i * -4417276706812531889L);
         float u = (float)positiveMod((int)(seed >>> 8), 10000) / 10000.0F;
         float biasedSpawn = 1.0F - (float)Math.pow((double)(1.0F - u), 3.35);
         int spawnTick = 6 + (int)(biasedSpawn * 1162.0F);
         int life = 28 + positiveMod((int)(seed >>> 33), 34);
         if (age >= spawnTick && age <= spawnTick + life) {
            float progress = (float)(age - spawnTick) / (float)life;
            progress = easeInOutCubic(progress);
            float theta = (float)((double)positiveMod((int)seed, 7200) / 7200.0 * Math.PI * 2.0);
            float phi = (float)((double)positiveMod((int)(seed >>> 16), 3600) / 3600.0 * Math.PI - (Math.PI / 2));
            float spawnDistance = coreRadius + 18.0F + (float)positiveMod((int)(seed >>> 24), 52) + buildupProgress * 18.0F;
            float sx = Mth.cos(theta) * Mth.cos(phi) * spawnDistance;
            float sy = Mth.sin(phi) * spawnDistance * 0.7F;
            float sz = Mth.sin(theta) * Mth.cos(phi) * spawnDistance;
            float px = Mth.lerp(progress, sx, 0.0F);
            float py = Mth.lerp(progress, sy, 0.0F);
            float pz = Mth.lerp(progress, sz, 0.0F);
            float lateSizeBoost = 0.85F + buildupProgress * 1.1F;
            float orbRadius = (1.1F + (float)positiveMod((int)(seed >>> 41), 200) / 100.0F) * lateSizeBoost;
            poseStack.pushPose();
            poseStack.translate(px, py, pz);
            renderLayeredSphere(poseStack, consumer, orbRadius, 0.86F * (1.0F - progress * 0.22F));
            poseStack.popPose();
         }
      }
   }

   private static void renderLayeredSphere(PoseStack poseStack, VertexConsumer consumer, float radius, float alphaMul) {
      int rings = sphereRingsFor(radius);
      int slices = sphereSlicesFor(radius);

      for (int i = 0; i < LAYER_SCALES.length; i++) {
         int[] c = SUN_COLORS[i];
         int a = (int)((float)(80 + i * 26) * alphaMul);
         renderSphere(poseStack, consumer, radius * LAYER_SCALES[i], rings, slices, c[0], c[1], c[2], a);
      }
   }

   private static int sphereRingsFor(float radius) {
      if (radius < 3.0F) {
         return 8;
      } else if (radius < 18.0F) {
         return 10;
      } else {
         return radius < 60.0F ? 14 : 18;
      }
   }

   private static int sphereSlicesFor(float radius) {
      if (radius < 3.0F) {
         return 10;
      } else if (radius < 18.0F) {
         return 14;
      } else {
         return radius < 60.0F ? 20 : 28;
      }
   }

   private static void renderSphere(PoseStack poseStack, VertexConsumer consumer, float radius, int rings, int slices, int r, int g, int b, int a) {
      Matrix4f matrix = poseStack.last().pose();

      for (int ring = 0; ring < rings; ring++) {
         float v0 = (float)ring / (float)rings;
         float v1 = (float)(ring + 1) / (float)rings;
         float lat0 = (v0 - 0.5F) * (float) Math.PI;
         float lat1 = (v1 - 0.5F) * (float) Math.PI;
         float y0 = Mth.sin(lat0) * radius;
         float y1 = Mth.sin(lat1) * radius;
         float rr0 = Mth.cos(lat0) * radius;
         float rr1 = Mth.cos(lat1) * radius;

         for (int slice = 0; slice < slices; slice++) {
            float u0 = (float)slice / (float)slices;
            float u1 = (float)(slice + 1) / (float)slices;
            float lon0 = u0 * (float) (Math.PI * 2);
            float lon1 = u1 * (float) (Math.PI * 2);
            float x00 = Mth.cos(lon0) * rr0;
            float z00 = Mth.sin(lon0) * rr0;
            float x01 = Mth.cos(lon1) * rr0;
            float z01 = Mth.sin(lon1) * rr0;
            float x10 = Mth.cos(lon0) * rr1;
            float z10 = Mth.sin(lon0) * rr1;
            float x11 = Mth.cos(lon1) * rr1;
            float z11 = Mth.sin(lon1) * rr1;
            addQuad(matrix, consumer, x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, r, g, b, a);
         }
      }
   }

   private static void renderTorus(
      PoseStack poseStack, VertexConsumer consumer, float majorRadius, float minorRadius, int majorSegments, int minorSegments, int r, int g, int b, int a
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int i = 0; i < majorSegments; i++) {
         float u0 = (float)i / (float)majorSegments;
         float u1 = (float)(i + 1) / (float)majorSegments;
         float theta0 = u0 * (float) (Math.PI * 2);
         float theta1 = u1 * (float) (Math.PI * 2);

         for (int j = 0; j < minorSegments; j++) {
            float v0 = (float)j / (float)minorSegments;
            float v1 = (float)(j + 1) / (float)minorSegments;
            float phi0 = v0 * (float) (Math.PI * 2);
            float phi1 = v1 * (float) (Math.PI * 2);
            float[] p00 = torusPoint(majorRadius, minorRadius, theta0, phi0);
            float[] p01 = torusPoint(majorRadius, minorRadius, theta1, phi0);
            float[] p11 = torusPoint(majorRadius, minorRadius, theta1, phi1);
            float[] p10 = torusPoint(majorRadius, minorRadius, theta0, phi1);
            addQuad(matrix, consumer, p00[0], p00[1], p00[2], p01[0], p01[1], p01[2], p11[0], p11[1], p11[2], p10[0], p10[1], p10[2], r, g, b, a);
         }
      }
   }

   private static float[] torusPoint(float majorRadius, float minorRadius, float theta, float phi) {
      float cosTheta = Mth.cos(theta);
      float sinTheta = Mth.sin(theta);
      float cosPhi = Mth.cos(phi);
      float sinPhi = Mth.sin(phi);
      float x = (majorRadius + minorRadius * cosPhi) * cosTheta;
      float y = minorRadius * sinPhi;
      float z = (majorRadius + minorRadius * cosPhi) * sinTheta;
      return new float[]{x, y, z};
   }

   private static void addQuad(
      Matrix4f matrix,
      VertexConsumer consumer,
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
      int a
   ) {
      consumer.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex();
      consumer.vertex(matrix, x2, y2, z2).color(r, g, b, a).endVertex();
      consumer.vertex(matrix, x3, y3, z3).color(r, g, b, a).endVertex();
      consumer.vertex(matrix, x4, y4, z4).color(r, g, b, a).endVertex();
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static float easeOutQuint(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv * inv * inv;
   }

   private static float easeInCubic(float t) {
      return t * t * t;
   }

   private static float easeInOutCubic(float t) {
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow((double)(-2.0F * t + 2.0F), 3.0) / 2.0F;
   }

   private static float easeInOutSine(float t) {
      return -(Mth.cos((float) Math.PI * t) - 1.0F) * 0.5F;
   }

   private static int positiveMod(int value, int mod) {
      int m = value % mod;
      return m < 0 ? m + mod : m;
   }

   private static long mix(long a, long b) {
      long x = a ^ b;
      x ^= x >>> 33;
      x *= -49064778989728563L;
      x ^= x >>> 33;
      x *= -4265267296055464877L;
      return x ^ x >>> 33;
   }
}
