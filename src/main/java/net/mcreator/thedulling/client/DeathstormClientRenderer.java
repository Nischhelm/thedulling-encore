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
public class DeathstormClientRenderer {
   private static final List<DeathstormClientRenderer.ClientStorm> ACTIVE = new ArrayList<>();

   public static void addInstance(int ownerId, double radius, int explodeDelayTicks, int outroTicks) {
      ACTIVE.add(new DeathstormClientRenderer.ClientStorm(ownerId, radius, explodeDelayTicks, outroTicks));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE.clear();
         } else {
            Iterator<DeathstormClientRenderer.ClientStorm> it = ACTIVE.iterator();

            while (it.hasNext()) {
               DeathstormClientRenderer.ClientStorm storm = it.next();
               Entity owner = mc.level.getEntity(storm.ownerId);
               if (owner != null) {
                  Vec3 center = owner.position().add(0.0, (double)owner.getBbHeight() * 0.5, 0.0);
                  if (!storm.initialized) {
                     storm.smoothedCenter = center;
                     storm.initialized = true;
                  } else {
                     storm.smoothedCenter = storm.smoothedCenter.lerp(center, 0.35);
                  }
               }

               storm.age++;
               if (storm.age >= storm.totalTicks()) {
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

               for (DeathstormClientRenderer.ClientStorm storm : ACTIVE) {
                  renderStorm(poseStack, vc, storm, event.getPartialTick());
               }

               poseStack.popPose();
               buffer.endBatch(LaserWallRenderTypes.PROCEDURAL_FULLBRIGHT);
            }
         }
      }
   }

   private static void renderStorm(PoseStack poseStack, VertexConsumer vc, DeathstormClientRenderer.ClientStorm storm, float partialTick) {
      Vec3 center = storm.smoothedCenter;
      if (storm.initialized) {
         double age = (double)((float)storm.age + partialTick);
         if (age < (double)storm.explodeDelayTicks) {
            double pulse = 1.0 + 0.07 * Math.sin(age * 0.85);
            double r = storm.radius * pulse;
            renderDeformedSphereLayer(poseStack, vc, center, r * 1.08, age, 0.3, 0.05F, 0.05F, 0.06F, 0.18F);
            renderDeformedSphereLayer(poseStack, vc, center, r * 0.94, age, 0.36, 0.08F, 0.08F, 0.09F, 0.22F);
            renderDeformedSphereLayer(poseStack, vc, center, r * 0.78, age, 0.42, 0.12F, 0.12F, 0.13F, 0.26F);
            renderDeformedSphereLayer(poseStack, vc, center, r * 0.6, age, 0.25, 0.03F, 0.03F, 0.03F, 0.2F);
         } else {
            double p = Mth.clamp((age - (double)storm.explodeDelayTicks) / (double)storm.outroTicks, 0.0, 1.0);
            double alpha = 1.0 - p;
            renderDeformedSphereLayer(poseStack, vc, center, storm.radius + p * 2.0, age, 0.18, 0.14F, 0.14F, 0.15F, (float)(0.24 * alpha));
            renderDeformedSphereLayer(poseStack, vc, center, storm.radius * 0.9 + p * 3.0, age, 0.22, 0.1F, 0.1F, 0.11F, (float)(0.2 * alpha));
            renderDeformedSphereLayer(poseStack, vc, center, storm.radius * 0.7 + p * 4.2, age, 0.28, 0.06F, 0.06F, 0.07F, (float)(0.16 * alpha));
         }
      }
   }

   private static void renderDeformedSphereLayer(
      PoseStack poseStack, VertexConsumer vc, Vec3 center, double baseRadius, double time, double deformAmp, float r, float g, float b, float a
   ) {
      int latSteps = 18;
      int lonSteps = 24;

      for (int lat = 0; lat < latSteps; lat++) {
         double theta1 = Math.PI * (double)lat / (double)latSteps - (Math.PI / 2);
         double theta2 = Math.PI * (double)(lat + 1) / (double)latSteps - (Math.PI / 2);

         for (int lon = 0; lon < lonSteps; lon++) {
            double phi1 = (Math.PI * 2) * (double)lon / (double)lonSteps;
            double phi2 = (Math.PI * 2) * (double)(lon + 1) / (double)lonSteps;
            Vec3 p1 = deformedPoint(center, baseRadius, deformAmp, theta1, phi1, time);
            Vec3 p2 = deformedPoint(center, baseRadius, deformAmp, theta1, phi2, time);
            Vec3 p3 = deformedPoint(center, baseRadius, deformAmp, theta2, phi2, time);
            Vec3 p4 = deformedPoint(center, baseRadius, deformAmp, theta2, phi1, time);
            addQuad(poseStack, vc, p1, p2, p3, p4, r, g, b, a);
         }
      }
   }

   private static Vec3 deformedPoint(Vec3 center, double baseRadius, double deformAmp, double theta, double phi, double time) {
      double nx = Math.cos(phi) * Math.cos(theta);
      double ny = Math.sin(theta);
      double nz = Math.sin(phi) * Math.cos(theta);
      double wave1 = Math.sin(theta * 7.0 + time * 0.45 + phi * 2.0) * 0.45;
      double wave2 = Math.sin(phi * 9.0 - time * 0.65 + theta * 3.0) * 0.35;
      double wave3 = Math.sin(nx * 4.0 + ny * 6.0 + nz * 5.0 + time * 0.95) * 0.3;
      double ripple = (wave1 + wave2 + wave3) * deformAmp;
      double radius = Math.max(0.02, baseRadius + ripple);
      return new Vec3(nx, ny, nz).scale(radius).add(center);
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

   private static class ClientStorm {
      private final int ownerId;
      private final double radius;
      private final int explodeDelayTicks;
      private final int outroTicks;
      private int age = 0;
      private boolean initialized = false;
      private Vec3 smoothedCenter = Vec3.ZERO;

      private ClientStorm(int ownerId, double radius, int explodeDelayTicks, int outroTicks) {
         this.ownerId = ownerId;
         this.radius = radius;
         this.explodeDelayTicks = explodeDelayTicks;
         this.outroTicks = outroTicks;
      }

      private int totalTicks() {
         return this.explodeDelayTicks + this.outroTicks;
      }
   }
}
