package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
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
public final class AdapticonMeteorClientFx {
   private static final Map<UUID, AdapticonMeteorClientFx.MeteorFx> ACTIVE = new ConcurrentHashMap<>();
   private static final int IMPACT_TICKS = 22;

   private AdapticonMeteorClientFx() {
   }

   public static void start(UUID id, Vec3 startPos, Vec3 impactPos, long startTick, int fallTicks, float verticalYawDeg) {
      ACTIVE.put(id, new AdapticonMeteorClientFx.MeteorFx(id, startPos, impactPos, startTick, fallTicks, verticalYawDeg));
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !ACTIVE.isEmpty()) {
            double now = (double)((float)mc.level.getGameTime() + event.getPartialTick());
            cleanupExpired(now);
            if (!ACTIVE.isEmpty()) {
               PoseStack poseStack = event.getPoseStack();
               Vec3 cameraPos = event.getCamera().getPosition();
               poseStack.pushPose();
               poseStack.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               RenderSystem.disableCull();
               RenderSystem.depthMask(false);
               RenderSystem.setShader(GameRenderer::getPositionColorShader);
               Tesselator tesselator = Tesselator.getInstance();
               BufferBuilder buffer = tesselator.getBuilder();
               buffer.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
               Matrix4f pose = poseStack.last().pose();

               for (AdapticonMeteorClientFx.MeteorFx fx : ACTIVE.values()) {
                  renderMeteorAndImpact(buffer, pose, fx, now);
               }

               BufferUploader.drawWithShader(buffer.end());
               RenderSystem.depthMask(true);
               RenderSystem.enableCull();
               RenderSystem.disableBlend();
               poseStack.popPose();
            }
         }
      }
   }

   private static void cleanupExpired(double now) {
      Iterator<AdapticonMeteorClientFx.MeteorFx> it = ACTIVE.values().iterator();

      while (it.hasNext()) {
         AdapticonMeteorClientFx.MeteorFx fx = it.next();
         double end = (double)(fx.startTick + (long)fx.fallTicks + 22L) + 8.0;
         if (now > end) {
            it.remove();
         }
      }
   }

   private static void renderMeteorAndImpact(BufferBuilder buffer, Matrix4f pose, AdapticonMeteorClientFx.MeteorFx fx, double now) {
      double fallProgress = Mth.clamp((now - (double)fx.startTick) / (double)fx.fallTicks, 0.0, 1.0);
      double easedFall = fallProgress * fallProgress;
      Vec3 meteorPos = fx.startPos.lerp(fx.impactPos, easedFall);
      if (fallProgress < 1.0) {
         addSphere(buffer, pose, meteorPos, 1.45F, 10, 16, 255, 242, 220, 255);
         addSphere(buffer, pose, meteorPos, 1.82F, 10, 16, 255, 132, 34, 120);
      }

      double impactAge = now - (double)(fx.startTick + (long)fx.fallTicks);
      if (!(impactAge < 0.0)) {
         double impactProgress = Mth.clamp(impactAge / 22.0, 0.0, 1.0);
         float fade = (float)(1.0 - impactProgress);
         float sphereOuter = (float)(11.5 * impactProgress);
         float sphereInner = sphereOuter * 0.72F;
         int whiteA = (int)(185.0F * fade);
         int goldA = (int)(120.0F * fade);
         if (sphereOuter > 0.05F) {
            addSphere(buffer, pose, fx.impactPos, sphereInner, 14, 20, 255, 255, 255, whiteA);
            addSphere(buffer, pose, fx.impactPos, sphereOuter, 14, 20, 255, 178, 52, goldA);
         }

         float majorRadius = sphereOuter + 2.5F;
         float torusInnerTube = 1.15F;
         float torusOuterTube = 1.85F;
         if (majorRadius > 0.05F) {
            addHorizontalTorus(buffer, pose, fx.impactPos, majorRadius, torusInnerTube, 24, 12, 255, 255, 255, (int)(150.0F * fade));
            addHorizontalTorus(buffer, pose, fx.impactPos, majorRadius, torusOuterTube, 24, 12, 255, 170, 48, (int)(95.0F * fade));
            addVerticalTorus(buffer, pose, fx.impactPos, majorRadius, torusInnerTube, fx.verticalYawDeg, 24, 12, 255, 255, 255, (int)(150.0F * fade));
            addVerticalTorus(buffer, pose, fx.impactPos, majorRadius, torusOuterTube, fx.verticalYawDeg, 24, 12, 255, 170, 48, (int)(95.0F * fade));
         }
      }
   }

   private static void addSphere(BufferBuilder buffer, Matrix4f pose, Vec3 center, float radius, int latSteps, int lonSteps, int r, int g, int b, int a) {
      if (!(radius <= 0.0F) && a > 0) {
         for (int lat = 0; lat < latSteps; lat++) {
            double v0 = (double)lat / (double)latSteps;
            double v1 = (double)(lat + 1) / (double)latSteps;
            double theta0 = (-Math.PI / 2) + v0 * Math.PI;
            double theta1 = (-Math.PI / 2) + v1 * Math.PI;
            double cosT0 = Math.cos(theta0);
            double sinT0 = Math.sin(theta0);
            double cosT1 = Math.cos(theta1);
            double sinT1 = Math.sin(theta1);

            for (int lon = 0; lon < lonSteps; lon++) {
               double u0 = (double)lon / (double)lonSteps * (Math.PI * 2);
               double u1 = (double)(lon + 1) / (double)lonSteps * (Math.PI * 2);
               Vec3 p00 = new Vec3(
                  center.x + (double)radius * cosT0 * Math.cos(u0), center.y + (double)radius * sinT0, center.z + (double)radius * cosT0 * Math.sin(u0)
               );
               Vec3 p10 = new Vec3(
                  center.x + (double)radius * cosT0 * Math.cos(u1), center.y + (double)radius * sinT0, center.z + (double)radius * cosT0 * Math.sin(u1)
               );
               Vec3 p11 = new Vec3(
                  center.x + (double)radius * cosT1 * Math.cos(u1), center.y + (double)radius * sinT1, center.z + (double)radius * cosT1 * Math.sin(u1)
               );
               Vec3 p01 = new Vec3(
                  center.x + (double)radius * cosT1 * Math.cos(u0), center.y + (double)radius * sinT1, center.z + (double)radius * cosT1 * Math.sin(u0)
               );
               addQuad(buffer, pose, p00, p10, p11, p01, r, g, b, a);
            }
         }
      }
   }

   private static void addHorizontalTorus(
      BufferBuilder buffer, Matrix4f pose, Vec3 center, float majorRadius, float tubeRadius, int majorSteps, int tubeSteps, int r, int g, int b, int a
   ) {
      if (!(majorRadius <= 0.0F) && !(tubeRadius <= 0.0F) && a > 0) {
         for (int i = 0; i < majorSteps; i++) {
            double u0 = (double)i / (double)majorSteps * (Math.PI * 2);
            double u1 = (double)(i + 1) / (double)majorSteps * (Math.PI * 2);

            for (int j = 0; j < tubeSteps; j++) {
               double v0 = (double)j / (double)tubeSteps * (Math.PI * 2);
               double v1 = (double)(j + 1) / (double)tubeSteps * (Math.PI * 2);
               Vec3 p00 = horizontalTorusPoint(center, majorRadius, tubeRadius, u0, v0);
               Vec3 p10 = horizontalTorusPoint(center, majorRadius, tubeRadius, u1, v0);
               Vec3 p11 = horizontalTorusPoint(center, majorRadius, tubeRadius, u1, v1);
               Vec3 p01 = horizontalTorusPoint(center, majorRadius, tubeRadius, u0, v1);
               addQuad(buffer, pose, p00, p10, p11, p01, r, g, b, a);
            }
         }
      }
   }

   private static void addVerticalTorus(
      BufferBuilder buffer,
      Matrix4f pose,
      Vec3 center,
      float majorRadius,
      float tubeRadius,
      float yawDeg,
      int majorSteps,
      int tubeSteps,
      int r,
      int g,
      int b,
      int a
   ) {
      if (!(majorRadius <= 0.0F) && !(tubeRadius <= 0.0F) && a > 0) {
         double yaw = Math.toRadians((double)yawDeg);

         for (int i = 0; i < majorSteps; i++) {
            double u0 = (double)i / (double)majorSteps * (Math.PI * 2);
            double u1 = (double)(i + 1) / (double)majorSteps * (Math.PI * 2);

            for (int j = 0; j < tubeSteps; j++) {
               double v0 = (double)j / (double)tubeSteps * (Math.PI * 2);
               double v1 = (double)(j + 1) / (double)tubeSteps * (Math.PI * 2);
               Vec3 p00 = rotateY(verticalTorusLocalPoint(majorRadius, tubeRadius, u0, v0), yaw).add(center);
               Vec3 p10 = rotateY(verticalTorusLocalPoint(majorRadius, tubeRadius, u1, v0), yaw).add(center);
               Vec3 p11 = rotateY(verticalTorusLocalPoint(majorRadius, tubeRadius, u1, v1), yaw).add(center);
               Vec3 p01 = rotateY(verticalTorusLocalPoint(majorRadius, tubeRadius, u0, v1), yaw).add(center);
               addQuad(buffer, pose, p00, p10, p11, p01, r, g, b, a);
            }
         }
      }
   }

   private static Vec3 horizontalTorusPoint(Vec3 center, float majorRadius, float tubeRadius, double u, double v) {
      double ring = (double)majorRadius + (double)tubeRadius * Math.cos(v);
      double x = center.x + ring * Math.cos(u);
      double y = center.y + (double)tubeRadius * Math.sin(v);
      double z = center.z + ring * Math.sin(u);
      return new Vec3(x, y, z);
   }

   private static Vec3 verticalTorusLocalPoint(float majorRadius, float tubeRadius, double u, double v) {
      double ring = (double)majorRadius + (double)tubeRadius * Math.cos(v);
      double x = (double)tubeRadius * Math.sin(v);
      double y = ring * Math.cos(u);
      double z = ring * Math.sin(u);
      return new Vec3(x, y, z);
   }

   private static Vec3 rotateY(Vec3 vec, double yaw) {
      double cos = Math.cos(yaw);
      double sin = Math.sin(yaw);
      return new Vec3(vec.x * cos - vec.z * sin, vec.y, vec.x * sin + vec.z * cos);
   }

   private static void addQuad(BufferBuilder buffer, Matrix4f pose, Vec3 p00, Vec3 p10, Vec3 p11, Vec3 p01, int r, int g, int b, int a) {
      addVertex(buffer, pose, p00, r, g, b, a);
      addVertex(buffer, pose, p10, r, g, b, a);
      addVertex(buffer, pose, p11, r, g, b, a);
      addVertex(buffer, pose, p00, r, g, b, a);
      addVertex(buffer, pose, p11, r, g, b, a);
      addVertex(buffer, pose, p01, r, g, b, a);
   }

   private static void addVertex(BufferBuilder buffer, Matrix4f pose, Vec3 pos, int r, int g, int b, int a) {
      buffer.vertex(pose, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, a).endVertex();
   }

   private static record MeteorFx(UUID id, Vec3 startPos, Vec3 impactPos, long startTick, int fallTicks, float verticalYawDeg) {
   }
}
