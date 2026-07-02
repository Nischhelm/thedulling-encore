package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedulling.FirstbornBeaconS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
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
public final class FirstbornBeaconClient {
   private static boolean active = false;
   private static int centerX = 0;
   private static int centerZ = 0;
   private static int originY = 60;
   private static float visibility = 0.0F;
   private static int fadeOutTicksRemaining = 0;
   private static int fadeOutTicksTotal = 0;
   private static final double TRUE_POSITION_DISTANCE = 384.0;
   private static final double FAR_PROXY_DISTANCE = 224.0;
   private static final int BEAM_Y_SLICES = 24;
   private static final int BEAM_RADIAL = 16;
   private static final int TENDRIL_COUNT = 7;
   private static final int TENDRIL_SEGMENTS = 96;

   private FirstbornBeaconClient() {
   }

   public static void handlePacket(FirstbornBeaconS2CPacket msg) {
      centerX = msg.centerX;
      centerZ = msg.centerZ;
      originY = msg.originY;
      if (msg.fadeOutTicks > 0) {
         active = true;
         visibility = 1.0F;
         fadeOutTicksRemaining = msg.fadeOutTicks;
         fadeOutTicksTotal = msg.fadeOutTicks;
      } else if (msg.active || fadeOutTicksRemaining <= 0) {
         active = msg.active;
         fadeOutTicksRemaining = 0;
         fadeOutTicksTotal = 0;
         visibility = active ? 1.0F : 0.0F;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (Minecraft.getInstance().level == null) {
            active = false;
            visibility = 0.0F;
            fadeOutTicksRemaining = 0;
            fadeOutTicksTotal = 0;
         } else {
            if (fadeOutTicksRemaining > 0) {
               fadeOutTicksRemaining--;
               if (fadeOutTicksTotal > 0) {
                  visibility = Mth.clamp((float)fadeOutTicksRemaining / (float)fadeOutTicksTotal, 0.0F, 1.0F);
               }

               if (fadeOutTicksRemaining <= 0) {
                  active = false;
                  visibility = 0.0F;
                  fadeOutTicksTotal = 0;
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         if (active || !(visibility <= 0.001F)) {
            float alphaScale = Mth.clamp(visibility, 0.0F, 1.0F);
            if (!(alphaScale <= 0.001F)) {
               Minecraft mc = Minecraft.getInstance();
               ClientLevel level = mc.level;
               if (level != null) {
                  if (level.dimension().equals(Level.OVERWORLD)) {
                     Vec3 cam = event.getCamera().getPosition();
                     double realX = (double)centerX + 0.5;
                     double realZ = (double)centerZ + 0.5;
                     double dx = realX - cam.x;
                     double dz = realZ - cam.z;
                     double dist = Math.sqrt(dx * dx + dz * dz);
                     double renderX = realX;
                     double renderZ = realZ;
                     if (dist > 384.0 && dist > 0.001) {
                        double nx = dx / dist;
                        double nz = dz / dist;
                        renderX = cam.x + nx * 224.0;
                        renderZ = cam.z + nz * 224.0;
                     }

                     float time = (float)level.getGameTime() + event.getPartialTick();
                     int yMin = level.getMinBuildHeight() - 96;
                     int yMax = level.getMaxBuildHeight() + 768;
                     PoseStack poseStack = event.getPoseStack();
                     BufferSource buffers = mc.renderBuffers().bufferSource();
                     VertexConsumer vc = buffers.getBuffer(FirstbornBeaconClient.FirstbornBeaconRenderType.INSTANCE);
                     poseStack.pushPose();
                     poseStack.translate(renderX - cam.x, -cam.y, renderZ - cam.z);
                     float spin = time * 0.018F;
                     renderScrewShell(poseStack, vc, yMin, yMax, 7.5F, 6.5F, 92, 0, 180, scaleAlpha(34, alphaScale), spin * 1.25F, 8.0F, 11.0F, 0.28F);
                     renderScrewShell(poseStack, vc, yMin, yMax, 5.5F, 4.7F, 145, 35, 255, scaleAlpha(50, alphaScale), -spin * 1.05F, -6.5F, 9.0F, 0.22F);
                     renderScrewShell(poseStack, vc, yMin, yMax, 3.5F, 3.0F, 224, 190, 255, scaleAlpha(70, alphaScale), spin * 0.65F, 4.0F, 7.0F, 0.13F);
                     renderScrewShell(poseStack, vc, yMin, yMax, 1.65F, 1.35F, 255, 255, 255, scaleAlpha(118, alphaScale), -spin * 0.35F, -2.0F, 5.0F, 0.05F);
                     renderTendrils(poseStack, vc, yMin, yMax, time, alphaScale);
                     renderWaistBand(poseStack, vc, originY, 9.0F, 185, 60, 255, scaleAlpha(62, alphaScale), spin * 2.0F);
                     poseStack.popPose();
                     buffers.endBatch(FirstbornBeaconClient.FirstbornBeaconRenderType.INSTANCE);
                  }
               }
            }
         }
      }
   }

   private static void renderScrewShell(
      PoseStack poseStack,
      VertexConsumer vc,
      int yMin,
      int yMax,
      float bottomRadius,
      float topRadius,
      int r,
      int g,
      int b,
      int a,
      float spin,
      float twistTurns,
      float ridgeTurns,
      float ridgeAmp
   ) {
      Matrix4f mat = poseStack.last().pose();

      for (int ys = 0; ys < 24; ys++) {
         float f0 = (float)ys / 24.0F;
         float f1 = (float)(ys + 1) / 24.0F;

         for (int i = 0; i < 16; i++) {
            float u0 = (float)i / 16.0F;
            float u1 = (float)(i + 1) / 16.0F;
            FirstbornBeaconClient.ShellPoint p00 = makeShellPoint(u0, f0, yMin, yMax, bottomRadius, topRadius, spin, twistTurns, ridgeTurns, ridgeAmp);
            FirstbornBeaconClient.ShellPoint p01 = makeShellPoint(u1, f0, yMin, yMax, bottomRadius, topRadius, spin, twistTurns, ridgeTurns, ridgeAmp);
            FirstbornBeaconClient.ShellPoint p11 = makeShellPoint(u1, f1, yMin, yMax, bottomRadius, topRadius, spin, twistTurns, ridgeTurns, ridgeAmp);
            FirstbornBeaconClient.ShellPoint p10 = makeShellPoint(u0, f1, yMin, yMax, bottomRadius, topRadius, spin, twistTurns, ridgeTurns, ridgeAmp);
            float ridge = (p00.ridge + p01.ridge + p11.ridge + p10.ridge) * 0.25F;
            int alpha = Mth.clamp((int)((float)a * (1.0F + ridge * 0.75F)), 0, 255);
            addDoubleSidedQuad(mat, vc, p00.x, p00.y, p00.z, p01.x, p01.y, p01.z, p11.x, p11.y, p11.z, p10.x, p10.y, p10.z, r, g, b, alpha);
         }
      }
   }

   private static FirstbornBeaconClient.ShellPoint makeShellPoint(
      float u, float f, int yMin, int yMax, float bottomRadius, float topRadius, float spin, float twistTurns, float ridgeTurns, float ridgeAmp
   ) {
      float y = Mth.lerp(f, (float)yMin, (float)yMax);
      float angle = u * (float) (Math.PI * 2) + spin + twistTurns * f;
      float baseRadius = Mth.lerp(f, bottomRadius, topRadius);
      float ridgeWave = Mth.sin(angle - f * ridgeTurns * (float) (Math.PI * 2) + spin * 1.7F);
      float ridge = (float)Math.pow((double)Math.max(0.0F, ridgeWave), 5.0);
      float radius = baseRadius * (1.0F + ridgeAmp * ridge);
      return new FirstbornBeaconClient.ShellPoint(Mth.cos(angle) * radius, y, Mth.sin(angle) * radius, ridge);
   }

   private static int scaleAlpha(int alpha, float scale) {
      return Mth.clamp((int)((float)alpha * scale), 0, 255);
   }

   private static void renderTendrils(PoseStack poseStack, VertexConsumer vc, int yMin, int yMax, float time, float alphaScale) {
      for (int i = 0; i < 7; i++) {
         float phase = (float)i * (float) (Math.PI * 2) / 7.0F;
         float direction = (i & 1) == 0 ? 1.0F : -1.0F;
         float radius = 7.8F + (float)(i % 3) * 0.42F;
         float width = 0.26F + (float)(i % 2) * 0.08F;
         float turns = direction * (7.0F + (float)i * 0.45F);
         float spin = phase + direction * time * (0.018F + (float)i * 0.0015F);
         if (i % 3 == 0) {
            drawHelixRibbon(poseStack, vc, yMin, yMax, radius, width, turns, spin, 245, 230, 255, scaleAlpha(82, alphaScale));
         } else {
            drawHelixRibbon(poseStack, vc, yMin, yMax, radius, width, turns, spin, 160, 45, 255, scaleAlpha(74, alphaScale));
         }
      }
   }

   private static void drawHelixRibbon(
      PoseStack poseStack, VertexConsumer vc, int yMin, int yMax, float radius, float width, float turns, float spin, int r, int g, int b, int baseAlpha
   ) {
      Matrix4f mat = poseStack.last().pose();

      for (int i = 0; i < 96; i++) {
         float f0 = (float)i / 96.0F;
         float f1 = (float)(i + 1) / 96.0F;
         FirstbornBeaconClient.HelixPoint p0 = makeHelixPoint(f0, yMin, yMax, radius, width, turns, spin);
         FirstbornBeaconClient.HelixPoint p1 = makeHelixPoint(f1, yMin, yMax, radius, width, turns, spin);
         float tip0 = Mth.sin(f0 * (float) Math.PI);
         float tip1 = Mth.sin(f1 * (float) Math.PI);
         int alpha = Mth.clamp((int)((float)baseAlpha * Math.min(tip0, tip1)), 0, 255);
         if (alpha > 0) {
            addDoubleSidedQuad(
               mat, vc, p0.leftX, p0.y, p0.leftZ, p1.leftX, p1.y, p1.leftZ, p1.rightX, p1.y, p1.rightZ, p0.rightX, p0.y, p0.rightZ, r, g, b, alpha
            );
         }
      }
   }

   private static FirstbornBeaconClient.HelixPoint makeHelixPoint(float f, int yMin, int yMax, float radius, float width, float turns, float spin) {
      float angle = spin + f * turns * (float) (Math.PI * 2);
      float wave = 1.0F + 0.05F * Mth.sin(angle * 2.0F + f * 16.0F);
      float currentRadius = radius * wave;
      float x = Mth.cos(angle) * currentRadius;
      float z = Mth.sin(angle) * currentRadius;
      float y = Mth.lerp(f, (float)yMin, (float)yMax);
      float outX = Mth.cos(angle);
      float outZ = Mth.sin(angle);
      float halfWidth = width * 0.5F;
      return new FirstbornBeaconClient.HelixPoint(x + outX * halfWidth, z + outZ * halfWidth, x - outX * halfWidth, z - outZ * halfWidth, y);
   }

   private static void renderWaistBand(PoseStack poseStack, VertexConsumer vc, int y, float radius, int r, int g, int b, int a, float spin) {
      Matrix4f mat = poseStack.last().pose();
      float y0 = (float)y - 1.1F;
      float y1 = (float)y + 1.1F;

      for (int i = 0; i < 16; i++) {
         float u0 = (float)i / 16.0F;
         float u1 = (float)(i + 1) / 16.0F;
         float a0 = u0 * (float) (Math.PI * 2) + spin;
         float a1 = u1 * (float) (Math.PI * 2) + spin;
         float ridge0 = (float)Math.pow((double)Math.max(0.0F, Mth.sin(a0 * 2.0F - spin * 1.5F)), 4.0);
         float ridge1 = (float)Math.pow((double)Math.max(0.0F, Mth.sin(a1 * 2.0F - spin * 1.5F)), 4.0);
         float x00 = Mth.cos(a0) * radius * (1.0F + ridge0 * 0.15F);
         float z00 = Mth.sin(a0) * radius * (1.0F + ridge0 * 0.15F);
         float x01 = Mth.cos(a1) * radius * (1.0F + ridge1 * 0.15F);
         float z01 = Mth.sin(a1) * radius * (1.0F + ridge1 * 0.15F);
         addDoubleSidedQuad(mat, vc, x00, y0, z00, x01, y0, z01, x01, y1, z01, x00, y1, z00, r, g, b, a);
      }
   }

   private static void addDoubleSidedQuad(
      Matrix4f mat,
      VertexConsumer vc,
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
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
   }

   private static final class FirstbornBeaconRenderType extends RenderType {
      private static final RenderType INSTANCE = create(
         "firstborn_beacon_beam",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         32768,
         false,
         false,
         CompositeState.builder()
            .setShaderState(POSITION_COLOR_SHADER)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(NO_DEPTH_TEST)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(false)
      );

      private FirstbornBeaconRenderType(
         String name, VertexFormat fmt, Mode mode, int bufSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, fmt, mode, bufSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }
   }

   private static final class HelixPoint {
      final float leftX;
      final float leftZ;
      final float rightX;
      final float rightZ;
      final float y;

      HelixPoint(float leftX, float leftZ, float rightX, float rightZ, float y) {
         this.leftX = leftX;
         this.leftZ = leftZ;
         this.rightX = rightX;
         this.rightZ = rightZ;
         this.y = y;
      }
   }

   private static final class ShellPoint {
      final float x;
      final float y;
      final float z;
      final float ridge;

      ShellPoint(float x, float y, float z, float ridge) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.ridge = ridge;
      }
   }
}
