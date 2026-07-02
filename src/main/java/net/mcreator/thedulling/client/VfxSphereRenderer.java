package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class VfxSphereRenderer {
   private static final int LAT_SEGMENTS = 14;
   private static final int LON_SEGMENTS = 28;
   private static final float[][] UNIT_X = new float[15][29];
   private static final float[][] UNIT_Y = new float[15][29];
   private static final float[][] UNIT_Z = new float[15][29];
   private static final float[] GLOW_LAYER_SCALE = new float[]{0.54F, 0.72F, 0.9F, 1.05F, 1.18F};
   private static final float[] GLOW_LAYER_ALPHA = new float[]{0.06F, 0.08F, 0.1F, 0.08F, 0.05F};
   private static final float[] SHADOW_LAYER_SCALE = new float[]{0.56F, 0.74F, 0.92F, 1.07F, 1.22F};
   private static final float[] SHADOW_LAYER_ALPHA = new float[]{0.05F, 0.07F, 0.09F, 0.08F, 0.06F};

   private VfxSphereRenderer() {
   }

   public static RenderType sphereRenderType() {
      return VfxSphereRenderer.SphereRenderType.SPHERE_TRANSLUCENT;
   }

   public static void renderSingleSphere(
      PoseStack poseStack,
      MultiBufferSource buffer,
      double centerX,
      double centerY,
      double centerZ,
      float radius,
      float red,
      float green,
      float blue,
      float alpha,
      float brightness
   ) {
      if (!(radius <= 0.0F) && !(alpha <= 0.0F)) {
         VertexConsumer vc = buffer.getBuffer(sphereRenderType());
         renderShell(poseStack, vc, centerX, centerY, centerZ, radius, red, green, blue, alpha, brightness, 0.0F, 0.0F, 0.0F);
      }
   }

   public static void renderAura(
      PoseStack poseStack, MultiBufferSource buffer, double centerX, double centerY, double centerZ, float baseRadius, float time, int seed, boolean shadow
   ) {
      if (!(baseRadius <= 0.0F)) {
         float pulse = 1.0F + 0.04F * Mth.sin(time * 0.11F + (float)seed * 0.17F);
         float radius = baseRadius * pulse;
         float red = shadow ? 0.03F : 1.0F;
         float green = shadow ? 0.04F : 1.0F;
         float blue = shadow ? 0.08F : 0.98F;
         float[] scales = shadow ? SHADOW_LAYER_SCALE : GLOW_LAYER_SCALE;
         float[] alphas = shadow ? SHADOW_LAYER_ALPHA : GLOW_LAYER_ALPHA;
         VertexConsumer vc = buffer.getBuffer(sphereRenderType());

         for (int i = 0; i < scales.length; i++) {
            float shellRadius = radius * scales[i];
            float shellAlpha = alphas[i];
            float ripple = 0.02F + (float)i * 0.006F;
            float phase = time * (0.1F + (float)i * 0.015F) + (float)seed * 0.37F + (float)i * 1.91F;
            renderShell(poseStack, vc, centerX, centerY, centerZ, shellRadius, red, green, blue, shellAlpha, 1.0F, ripple, time, phase);
         }
      }
   }

   private static void renderShell(
      PoseStack poseStack,
      VertexConsumer vc,
      double centerX,
      double centerY,
      double centerZ,
      float baseRadius,
      float red,
      float green,
      float blue,
      float alpha,
      float brightness,
      float rippleAmount,
      float time,
      float phase
   ) {
      Matrix4f matrix = poseStack.last().pose();
      float r = Mth.clamp(red * brightness, 0.0F, 1.0F);
      float g = Mth.clamp(green * brightness, 0.0F, 1.0F);
      float b = Mth.clamp(blue * brightness, 0.0F, 1.0F);

      for (int lat = 0; lat < 14; lat++) {
         for (int lon = 0; lon < 28; lon++) {
            float r00 = warpedRadius(baseRadius, lat, lon, rippleAmount, time, phase);
            float r01 = warpedRadius(baseRadius, lat, lon + 1, rippleAmount, time, phase);
            float r11 = warpedRadius(baseRadius, lat + 1, lon + 1, rippleAmount, time, phase);
            float r10 = warpedRadius(baseRadius, lat + 1, lon, rippleAmount, time, phase);
            float x00 = (float)centerX + UNIT_X[lat][lon] * r00;
            float y00 = (float)centerY + UNIT_Y[lat][lon] * r00;
            float z00 = (float)centerZ + UNIT_Z[lat][lon] * r00;
            float x01 = (float)centerX + UNIT_X[lat][lon + 1] * r01;
            float y01 = (float)centerY + UNIT_Y[lat][lon + 1] * r01;
            float z01 = (float)centerZ + UNIT_Z[lat][lon + 1] * r01;
            float x11 = (float)centerX + UNIT_X[lat + 1][lon + 1] * r11;
            float y11 = (float)centerY + UNIT_Y[lat + 1][lon + 1] * r11;
            float z11 = (float)centerZ + UNIT_Z[lat + 1][lon + 1] * r11;
            float x10 = (float)centerX + UNIT_X[lat + 1][lon] * r10;
            float y10 = (float)centerY + UNIT_Y[lat + 1][lon] * r10;
            float z10 = (float)centerZ + UNIT_Z[lat + 1][lon] * r10;
            vertex(vc, matrix, x00, y00, z00, r, g, b, alpha);
            vertex(vc, matrix, x01, y01, z01, r, g, b, alpha);
            vertex(vc, matrix, x11, y11, z11, r, g, b, alpha);
            vertex(vc, matrix, x10, y10, z10, r, g, b, alpha);
         }
      }
   }

   private static float warpedRadius(float baseRadius, int lat, int lon, float rippleAmount, float time, float phase) {
      if (rippleAmount <= 0.0F) {
         return baseRadius;
      } else {
         float u = (float)lon / 28.0F;
         float v = (float)lat / 14.0F;
         float waveA = Mth.sin(u * (float) (Math.PI * 2) * 3.0F + time * 0.14F + phase);
         float waveB = Mth.sin(v * (float) Math.PI * 5.0F - time * 0.09F + phase * 0.73F);
         return baseRadius * (1.0F + rippleAmount * (waveA * 0.65F + waveB * 0.35F));
      }
   }

   private static void vertex(VertexConsumer vc, Matrix4f matrix, float x, float y, float z, float r, float g, float b, float a) {
      vc.vertex(matrix, x, y, z).color(r, g, b, a).endVertex();
   }

   static {
      for (int lat = 0; lat <= 14; lat++) {
         float v = (float)lat / 14.0F;
         float phi = Mth.lerp(v, (float) (-Math.PI / 2), (float) (Math.PI / 2));
         float cosPhi = Mth.cos(phi);
         float sinPhi = Mth.sin(phi);

         for (int lon = 0; lon <= 28; lon++) {
            float u = (float)lon / 28.0F;
            float theta = u * (float) (Math.PI * 2);
            UNIT_X[lat][lon] = cosPhi * Mth.cos(theta);
            UNIT_Y[lat][lon] = sinPhi;
            UNIT_Z[lat][lon] = cosPhi * Mth.sin(theta);
         }
      }
   }

   private static final class SphereRenderType extends RenderType {
      private static final RenderType SPHERE_TRANSLUCENT = create(
         "thedulling_sphere_translucent",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         256,
         false,
         true,
         CompositeState.builder()
            .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
            .setCullState(NO_CULL)
            .setDepthTestState(LEQUAL_DEPTH_TEST)
            .setWriteMaskState(COLOR_WRITE)
            .createCompositeState(true)
      );

      private SphereRenderType(
         String name, VertexFormat format, Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState
      ) {
         super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
      }
   }
}
