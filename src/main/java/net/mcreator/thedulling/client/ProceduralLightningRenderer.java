package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class ProceduralLightningRenderer {
   public static void drawJaggedBolt(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 start,
      Vec3 end,
      int segments,
      double jaggedness,
      double thickness,
      long seed,
      int r,
      int g,
      int b,
      int alpha
   ) {
      if (consumer != null && matrix != null && cameraPos != null && start != null && end != null) {
         if (!(start.distanceToSqr(end) < 1.0E-4)) {
            segments = Math.max(1, segments);
            alpha = clampColor(alpha);
            r = clampColor(r);
            g = clampColor(g);
            b = clampColor(b);
            RandomSource random = RandomSource.create(seed);
            Vec3 direction = end.subtract(start).normalize();
            Vec3 reference = Math.abs(direction.y) < 0.85 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 sideA = direction.cross(reference);
            if (sideA.lengthSqr() < 1.0E-5) {
               sideA = new Vec3(1.0, 0.0, 0.0);
            } else {
               sideA = sideA.normalize();
            }

            Vec3 sideB = direction.cross(sideA);
            if (sideB.lengthSqr() < 1.0E-5) {
               sideB = new Vec3(0.0, 0.0, 1.0);
            } else {
               sideB = sideB.normalize();
            }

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
               drawCameraFacingSegment(consumer, matrix, cameraPos, points.get(i), points.get(i + 1), thickness, r, g, b, alpha);
            }
         }
      }
   }

   public static void drawLayeredBolt(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 start,
      Vec3 end,
      int segments,
      double jaggedness,
      double thickness,
      int layers,
      long seed,
      int r,
      int g,
      int b,
      int alpha
   ) {
      layers = Math.max(1, layers);

      for (int i = 0; i < layers; i++) {
         double layerScale = 1.0 - (double)i * 0.28;
         if (layerScale < 0.25) {
            layerScale = 0.25;
         }

         int layerAlpha = (int)((double)alpha * layerScale);
         double layerThickness = thickness * layerScale;
         double layerJaggedness = jaggedness * (1.0 + (double)i * 0.18);
         drawJaggedBolt(consumer, matrix, cameraPos, start, end, segments, layerJaggedness, layerThickness, seed + (long)i * 991L, r, g, b, layerAlpha);
      }
   }

   private static void drawCameraFacingSegment(
      VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 from, Vec3 to, double thickness, int r, int g, int b, int alpha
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
         addVertex(consumer, matrix, v0, r, g, b, alpha);
         addVertex(consumer, matrix, v1, r, g, b, alpha);
         addVertex(consumer, matrix, v2, r, g, b, alpha);
         addVertex(consumer, matrix, v3, r, g, b, alpha);
      }
   }

   private static void addVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int r, int g, int b, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, alpha).endVertex();
   }

   private static int clampColor(int value) {
      return Math.max(0, Math.min(255, value));
   }
}
