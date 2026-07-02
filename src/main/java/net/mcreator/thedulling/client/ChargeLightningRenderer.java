package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.ChargeLightningStateS2CPacket;
import net.mcreator.thedulling.EnragementClient;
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
public class ChargeLightningRenderer {
   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            if (!ClientChargeLightningState.chargedIds().isEmpty() || !ClientChargeLightningState.links().isEmpty()) {
               PoseStack poseStack = event.getPoseStack();
               Matrix4f matrix = poseStack.last().pose();
               Vec3 cameraPos = event.getCamera().getPosition();
               BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
               VertexConsumer consumer = bufferSource.getBuffer(DullingChargeRenderTypes.whiteLightning());
               float partialTick = event.getPartialTick();
               long gameTime = level.getGameTime();
               renderLinks(level, consumer, matrix, cameraPos, partialTick, gameTime);
               renderChargedEntityArcs(level, consumer, matrix, cameraPos, partialTick, gameTime);
               bufferSource.endBatch(DullingChargeRenderTypes.whiteLightning());
            }
         }
      }
   }

   private static void renderLinks(ClientLevel level, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, float partialTick, long gameTime) {
      for (ChargeLightningStateS2CPacket.LinkData link : ClientChargeLightningState.links()) {
         Entity a = level.getEntity(link.aId);
         Entity b = level.getEntity(link.bId);
         if (a != null && b != null) {
            boolean enragedLink = EnragementClient.isEnraged(a) && EnragementClient.isEnraged(b);
            int red = 255;
            int green = enragedLink ? 35 : 255;
            int blue = enragedLink ? 35 : 255;
            Vec3 start = interpolatedCenter(a, partialTick);
            Vec3 end = interpolatedCenter(b, partialTick);
            double distance = start.distanceTo(end);
            double sizeScale = (double)Math.max(Math.max(a.getBbWidth(), a.getBbHeight()), Math.max(b.getBbWidth(), b.getBbHeight()));
            int segments = Mth.clamp((int)Math.ceil(distance * 2.5), 5, 18);
            long baseSeed = pairSeed(link.aId, link.bId, gameTime / 2L);
            drawJaggedBolt(
               consumer, matrix, cameraPos, start, end, segments, 0.16 + sizeScale * 0.05, 0.055 + sizeScale * 0.012, baseSeed, red, green, blue, 255
            );
            drawJaggedBolt(
               consumer, matrix, cameraPos, start, end, segments, 0.1 + sizeScale * 0.035, 0.025 + sizeScale * 0.006, baseSeed + 991L, red, green, blue, 255
            );
         }
      }
   }

   private static void renderChargedEntityArcs(ClientLevel level, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, float partialTick, long gameTime) {
      for (int entityId : ClientChargeLightningState.chargedIds()) {
         Entity entity = level.getEntity(entityId);
         if (entity != null) {
            boolean enraged = EnragementClient.isEnraged(entity);
            int red = 255;
            int green = enraged ? 35 : 255;
            int blue = enraged ? 35 : 255;
            Vec3 center = interpolatedCenter(entity, partialTick);
            double size = (double)Math.max(entity.getBbWidth(), entity.getBbHeight());
            int arcCount = Mth.clamp((int)Math.ceil(size * 2.25), 3, 8);

            for (int i = 0; i < arcCount; i++) {
               long seed = (long)entity.getId() * 73428767L + (long)i * 91815541L + gameTime / 2L * 31L;
               RandomSource random = RandomSource.create(seed);
               Vec3 start = randomBodyPoint(entity, center, random);
               Vec3 end = randomBodyPoint(entity, center, random);
               int segments = Mth.clamp(3 + random.nextInt(4), 3, 6);
               drawJaggedBolt(consumer, matrix, cameraPos, start, end, segments, 0.1 * size, 0.018 + size * 0.014, seed + 481L, red, green, blue, 220);
            }
         }
      }
   }

   private static Vec3 interpolatedCenter(Entity entity, float partialTick) {
      double x = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
      double y = Mth.lerp((double)partialTick, entity.yOld, entity.getY()) + (double)entity.getBbHeight() * 0.5;
      double z = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
      return new Vec3(x, y, z);
   }

   private static Vec3 randomBodyPoint(Entity entity, Vec3 center, RandomSource random) {
      double radius = Math.max(0.18, (double)entity.getBbWidth() * 0.55);
      double halfHeight = Math.max(0.18, (double)entity.getBbHeight() * 0.48);
      double angle = random.nextDouble() * Math.PI * 2.0;
      double y = (random.nextDouble() * 2.0 - 1.0) * halfHeight;
      double edgeScale = 0.75 + random.nextDouble() * 0.35;
      return center.add(Math.cos(angle) * radius * edgeScale, y, Math.sin(angle) * radius * edgeScale);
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
