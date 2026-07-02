package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.ShockwaveManager;
import net.mcreator.thedulling.ShockwaveMath;
import net.mcreator.thedulling.ShockwavePackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class ShockwaveClient {
   private static final Map<UUID, ShockwaveClient.ClientShockwave> ACTIVE = new LinkedHashMap<>();
   private static final int SPHERE_LAT_SEGMENTS = 14;
   private static final int SPHERE_LON_SEGMENTS = 24;
   private static final float[][] SPHERE_X = new float[15][25];
   private static final float[][] SPHERE_Y = new float[15][25];
   private static final float[][] SPHERE_Z = new float[15][25];
   private static final int TORUS_MAJOR_SEGMENTS = 56;
   private static final int TORUS_MINOR_SEGMENTS = 18;
   private static final float[] TORUS_MAJOR_COS = new float[57];
   private static final float[] TORUS_MAJOR_SIN = new float[57];
   private static final float[] TORUS_MINOR_COS = new float[19];
   private static final float[] TORUS_MINOR_SIN = new float[19];
   private static final RenderType SHOCKWAVE_RENDER;

   public static void handleSpawn(ShockwavePackets.SpawnMessage msg) {
      ACTIVE.put(msg.id, new ShockwaveClient.ClientShockwave(msg.id, msg.dimensionId, msg.x, msg.y, msg.z, msg.settings.copy(), msg.ageTicks));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE.clear();
         } else {
            Iterator<ShockwaveClient.ClientShockwave> it = ACTIVE.values().iterator();

            while (it.hasNext()) {
               ShockwaveClient.ClientShockwave wave = it.next();
               wave.ageTicks++;
               if (wave.ageTicks >= ShockwaveMath.totalLifetime(wave.settings)) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      ACTIVE.clear();
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !ACTIVE.isEmpty()) {
            ResourceLocation currentDim = mc.level.dimension().location();
            Vec3 cam = event.getCamera().getPosition();
            float partialTick = event.getPartialTick();
            PoseStack poseStack = event.getPoseStack();
            BufferSource bufferSource = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
            VertexConsumer vc = bufferSource.getBuffer(SHOCKWAVE_RENDER);

            for (ShockwaveClient.ClientShockwave wave : ACTIVE.values()) {
               if (wave.dimensionId.equals(currentDim)) {
                  renderShockwave(poseStack, vc, wave, cam, partialTick);
               }
            }

            bufferSource.endBatch();
         }
      }
   }

   private static void renderShockwave(PoseStack poseStack, VertexConsumer vc, ShockwaveClient.ClientShockwave wave, Vec3 cam, float partialTick) {
      float visualAge = (float)wave.ageTicks + partialTick;
      float sphereRadius = ShockwaveMath.currentSphereRadius(wave.settings, visualAge);
      poseStack.pushPose();
      poseStack.translate(wave.x - cam.x, wave.y - cam.y, wave.z - cam.z);
      if (sphereRadius > 0.001F) {
         Matrix4f mat = poseStack.last().pose();
         renderSphereLayers(mat, vc, sphereRadius, wave.settings.outerColor);
      }

      float torusAge = visualAge - (float)ShockwaveMath.sphereStageTicks(wave.settings);
      if (torusAge >= 0.0F) {
         float outerRadius = ShockwaveMath.currentTorusOuterRadius(wave.settings, torusAge);
         float alphaMul = ShockwaveMath.currentTorusAlpha(wave.settings, torusAge);
         if (outerRadius > 0.001F && alphaMul > 0.001F) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(ShockwaveMath.normalizeRotationDeg(wave.settings.rotationDeg)));
            poseStack.mulPose(Axis.XP.rotationDegrees(ShockwaveMath.effectiveTiltDeg(wave.settings.angleDeg)));
            Matrix4f torusMat = poseStack.last().pose();
            renderTorusLayers(torusMat, vc, outerRadius, wave.settings.ringThickness, alphaMul, wave.settings.outerColor);
            poseStack.popPose();
         }
      }

      poseStack.popPose();
   }

   private static void renderSphereLayers(Matrix4f mat, VertexConsumer vc, float radius, int outerColor) {
      int r1 = rgbR(outerColor);
      int g1 = rgbG(outerColor);
      int b1 = rgbB(outerColor);
      int r2 = lerpToWhite(r1, 0.3F);
      int g2 = lerpToWhite(g1, 0.3F);
      int b2 = lerpToWhite(b1, 0.3F);
      int r3 = lerpToWhite(r1, 0.68F);
      int g3 = lerpToWhite(g1, 0.68F);
      int b3 = lerpToWhite(b1, 0.68F);
      renderSphereShell(mat, vc, radius, r1, g1, b1, 42);
      renderSphereShell(mat, vc, radius * 0.82F, r2, g2, b2, 78);
      renderSphereShell(mat, vc, radius * 0.6F, r3, g3, b3, 124);
      renderSphereShell(mat, vc, radius * 0.34F, 255, 255, 255, 215);
   }

   private static void renderSphereShell(Matrix4f mat, VertexConsumer vc, float radius, int r, int g, int b, int a) {
      for (int lat = 0; lat < 14; lat++) {
         for (int lon = 0; lon < 24; lon++) {
            float x1 = SPHERE_X[lat][lon] * radius;
            float y1 = SPHERE_Y[lat][lon] * radius;
            float z1 = SPHERE_Z[lat][lon] * radius;
            float x2 = SPHERE_X[lat + 1][lon] * radius;
            float y2 = SPHERE_Y[lat + 1][lon] * radius;
            float z2 = SPHERE_Z[lat + 1][lon] * radius;
            float x3 = SPHERE_X[lat + 1][lon + 1] * radius;
            float y3 = SPHERE_Y[lat + 1][lon + 1] * radius;
            float z3 = SPHERE_Z[lat + 1][lon + 1] * radius;
            float x4 = SPHERE_X[lat][lon + 1] * radius;
            float y4 = SPHERE_Y[lat][lon + 1] * radius;
            float z4 = SPHERE_Z[lat][lon + 1] * radius;
            addDoubleSidedQuad(vc, mat, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, a);
         }
      }
   }

   private static void renderTorusLayers(Matrix4f mat, VertexConsumer vc, float outerRadius, float ringThickness, float alphaMul, int outerColor) {
      float tubeRadius = Math.max(0.05F, ringThickness * 0.5F);
      float majorRadius = Math.max(0.0F, outerRadius - tubeRadius);
      int r1 = rgbR(outerColor);
      int g1 = rgbG(outerColor);
      int b1 = rgbB(outerColor);
      int r2 = lerpToWhite(r1, 0.3F);
      int g2 = lerpToWhite(g1, 0.3F);
      int b2 = lerpToWhite(b1, 0.3F);
      int r3 = lerpToWhite(r1, 0.68F);
      int g3 = lerpToWhite(g1, 0.68F);
      int b3 = lerpToWhite(b1, 0.68F);
      renderTorusShell(mat, vc, majorRadius, tubeRadius, r1, g1, b1, scaledAlpha(46, alphaMul));
      renderTorusShell(mat, vc, majorRadius, tubeRadius * 0.78F, r2, g2, b2, scaledAlpha(82, alphaMul));
      renderTorusShell(mat, vc, majorRadius, tubeRadius * 0.55F, r3, g3, b3, scaledAlpha(126, alphaMul));
      renderTorusShell(mat, vc, majorRadius, tubeRadius * 0.28F, 255, 255, 255, scaledAlpha(220, alphaMul));
   }

   private static void renderTorusShell(Matrix4f mat, VertexConsumer vc, float majorRadius, float minorRadius, int r, int g, int b, int a) {
      for (int i = 0; i < 56; i++) {
         for (int j = 0; j < 18; j++) {
            float x1 = torusX(i, j, majorRadius, minorRadius);
            float y1 = torusY(j, minorRadius);
            float z1 = torusZ(i, j, majorRadius, minorRadius);
            float x2 = torusX(i + 1, j, majorRadius, minorRadius);
            float y2 = torusY(j, minorRadius);
            float z2 = torusZ(i + 1, j, majorRadius, minorRadius);
            float x3 = torusX(i + 1, j + 1, majorRadius, minorRadius);
            float y3 = torusY(j + 1, minorRadius);
            float z3 = torusZ(i + 1, j + 1, majorRadius, minorRadius);
            float x4 = torusX(i, j + 1, majorRadius, minorRadius);
            float y4 = torusY(j + 1, minorRadius);
            float z4 = torusZ(i, j + 1, majorRadius, minorRadius);
            addDoubleSidedQuad(vc, mat, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, a);
         }
      }
   }

   private static float torusX(int majorIndex, int minorIndex, float majorRadius, float minorRadius) {
      float radial = majorRadius + minorRadius * TORUS_MINOR_COS[minorIndex];
      return radial * TORUS_MAJOR_COS[majorIndex];
   }

   private static float torusY(int minorIndex, float minorRadius) {
      return minorRadius * TORUS_MINOR_SIN[minorIndex];
   }

   private static float torusZ(int majorIndex, int minorIndex, float majorRadius, float minorRadius) {
      float radial = majorRadius + minorRadius * TORUS_MINOR_COS[minorIndex];
      return radial * TORUS_MAJOR_SIN[majorIndex];
   }

   private static int scaledAlpha(int alpha, float alphaMul) {
      return Mth.clamp(Math.round((float)alpha * alphaMul), 0, 255);
   }

   private static int rgbR(int rgb) {
      return rgb >> 16 & 0xFF;
   }

   private static int rgbG(int rgb) {
      return rgb >> 8 & 0xFF;
   }

   private static int rgbB(int rgb) {
      return rgb & 0xFF;
   }

   private static int lerpToWhite(int channel, float amount) {
      return Mth.clamp(Math.round(Mth.lerp(amount, (float)channel, 255.0F)), 0, 255);
   }

   private static void addDoubleSidedQuad(
      VertexConsumer vc,
      Matrix4f mat,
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

   static {
      for (int lat = 0; lat <= 14; lat++) {
         float v = (float)lat / 14.0F;
         float phi = (float) Math.PI * v - (float) (Math.PI / 2);
         float cosPhi = Mth.cos(phi);
         float sinPhi = Mth.sin(phi);

         for (int lon = 0; lon <= 24; lon++) {
            float u = (float)lon / 24.0F;
            float theta = (float) (Math.PI * 2) * u;
            SPHERE_X[lat][lon] = cosPhi * Mth.cos(theta);
            SPHERE_Y[lat][lon] = sinPhi;
            SPHERE_Z[lat][lon] = cosPhi * Mth.sin(theta);
         }
      }

      for (int i = 0; i <= 56; i++) {
         float angle = (float) (Math.PI * 2) * (float)i / 56.0F;
         TORUS_MAJOR_COS[i] = Mth.cos(angle);
         TORUS_MAJOR_SIN[i] = Mth.sin(angle);
      }

      for (int i = 0; i <= 18; i++) {
         float angle = (float) (Math.PI * 2) * (float)i / 18.0F;
         TORUS_MINOR_COS[i] = Mth.cos(angle);
         TORUS_MINOR_SIN[i] = Mth.sin(angle);
      }

      SHOCKWAVE_RENDER = RenderType.create(
         "thedulling:shockwave_procedural",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         512,
         false,
         true,
         CompositeState.builder()
            .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
            .setTransparencyState(new TransparencyStateShard("shockwave_transparency", () -> {
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
            }, () -> RenderSystem.disableBlend()))
            .setCullState(new CullStateShard(false))
            .setDepthTestState(new DepthTestStateShard("lequal", 515))
            .setWriteMaskState(new WriteMaskStateShard(true, false))
            .createCompositeState(false)
      );
   }

   private static class ClientShockwave {
      final UUID id;
      final ResourceLocation dimensionId;
      final double x;
      final double y;
      final double z;
      final ShockwaveManager.Settings settings;
      int ageTicks;

      ClientShockwave(UUID id, ResourceLocation dimensionId, double x, double y, double z, ShockwaveManager.Settings settings, int ageTicks) {
         this.id = id;
         this.dimensionId = dimensionId;
         this.x = x;
         this.y = y;
         this.z = z;
         this.settings = settings;
         this.ageTicks = ageTicks;
      }
   }
}
