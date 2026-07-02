package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import net.mcreator.thedulling.client.KerAttackRenderTypes;
import net.mcreator.thedulling.client.ProceduralLightningRenderer;
import net.mcreator.thedulling.entity.ChronomancerEntity;
import net.mcreator.thedulling.network.ChronomancerVfxS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class ChronomancerVfxRenderer {
   private static final List<ChronomancerVfxRenderer.BeamEffect> BEAMS = new LinkedList<>();
   private static final int TORUS_MAJOR = 40;
   private static final int TORUS_MINOR = 10;
   private static final int HAND_SEGMENTS = 24;
   private static final int HAND_RADIAL = 10;
   private static final int BEAM_SEGMENTS = 36;
   private static final int BEAM_RADIAL = 18;
   private static final int SPHERE_LAT = 16;
   private static final int SPHERE_LON = 32;
   private static final float SEA_R = 0.42F;
   private static final float SEA_G = 1.0F;
   private static final float SEA_B = 0.82F;

   private ChronomancerVfxRenderer() {
   }

   public static void addEffect(ChronomancerVfxS2CPacket packet) {
      if (packet.type == 1) {
         BEAMS.add(new ChronomancerVfxRenderer.BeamEffect(packet));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<ChronomancerVfxRenderer.BeamEffect> iterator = BEAMS.iterator();

         while (iterator.hasNext()) {
            ChronomancerVfxRenderer.BeamEffect beam = iterator.next();
            beam.age++;
            if (beam.age > beam.duration) {
               iterator.remove();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 camera = event.getCamera().getPosition();
            float partial = event.getPartialTick();
            float time = (float)level.getGameTime() + partial;
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer energyVc = bufferSource.getBuffer(KerAttackRenderTypes.kerEnergy());
            VertexConsumer clockVc = bufferSource.getBuffer(ChronomancerRenderTypes.clockGlyph());

            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof ChronomancerEntity chronomancer) {
                  renderClockGlyph(poseStack, clockVc, camera, chronomancer, time, partial);
                  renderBubble(poseStack, energyVc, camera, chronomancer, time, partial);
               }
            }

            for (ChronomancerVfxRenderer.BeamEffect beam : BEAMS) {
               float age = (float)beam.age + partial;
               float fade = fade(age, beam.duration);
               if (!(fade <= 0.001F)) {
                  renderChronoBeam(poseStack, energyVc, camera, beam, time, age, fade);
               }
            }

            bufferSource.endBatch(ChronomancerRenderTypes.clockGlyph());
            bufferSource.endBatch(KerAttackRenderTypes.kerEnergy());
         }
      }
   }

   private static void renderClockGlyph(PoseStack poseStack, VertexConsumer vc, Vec3 camera, ChronomancerEntity entity, float time, float partial) {
      float alpha = entity.getClockGlyphAlpha(partial);
      if (!(alpha <= 0.001F)) {
         Vec3 centerWorld = entity.getClockGlyphCenter(partial);
         Vec3 center = centerWorld.subtract(camera);
         float yaw = entity.getClockGlyphYaw(partial);
         float pulse = 0.75F + Mth.sin(time * 0.075F) * 0.045F;
         float tube = 0.035F + Mth.sin(time * 0.11F) * 0.006F;
         poseStack.pushPose();
         poseStack.translate(center.x, center.y, center.z);
         poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
         renderClockTorusLayer(poseStack, vc, pulse, tube * 1.55F, 0.42F, 1.0F, 0.82F, 0.28F * alpha, time, (long)entity.getId() * 31L);
         renderClockTorusLayer(poseStack, vc, pulse * 0.965F, tube * 1.05F, 0.75F, 1.0F, 0.92F, 0.48F * alpha, time + 6.0F, (long)entity.getId() * 41L);
         renderClockTorusLayer(poseStack, vc, pulse * 0.925F, tube * 0.62F, 1.0F, 1.0F, 1.0F, 0.82F * alpha, time + 12.0F, (long)entity.getId() * 53L);
         renderClockLightning(poseStack.last().pose(), vc, pulse, tube, time, (long)entity.getId() * 71L, alpha);
         long wholeSeconds = (long)Math.floor((double)(time / 20.0F));
         float secondAngle = -((float)(wholeSeconds % 60L) / 60.0F) * (float) (Math.PI * 2) + (float) (Math.PI / 2);
         float minuteAngle = -((float)(wholeSeconds / 60L % 60L) / 60.0F) * (float) (Math.PI * 2) + (float) (Math.PI / 2);
         renderClockHand(poseStack, vc, secondAngle, 0.66F, 0.03F, 0.42F, 1.0F, 0.82F, 0.7F * alpha, time * 1.8F, (long)entity.getId() * 97L);
         renderClockHand(poseStack, vc, secondAngle, 0.66F, 0.014F, 1.0F, 1.0F, 1.0F, 0.95F * alpha, time * 2.0F, (long)entity.getId() * 101L);
         renderClockHand(poseStack, vc, minuteAngle, 0.46F, 0.042F, 0.42F, 1.0F, 0.82F, 0.6F * alpha, time * 1.3F, (long)entity.getId() * 109L);
         renderClockHand(poseStack, vc, minuteAngle, 0.46F, 0.02F, 1.0F, 1.0F, 1.0F, 0.86F * alpha, time * 1.5F, (long)entity.getId() * 113L);
         poseStack.popPose();
      }
   }

   private static void renderBubble(PoseStack poseStack, VertexConsumer vc, Vec3 camera, ChronomancerEntity entity, float time, float partial) {
      if (entity.hasTimeBubbleVisual()) {
         float radius = entity.getTimeBubbleVisualRadius(partial);
         float alpha = entity.getTimeBubbleAlpha(partial);
         if (!(radius <= 0.01F) && !(alpha <= 0.001F)) {
            Vec3 centerWorld = entity.position().add(0.0, (double)entity.getBbHeight() * 0.55, 0.0);
            Vec3 center = centerWorld.subtract(camera);
            poseStack.pushPose();
            poseStack.translate(center.x, center.y, center.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.6F));
            poseStack.mulPose(Axis.XP.rotationDegrees(time * 1.2F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(time * 0.8F));
            renderRippleSphere(poseStack, vc, radius, 0.15F, time, (float)entity.getId(), 0.42F, 1.0F, 0.82F, 0.18F * alpha);
            poseStack.popPose();
            poseStack.pushPose();
            poseStack.translate(center.x, center.y, center.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(-time * 3.1F));
            poseStack.mulPose(Axis.XP.rotationDegrees(23.0F + time * 1.8F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-11.0F - time * 1.1F));
            renderRippleSphere(poseStack, vc, radius * 0.86F, 0.11F, time, (float)entity.getId() + 19.0F, 0.78F, 1.0F, 0.93F, 0.13F * alpha);
            poseStack.popPose();
            renderSphereLightningWorld(poseStack, vc, center, radius, time, (long)entity.getId() * 83L, alpha);
         }
      }
   }

   private static void renderChronoBeam(
      PoseStack poseStack, VertexConsumer vc, Vec3 camera, ChronomancerVfxRenderer.BeamEffect beam, float time, float age, float fade
   ) {
      Vec3 start = beam.start.subtract(camera);
      Vec3 end = beam.end.subtract(camera);
      Vec3 delta = end.subtract(start);
      float length = (float)delta.length();
      if (!(length <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(start.x, start.y, start.z);
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
         poseStack.mulPose(rotation);
         renderChronoBeamLayer(poseStack, vc, length, beam.radius * 1.0F, 0.42F, 1.0F, 0.82F, 0.3F * fade, time * 2.8F, beam.seed);
         renderChronoBeamLayer(poseStack, vc, length, beam.radius * 0.68F, 0.72F, 1.0F, 0.92F, 0.48F * fade, time * 3.1F + 4.0F, beam.seed + 5L);
         renderChronoBeamLayer(poseStack, vc, length, beam.radius * 0.38F, 1.0F, 1.0F, 1.0F, 0.92F * fade, time * 3.5F + 9.0F, beam.seed + 11L);
         renderBeamLightning(poseStack.last().pose(), vc, length, beam.radius, time, beam.seed, fade);
         float ringAge01 = Mth.clamp(age / (float)Math.max(1, beam.duration), 0.0F, 1.0F);
         float ringMajor = Mth.lerp(ringAge01, 0.2F, 1.2F);
         float ringTube = Mth.lerp(ringAge01, 0.065F, 0.018F);
         float ringFade = fade * (1.0F - ringAge01);
         renderBeamOriginTorus(poseStack, vc, ringMajor, ringTube, 0.42F, 1.0F, 0.82F, 0.45F * ringFade, time, beam.seed + 23L);
         renderBeamOriginTorus(poseStack, vc, ringMajor * 0.82F, ringTube * 0.55F, 1.0F, 1.0F, 1.0F, 0.7F * ringFade, time + 7.0F, beam.seed + 29L);
         poseStack.popPose();
      }
   }

   private static void renderClockHand(
      PoseStack poseStack, VertexConsumer vc, float angle, float length, float radius, float r, float g, float b, float a, float time, long seed
   ) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.ZP.rotation(angle));
      renderPointerTubeX(poseStack, vc, length, radius, r, g, b, a, time, seed);
      poseStack.popPose();
   }

   private static void renderPointerTubeX(
      PoseStack poseStack, VertexConsumer vc, float length, float baseRadius, float r, float g, float b, float a, float time, long seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int x = 0; x < 24; x++) {
         float t0 = (float)x / 24.0F;
         float t1 = (float)(x + 1) / 24.0F;
         float x0 = t0 * length;
         float x1 = t1 * length;

         for (int i = 0; i < 10; i++) {
            float a0 = (float) (Math.PI * 2) * (float)i / 10.0F;
            float a1 = (float) (Math.PI * 2) * (float)(i + 1) / 10.0F;
            float r00 = handRadius(t0, baseRadius, time, seed, a0);
            float r01 = handRadius(t0, baseRadius, time, seed, a1);
            float r10 = handRadius(t1, baseRadius, time, seed, a0);
            float r11 = handRadius(t1, baseRadius, time, seed, a1);
            vertex(matrix, vc, x0, Mth.cos(a0) * r00, Mth.sin(a0) * r00, r, g, b, a);
            vertex(matrix, vc, x0, Mth.cos(a1) * r01, Mth.sin(a1) * r01, r, g, b, a);
            vertex(matrix, vc, x1, Mth.cos(a1) * r11, Mth.sin(a1) * r11, r, g, b, a);
            vertex(matrix, vc, x1, Mth.cos(a0) * r10, Mth.sin(a0) * r10, r, g, b, a);
         }
      }
   }

   private static float handRadius(float t, float base, float time, long seed, float angle) {
      float shape;
      if (t < 0.9F) {
         shape = smooth(Mth.clamp(t / 0.9F, 0.0F, 1.0F));
         shape = (float)Math.pow((double)shape, 0.58F);
      } else {
         shape = 1.0F - smooth(Mth.clamp((t - 0.9F) / 0.1F, 0.0F, 1.0F));
         shape = (float)Math.pow((double)shape, 0.72F);
      }

      float ripple = 1.0F
         + Mth.sin(time * 0.5F + t * 24.0F + angle * 3.0F + (float)(seed % 31L)) * 0.12F
         + Mth.sin(time * 0.31F - t * 17.0F + angle * 5.0F + (float)(seed % 17L)) * 0.08F;
      return base * shape * ripple;
   }

   private static void renderChronoBeamLayer(
      PoseStack poseStack, VertexConsumer vc, float length, float baseRadius, float r, float g, float b, float a, float time, long seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int z = 0; z < 36; z++) {
         float t0 = (float)z / 36.0F;
         float t1 = (float)(z + 1) / 36.0F;
         float z0 = t0 * length;
         float z1 = t1 * length;

         for (int i = 0; i < 18; i++) {
            float a0 = (float) (Math.PI * 2) * (float)i / 18.0F;
            float a1 = (float) (Math.PI * 2) * (float)(i + 1) / 18.0F;
            float r00 = beamRadius(t0, baseRadius, time, seed, a0);
            float r01 = beamRadius(t0, baseRadius, time, seed, a1);
            float r10 = beamRadius(t1, baseRadius, time, seed, a0);
            float r11 = beamRadius(t1, baseRadius, time, seed, a1);
            vertex(matrix, vc, Mth.cos(a0) * r00, Mth.sin(a0) * r00, z0, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a1) * r01, Mth.sin(a1) * r01, z0, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a1) * r11, Mth.sin(a1) * r11, z1, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a0) * r10, Mth.sin(a0) * r10, z1, r, g, b, a);
         }
      }
   }

   private static float beamRadius(float t, float base, float time, long seed, float angle) {
      float edge = Math.min(t, 1.0F - t);
      float taper = smooth(Mth.clamp(edge / 0.05F, 0.0F, 1.0F));
      float ripple = 1.0F
         + Mth.sin(time * 1.7F - t * 64.0F + angle * 4.0F + (float)(seed % 43L)) * 0.24F
         + Mth.sin(time * 1.15F - t * 91.0F + angle * 7.0F + (float)(seed % 29L)) * 0.16F
         + Mth.sin(time * 2.2F + t * 33.0F + angle * 2.0F + (float)(seed % 19L)) * 0.1F;
      return base * taper * ripple;
   }

   private static void renderClockTorusLayer(
      PoseStack poseStack, VertexConsumer vc, float major, float minor, float r, float g, float b, float a, float time, long seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int i = 0; i < 40; i++) {
         float u0 = (float) (Math.PI * 2) * (float)i / 40.0F;
         float u1 = (float) (Math.PI * 2) * (float)(i + 1) / 40.0F;

         for (int j = 0; j < 10; j++) {
            float v0 = (float) (Math.PI * 2) * (float)j / 10.0F;
            float v1 = (float) (Math.PI * 2) * (float)(j + 1) / 10.0F;
            Vec3 p00 = clockTorusPoint(u0, v0, major, minor, time, seed);
            Vec3 p01 = clockTorusPoint(u0, v1, major, minor, time, seed);
            Vec3 p11 = clockTorusPoint(u1, v1, major, minor, time, seed);
            Vec3 p10 = clockTorusPoint(u1, v0, major, minor, time, seed);
            vertex(matrix, vc, (float)p00.x, (float)p00.y, (float)p00.z, r, g, b, a);
            vertex(matrix, vc, (float)p01.x, (float)p01.y, (float)p01.z, r, g, b, a);
            vertex(matrix, vc, (float)p11.x, (float)p11.y, (float)p11.z, r, g, b, a);
            vertex(matrix, vc, (float)p10.x, (float)p10.y, (float)p10.z, r, g, b, a);
         }
      }
   }

   private static Vec3 clockTorusPoint(float u, float v, float major, float minor, float time, long seed) {
      float warp = 1.0F + Mth.sin(time * 0.42F + u * 5.0F + v * 2.0F + (float)(seed % 23L)) * 0.18F;
      float tube = minor * warp;
      float x = (major + tube * Mth.cos(v)) * Mth.cos(u);
      float y = (major + tube * Mth.cos(v)) * Mth.sin(u);
      float z = tube * Mth.sin(v);
      return new Vec3((double)x, (double)y, (double)z);
   }

   private static void renderBeamOriginTorus(
      PoseStack poseStack, VertexConsumer vc, float major, float minor, float r, float g, float b, float a, float time, long seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int i = 0; i < 40; i++) {
         float u0 = (float) (Math.PI * 2) * (float)i / 40.0F;
         float u1 = (float) (Math.PI * 2) * (float)(i + 1) / 40.0F;

         for (int j = 0; j < 10; j++) {
            float v0 = (float) (Math.PI * 2) * (float)j / 10.0F;
            float v1 = (float) (Math.PI * 2) * (float)(j + 1) / 10.0F;
            Vec3 p00 = beamTorusPoint(u0, v0, major, minor, time, seed);
            Vec3 p01 = beamTorusPoint(u0, v1, major, minor, time, seed);
            Vec3 p11 = beamTorusPoint(u1, v1, major, minor, time, seed);
            Vec3 p10 = beamTorusPoint(u1, v0, major, minor, time, seed);
            vertex(matrix, vc, (float)p00.x, (float)p00.y, (float)p00.z, r, g, b, a);
            vertex(matrix, vc, (float)p01.x, (float)p01.y, (float)p01.z, r, g, b, a);
            vertex(matrix, vc, (float)p11.x, (float)p11.y, (float)p11.z, r, g, b, a);
            vertex(matrix, vc, (float)p10.x, (float)p10.y, (float)p10.z, r, g, b, a);
         }
      }
   }

   private static Vec3 beamTorusPoint(float u, float v, float major, float minor, float time, long seed) {
      float warp = 1.0F + Mth.sin(time * 0.55F + u * 5.0F + v * 3.0F + (float)(seed % 23L)) * 0.2F;
      float tube = minor * warp;
      float x = (major + tube * Mth.cos(v)) * Mth.cos(u);
      float y = (major + tube * Mth.cos(v)) * Mth.sin(u);
      float z = tube * Mth.sin(v);
      return new Vec3((double)x, (double)y, (double)z);
   }

   private static void renderRippleSphere(
      PoseStack poseStack, VertexConsumer vc, float baseRadius, float rippleAmplitude, float time, float seed, float red, float green, float blue, float alpha
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int lat = 0; lat < 16; lat++) {
         float v0 = (float)lat / 16.0F;
         float v1 = (float)(lat + 1) / 16.0F;
         float phi0 = (v0 - 0.5F) * (float) Math.PI;
         float phi1 = (v1 - 0.5F) * (float) Math.PI;

         for (int lon = 0; lon < 32; lon++) {
            float u0 = (float)lon / 32.0F;
            float u1 = (float)(lon + 1) / 32.0F;
            float theta0 = u0 * (float) (Math.PI * 2);
            float theta1 = u1 * (float) (Math.PI * 2);
            float r00 = baseRadius + sphereRipple(theta0, phi0, time, seed) * rippleAmplitude;
            float r01 = baseRadius + sphereRipple(theta1, phi0, time, seed) * rippleAmplitude;
            float r10 = baseRadius + sphereRipple(theta0, phi1, time, seed) * rippleAmplitude;
            float r11 = baseRadius + sphereRipple(theta1, phi1, time, seed) * rippleAmplitude;
            float x00 = Mth.cos(theta0) * Mth.cos(phi0) * r00;
            float y00 = Mth.sin(phi0) * r00;
            float z00 = Mth.sin(theta0) * Mth.cos(phi0) * r00;
            float x01 = Mth.cos(theta1) * Mth.cos(phi0) * r01;
            float y01 = Mth.sin(phi0) * r01;
            float z01 = Mth.sin(theta1) * Mth.cos(phi0) * r01;
            float x10 = Mth.cos(theta0) * Mth.cos(phi1) * r10;
            float y10 = Mth.sin(phi1) * r10;
            float z10 = Mth.sin(theta0) * Mth.cos(phi1) * r10;
            float x11 = Mth.cos(theta1) * Mth.cos(phi1) * r11;
            float y11 = Mth.sin(phi1) * r11;
            float z11 = Mth.sin(theta1) * Mth.cos(phi1) * r11;
            vertex(matrix, vc, x00, y00, z00, red, green, blue, alpha);
            vertex(matrix, vc, x10, y10, z10, red, green, blue, alpha);
            vertex(matrix, vc, x11, y11, z11, red, green, blue, alpha);
            vertex(matrix, vc, x01, y01, z01, red, green, blue, alpha);
         }
      }
   }

   private static float sphereRipple(float theta, float phi, float time, float seed) {
      float wave1 = Mth.sin(theta * 5.0F + time * 0.95F + seed);
      float wave2 = Mth.sin(phi * 7.0F - time * 1.2F + seed * 1.7F);
      float wave3 = Mth.sin((theta + phi) * 9.0F + time * 0.72F + seed * 2.9F);
      float wave4 = Mth.sin((theta * 2.0F - phi * 3.0F) * 2.6F - time * 1.55F + seed * 0.8F);
      return (wave1 + wave2 * 0.75F + wave3 * 0.55F + wave4 * 0.45F) / 2.75F;
   }

   private static void renderClockLightning(Matrix4f matrix, VertexConsumer vc, float major, float tube, float time, long seedBase, float fade) {
      int arcs = Mth.clamp((int)Math.ceil((double)(major * 8.0F)), 5, 18);
      long timeGroup = (long)time / 2L;

      for (int i = 0; i < arcs; i++) {
         long seed = seedBase ^ (long)i * 44131L ^ timeGroup * 91815541L;
         RandomSource random = RandomSource.create(seed);
         double u0 = (float) (Math.PI * 2) * ((double)i / (double)arcs);
         double u1 = u0 + (double)((float) (Math.PI * 2) / (float)arcs) * (0.7 + random.nextDouble() * 0.8);
         double r0 = (double)major + (double)tube * (1.45 + random.nextDouble() * 0.9);
         double r1 = (double)major + (double)tube * (1.45 + random.nextDouble() * 0.9);
         Vec3 start = new Vec3(Math.cos(u0) * r0, Math.sin(u0) * r0, (random.nextDouble() - 0.5) * (double)tube * 2.0);
         Vec3 end = new Vec3(Math.cos(u1) * r1, Math.sin(u1) * r1, (random.nextDouble() - 0.5) * (double)tube * 2.0);
         ProceduralLightningRenderer.drawLayeredBolt(
            vc,
            matrix,
            Vec3.ZERO,
            start,
            end,
            4 + random.nextInt(4),
            (double)tube * 1.2,
            Math.max(0.018, (double)tube * 0.16),
            2,
            seed,
            255,
            255,
            255,
            Mth.clamp((int)(220.0F * fade), 0, 255)
         );
      }
   }

   private static void renderBeamLightning(Matrix4f matrix, VertexConsumer vc, float length, float radius, float time, long seedBase, float fade) {
      int arcs = Mth.clamp((int)Math.ceil((double)(length * 0.45F)), 5, 18);
      long timeGroup = (long)time / 2L;

      for (int i = 0; i < arcs; i++) {
         long seed = seedBase ^ (long)i * 91815541L ^ timeGroup * 31L;
         RandomSource random = RandomSource.create(seed);
         double a0 = random.nextDouble() * Math.PI * 2.0;
         double a1 = a0 + (random.nextDouble() - 0.5) * 1.6;
         double r0 = (double)radius * (1.15 + random.nextDouble() * 0.95);
         double r1 = (double)radius * (1.15 + random.nextDouble() * 0.95);
         double t0 = random.nextDouble() * 0.18;
         double t1 = 0.82 + random.nextDouble() * 0.18;
         Vec3 start = new Vec3(Math.cos(a0) * r0, Math.sin(a0) * r0, (double)length * t0);
         Vec3 end = new Vec3(Math.cos(a1) * r1, Math.sin(a1) * r1, (double)length * t1);
         ProceduralLightningRenderer.drawLayeredBolt(
            vc,
            matrix,
            Vec3.ZERO,
            start,
            end,
            Mth.clamp((int)(length * 0.45F), 5, 24),
            (double)radius * 0.9,
            Math.max(0.025, (double)radius * 0.075),
            2,
            seed,
            255,
            255,
            255,
            Mth.clamp((int)(230.0F * fade), 0, 255)
         );
      }
   }

   private static void renderSphereLightningWorld(PoseStack poseStack, VertexConsumer vc, Vec3 center, float radius, float time, long seedBase, float fade) {
      poseStack.pushPose();
      poseStack.translate(center.x, center.y, center.z);
      Matrix4f matrix = poseStack.last().pose();
      int arcs = Mth.clamp((int)Math.ceil((double)(radius * 2.0F)), 6, 18);
      long timeGroup = (long)time / 2L;

      for (int i = 0; i < arcs; i++) {
         long seed = seedBase ^ (long)i * 73428767L ^ timeGroup * 91815541L;
         RandomSource random = RandomSource.create(seed);
         Vec3 start = randomPointInSphere(random, (double)radius * 1.03);
         Vec3 end = randomPointInSphere(random, (double)radius * 1.03);
         ProceduralLightningRenderer.drawLayeredBolt(
            vc,
            matrix,
            Vec3.ZERO,
            start,
            end,
            3 + random.nextInt(5),
            (double)radius * 0.11,
            Math.max(0.022, (double)radius * 0.012),
            2,
            seed,
            255,
            255,
            255,
            Mth.clamp((int)(190.0F * fade), 0, 255)
         );
      }

      poseStack.popPose();
   }

   private static Vec3 randomPointInSphere(RandomSource random, double radius) {
      double x;
      double y;
      double z;
      do {
         x = random.nextDouble() * 2.0 - 1.0;
         y = random.nextDouble() * 2.0 - 1.0;
         z = random.nextDouble() * 2.0 - 1.0;
      } while (x * x + y * y + z * z > 1.0);

      return new Vec3(x * radius, y * radius, z * radius);
   }

   private static float fade(float age, int duration) {
      float intro = smooth(Mth.clamp(age / 3.0F, 0.0F, 1.0F));
      float outro = 1.0F - smooth(Mth.clamp((age - ((float)duration - 5.0F)) / 5.0F, 0.0F, 1.0F));
      return intro * outro;
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void vertex(Matrix4f matrix, VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a) {
      vc.vertex(matrix, x, y, z).color(r, g, b, a).endVertex();
   }

   private static final class BeamEffect {
      private final Vec3 start;
      private final Vec3 end;
      private final int duration;
      private final float radius;
      private final long seed;
      private int age = 0;

      private BeamEffect(ChronomancerVfxS2CPacket packet) {
         this.start = packet.a;
         this.end = packet.b;
         this.duration = Math.max(1, packet.duration);
         this.radius = packet.radius;
         this.seed = packet.seed;
      }
   }
}
