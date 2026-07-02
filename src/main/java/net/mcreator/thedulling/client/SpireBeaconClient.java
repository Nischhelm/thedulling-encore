package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedulling.network.SpireBeaconS2CPacket;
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
public final class SpireBeaconClient {
   private static boolean active = false;
   private static int centerX = 0;
   private static int centerZ = 0;
   private static int originY = 60;
   private static final double TRUE_POSITION_DISTANCE = 384.0;
   private static final double FAR_PROXY_DISTANCE = 224.0;
   private static final int BEAM_Y_SLICES = 20;
   private static final int BEAM_RADIAL = 16;

   private SpireBeaconClient() {
   }

   public static void handlePacket(SpireBeaconS2CPacket msg) {
      active = msg.active;
      centerX = msg.centerX;
      centerZ = msg.centerZ;
      originY = msg.originY;
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (Minecraft.getInstance().level == null) {
            active = false;
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         if (active) {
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
                  VertexConsumer vc = buffers.getBuffer(SpireBeaconClient.SpireBeaconRenderType.INSTANCE);
                  poseStack.pushPose();
                  poseStack.translate(renderX - cam.x, -cam.y, renderZ - cam.z);
                  float spin = time * 0.018F;
                  renderBeaconShell(poseStack, vc, yMin, yMax, 15.0F, 13.0F, 255, 112, 0, 32, spin * 1.25F, 72.0F, 0.13F);
                  renderBeaconShell(poseStack, vc, yMin, yMax, 11.0F, 9.5F, 255, 166, 24, 48, -spin * 1.05F, 52.0F, 0.09F);
                  renderBeaconShell(poseStack, vc, yMin, yMax, 7.0F, 6.0F, 255, 211, 86, 68, spin * 0.75F, 30.0F, 0.04F);
                  renderBeaconShell(poseStack, vc, yMin, yMax, 3.25F, 2.75F, 255, 246, 194, 105, -spin * 0.35F, 10.0F, 0.0F);
                  renderWaistBand(poseStack, vc, originY, 18.0F, 255, 190, 40, 54, spin * 2.0F);
                  poseStack.popPose();
                  buffers.endBatch(SpireBeaconClient.SpireBeaconRenderType.INSTANCE);
               }
            }
         }
      }
   }

   private static void renderBeaconShell(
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
      float spiralTurns,
      float corkscrewAmp
   ) {
      Matrix4f mat = poseStack.last().pose();

      for (int ys = 0; ys < 20; ys++) {
         float f0 = (float)ys / 20.0F;
         float f1 = (float)(ys + 1) / 20.0F;
         float y0 = Mth.lerp(f0, (float)yMin, (float)yMax);
         float y1 = Mth.lerp(f1, (float)yMin, (float)yMax);
         float rad0 = Mth.lerp(f0, bottomRadius, topRadius);
         float rad1 = Mth.lerp(f1, bottomRadius, topRadius);
         float twist0 = spin + spiralTurns * f0;
         float twist1 = spin + spiralTurns * f1;
         if (corkscrewAmp > 0.0F) {
            rad0 *= 1.0F + corkscrewAmp * Mth.sin(twist0 * 1.45F);
            rad1 *= 1.0F + corkscrewAmp * Mth.sin(twist1 * 1.45F);
         }

         for (int i = 0; i < 16; i++) {
            float u0 = (float)i / 16.0F;
            float u1 = (float)(i + 1) / 16.0F;
            float a00 = u0 * (float) (Math.PI * 2) + twist0;
            float a01 = u1 * (float) (Math.PI * 2) + twist0;
            float a10 = u0 * (float) (Math.PI * 2) + twist1;
            float a11 = u1 * (float) (Math.PI * 2) + twist1;
            float x00 = Mth.cos(a00) * rad0;
            float z00 = Mth.sin(a00) * rad0;
            float x01 = Mth.cos(a01) * rad0;
            float z01 = Mth.sin(a01) * rad0;
            float x10 = Mth.cos(a10) * rad1;
            float z10 = Mth.sin(a10) * rad1;
            float x11 = Mth.cos(a11) * rad1;
            float z11 = Mth.sin(a11) * rad1;
            addDoubleSidedQuad(mat, vc, x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, r, g, b, a);
         }
      }
   }

   private static void renderWaistBand(PoseStack poseStack, VertexConsumer vc, int y, float radius, int r, int g, int b, int a, float spin) {
      Matrix4f mat = poseStack.last().pose();
      float y0 = (float)y - 1.25F;
      float y1 = (float)y + 1.25F;

      for (int i = 0; i < 16; i++) {
         float u0 = (float)i / 16.0F;
         float u1 = (float)(i + 1) / 16.0F;
         float a0 = u0 * (float) (Math.PI * 2) + spin;
         float a1 = u1 * (float) (Math.PI * 2) + spin;
         float wave0 = 1.0F + 0.08F * Mth.sin(a0 * 3.0F + spin);
         float wave1 = 1.0F + 0.08F * Mth.sin(a1 * 3.0F + spin);
         float x00 = Mth.cos(a0) * radius * wave0;
         float z00 = Mth.sin(a0) * radius * wave0;
         float x01 = Mth.cos(a1) * radius * wave1;
         float z01 = Mth.sin(a1) * radius * wave1;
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

   private static final class SpireBeaconRenderType extends RenderType {
      private static final RenderType INSTANCE = create(
         "spire_beacon_beam",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         4096,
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

      private SpireBeaconRenderType(
         String name, VertexFormat fmt, Mode mode, int bufSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, fmt, mode, bufSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }
   }
}
