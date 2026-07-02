package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.UniverseBeamS2CPacket;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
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
import org.joml.Matrix4f;
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public final class UniverseBeamClientRenderer {
   private static final double TWO_PI = Math.PI * 2;
   private static final int STAR_ABSORB_TICKS = 210;
   private static final int BEAM_START_TICKS = 210;
   private static final int BEAM_TICKS = 300;
   private static final int TOTAL_TICKS = 510;
   private static final int STAR_COUNT = 42;
   private static final double STARFIELD_RADIUS = 128.0;
   private static final double BEAM_LENGTH = 256.0;
   private static final double BEAM_RADIUS = 5.0;
   private static final double BEAM_END_RADIUS_MULTIPLIER = 1.35;
   private static final double BEAM_FUNNEL_LENGTH = 5.0;
   private static final double BEAM_TRACK_SPEED_PER_TICK = 0.2;
   private static final int STAR_LAT = 10;
   private static final int STAR_LON = 16;
   private static final int CORE_LAT = 14;
   private static final int CORE_LON = 24;
   private static final int BEAM_RADIAL_SEGMENTS = 32;
   private static final int BEAM_LENGTH_SEGMENTS = 56;
   private static final List<UniverseBeamClientRenderer.ClientAttack> ATTACKS = new ArrayList<>();
   private static final RenderType UNIVERSE_RENDER_TYPE = RenderType.create(
      "thedulling_universe_beam",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      524288,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$positionColorShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$translucentTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setDepthTestState(RenderStateShardAccessor.thedulling$lequalDepthTest())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorWrite())
         .createCompositeState(false)
   );

   private UniverseBeamClientRenderer() {
   }

   public static void handlePacket(UniverseBeamS2CPacket msg) {
      if (msg != null && msg.origin != null && msg.initialTargetPoint != null) {
         ATTACKS.add(new UniverseBeamClientRenderer.ClientAttack(msg.attackId, msg.origin, msg.targetEntityId, msg.initialTargetPoint, msg.seed, msg.side));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level == null) {
            ATTACKS.clear();
         } else {
            Iterator<UniverseBeamClientRenderer.ClientAttack> iterator = ATTACKS.iterator();

            while (iterator.hasNext()) {
               UniverseBeamClientRenderer.ClientAttack attack = iterator.next();
               attack.tick(level);
               if (attack.age > 515) {
                  iterator.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && !ATTACKS.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 cameraPos = event.getCamera().getPosition();
            float partialTick = event.getPartialTick();
            float time = (float)level.getGameTime() + partialTick;
            BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(UNIVERSE_RENDER_TYPE);

            for (UniverseBeamClientRenderer.ClientAttack attack : ATTACKS) {
               renderAttack(level, poseStack, consumer, cameraPos, attack, partialTick, time);
            }

            bufferSource.endBatch(UNIVERSE_RENDER_TYPE);
         }
      }
   }

   private static void renderAttack(
      ClientLevel level,
      PoseStack poseStack,
      VertexConsumer consumer,
      Vec3 cameraPos,
      UniverseBeamClientRenderer.ClientAttack attack,
      float partialTick,
      float time
   ) {
      float age = (float)attack.age + partialTick;
      renderCentralCore(poseStack, consumer, cameraPos, attack, age, time);
      if (age < 210.0F) {
         renderStars(poseStack, consumer, cameraPos, attack, age, time);
      }

      if (age >= 210.0F && age <= 510.0F) {
         renderBeam(level, poseStack, consumer, cameraPos, attack, age, partialTick, time);
      }
   }

   private static void renderCentralCore(
      PoseStack poseStack, VertexConsumer consumer, Vec3 cameraPos, UniverseBeamClientRenderer.ClientAttack attack, float age, float time
   ) {
      float alpha = lifetimeFade(age, 510.0F);
      if (!(alpha <= 0.001F)) {
         Vec3 renderPos = attack.origin.subtract(cameraPos);
         poseStack.pushPose();
         poseStack.translate(renderPos.x, renderPos.y, renderPos.z);
         poseStack.mulPose(Axis.YP.rotationDegrees(time * 7.0F));
         poseStack.mulPose(Axis.XP.rotationDegrees(time * 5.0F));
         float pulse = 1.0F + Mth.sin(time * 0.82F) * 0.09F;
         float beamCharge = age >= 210.0F ? 1.0F : smooth(Mth.clamp(age / 210.0F, 0.0F, 1.0F));
         drawRippleSphere(
            poseStack, consumer, 0.5F * pulse, 14, 24, 1.0F, 1.0F, 1.0F, alpha, time, 0.115F + 0.055F * beamCharge, 1.75F, (float)attack.seed * 1.0E-4F
         );
         drawRippleSphere(
            poseStack, consumer, 0.82F * pulse, 14, 24, 0.58F, 0.76F, 1.0F, 0.3F * alpha, time + 13.0F, 0.16F, 2.35F, (float)attack.seed * 2.0E-4F + 4.0F
         );
         poseStack.popPose();
      }
   }

   private static void renderStars(
      PoseStack poseStack, VertexConsumer consumer, Vec3 cameraPos, UniverseBeamClientRenderer.ClientAttack attack, float age, float time
   ) {
      float lifeAlpha = lifetimeFade(age, 210.0F);
      if (!(lifeAlpha <= 0.001F)) {
         float p = Mth.clamp(age / 210.0F, 0.0F, 1.0F);

         for (UniverseBeamClientRenderer.Star star : attack.stars) {
            Vec3 offset = star.currentOffset(age, p);
            double currentDistance = offset.length();
            float collapseScale = smooth((float)Mth.clamp(currentDistance / Math.max(0.15, star.radius * 3.5), 0.0, 1.0));
            float sizeScale = lifeAlpha * collapseScale;
            if (!(sizeScale <= 0.01F)) {
               Vec3 worldPos = attack.origin.add(offset);
               Vec3 renderPos = worldPos.subtract(cameraPos);
               poseStack.pushPose();
               poseStack.translate(renderPos.x, renderPos.y, renderPos.z);
               poseStack.mulPose(Axis.YP.rotationDegrees((float)((double)time * star.selfSpinSpeed + (double)star.phaseDegrees)));
               poseStack.mulPose(Axis.XP.rotationDegrees((float)((double)star.tiltDegrees + (double)time * star.selfSpinSpeed * 0.35)));
               float radius = (float)star.radius * sizeScale;
               drawRippleSphere(
                  poseStack,
                  consumer,
                  radius * 1.18F,
                  10,
                  16,
                  star.color.r,
                  star.color.g,
                  star.color.b,
                  star.coronaAlpha * sizeScale,
                  time,
                  0.075F,
                  0.92F,
                  (float)star.seed * 4.0E-4F
               );
               drawRippleSphere(
                  poseStack, consumer, radius, 10, 16, 1.0F, 1.0F, 1.0F, 1.0F * sizeScale, time + 9.0F, 0.052F, 0.78F, (float)star.seed * 7.0E-4F + 2.0F
               );
               if (star.type == UniverseBeamClientRenderer.StarType.NEUTRON) {
                  drawPulsarRibbons(poseStack, consumer, radius, sizeScale, time, star.seed);
               }

               poseStack.popPose();
            }
         }
      }
   }

   private static void renderBeam(
      ClientLevel level,
      PoseStack poseStack,
      VertexConsumer consumer,
      Vec3 cameraPos,
      UniverseBeamClientRenderer.ClientAttack attack,
      float attackAge,
      float partialTick,
      float time
   ) {
      float beamAge = attackAge - 210.0F;
      float alpha = lifetimeFade(beamAge, 300.0F);
      if (!(alpha <= 0.001F)) {
         Vec3 aim = attack.prevAimPoint.lerp(attack.aimPoint, (double)partialTick);
         Vec3 direction = safeDirection(attack.origin, aim);
         Vec3 end = attack.origin.add(direction.scale(256.0));
         Vec3 startRender = attack.origin.subtract(cameraPos);
         Vec3 endRender = end.subtract(cameraPos);
         Vec3 delta = endRender.subtract(startRender);
         float length = (float)delta.length();
         if (!(length <= 0.01F)) {
            poseStack.pushPose();
            poseStack.translate(startRender.x, startRender.y, startRender.z);
            Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
            poseStack.mulPose(rotation);
            renderPrismaticBeamLayer(poseStack, consumer, length, 5.0F, 0.32F * alpha, time, attack.seed, 0.04F, 0.05F);
            renderPrismaticBeamLayer(poseStack, consumer, length, 4.25F, 0.46F * alpha, time + 7.0F, attack.seed + 991L, 0.1F, 0.075F);
            renderWhiteBeamLayer(poseStack, consumer, length, 2.75F, 0.72F * alpha, time + 13.0F, attack.seed + 331L, 0.085F);
            renderWhiteBeamLayer(poseStack, consumer, length, 1.35F, 1.0F * alpha, time + 19.0F, attack.seed + 773L, 0.04F);
            poseStack.popPose();
         }
      }
   }

   private static void renderPrismaticBeamLayer(
      PoseStack poseStack, VertexConsumer consumer, float length, float layerRadius, float alpha, float time, long seed, float whiteMix, float rippleStrength
   ) {
      if (!(alpha <= 0.001F) && !(layerRadius <= 0.001F)) {
         Matrix4f matrix = poseStack.last().pose();

         for (int seg = 0; seg < 56; seg++) {
            float t0 = (float)seg / 56.0F;
            float t1 = (float)(seg + 1) / 56.0F;

            for (int radial = 0; radial < 32; radial++) {
               float u0 = (float)radial / 32.0F;
               float u1 = (float)(radial + 1) / 32.0F;
               addBeamVertex(consumer, matrix, length, layerRadius, u0, t0, alpha, time, seed, true, whiteMix, rippleStrength);
               addBeamVertex(consumer, matrix, length, layerRadius, u1, t0, alpha, time, seed, true, whiteMix, rippleStrength);
               addBeamVertex(consumer, matrix, length, layerRadius, u1, t1, alpha, time, seed, true, whiteMix, rippleStrength);
               addBeamVertex(consumer, matrix, length, layerRadius, u0, t1, alpha, time, seed, true, whiteMix, rippleStrength);
            }
         }
      }
   }

   private static void renderWhiteBeamLayer(
      PoseStack poseStack, VertexConsumer consumer, float length, float layerRadius, float alpha, float time, long seed, float rippleStrength
   ) {
      if (!(alpha <= 0.001F) && !(layerRadius <= 0.001F)) {
         Matrix4f matrix = poseStack.last().pose();

         for (int seg = 0; seg < 56; seg++) {
            float t0 = (float)seg / 56.0F;
            float t1 = (float)(seg + 1) / 56.0F;

            for (int radial = 0; radial < 32; radial++) {
               float u0 = (float)radial / 32.0F;
               float u1 = (float)(radial + 1) / 32.0F;
               addBeamVertex(consumer, matrix, length, layerRadius, u0, t0, alpha, time, seed, false, 1.0F, rippleStrength);
               addBeamVertex(consumer, matrix, length, layerRadius, u1, t0, alpha, time, seed, false, 1.0F, rippleStrength);
               addBeamVertex(consumer, matrix, length, layerRadius, u1, t1, alpha, time, seed, false, 1.0F, rippleStrength);
               addBeamVertex(consumer, matrix, length, layerRadius, u0, t1, alpha, time, seed, false, 1.0F, rippleStrength);
            }
         }
      }
   }

   private static void addBeamVertex(
      VertexConsumer consumer,
      Matrix4f matrix,
      float length,
      float layerRadius,
      float u,
      float t,
      float alpha,
      float time,
      long seed,
      boolean prismatic,
      float whiteMix,
      float rippleStrength
   ) {
      float z = t * length;
      float funnel = smooth(Mth.clamp(z / 5.0F, 0.0F, 1.0F));
      float widen = Mth.lerp(t, 1.0F, 1.35F);
      float flow = z * 0.115F - time * 1.85F;
      float twist = t * 8.25F + time * 0.085F + (float)(seed & 255L) * 0.013F;
      float angle = u * (float) (Math.PI * 2) + twist;
      float rippleA = Mth.sin(flow + u * (float) (Math.PI * 2) * 3.0F + (float)seed * 1.3E-4F);
      float rippleB = Mth.sin(z * 0.27F - time * 2.55F + u * (float) (Math.PI * 2) * 7.0F + (float)seed * 3.1E-4F);
      float rippleC = Mth.sin(t * 38.0F + angle * 2.0F - time * 1.25F);
      float ripple = (rippleA * 0.45F + rippleB * 0.35F + rippleC * 0.2F) * rippleStrength;
      float radius = layerRadius * funnel * widen * (1.0F + ripple);
      float x = Mth.cos(angle) * radius;
      float y = Mth.sin(angle) * radius;
      UniverseBeamClientRenderer.ColorData color;
      if (prismatic) {
         float hue = positiveUnit(t * 1.65F + u * 0.72F - time * 0.035F + (float)(seed & 1023L) * 9.0E-4F);
         color = hsv(hue, 0.72F, 1.0F).mixToWhite(whiteMix);
      } else {
         float hot = 0.92F + 0.08F * Mth.sin(flow * 0.6F + angle * 1.5F);
         color = new UniverseBeamClientRenderer.ColorData(hot, hot, 1.0F);
      }

      consumer.vertex(matrix, x, y, z).color(color.r, color.g, color.b, alpha).endVertex();
   }

   private static void drawRippleSphere(
      PoseStack poseStack,
      VertexConsumer consumer,
      float baseRadius,
      int latSteps,
      int lonSteps,
      float r,
      float g,
      float b,
      float alpha,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      if (!(baseRadius <= 0.001F) && !(alpha <= 0.001F)) {
         Matrix4f matrix = poseStack.last().pose();

         for (int lat = 0; lat < latSteps; lat++) {
            float v0 = (float)lat / (float)latSteps;
            float v1 = (float)(lat + 1) / (float)latSteps;

            for (int lon = 0; lon < lonSteps; lon++) {
               float u0 = (float)lon / (float)lonSteps;
               float u1 = (float)(lon + 1) / (float)lonSteps;
               addSphereVertex(consumer, matrix, baseRadius, u0, v0, r, g, b, alpha, time, rippleStrength, rippleSpeed, seed);
               addSphereVertex(consumer, matrix, baseRadius, u0, v1, r, g, b, alpha, time, rippleStrength, rippleSpeed, seed);
               addSphereVertex(consumer, matrix, baseRadius, u1, v1, r, g, b, alpha, time, rippleStrength, rippleSpeed, seed);
               addSphereVertex(consumer, matrix, baseRadius, u1, v0, r, g, b, alpha, time, rippleStrength, rippleSpeed, seed);
            }
         }
      }
   }

   private static void addSphereVertex(
      VertexConsumer consumer,
      Matrix4f matrix,
      float baseRadius,
      float u,
      float v,
      float r,
      float g,
      float b,
      float alpha,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      float phi = (v - 0.5F) * (float) Math.PI;
      float theta = u * (float) (Math.PI * 2);
      float nx = Mth.cos(theta) * Mth.cos(phi);
      float ny = Mth.sin(phi);
      float nz = Mth.sin(theta) * Mth.cos(phi);
      float rippleA = Mth.sin(theta * 5.0F + phi * 4.0F - time * rippleSpeed + seed);
      float rippleB = Mth.sin(theta * 9.0F - phi * 7.0F + time * rippleSpeed * 1.38F + seed * 0.42F);
      float rippleC = Mth.sin((nx - ny + nz) * 13.0F - time * rippleSpeed * 1.9F + seed * 1.7F);
      float ripple = (rippleA * 0.46F + rippleB * 0.34F + rippleC * 0.2F) * rippleStrength;
      float radius = baseRadius * (1.0F + ripple);
      float crest = Mth.clamp(ripple / Math.max(0.001F, rippleStrength), 0.0F, 1.0F);
      float finalR = Mth.clamp(r + crest * 0.08F, 0.0F, 1.0F);
      float finalG = Mth.clamp(g + crest * 0.08F, 0.0F, 1.0F);
      float finalB = Mth.clamp(b + crest * 0.08F, 0.0F, 1.0F);
      consumer.vertex(matrix, nx * radius, ny * radius, nz * radius).color(finalR, finalG, finalB, alpha).endVertex();
   }

   private static void drawPulsarRibbons(PoseStack poseStack, VertexConsumer consumer, float radius, float alpha, float time, long seed) {
      drawOnePulsarRibbon(poseStack, consumer, radius, alpha, time, seed, 1.0F);
      drawOnePulsarRibbon(poseStack, consumer, radius, alpha, time, seed + 51L, -1.0F);
   }

   private static void drawOnePulsarRibbon(PoseStack poseStack, VertexConsumer consumer, float radius, float alpha, float time, long seed, float sign) {
      Matrix4f matrix = poseStack.last().pose();
      int segments = 18;
      float width = radius * 0.26F;
      Vec3[] left = new Vec3[segments + 1];
      Vec3[] right = new Vec3[segments + 1];
      float[] alphas = new float[segments + 1];

      for (int i = 0; i <= segments; i++) {
         float t = (float)i / (float)segments;
         float y = sign * radius * Mth.lerp(t, 0.65F, 3.25F);
         float ring = radius * Mth.lerp(t, 0.16F, 0.52F);
         float angle = sign * (time * 0.55F + t * (float) (Math.PI * 2) * 2.65F + (float)seed * 0.003F);
         Vec3 center = new Vec3((double)(Mth.cos(angle) * ring), (double)y, (double)(Mth.sin(angle) * ring));
         Vec3 outward = new Vec3((double)Mth.cos(angle), 0.0, (double)Mth.sin(angle));
         if (outward.lengthSqr() < 1.0E-6) {
            outward = new Vec3(1.0, 0.0, 0.0);
         } else {
            outward = outward.normalize();
         }

         float taper = Mth.sin(t * (float) Math.PI);
         Vec3 offset = outward.scale((double)(width * taper));
         left[i] = center.add(offset);
         right[i] = center.subtract(offset);
         alphas[i] = alpha * taper * 0.82F;
      }

      for (int i = 0; i < segments; i++) {
         if (!(alphas[i] <= 0.001F) || !(alphas[i + 1] <= 0.001F)) {
            addLocalVertex(consumer, matrix, left[i], 0.4F, 0.76F, 1.0F, alphas[i]);
            addLocalVertex(consumer, matrix, left[i + 1], 0.7F, 0.92F, 1.0F, alphas[i + 1]);
            addLocalVertex(consumer, matrix, right[i + 1], 0.7F, 0.92F, 1.0F, alphas[i + 1]);
            addLocalVertex(consumer, matrix, right[i], 0.4F, 0.76F, 1.0F, alphas[i]);
         }
      }
   }

   private static void addLocalVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, float r, float g, float b, float a) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, a).endVertex();
   }

   private static Vec3 safeDirection(Vec3 from, Vec3 to) {
      Vec3 delta = to.subtract(from);
      return delta.lengthSqr() < 1.0E-7 ? new Vec3(1.0, 0.0, 0.0) : delta.normalize();
   }

   private static Vec3 entityCenter(Entity entity, float partialTick) {
      if (entity == null) {
         return Vec3.ZERO;
      } else {
         double x = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
         double y = Mth.lerp((double)partialTick, entity.yOld, entity.getY()) + (double)entity.getBbHeight() * 0.5;
         double z = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
         return new Vec3(x, y, z);
      }
   }

   private static Vec3 rotateAroundY(Vec3 vector, double radians) {
      double cos = Math.cos(radians);
      double sin = Math.sin(radians);
      return new Vec3(vector.x * cos - vector.z * sin, vector.y, vector.x * sin + vector.z * cos);
   }

   private static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double radians) {
      if (axis.lengthSqr() < 1.0E-7) {
         return vector;
      } else {
         Vec3 n = axis.normalize();
         double cos = Math.cos(radians);
         double sin = Math.sin(radians);
         Vec3 termA = vector.scale(cos);
         Vec3 termB = n.cross(vector).scale(sin);
         Vec3 termC = n.scale(n.dot(vector) * (1.0 - cos));
         return termA.add(termB).add(termC);
      }
   }

   private static Vec3 randomUnitVector(RandomSource random) {
      double y = random.nextDouble() * 2.0 - 1.0;
      double angle = random.nextDouble() * (Math.PI * 2);
      double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      return new Vec3(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
   }

   private static double randomRange(RandomSource random, double min, double max) {
      return min + random.nextDouble() * (max - min);
   }

   private static float randomRange(RandomSource random, float min, float max) {
      return min + random.nextFloat() * (max - min);
   }

   private static float lifetimeFade(float age, float duration) {
      float in = smooth(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
      float out = smooth(Mth.clamp((duration - age) / 5.0F, 0.0F, 1.0F));
      return Mth.clamp(Math.min(in, out), 0.0F, 1.0F);
   }

   private static float smooth(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float positiveUnit(float value) {
      float result = value - (float)Mth.floor(value);
      return result < 0.0F ? result + 1.0F : result;
   }

   private static UniverseBeamClientRenderer.ColorData hsv(float h, float s, float v) {
      h = positiveUnit(h);
      s = Mth.clamp(s, 0.0F, 1.0F);
      v = Mth.clamp(v, 0.0F, 1.0F);
      float c = v * s;
      float x = c * (1.0F - Math.abs(h * 6.0F % 2.0F - 1.0F));
      float m = v - c;
      float r;
      float g;
      float b;
      if (h < 0.16666667F) {
         r = c;
         g = x;
         b = 0.0F;
      } else if (h < 0.33333334F) {
         r = x;
         g = c;
         b = 0.0F;
      } else if (h < 0.5F) {
         r = 0.0F;
         g = c;
         b = x;
      } else if (h < 0.6666667F) {
         r = 0.0F;
         g = x;
         b = c;
      } else if (h < 0.8333333F) {
         r = x;
         g = 0.0F;
         b = c;
      } else {
         r = c;
         g = 0.0F;
         b = x;
      }

      return new UniverseBeamClientRenderer.ColorData(r + m, g + m, b + m);
   }

   private static List<UniverseBeamClientRenderer.Star> generateStars(long seed) {
      RandomSource random = RandomSource.create(seed);
      List<UniverseBeamClientRenderer.Star> stars = new ArrayList<>();
      int attempts = 0;
      int maxAttempts = 5040;

      while (stars.size() < 42 && attempts++ < maxAttempts) {
         UniverseBeamClientRenderer.StarType type = rollStarType(random);
         double radius = type.randomRadius(random);
         Vec3 direction = randomUnitVector(random);
         double distance = randomRange(random, 14.0 + radius, 128.0 - radius);
         Vec3 offset = direction.scale(distance);
         boolean overlaps = false;
         Iterator orbitAxis = stars.iterator();

         while (true) {
            if (orbitAxis.hasNext()) {
               UniverseBeamClientRenderer.Star existing = (UniverseBeamClientRenderer.Star)orbitAxis.next();
               double required = (radius + existing.radius) * 1.65 + 1.0;
               if (!(offset.distanceToSqr(existing.initialOffset) < required * required)) {
                  continue;
               }

               overlaps = true;
            }

            if (!overlaps) {
               Vec3 orbitAxisx = randomUnitVector(random);
               if (orbitAxisx.lengthSqr() < 1.0E-7) {
                  orbitAxisx = new Vec3(0.0, 1.0, 0.0);
               }

               stars.add(
                  new UniverseBeamClientRenderer.Star(
                     type,
                     offset,
                     radius,
                     type.color,
                     type.coronaAlpha,
                     orbitAxisx,
                     randomRange(random, type.minOrbitSpeed, type.maxOrbitSpeed) * (random.nextBoolean() ? 1.0 : -1.0),
                     randomRange(random, 0.8, 3.3),
                     random.nextLong(),
                     randomRange(random, 0.0F, 360.0F),
                     randomRange(random, -35.0F, 35.0F)
                  )
               );
            }
            break;
         }
      }

      return stars;
   }

   private static UniverseBeamClientRenderer.StarType rollStarType(RandomSource random) {
      float roll = random.nextFloat();
      if (roll < 0.3F) {
         return UniverseBeamClientRenderer.StarType.RED_DWARF;
      } else if (roll < 0.56F) {
         return UniverseBeamClientRenderer.StarType.YELLOW_DWARF;
      } else if (roll < 0.72F) {
         return UniverseBeamClientRenderer.StarType.ORANGE_DWARF;
      } else if (roll < 0.84F) {
         return UniverseBeamClientRenderer.StarType.SCARLET_GIANT;
      } else {
         return roll < 0.94F ? UniverseBeamClientRenderer.StarType.BLUE_GIANT : UniverseBeamClientRenderer.StarType.NEUTRON;
      }
   }

   private static final class ClientAttack {
      private final UUID id;
      private final Vec3 origin;
      private final int targetEntityId;
      private final Vec3 initialTargetPoint;
      private final long seed;
      private final int side;
      private final List<UniverseBeamClientRenderer.Star> stars;
      private Vec3 aimPoint;
      private Vec3 prevAimPoint;
      private Vec3 lastKnownTargetPoint;
      private int age = 0;

      private ClientAttack(UUID id, Vec3 origin, int targetEntityId, Vec3 initialTargetPoint, long seed, int side) {
         this.id = id;
         this.origin = origin;
         this.targetEntityId = targetEntityId;
         this.initialTargetPoint = initialTargetPoint;
         this.seed = seed;
         this.side = side;
         this.lastKnownTargetPoint = initialTargetPoint;
         this.aimPoint = computeInitialAimPoint(origin, initialTargetPoint, side);
         this.prevAimPoint = this.aimPoint;
         this.stars = UniverseBeamClientRenderer.generateStars(seed);
      }

      private void tick(ClientLevel level) {
         this.prevAimPoint = this.aimPoint;
         if (this.age >= 210 && this.age < 510) {
            Entity target = level.getEntity(this.targetEntityId);
            if (target != null && !target.isRemoved() && target.isAlive()) {
               this.lastKnownTargetPoint = UniverseBeamClientRenderer.entityCenter(target, 1.0F);
            }

            Vec3 delta = this.lastKnownTargetPoint.subtract(this.aimPoint);
            double distance = delta.length();
            if (!(distance <= 0.2) && !(distance < 1.0E-6)) {
               this.aimPoint = this.aimPoint.add(delta.scale(0.2 / distance));
            } else {
               this.aimPoint = this.lastKnownTargetPoint;
            }
         }

         this.age++;
      }

      private static Vec3 computeInitialAimPoint(Vec3 origin, Vec3 targetPoint, int side) {
         Vec3 baseDirection = UniverseBeamClientRenderer.safeDirection(origin, targetPoint);
         double distance = Math.max(1.0, origin.distanceTo(targetPoint));
         double minimumAngle = Math.asin(Mth.clamp(6.5 / distance, 0.0, 0.95));
         double angle = Math.max(Math.toRadians(30.0), minimumAngle);
         Vec3 rotated = UniverseBeamClientRenderer.rotateAroundY(baseDirection, angle * (double)side);
         if (rotated.lengthSqr() < 1.0E-7) {
            rotated = new Vec3((double)side, 0.0, 0.0);
         }

         return origin.add(rotated.normalize().scale(distance));
      }
   }

   private static final class ColorData {
      private final float r;
      private final float g;
      private final float b;

      private ColorData(float r, float g, float b) {
         this.r = Mth.clamp(r, 0.0F, 1.0F);
         this.g = Mth.clamp(g, 0.0F, 1.0F);
         this.b = Mth.clamp(b, 0.0F, 1.0F);
      }

      private UniverseBeamClientRenderer.ColorData mixToWhite(float amount) {
         float t = Mth.clamp(amount, 0.0F, 1.0F);
         return new UniverseBeamClientRenderer.ColorData(Mth.lerp(t, this.r, 1.0F), Mth.lerp(t, this.g, 1.0F), Mth.lerp(t, this.b, 1.0F));
      }
   }

   private static final class Star {
      private final UniverseBeamClientRenderer.StarType type;
      private final Vec3 initialOffset;
      private final double radius;
      private final UniverseBeamClientRenderer.ColorData color;
      private final float coronaAlpha;
      private final Vec3 orbitAxis;
      private final double orbitSpeed;
      private final double collapseExponent;
      private final long seed;
      private final float phaseDegrees;
      private final float tiltDegrees;
      private final double selfSpinSpeed;

      private Star(
         UniverseBeamClientRenderer.StarType type,
         Vec3 initialOffset,
         double radius,
         UniverseBeamClientRenderer.ColorData color,
         float coronaAlpha,
         Vec3 orbitAxis,
         double orbitSpeed,
         double collapseExponent,
         long seed,
         float phaseDegrees,
         float tiltDegrees
      ) {
         this.type = type;
         this.initialOffset = initialOffset;
         this.radius = radius;
         this.color = color;
         this.coronaAlpha = coronaAlpha;
         this.orbitAxis = orbitAxis;
         this.orbitSpeed = orbitSpeed;
         this.collapseExponent = collapseExponent;
         this.seed = seed;
         this.phaseDegrees = phaseDegrees;
         this.tiltDegrees = tiltDegrees;
         this.selfSpinSpeed = type == UniverseBeamClientRenderer.StarType.NEUTRON ? 16.0 : randomSpinFromSeed(seed);
      }

      private Vec3 currentOffset(float age, float progress) {
         double distanceUnit = Mth.clamp(this.initialOffset.length() / 128.0, 0.0, 1.0);
         double exponent = Mth.lerp(distanceUnit, 0.58, this.collapseExponent);
         double collapse = Math.pow((double)UniverseBeamClientRenderer.smooth(progress), exponent);
         double scale = Math.max(0.0, 1.0 - collapse);
         Vec3 orbited = UniverseBeamClientRenderer.rotateAroundAxis(this.initialOffset, this.orbitAxis, (double)age * this.orbitSpeed);
         return orbited.scale(scale);
      }

      private static double randomSpinFromSeed(long seed) {
         long bits = Math.abs(seed % 1000L);
         return 1.5 + (double)bits / 1000.0 * 4.0;
      }
   }

   private static enum StarType {
      RED_DWARF(new UniverseBeamClientRenderer.ColorData(1.0F, 0.16F, 0.07F), 0.34F, 0.45, 0.95, 0.01, 0.022),
      YELLOW_DWARF(new UniverseBeamClientRenderer.ColorData(1.0F, 0.78F, 0.18F), 0.3F, 1.15, 1.85, 0.007, 0.017),
      ORANGE_DWARF(new UniverseBeamClientRenderer.ColorData(1.0F, 0.42F, 0.08F), 0.32F, 1.35, 2.35, 0.006, 0.015),
      SCARLET_GIANT(new UniverseBeamClientRenderer.ColorData(1.0F, 0.2F, 0.06F), 0.26F, 3.3, 5.8, 0.004, 0.01),
      BLUE_GIANT(new UniverseBeamClientRenderer.ColorData(0.3F, 0.64F, 1.0F), 0.3F, 3.8, 6.65, 0.004, 0.009),
      NEUTRON(new UniverseBeamClientRenderer.ColorData(0.56F, 0.82F, 1.0F), 0.42F, 0.35, 0.58, 0.018, 0.034);

      private final UniverseBeamClientRenderer.ColorData color;
      private final float coronaAlpha;
      private final double minRadius;
      private final double maxRadius;
      private final double minOrbitSpeed;
      private final double maxOrbitSpeed;

      private StarType(
         UniverseBeamClientRenderer.ColorData color, float coronaAlpha, double minRadius, double maxRadius, double minOrbitSpeed, double maxOrbitSpeed
      ) {
         this.color = color;
         this.coronaAlpha = coronaAlpha;
         this.minRadius = minRadius;
         this.maxRadius = maxRadius;
         this.minOrbitSpeed = minOrbitSpeed;
         this.maxOrbitSpeed = maxOrbitSpeed;
      }

      private double randomRadius(RandomSource random) {
         return UniverseBeamClientRenderer.randomRange(random, this.minRadius, this.maxRadius);
      }
   }
}
