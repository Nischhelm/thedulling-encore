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

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public class CrossBeamClientRenderer {
   private static final List<CrossBeamClientRenderer.ClientCrossBeam> ACTIVE = new ArrayList<>();

   public static void addInstance(
      int ownerId,
      double targetX,
      double targetY,
      double targetZ,
      double sphereYOffset,
      double sphereRadius,
      double beamRange,
      double beamRadius,
      int fadeInTicks,
      int beamIntroTicks,
      int sweepTicks,
      int fadeOutTicks
   ) {
      ACTIVE.add(
         new CrossBeamClientRenderer.ClientCrossBeam(
            ownerId,
            new Vec3(targetX, targetY, targetZ),
            sphereYOffset,
            sphereRadius,
            beamRange,
            beamRadius,
            fadeInTicks,
            beamIntroTicks,
            sweepTicks,
            fadeOutTicks
         )
      );
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE.clear();
         } else {
            Iterator<CrossBeamClientRenderer.ClientCrossBeam> it = ACTIVE.iterator();

            while (it.hasNext()) {
               CrossBeamClientRenderer.ClientCrossBeam beam = it.next();
               beam.age++;
               Entity owner = beam.ownerId >= 0 ? mc.level.getEntity(beam.ownerId) : null;
               if (owner != null) {
                  Vec3 anchor = owner.position().add(0.0, beam.sphereYOffset, 0.0);
                  if (!beam.initialized) {
                     beam.smoothedSpherePos = anchor;
                     beam.initialized = true;
                  } else {
                     beam.smoothedSpherePos = beam.smoothedSpherePos.lerp(anchor, 0.25);
                  }
               }

               if (beam.age >= beam.totalTicks()) {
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

               for (CrossBeamClientRenderer.ClientCrossBeam beam : ACTIVE) {
                  renderEffect(poseStack, vc, beam, event.getPartialTick());
               }

               poseStack.popPose();
               buffer.endBatch(LaserWallRenderTypes.PROCEDURAL_FULLBRIGHT);
            }
         }
      }
   }

   private static void renderEffect(PoseStack poseStack, VertexConsumer vc, CrossBeamClientRenderer.ClientCrossBeam beam, float partialTick) {
      double age = (double)((float)beam.age + partialTick);
      double alphaMul = getOverallAlpha(beam, age);
      if (!(alphaMul <= 0.001)) {
         Vec3 spherePos = beam.smoothedSpherePos;
         if (!beam.initialized) {
            spherePos = beam.frozenTargetPoint.add(0.0, beam.sphereYOffset, 0.0);
         }

         double pulse = 1.0 + 0.06 * Math.sin(age * 0.55);
         double sphereRadius = beam.sphereRadius * pulse;
         renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 1.18, 0.4F, 0.18F, 0.88F, (float)(0.14 * alphaMul));
         renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 1.03, 0.25F, 0.3F, 1.0F, (float)(0.2 * alphaMul));
         renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 0.88, 0.55F, 0.38F, 1.0F, (float)(0.24 * alphaMul));
         renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 0.68, 0.9F, 0.9F, 1.0F, (float)(0.3 * alphaMul));
         renderSphereLayer(poseStack, vc, spherePos, sphereRadius * 0.48, 1.0F, 1.0F, 1.0F, (float)(0.38 * alphaMul));
         if (!(age < (double)beam.fadeInTicks)) {
            double beamAge = age - (double)beam.fadeInTicks;
            double introProgress = Mth.clamp(beamAge / (double)beam.beamIntroTicks, 0.0, 1.0);
            double sweepProgress = Mth.clamp((beamAge - (double)beam.beamIntroTicks) / (double)beam.sweepTicks, 0.0, 1.0);
            Vec3 targetPoint = beam.frozenTargetPoint;
            Vec3 toTarget = targetPoint.subtract(spherePos);
            if (!(toTarget.lengthSqr() < 1.0E-8)) {
               Vec3 targetDir = toTarget.normalize();
               double targetDistance = toTarget.length();
               Vec3 flatToTarget = new Vec3(toTarget.x, 0.0, toTarget.z);
               Vec3 forwardBase;
               if (flatToTarget.lengthSqr() < 1.0E-8) {
                  forwardBase = new Vec3(1.0, 0.0, 0.0);
               } else {
                  forwardBase = flatToTarget.normalize();
               }

               Vec3 rightBase = new Vec3(-forwardBase.z, 0.0, forwardBase.x);
               renderPivotBeam(
                  poseStack,
                  vc,
                  spherePos,
                  forwardBase,
                  targetDir,
                  beam.beamRange,
                  targetDistance,
                  beam.beamRadius,
                  introProgress,
                  sweepProgress,
                  age,
                  alphaMul
               );
               renderPivotBeam(
                  poseStack,
                  vc,
                  spherePos,
                  forwardBase.scale(-1.0),
                  targetDir,
                  beam.beamRange,
                  targetDistance,
                  beam.beamRadius,
                  introProgress,
                  sweepProgress,
                  age,
                  alphaMul
               );
               renderPivotBeam(
                  poseStack, vc, spherePos, rightBase, targetDir, beam.beamRange, targetDistance, beam.beamRadius, introProgress, sweepProgress, age, alphaMul
               );
               renderPivotBeam(
                  poseStack,
                  vc,
                  spherePos,
                  rightBase.scale(-1.0),
                  targetDir,
                  beam.beamRange,
                  targetDistance,
                  beam.beamRadius,
                  introProgress,
                  sweepProgress,
                  age,
                  alphaMul
               );
            }
         }
      }
   }

   private static void renderPivotBeam(
      PoseStack poseStack,
      VertexConsumer vc,
      Vec3 spherePos,
      Vec3 initialDir,
      Vec3 targetDir,
      double beamRange,
      double targetDistance,
      double beamRadius,
      double introProgress,
      double sweepProgress,
      double age,
      double alphaMul
   ) {
      Vec3 dir = initialDir.lerp(targetDir, sweepProgress);
      if (!(dir.lengthSqr() < 1.0E-8)) {
         dir = dir.normalize();
         double length;
         if (introProgress < 1.0) {
            length = beamRange * introProgress;
         } else {
            length = (double)Mth.lerp((float)sweepProgress, (float)beamRange, (float)targetDistance);
         }

         if (!(length <= 0.001)) {
            Vec3 beamEnd = spherePos.add(dir.scale(length));
            renderBeamSegment(poseStack, vc, spherePos, beamEnd, beamRadius, age, alphaMul);
            renderRippleBands(poseStack, vc, spherePos, beamEnd, beamRadius, age, alphaMul);
         }
      }
   }

   private static void renderBeamSegment(PoseStack poseStack, VertexConsumer vc, Vec3 start, Vec3 end, double beamRadius, double age, double alphaMul) {
      Vec3 diff = end.subtract(start);
      double length = diff.length();
      if (!(length <= 0.001)) {
         Vec3 dir = diff.normalize();
         double coneLen = Math.min(0.7, length * 0.25);
         Vec3 bodyStart = start.add(dir.scale(coneLen));
         Vec3 bodyEnd = end.subtract(dir.scale(coneLen));
         renderTubeLayer(poseStack, vc, bodyStart, bodyEnd, beamRadius * 1.4, beamRadius * 1.4, 0.3F, 0.2F, 1.0F, (float)(0.1 * alphaMul));
         renderTubeLayer(poseStack, vc, bodyStart, bodyEnd, beamRadius * 1.18, beamRadius * 1.18, 0.48F, 0.24F, 1.0F, (float)(0.16 * alphaMul));
         renderTubeLayer(poseStack, vc, bodyStart, bodyEnd, beamRadius * 0.96, beamRadius * 0.96, 0.72F, 0.5F, 1.0F, (float)(0.22 * alphaMul));
         renderTubeLayer(poseStack, vc, bodyStart, bodyEnd, beamRadius * 0.62, beamRadius * 0.62, 1.0F, 1.0F, 1.0F, (float)(0.3 * alphaMul));
         renderTubeLayer(poseStack, vc, start, bodyStart, beamRadius * 0.02, beamRadius * 1.18, 0.65F, 0.38F, 1.0F, (float)(0.18 * alphaMul));
         renderTubeLayer(poseStack, vc, start, bodyStart, beamRadius * 0.01, beamRadius * 0.62, 1.0F, 1.0F, 1.0F, (float)(0.24 * alphaMul));
         renderTubeLayer(poseStack, vc, bodyEnd, end, beamRadius * 1.18, beamRadius * 0.02, 0.65F, 0.38F, 1.0F, (float)(0.18 * alphaMul));
         renderTubeLayer(poseStack, vc, bodyEnd, end, beamRadius * 0.62, beamRadius * 0.01, 1.0F, 1.0F, 1.0F, (float)(0.24 * alphaMul));
      }
   }

   private static void renderRippleBands(PoseStack poseStack, VertexConsumer vc, Vec3 innerTip, Vec3 outerTip, double beamRadius, double age, double alphaMul) {
      Vec3 diff = outerTip.subtract(innerTip);
      double length = diff.length();
      if (!(length <= 0.001)) {
         int bands = 4;

         for (int i = 0; i < bands; i++) {
            double cycle = (age * 0.1 + (double)i / (double)bands) % 1.0;
            Vec3 bandCenter = outerTip.lerp(innerTip, cycle);
            Vec3 dir = diff.normalize();
            double halfThickness = 0.08;
            double radius = beamRadius * (1.55 + 0.12 * Math.sin(age * 0.8 + (double)i));
            Vec3 bandStart = bandCenter.subtract(dir.scale(halfThickness));
            Vec3 bandEnd = bandCenter.add(dir.scale(halfThickness));
            renderTubeLayer(poseStack, vc, bandStart, bandEnd, radius, radius, 0.7F, 0.4F, 1.0F, (float)(0.14 * alphaMul));
         }
      }
   }

   private static double getOverallAlpha(CrossBeamClientRenderer.ClientCrossBeam beam, double age) {
      double alpha = 1.0;
      if (age < (double)beam.fadeInTicks) {
         alpha *= Mth.clamp(age / (double)beam.fadeInTicks, 0.0, 1.0);
      }

      double fadeOutStart = (double)(beam.totalTicks() - beam.fadeOutTicks);
      if (age > fadeOutStart) {
         alpha *= Mth.clamp(((double)beam.totalTicks() - age) / (double)beam.fadeOutTicks, 0.0, 1.0);
      }

      return alpha;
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

   private static void renderTubeLayer(
      PoseStack poseStack, VertexConsumer vc, Vec3 start, Vec3 end, double startRadius, double endRadius, float r, float g, float b, float a
   ) {
      Vec3 axis = end.subtract(start);
      if (!(axis.lengthSqr() <= 1.0E-8)) {
         Vec3 dir = axis.normalize();
         Vec3 ref = Math.abs(dir.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 side = dir.cross(ref).normalize();
         Vec3 up = side.cross(dir).normalize();
         int steps = 20;

         for (int i = 0; i < steps; i++) {
            double ang1 = (Math.PI * 2) * (double)i / (double)steps;
            double ang2 = (Math.PI * 2) * (double)(i + 1) / (double)steps;
            Vec3 offset1a = side.scale(Math.cos(ang1) * startRadius).add(up.scale(Math.sin(ang1) * startRadius));
            Vec3 offset1b = side.scale(Math.cos(ang2) * startRadius).add(up.scale(Math.sin(ang2) * startRadius));
            Vec3 offset2a = side.scale(Math.cos(ang1) * endRadius).add(up.scale(Math.sin(ang1) * endRadius));
            Vec3 offset2b = side.scale(Math.cos(ang2) * endRadius).add(up.scale(Math.sin(ang2) * endRadius));
            Vec3 p1 = start.add(offset1a);
            Vec3 p2 = start.add(offset1b);
            Vec3 p3 = end.add(offset2b);
            Vec3 p4 = end.add(offset2a);
            addQuad(poseStack, vc, p1, p2, p3, p4, r, g, b, a);
         }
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

   private static class ClientCrossBeam {
      private final int ownerId;
      private final Vec3 frozenTargetPoint;
      private final double sphereYOffset;
      private final double sphereRadius;
      private final double beamRange;
      private final double beamRadius;
      private final int fadeInTicks;
      private final int beamIntroTicks;
      private final int sweepTicks;
      private final int fadeOutTicks;
      private int age = 0;
      private boolean initialized = false;
      private Vec3 smoothedSpherePos = Vec3.ZERO;

      private ClientCrossBeam(
         int ownerId,
         Vec3 frozenTargetPoint,
         double sphereYOffset,
         double sphereRadius,
         double beamRange,
         double beamRadius,
         int fadeInTicks,
         int beamIntroTicks,
         int sweepTicks,
         int fadeOutTicks
      ) {
         this.ownerId = ownerId;
         this.frozenTargetPoint = frozenTargetPoint;
         this.sphereYOffset = sphereYOffset;
         this.sphereRadius = sphereRadius;
         this.beamRange = beamRange;
         this.beamRadius = beamRadius;
         this.fadeInTicks = fadeInTicks;
         this.beamIntroTicks = beamIntroTicks;
         this.sweepTicks = sweepTicks;
         this.fadeOutTicks = fadeOutTicks;
      }

      private int totalTicks() {
         return this.fadeInTicks + this.beamIntroTicks + this.sweepTicks + this.fadeOutTicks;
      }
   }
}
