package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedulling.network.AdapticonBeaconS2CPacket;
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
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Post;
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
public final class AdapticonBeaconClient {
   private static boolean active = false;
   private static int centerX = 0;
   private static int centerY = 281;
   private static int centerZ = 0;
   private static final double TRUE_POSITION_DISTANCE = 384.0;
   private static final double FAR_PROXY_DISTANCE = 224.0;
   private static final int BEAM_Y_SLICES = 20;
   private static final int BEAM_RADIAL = 16;
   private static final double PROMPT_RADIUS = 16.0;
   private static final double PROMPT_RADIUS_SQ = 256.0;
   private static final int PROMPT_MIN_Y = 275;

   private AdapticonBeaconClient() {
   }

   public static void handlePacket(AdapticonBeaconS2CPacket msg) {
      active = msg.active;
      centerX = msg.centerX;
      centerY = msg.centerY;
      centerZ = msg.centerZ;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      active = false;
      centerX = 0;
      centerY = 281;
      centerZ = 0;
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
                  VertexConsumer vc = buffers.getBuffer(AdapticonBeaconClient.AdapticonBeaconRenderType.INSTANCE);
                  poseStack.pushPose();
                  poseStack.translate(renderX - cam.x, -cam.y, renderZ - cam.z);
                  float spin = time * 0.022F;
                  renderBeaconShell(poseStack, vc, yMin, yMax, 3.0F, 2.75F, 150, 0, 0, 70, spin * 1.15F, 52.0F, 0.08F);
                  renderBeaconShell(poseStack, vc, yMin, yMax, 2.0F, 1.85F, 210, 18, 22, 95, -spin * 0.85F, 32.0F, 0.05F);
                  renderBeaconShell(poseStack, vc, yMin, yMax, 1.1F, 1.0F, 255, 80, 80, 125, spin * 0.35F, 12.0F, 0.0F);
                  renderWaistBand(poseStack, vc, centerY, 4.25F, 190, 0, 0, 90, spin * 2.0F);
                  poseStack.popPose();
                  buffers.endBatch(AdapticonBeaconClient.AdapticonBeaconRenderType.INSTANCE);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderOverlay(Post event) {
      if (active) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.font != null && !mc.options.hideGui) {
            if (mc.player.isAlive()) {
               if (mc.player.level().dimension().equals(Level.OVERWORLD)) {
                  if (!(mc.player.getY() < 275.0)) {
                     double dx = (double)centerX + 0.5 - mc.player.getX();
                     double dz = (double)centerZ + 0.5 - mc.player.getZ();
                     if (!(dx * dx + dz * dz > 256.0)) {
                        String text = "Step into the light.";
                        int sw = mc.getWindow().getGuiScaledWidth();
                        int sh = mc.getWindow().getGuiScaledHeight();
                        int x = (sw - mc.font.width(text)) / 2;
                        int y = sh / 2 - 44;
                        float pulse = 0.5F + 0.5F * Mth.sin((float)mc.player.tickCount * 0.18F);
                        int alpha = 70 + (int)(pulse * 70.0F);
                        int color = alpha << 24 | 11145489;
                        event.getGuiGraphics().drawString(mc.font, text, x, y, color, false);
                     }
                  }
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
      float y0 = (float)y - 0.75F;
      float y1 = (float)y + 0.75F;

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

   private static final class AdapticonBeaconRenderType extends RenderType {
      private static final RenderType INSTANCE = create(
         "adapticon_beacon_beam",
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

      private AdapticonBeaconRenderType(
         String name, VertexFormat fmt, Mode mode, int bufSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, fmt, mode, bufSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }
   }
}
