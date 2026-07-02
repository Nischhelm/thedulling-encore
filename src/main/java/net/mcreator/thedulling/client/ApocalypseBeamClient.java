package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.network.ApocalypseBeamPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class ApocalypseBeamClient {
   private static final Map<UUID, ApocalypseBeamClient.ClientBeam> ACTIVE = new LinkedHashMap<>();
   private static final int SPHERE_LAT = 12;
   private static final int SPHERE_LON = 24;
   private static final int BEAM_Y_SLICES = 48;
   private static final int BEAM_RADIAL = 24;

   private ApocalypseBeamClient() {
   }

   public static void start(ApocalypseBeamPackets.StartMessage msg) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         ApocalypseBeamClient.ClientBeam beam = new ApocalypseBeamClient.ClientBeam();
         beam.id = msg.id;
         beam.dimensionId = msg.dimensionId;
         beam.origin = new Vec3(msg.originX, msg.originY, msg.originZ);
         beam.introMs = msg.introMs;
         beam.beamMs = msg.beamMs;
         beam.riseHeight = msg.riseHeight;
         beam.maxSphereRadius = msg.maxSphereRadius;
         beam.beamHeight = msg.beamHeight;
         beam.beamBaseRadius = msg.beamBaseRadius;
         beam.beamTopRadius = msg.beamTopRadius;
         beam.startNano = System.nanoTime();
         ACTIVE.put(msg.id, beam);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "apocalypsenew"));
         if (sound != null) {
            mc.level.playLocalSound(msg.originX, msg.originY, msg.originZ, sound, SoundSource.HOSTILE, 2.0F, 1.0F, false);
         }
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (!ACTIVE.isEmpty()) {
            long nowNano = System.nanoTime();
            Iterator<Entry<UUID, ApocalypseBeamClient.ClientBeam>> it = ACTIVE.entrySet().iterator();

            while (it.hasNext()) {
               ApocalypseBeamClient.ClientBeam beam = it.next().getValue();
               long elapsedMs = (nowNano - beam.startNano) / 1000000L;
               if (elapsedMs > (long)beam.introMs + (long)beam.beamMs + 250L) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null && !ACTIVE.isEmpty()) {
            Vec3 cam = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = buffers.getBuffer(ApocalypseBeamClient.ApocalypseRenderType.INSTANCE);
            long nowNano = System.nanoTime();

            for (ApocalypseBeamClient.ClientBeam beam : ACTIVE.values()) {
               if (level.dimension().location().equals(beam.dimensionId)) {
                  long ageMsL = (nowNano - beam.startNano) / 1000000L;
                  if (ageMsL >= 0L && ageMsL <= (long)beam.introMs + (long)beam.beamMs) {
                     float ageMs = (float)ageMsL;
                     poseStack.pushPose();
                     poseStack.translate(beam.origin.x - cam.x, beam.origin.y - cam.y, beam.origin.z - cam.z);
                     if (ageMs < (float)beam.introMs) {
                        renderIntroSphere(poseStack, vc, beam, ageMs);
                     } else {
                        renderBeam(poseStack, vc, beam, ageMs - (float)beam.introMs);
                     }

                     poseStack.popPose();
                  }
               }
            }

            buffers.endBatch(ApocalypseBeamClient.ApocalypseRenderType.INSTANCE);
         }
      }
   }

   private static void renderIntroSphere(PoseStack poseStack, VertexConsumer vc, ApocalypseBeamClient.ClientBeam beam, float ageMs) {
      float ageTicks = ageMs / 50.0F;
      float introTicks = (float)beam.introMs / 50.0F;
      double riseT = Mth.clamp((double)((ageTicks - 5.0F) / 20.0F), 0.0, 1.0);
      double yOff = beam.riseHeight * riseT;
      poseStack.pushPose();
      poseStack.translate(0.0, yOff, 0.0);
      float r;
      if (ageTicks < 5.0F) {
         r = beam.maxSphereRadius * ((ageTicks + 1.0F) / 5.0F);
      } else if (ageTicks >= introTicks - 5.0F) {
         float t = (ageTicks - (introTicks - 5.0F)) / 5.0F;
         float inv = 1.0F - t;
         r = beam.maxSphereRadius * inv * inv * inv;
      } else {
         r = beam.maxSphereRadius * (0.88F + 0.12F * (float)Math.sin((double)(ageTicks * 1.8F)));
      }

      float spin = ageTicks * 0.35F;
      renderSphereShell(poseStack, vc, r * 1.0F, 120, 0, 0, 30, spin * 1.6F);
      renderSphereShell(poseStack, vc, r * 0.82F, 180, 10, 10, 45, spin * 1.25F);
      renderSphereShell(poseStack, vc, r * 0.62F, 255, 70, 70, 70, spin * 0.9F);
      renderSphereShell(poseStack, vc, r * 0.36F, 255, 255, 255, 120, spin * 0.5F);
      poseStack.popPose();
   }

   private static void renderBeam(PoseStack poseStack, VertexConsumer vc, ApocalypseBeamClient.ClientBeam beam, float beamAgeMs) {
      float beamAgeTicks = beamAgeMs / 50.0F;
      float totalBeamTicks = (float)beam.beamMs / 50.0F;
      float inT = Mth.clamp(beamAgeTicks / 5.0F, 0.0F, 1.0F);
      float outT = Mth.clamp((totalBeamTicks - beamAgeTicks) / 5.0F, 0.0F, 1.0F);
      float envelope = Math.min(inT, outT);
      envelope = envelope * envelope * (3.0F - 2.0F * envelope);
      float scaledHeight = (float)beam.beamHeight * envelope;
      float scaledBaseRadius = beam.beamBaseRadius * envelope;
      float scaledTopRadius = beam.beamTopRadius * envelope;
      if (!(scaledHeight <= 0.01F) && !(scaledBaseRadius <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(0.0, beam.riseHeight, 0.0);
         float spin = beamAgeTicks * 0.18F;
         renderBeamShell(poseStack, vc, (int)scaledHeight, scaledBaseRadius * 1.0F, scaledTopRadius * 1.0F, 110, 0, 0, 24, spin * 1.45F, 72.0F, 0.12F);
         renderBeamShell(poseStack, vc, (int)scaledHeight, scaledBaseRadius * 0.82F, scaledTopRadius * 0.82F, 175, 15, 15, 38, -spin * 1.15F, 54.0F, 0.08F);
         renderBeamShell(poseStack, vc, (int)scaledHeight, scaledBaseRadius * 0.58F, scaledTopRadius * 0.58F, 255, 85, 85, 58, spin * 0.85F, 30.0F, 0.04F);
         renderBeamShell(poseStack, vc, (int)scaledHeight, scaledBaseRadius * 0.34F, scaledTopRadius * 0.34F, 255, 255, 255, 105, -spin * 0.3F, 8.0F, 0.0F);
         poseStack.popPose();
      }
   }

   private static void renderSphereShell(PoseStack poseStack, VertexConsumer vc, float radius, int r, int g, int b, int a, float yawSpin) {
      Matrix4f mat = poseStack.last().pose();

      for (int lat = 0; lat < 12; lat++) {
         float v0 = (float)lat / 12.0F;
         float v1 = (float)(lat + 1) / 12.0F;
         float phi0 = (v0 - 0.5F) * (float) Math.PI;
         float phi1 = (v1 - 0.5F) * (float) Math.PI;
         float y0 = Mth.sin(phi0) * radius;
         float y1 = Mth.sin(phi1) * radius;
         float rr0 = Mth.cos(phi0) * radius;
         float rr1 = Mth.cos(phi1) * radius;

         for (int lon = 0; lon < 24; lon++) {
            float u0 = (float)lon / 24.0F;
            float u1 = (float)(lon + 1) / 24.0F;
            float th0 = u0 * (float) (Math.PI * 2) + yawSpin;
            float th1 = u1 * (float) (Math.PI * 2) + yawSpin;
            float x00 = Mth.cos(th0) * rr0;
            float z00 = Mth.sin(th0) * rr0;
            float x01 = Mth.cos(th1) * rr0;
            float z01 = Mth.sin(th1) * rr0;
            float x10 = Mth.cos(th0) * rr1;
            float z10 = Mth.sin(th0) * rr1;
            float x11 = Mth.cos(th1) * rr1;
            float z11 = Mth.sin(th1) * rr1;
            addDoubleSidedQuad(mat, vc, x00, y0, z00, x01, y0, z01, x11, y1, z11, x10, y1, z10, r, g, b, a);
         }
      }
   }

   private static void renderBeamShell(
      PoseStack poseStack,
      VertexConsumer vc,
      int beamHeight,
      float baseRadius,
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
      float pinchFrac = 0.1F;

      for (int ys = 0; ys < 48; ys++) {
         float f0 = (float)ys / 48.0F;
         float f1 = (float)(ys + 1) / 48.0F;
         float y0 = (float)beamHeight * f0;
         float y1 = (float)beamHeight * f1;
         float baseRad0 = Mth.lerp(f0, baseRadius, topRadius);
         float baseRad1 = Mth.lerp(f1, baseRadius, topRadius);
         float pinch0 = Mth.clamp(f0 / 0.1F, 0.0F, 1.0F);
         float pinch1 = Mth.clamp(f1 / 0.1F, 0.0F, 1.0F);
         pinch0 = pinch0 * pinch0 * (3.0F - 2.0F * pinch0);
         pinch1 = pinch1 * pinch1 * (3.0F - 2.0F * pinch1);
         float rad0 = baseRad0 * pinch0;
         float rad1 = baseRad1 * pinch1;
         float twist0 = spin + spiralTurns * f0;
         float twist1 = spin + spiralTurns * f1;
         if (corkscrewAmp > 0.0F) {
            rad0 *= 1.0F + corkscrewAmp * Mth.sin(twist0 * 1.6F);
            rad1 *= 1.0F + corkscrewAmp * Mth.sin(twist1 * 1.6F);
         }

         for (int i = 0; i < 24; i++) {
            float u0 = (float)i / 24.0F;
            float u1 = (float)(i + 1) / 24.0F;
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

   private static final class ApocalypseRenderType extends RenderType {
      private static final RenderType INSTANCE = create(
         "apocalypse_beam",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         256,
         false,
         true,
         CompositeState.builder()
            .setShaderState(POSITION_COLOR_SHADER)
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(COLOR_DEPTH_WRITE)
            .createCompositeState(false)
      );

      private ApocalypseRenderType(
         String name, VertexFormat fmt, Mode mode, int bufSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, fmt, mode, bufSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }
   }

   private static final class ClientBeam {
      UUID id;
      ResourceLocation dimensionId;
      Vec3 origin;
      int introMs;
      int beamMs;
      double riseHeight;
      float maxSphereRadius;
      int beamHeight;
      float beamBaseRadius;
      float beamTopRadius;
      long startNano;
   }
}
