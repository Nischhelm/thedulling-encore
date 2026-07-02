package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.LightningOrbLinkManager;
import net.mcreator.thedulling.entity.LightningOrbEntity;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public class LightningOrbRenderer {
   private static final int SPHERE_LAT_SEGMENTS = 12;
   private static final int SPHERE_LON_SEGMENTS = 24;

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            List<LightningOrbEntity> orbs = collectVisibleOrbs(level);
            if (!orbs.isEmpty()) {
               PoseStack poseStack = event.getPoseStack();
               Matrix4f matrix = poseStack.last().pose();
               Vec3 cameraPos = event.getCamera().getPosition();
               BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
               VertexConsumer consumer = bufferSource.getBuffer(DullingChargeRenderTypes.whiteLightning());
               float partialTick = event.getPartialTick();
               long gameTime = level.getGameTime();

               for (LightningOrbEntity orb : orbs) {
                  renderOrb(consumer, matrix, cameraPos, orb, partialTick, gameTime);
               }

               renderOrbLinks(level, consumer, matrix, cameraPos, orbs, partialTick, gameTime);
               bufferSource.endBatch(DullingChargeRenderTypes.whiteLightning());
            }
         }
      }
   }

   private static List<LightningOrbEntity> collectVisibleOrbs(ClientLevel level) {
      List<LightningOrbEntity> result = new ArrayList<>();

      for (Entity entity : level.entitiesForRendering()) {
         if (entity instanceof LightningOrbEntity) {
            LightningOrbEntity orb = (LightningOrbEntity)entity;
            if (!orb.isRemoved()) {
               result.add(orb);
            }
         }
      }

      return result;
   }

   private static void renderOrb(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, LightningOrbEntity orb, float partialTick, long gameTime) {
      Vec3 center = interpolatedCenter(orb, partialTick);
      if (orb.isExplodingVisual()) {
         renderExplosion(consumer, matrix, cameraPos, center, orb.getExplosionTicks());
      } else {
         drawSphere(consumer, matrix, cameraPos, center, 0.75, 120, 220, 255, 85);
         drawSphere(consumer, matrix, cameraPos, center, 0.375, 255, 255, 255, 255);
         renderInternalPlasma(consumer, matrix, cameraPos, center, orb.getId(), gameTime);
      }
   }

   private static void renderExplosion(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, int explosionTicks) {
      double progress = Mth.clamp((double)explosionTicks / 20.0, 0.0, 1.0);
      double radius = LightningOrbEntity.getExplosionRadius(explosionTicks);
      int alpha = Mth.clamp((int)Math.round(145.0 * (1.0 - progress)), 0, 145);
      if (alpha > 0 && !(radius <= 0.01)) {
         drawSphere(consumer, matrix, cameraPos, center, radius, 130, 225, 255, alpha);
      }
   }

   private static void renderInternalPlasma(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, int orbId, long gameTime) {
      int arcs = 8;

      for (int i = 0; i < arcs; i++) {
         long seed = (long)orbId * 91815541L + (long)i * 341873128712L + gameTime / 2L * 31L;
         RandomSource random = RandomSource.create(seed);
         Vec3 dir = randomUnitVector(random);
         Vec3 start = center.add(dir.scale(0.375 * (0.35 + random.nextDouble() * 0.45)));
         Vec3 end = center.add(dir.scale(0.66));
         drawJaggedBolt(consumer, matrix, cameraPos, start, end, 5 + random.nextInt(3), 0.11, 0.035, seed, 255, 255, 255, 235);
      }
   }

   private static void renderOrbLinks(
      ClientLevel level, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, List<LightningOrbEntity> allOrbs, float partialTick, long gameTime
   ) {
      List<LightningOrbEntity> active = new ArrayList<>();

      for (LightningOrbEntity orb : allOrbs) {
         if (orb.isActiveOrb()) {
            active.add(orb);
         }
      }

      if (active.size() >= 2) {
         for (int[] link : LightningOrbLinkManager.buildVisualLinks(active)) {
            Entity a = level.getEntity(link[0]);
            Entity b = level.getEntity(link[1]);
            if (a instanceof LightningOrbEntity) {
               LightningOrbEntity orbA = (LightningOrbEntity)a;
               if (b instanceof LightningOrbEntity orbB) {
                  Vec3 start = interpolatedCenter(orbA, partialTick);
                  Vec3 end = interpolatedCenter(orbB, partialTick);
                  drawJaggedBolt(
                     consumer,
                     matrix,
                     cameraPos,
                     start,
                     end,
                     Mth.clamp((int)Math.ceil(start.distanceTo(end) * 2.5), 5, 18),
                     0.16,
                     0.055,
                     pairSeed(orbA.getId(), orbB.getId(), gameTime / 2L),
                     255,
                     255,
                     255,
                     255
                  );
                  drawJaggedBolt(
                     consumer,
                     matrix,
                     cameraPos,
                     start,
                     end,
                     Mth.clamp((int)Math.ceil(start.distanceTo(end) * 2.5), 5, 18),
                     0.1,
                     0.026,
                     pairSeed(orbA.getId(), orbB.getId(), gameTime / 2L) + 991L,
                     190,
                     235,
                     255,
                     230
                  );
               }
            }
         }
      }
   }

   private static Vec3 interpolatedCenter(LightningOrbEntity orb, float partialTick) {
      double x = Mth.lerp((double)partialTick, orb.xOld, orb.getX());
      double y = Mth.lerp((double)partialTick, orb.yOld, orb.getY()) + 0.75;
      double z = Mth.lerp((double)partialTick, orb.zOld, orb.getZ());
      return new Vec3(x, y, z);
   }

   private static void drawSphere(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, double radius, int red, int green, int blue, int alpha) {
      for (int lat = 0; lat < 12; lat++) {
         double theta0 = (-Math.PI / 2) + Math.PI * (double)lat / 12.0;
         double theta1 = (-Math.PI / 2) + Math.PI * (double)(lat + 1) / 12.0;

         for (int lon = 0; lon < 24; lon++) {
            double phi0 = (Math.PI * 2) * (double)lon / 24.0;
            double phi1 = (Math.PI * 2) * (double)(lon + 1) / 24.0;
            Vec3 v00 = spherePoint(center, radius, theta0, phi0).subtract(cameraPos);
            Vec3 v01 = spherePoint(center, radius, theta0, phi1).subtract(cameraPos);
            Vec3 v11 = spherePoint(center, radius, theta1, phi1).subtract(cameraPos);
            Vec3 v10 = spherePoint(center, radius, theta1, phi0).subtract(cameraPos);
            addVertex(consumer, matrix, v00, red, green, blue, alpha);
            addVertex(consumer, matrix, v01, red, green, blue, alpha);
            addVertex(consumer, matrix, v11, red, green, blue, alpha);
            addVertex(consumer, matrix, v10, red, green, blue, alpha);
         }
      }
   }

   private static Vec3 spherePoint(Vec3 center, double radius, double theta, double phi) {
      double y = Math.sin(theta) * radius;
      double ring = Math.cos(theta) * radius;
      return center.add(Math.cos(phi) * ring, y, Math.sin(phi) * ring);
   }

   private static Vec3 randomUnitVector(RandomSource random) {
      double y = random.nextDouble() * 2.0 - 1.0;
      double angle = random.nextDouble() * Math.PI * 2.0;
      double ring = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      return new Vec3(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
   }

   private static void drawJaggedBolt(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 start,
      Vec3 end,
      int segments,
      double jaggedness,
      double thickness,
      long seed,
      int red,
      int green,
      int blue,
      int alpha
   ) {
      if (!(start.distanceToSqr(end) < 1.0E-4)) {
         RandomSource random = RandomSource.create(seed);
         Vec3 direction = end.subtract(start).normalize();
         Vec3 reference = Math.abs(direction.y) < 0.85 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
         Vec3 sideA = direction.cross(reference).normalize();
         Vec3 sideB = direction.cross(sideA).normalize();
         List<Vec3> points = new ArrayList<>();
         points.add(start);

         for (int i = 1; i < segments; i++) {
            double t = (double)i / (double)segments;
            Vec3 base = start.lerp(end, t);
            double taper = Math.sin(t * Math.PI);
            double offsetA = (random.nextDouble() * 2.0 - 1.0) * jaggedness * taper;
            double offsetB = (random.nextDouble() * 2.0 - 1.0) * jaggedness * taper;
            points.add(base.add(sideA.scale(offsetA)).add(sideB.scale(offsetB)));
         }

         points.add(end);

         for (int i = 0; i < points.size() - 1; i++) {
            drawCameraFacingSegment(consumer, matrix, cameraPos, points.get(i), points.get(i + 1), thickness, red, green, blue, alpha);
         }
      }
   }

   private static void drawCameraFacingSegment(
      VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 from, Vec3 to, double thickness, int red, int green, int blue, int alpha
   ) {
      Vec3 segment = to.subtract(from);
      if (!(segment.lengthSqr() < 1.0E-5)) {
         Vec3 middle = from.add(to).scale(0.5);
         Vec3 toCamera = cameraPos.subtract(middle);
         Vec3 normal = segment.cross(toCamera);
         if (normal.lengthSqr() < 1.0E-5) {
            normal = new Vec3(0.0, 1.0, 0.0);
         } else {
            normal = normal.normalize();
         }

         Vec3 offset = normal.scale(thickness * 0.5);
         Vec3 v0 = from.add(offset).subtract(cameraPos);
         Vec3 v1 = to.add(offset).subtract(cameraPos);
         Vec3 v2 = to.subtract(offset).subtract(cameraPos);
         Vec3 v3 = from.subtract(offset).subtract(cameraPos);
         addVertex(consumer, matrix, v0, red, green, blue, alpha);
         addVertex(consumer, matrix, v1, red, green, blue, alpha);
         addVertex(consumer, matrix, v2, red, green, blue, alpha);
         addVertex(consumer, matrix, v3, red, green, blue, alpha);
      }
   }

   private static void addVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int red, int green, int blue, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(red, green, blue, alpha).endVertex();
   }

   private static long pairSeed(int a, int b, long timeGroup) {
      int min = Math.min(a, b);
      int max = Math.max(a, b);
      return (long)min * 341873128712L ^ (long)max * 132897987541L ^ timeGroup * 91815541L;
   }
}
