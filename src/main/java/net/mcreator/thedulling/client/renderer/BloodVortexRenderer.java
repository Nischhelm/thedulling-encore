package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.BloodVortexEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class BloodVortexRenderer extends EntityRenderer<BloodVortexEntity> {
   private static final int LAT_STEPS = 16;
   private static final int LON_STEPS = 32;

   public BloodVortexRenderer(Context context) {
      super(context);
   }

   public void render(BloodVortexEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      float radius = entity.getCurrentRenderRadius(partialTicks);
      if (!(radius <= 0.001F)) {
         VertexConsumer vc = buffer.getBuffer(BloodVortexRenderTypes.bloodVortex());
         Matrix4f mat = poseStack.last().pose();
         float time = (float)entity.tickCount + partialTicks;
         float r = 0.62F;
         float g = 0.03F;
         float b = 0.06F;
         float a = 1.0F;

         for (int lat = 0; lat < 16; lat++) {
            float v0 = (float)lat / 16.0F;
            float v1 = (float)(lat + 1) / 16.0F;
            float phi0 = (float)((-Math.PI / 2) + Math.PI * (double)v0);
            float phi1 = (float)((-Math.PI / 2) + Math.PI * (double)v1);

            for (int lon = 0; lon < 32; lon++) {
               float u0 = (float)lon / 32.0F;
               float u1 = (float)(lon + 1) / 32.0F;
               float theta0 = (float)((Math.PI * 2) * (double)u0);
               float theta1 = (float)((Math.PI * 2) * (double)u1);
               Vector3f p00 = vertexFor(theta0, phi0, radius, time);
               Vector3f p10 = vertexFor(theta1, phi0, radius, time);
               Vector3f p11 = vertexFor(theta1, phi1, radius, time);
               Vector3f p01 = vertexFor(theta0, phi1, radius, time);
               vc.vertex(mat, p00.x, p00.y, p00.z).color(r, g, b, a).endVertex();
               vc.vertex(mat, p10.x, p10.y, p10.z).color(r, g, b, a).endVertex();
               vc.vertex(mat, p11.x, p11.y, p11.z).color(r, g, b, a).endVertex();
               vc.vertex(mat, p01.x, p01.y, p01.z).color(r, g, b, a).endVertex();
            }
         }

         super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
      }
   }

   private static Vector3f vertexFor(float theta, float phi, float baseRadius, float time) {
      float ripple = 0.13F * Mth.sin(theta * 5.0F + time * 0.95F + Mth.sin(phi * 4.0F - time * 0.65F) * 2.2F)
         + 0.1F * Mth.sin(phi * 7.0F - time * 1.55F + Mth.cos(theta * 3.0F + time * 0.8F) * 1.8F)
         + 0.07F * Mth.sin((theta + phi) * 11.0F + time * 2.1F)
         + 0.05F * Mth.cos(theta * 13.0F - phi * 9.0F + time * 1.75F);
      float radius = baseRadius * (1.0F + ripple);
      float cosPhi = Mth.cos(phi);
      float x = radius * cosPhi * Mth.cos(theta);
      float y = radius * Mth.sin(phi);
      float z = radius * cosPhi * Mth.sin(theta);
      return new Vector3f(x, y, z);
   }

   public ResourceLocation getTextureLocation(BloodVortexEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
