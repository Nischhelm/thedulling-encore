package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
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

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class LaserWallClientRenderer {
   private static final List<LaserWallClientRenderer.ClientWall> ACTIVE = new ArrayList<>();

   public static void addInstance(
      double x,
      double y,
      double z,
      double forwardX,
      double forwardZ,
      int count,
      double spacing,
      double speedPerTick,
      int lifetimeTicks,
      int fadeInTicks,
      int riseTicks,
      int beamExtendTicks,
      int fadeOutTicks,
      double riseHeight,
      double beamLength,
      double sphereRadius,
      double beamRadius
   ) {
      Vec3 forward = new Vec3(forwardX, 0.0, forwardZ);
      if (forward.lengthSqr() < 1.0E-6) {
         forward = new Vec3(0.0, 0.0, 1.0);
      }

      forward = forward.normalize();
      ACTIVE.add(
         new LaserWallClientRenderer.ClientWall(
            new Vec3(x, y, z),
            forward,
            new Vec3(-forward.z, 0.0, forward.x),
            count,
            spacing,
            speedPerTick,
            lifetimeTicks,
            fadeInTicks,
            riseTicks,
            beamExtendTicks,
            fadeOutTicks,
            riseHeight,
            beamLength,
            sphereRadius,
            beamRadius
         )
      );
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (Minecraft.getInstance().level == null) {
            ACTIVE.clear();
         } else {
            Iterator<LaserWallClientRenderer.ClientWall> it = ACTIVE.iterator();

            while (it.hasNext()) {
               LaserWallClientRenderer.ClientWall wall = it.next();
               wall.age++;
               if (wall.age >= wall.lifetimeTicks) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         if (!ACTIVE.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
               Camera camera = event.getCamera();
               Vec3 camPos = camera.getPosition();
               PoseStack poseStack = event.getPoseStack();
               BufferSource buffer = mc.renderBuffers().bufferSource();
               VertexConsumer vc = buffer.getBuffer(LaserWallRenderTypes.PROCEDURAL_FULLBRIGHT);
               poseStack.pushPose();
               poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

               for (LaserWallClientRenderer.ClientWall wall : ACTIVE) {
                  renderWall(poseStack, vc, wall, event.getPartialTick());
               }

               poseStack.popPose();
               buffer.endBatch(LaserWallRenderTypes.PROCEDURAL_FULLBRIGHT);
            }
         }
      }
   }

   private static void renderWall(PoseStack poseStack, VertexConsumer vc, LaserWallClientRenderer.ClientWall wall, float partialTick) {
      double age = (double)((float)wall.age + partialTick);
      double alphaMul = getAlpha(wall, age);
      if (!(alphaMul <= 0.001)) {
         double rise = getRise(wall, age);
         double beamLength = getBeamLength(wall, age);
         double forwardDistance = getForwardDistance(wall, age);
         double halfCount = (double)(wall.count - 1) * 0.5;

         for (int i = 0; i < wall.count; i++) {
            double lateral = ((double)i - halfCount) * wall.spacing;
            Vec3 spherePos = wall.origin.add(wall.right.scale(lateral)).add(wall.forward.scale(forwardDistance)).add(0.0, rise, 0.0);
            renderLaserUnit(poseStack, vc, spherePos, beamLength, wall, age, alphaMul);
         }
      }
   }

   private static void renderLaserUnit(
      PoseStack poseStack, VertexConsumer vc, Vec3 spherePos, double beamLength, LaserWallClientRenderer.ClientWall wall, double age, double alphaMul
   ) {
      double pulse = 1.0 + 0.06 * Math.sin(age * 0.55);
      double sphereRadius = wall.sphereRadius * pulse;
      double beamRadius = wall.beamRadius * (1.0 + 0.03 * Math.sin(age * 0.8));
      renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 1.18, 0.4F, 0.18F, 0.88F, (float)(0.14 * alphaMul));
      renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 1.03, 0.25F, 0.3F, 1.0F, (float)(0.2 * alphaMul));
      renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 0.88, 0.55F, 0.38F, 1.0F, (float)(0.24 * alphaMul));
      renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 0.68, 0.9F, 0.9F, 1.0F, (float)(0.3 * alphaMul));
      renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 0.48, 1.0F, 1.0F, 1.0F, (float)(0.38 * alphaMul));
      if (!(beamLength <= 0.001)) {
         double coneHeight = Math.min(0.7, beamLength * 0.25);
         double bodyLength = Math.max(0.0, beamLength - coneHeight * 2.0);
         double topY = spherePos.y;
         double bodyTopY = topY - coneHeight;
         double bodyBottomY = bodyTopY - bodyLength;
         double bottomY = topY - beamLength;
         renderCylinderLayer(poseStack, vc, spherePos.x, bodyTopY, spherePos.z, beamRadius * 1.4, bodyBottomY, 0.3F, 0.2F, 1.0F, (float)(0.1 * alphaMul));
         renderCylinderLayer(poseStack, vc, spherePos.x, bodyTopY, spherePos.z, beamRadius * 1.18, bodyBottomY, 0.48F, 0.24F, 1.0F, (float)(0.16 * alphaMul));
         renderCylinderLayer(poseStack, vc, spherePos.x, bodyTopY, spherePos.z, beamRadius * 0.96, bodyBottomY, 0.72F, 0.5F, 1.0F, (float)(0.22 * alphaMul));
         renderCylinderLayer(poseStack, vc, spherePos.x, bodyTopY, spherePos.z, beamRadius * 0.62, bodyBottomY, 1.0F, 1.0F, 1.0F, (float)(0.3 * alphaMul));
         renderConeLayer(
            poseStack, vc, spherePos.x, topY, spherePos.z, beamRadius * 0.08, bodyTopY, beamRadius * 1.18, 0.65F, 0.38F, 1.0F, (float)(0.18 * alphaMul)
         );
         renderConeLayer(
            poseStack, vc, spherePos.x, topY, spherePos.z, beamRadius * 0.04, bodyTopY, beamRadius * 0.62, 1.0F, 1.0F, 1.0F, (float)(0.24 * alphaMul)
         );
         renderConeLayer(
            poseStack, vc, spherePos.x, bodyBottomY, spherePos.z, beamRadius * 1.18, bottomY, beamRadius * 0.02, 0.65F, 0.38F, 1.0F, (float)(0.18 * alphaMul)
         );
         renderConeLayer(
            poseStack, vc, spherePos.x, bodyBottomY, spherePos.z, beamRadius * 0.62, bottomY, beamRadius * 0.01, 1.0F, 1.0F, 1.0F, (float)(0.24 * alphaMul)
         );
         renderRippleBands(poseStack, vc, spherePos.x, topY, spherePos.z, beamLength, beamRadius, age, alphaMul);
      }
   }

   private static void renderRippleBands(
      PoseStack poseStack, VertexConsumer vc, double x, double topY, double z, double beamLength, double beamRadius, double age, double alphaMul
   ) {
      int bands = 4;

      for (int i = 0; i < bands; i++) {
         double cycle = (age * 0.1 + (double)i / (double)bands) % 1.0;
         double centerY = topY - cycle * beamLength;
         double halfThickness = 0.08;
         double radius = beamRadius * (1.55 + 0.12 * Math.sin(age * 0.8 + (double)i));
         renderCylinderLayer(poseStack, vc, x, centerY + halfThickness, z, radius, centerY - halfThickness, 0.7F, 0.4F, 1.0F, (float)(0.14 * alphaMul));
      }
   }

   private static double getAlpha(LaserWallClientRenderer.ClientWall wall, double age) {
      double alpha = 1.0;
      if (age < (double)wall.fadeInTicks) {
         alpha *= Mth.clamp(age / (double)wall.fadeInTicks, 0.0, 1.0);
      }

      int fadeStart = wall.lifetimeTicks - wall.fadeOutTicks;
      if (age > (double)fadeStart) {
         alpha *= Mth.clamp(((double)wall.lifetimeTicks - age) / (double)wall.fadeOutTicks, 0.0, 1.0);
      }

      return alpha;
   }

   private static double getRise(LaserWallClientRenderer.ClientWall wall, double age) {
      if (age <= (double)wall.fadeInTicks) {
         return 0.0;
      } else {
         double start = (double)wall.fadeInTicks;
         double end = (double)(wall.fadeInTicks + wall.riseTicks);
         if (age >= end) {
            return wall.riseHeight;
         } else {
            double p = (age - start) / (double)wall.riseTicks;
            return wall.riseHeight * easeOutCubic(p);
         }
      }
   }

   private static double getBeamLength(LaserWallClientRenderer.ClientWall wall, double age) {
      double start = (double)(wall.fadeInTicks + wall.riseTicks);
      double end = start + (double)wall.beamExtendTicks;
      if (age <= start) {
         return 0.0;
      } else if (age >= end) {
         return wall.beamLength;
      } else {
         double p = (age - start) / (double)wall.beamExtendTicks;
         return wall.beamLength * easeOutCubic(p);
      }
   }

   private static double getForwardDistance(LaserWallClientRenderer.ClientWall wall, double age) {
      double moveStart = (double)(wall.fadeInTicks + wall.riseTicks + wall.beamExtendTicks);
      return age <= moveStart ? 0.0 : (age - moveStart) * wall.speedPerTick;
   }

   private static double easeOutCubic(double x) {
      double inv = 1.0 - x;
      return 1.0 - inv * inv * inv;
   }

   private static void renderSphereLayer(PoseStack poseStack, VertexConsumer vc, Vec3 center, double radius, float r, float g, float b, float a) {
      int latSteps = 12;
      int lonSteps = 16;

      for (int lat = 0; lat < latSteps; lat++) {
         double theta1 = Math.PI * (double)lat / (double)latSteps - (Math.PI / 2);
         double theta2 = Math.PI * (double)(lat + 1) / (double)latSteps - (Math.PI / 2);
         double y1 = Math.sin(theta1);
         double y2 = Math.sin(theta2);
         double rr1 = Math.cos(theta1);
         double rr2 = Math.cos(theta2);

         for (int lon = 0; lon < lonSteps; lon++) {
            double phi1 = (Math.PI * 2) * (double)lon / (double)lonSteps;
            double phi2 = (Math.PI * 2) * (double)(lon + 1) / (double)lonSteps;
            Vec3 p1 = new Vec3(Math.cos(phi1) * rr1, y1, Math.sin(phi1) * rr1).scale(radius).add(center);
            Vec3 p2 = new Vec3(Math.cos(phi2) * rr1, y1, Math.sin(phi2) * rr1).scale(radius).add(center);
            Vec3 p3 = new Vec3(Math.cos(phi2) * rr2, y2, Math.sin(phi2) * rr2).scale(radius).add(center);
            Vec3 p4 = new Vec3(Math.cos(phi1) * rr2, y2, Math.sin(phi1) * rr2).scale(radius).add(center);
            addQuad(poseStack, vc, p1, p2, p3, p4, r, g, b, a);
         }
      }
   }

   private static void renderCylinderLayer(
      PoseStack poseStack, VertexConsumer vc, double x, double topY, double z, double radius, double bottomY, float r, float g, float b, float a
   ) {
      int steps = 20;

      for (int i = 0; i < steps; i++) {
         double a1 = (Math.PI * 2) * (double)i / (double)steps;
         double a2 = (Math.PI * 2) * (double)(i + 1) / (double)steps;
         Vec3 p1 = new Vec3(x + Math.cos(a1) * radius, topY, z + Math.sin(a1) * radius);
         Vec3 p2 = new Vec3(x + Math.cos(a2) * radius, topY, z + Math.sin(a2) * radius);
         Vec3 p3 = new Vec3(x + Math.cos(a2) * radius, bottomY, z + Math.sin(a2) * radius);
         Vec3 p4 = new Vec3(x + Math.cos(a1) * radius, bottomY, z + Math.sin(a1) * radius);
         addQuad(poseStack, vc, p1, p2, p3, p4, r, g, b, a);
      }
   }

   private static void renderConeLayer(
      PoseStack poseStack,
      VertexConsumer vc,
      double x,
      double topY,
      double z,
      double topRadius,
      double bottomY,
      double bottomRadius,
      float r,
      float g,
      float b,
      float a
   ) {
      int steps = 20;

      for (int i = 0; i < steps; i++) {
         double ang1 = (Math.PI * 2) * (double)i / (double)steps;
         double ang2 = (Math.PI * 2) * (double)(i + 1) / (double)steps;
         Vec3 p1 = new Vec3(x + Math.cos(ang1) * topRadius, topY, z + Math.sin(ang1) * topRadius);
         Vec3 p2 = new Vec3(x + Math.cos(ang2) * topRadius, topY, z + Math.sin(ang2) * topRadius);
         Vec3 p3 = new Vec3(x + Math.cos(ang2) * bottomRadius, bottomY, z + Math.sin(ang2) * bottomRadius);
         Vec3 p4 = new Vec3(x + Math.cos(ang1) * bottomRadius, bottomY, z + Math.sin(ang1) * bottomRadius);
         addQuad(poseStack, vc, p1, p2, p3, p4, r, g, b, a);
      }
   }

   private static void addQuad(PoseStack poseStack, VertexConsumer vc, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4, float r, float g, float b, float a) {
      Matrix4f mat = poseStack.last().pose();
      vc.vertex(mat, (float)p1.x, (float)p1.y, (float)p1.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p2.x, (float)p2.y, (float)p2.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p3.x, (float)p3.y, (float)p3.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p4.x, (float)p4.y, (float)p4.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p4.x, (float)p4.y, (float)p4.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p3.x, (float)p3.y, (float)p3.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p2.x, (float)p2.y, (float)p2.z).color(r, g, b, a).endVertex();
      vc.vertex(mat, (float)p1.x, (float)p1.y, (float)p1.z).color(r, g, b, a).endVertex();
   }

   private static class ClientWall {
      private final Vec3 origin;
      private final Vec3 forward;
      private final Vec3 right;
      private final int count;
      private final double spacing;
      private final double speedPerTick;
      private final int lifetimeTicks;
      private final int fadeInTicks;
      private final int riseTicks;
      private final int beamExtendTicks;
      private final int fadeOutTicks;
      private final double riseHeight;
      private final double beamLength;
      private final double sphereRadius;
      private final double beamRadius;
      private int age = 0;

      private ClientWall(
         Vec3 origin,
         Vec3 forward,
         Vec3 right,
         int count,
         double spacing,
         double speedPerTick,
         int lifetimeTicks,
         int fadeInTicks,
         int riseTicks,
         int beamExtendTicks,
         int fadeOutTicks,
         double riseHeight,
         double beamLength,
         double sphereRadius,
         double beamRadius
      ) {
         this.origin = origin;
         this.forward = forward;
         this.right = right;
         this.count = Math.max(1, count);
         this.spacing = spacing;
         this.speedPerTick = speedPerTick;
         this.lifetimeTicks = lifetimeTicks;
         this.fadeInTicks = fadeInTicks;
         this.riseTicks = riseTicks;
         this.beamExtendTicks = beamExtendTicks;
         this.fadeOutTicks = fadeOutTicks;
         this.riseHeight = riseHeight;
         this.beamLength = beamLength;
         this.sphereRadius = sphereRadius;
         this.beamRadius = beamRadius;
      }
   }
}
