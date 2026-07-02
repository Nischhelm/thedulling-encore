package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.entity.HolyBladeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class HolyBladeRenderer extends EntityRenderer<HolyBladeEntity> {
   private static final int SPHERE_LAT = 10;
   private static final int SPHERE_LON = 20;
   private static final int CYL_SEGS = 18;
   private static final int CAP_SEGS = 5;

   public HolyBladeRenderer(Context context) {
      super(context);
   }

   public void render(HolyBladeEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      Vec3 motion = entity.getDeltaMovement();
      if (motion.lengthSqr() < 1.0E-7) {
         motion = Vec3.directionFromRotation(entity.getXRot(), entity.getYRot());
      }

      motion = motion.normalize();
      poseStack.pushPose();
      Vec3 bladeAxis = HolyBladeEntity.getHolyBladeAxisFromForward(motion);
      Quaternionf rot = new Quaternionf().rotationTo(new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f((float)bladeAxis.x, (float)bladeAxis.y, (float)bladeAxis.z));
      poseStack.mulPose(rot);
      VertexConsumer vc = buffer.getBuffer(HolyBladeRenderTypes.holyBlade());
      renderLayer(poseStack, vc, 0.25F, 0.18F, 1.5F, 1.0F, 0.82F, 0.18F, 0.22F);
      renderLayer(poseStack, vc, 0.2F, 0.145F, 1.5F, 1.0F, 0.92F, 0.38F, 0.4F);
      renderLayer(poseStack, vc, 0.14F, 0.1F, 1.5F, 1.0F, 1.0F, 1.0F, 0.9F);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   private static void renderLayer(
      PoseStack poseStack, VertexConsumer vc, float coreRadius, float bladeRadius, float bladeLength, float r, float g, float b, float a
   ) {
      renderSphere(poseStack, vc, coreRadius, r, g, b, a);
      float capLength = 0.3F;
      renderCylinderX(poseStack, vc, coreRadius, coreRadius + bladeLength - capLength, bladeRadius, r, g, b, a);
      renderConeX(poseStack, vc, coreRadius + bladeLength - capLength, coreRadius + bladeLength, bladeRadius, 0.0F, r, g, b, a);
      renderCylinderX(poseStack, vc, -coreRadius - bladeLength + capLength, -coreRadius, bladeRadius, r, g, b, a);
      renderConeX(poseStack, vc, -coreRadius - bladeLength, -coreRadius - bladeLength + capLength, 0.0F, bladeRadius, r, g, b, a);
   }

   private static void renderSphere(PoseStack poseStack, VertexConsumer vc, float radius, float r, float g, float b, float a) {
      Matrix4f mat = poseStack.last().pose();

      for (int lat = 0; lat < 10; lat++) {
         float v0 = (float)lat / 10.0F;
         float v1 = (float)(lat + 1) / 10.0F;
         float phi0 = (float)((-Math.PI / 2) + Math.PI * (double)v0);
         float phi1 = (float)((-Math.PI / 2) + Math.PI * (double)v1);

         for (int lon = 0; lon < 20; lon++) {
            float u0 = (float)lon / 20.0F;
            float u1 = (float)(lon + 1) / 20.0F;
            float theta0 = (float)((Math.PI * 2) * (double)u0);
            float theta1 = (float)((Math.PI * 2) * (double)u1);
            Vector3f p00 = spherePos(theta0, phi0, radius);
            Vector3f p10 = spherePos(theta1, phi0, radius);
            Vector3f p11 = spherePos(theta1, phi1, radius);
            Vector3f p01 = spherePos(theta0, phi1, radius);
            vc.vertex(mat, p00.x, p00.y, p00.z).color(r, g, b, a).endVertex();
            vc.vertex(mat, p10.x, p10.y, p10.z).color(r, g, b, a).endVertex();
            vc.vertex(mat, p11.x, p11.y, p11.z).color(r, g, b, a).endVertex();
            vc.vertex(mat, p01.x, p01.y, p01.z).color(r, g, b, a).endVertex();
         }
      }
   }

   private static Vector3f spherePos(float theta, float phi, float radius) {
      float cosPhi = Mth.cos(phi);
      float x = radius * cosPhi * Mth.cos(theta);
      float y = radius * Mth.sin(phi);
      float z = radius * cosPhi * Mth.sin(theta);
      return new Vector3f(x, y, z);
   }

   private static void renderCylinderX(PoseStack poseStack, VertexConsumer vc, float x0, float x1, float radius, float r, float g, float b, float a) {
      Matrix4f mat = poseStack.last().pose();

      for (int i = 0; i < 18; i++) {
         float ang0 = (float)((Math.PI * 2) * (double)i / 18.0);
         float ang1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
         float y00 = Mth.cos(ang0) * radius;
         float z00 = Mth.sin(ang0) * radius;
         float y10 = Mth.cos(ang1) * radius;
         float z10 = Mth.sin(ang1) * radius;
         vc.vertex(mat, x0, y00, z00).color(r, g, b, a).endVertex();
         vc.vertex(mat, x0, y10, z10).color(r, g, b, a).endVertex();
         vc.vertex(mat, x1, y10, z10).color(r, g, b, a).endVertex();
         vc.vertex(mat, x1, y00, z00).color(r, g, b, a).endVertex();
      }
   }

   private static void renderConeX(PoseStack poseStack, VertexConsumer vc, float x0, float x1, float radius0, float radius1, float r, float g, float b, float a) {
      Matrix4f mat = poseStack.last().pose();

      for (int slice = 0; slice < 5; slice++) {
         float t0 = (float)slice / 5.0F;
         float t1 = (float)(slice + 1) / 5.0F;
         float xr0 = Mth.lerp(t0, x0, x1);
         float xr1 = Mth.lerp(t1, x0, x1);
         float rr0 = Mth.lerp(t0, radius0, radius1);
         float rr1 = Mth.lerp(t1, radius0, radius1);

         for (int i = 0; i < 18; i++) {
            float ang0 = (float)((Math.PI * 2) * (double)i / 18.0);
            float ang1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
            float y00 = Mth.cos(ang0) * rr0;
            float z00 = Mth.sin(ang0) * rr0;
            float y10 = Mth.cos(ang1) * rr0;
            float z10 = Mth.sin(ang1) * rr0;
            float y01 = Mth.cos(ang0) * rr1;
            float z01 = Mth.sin(ang0) * rr1;
            float y11 = Mth.cos(ang1) * rr1;
            float z11 = Mth.sin(ang1) * rr1;
            vc.vertex(mat, xr0, y00, z00).color(r, g, b, a).endVertex();
            vc.vertex(mat, xr0, y10, z10).color(r, g, b, a).endVertex();
            vc.vertex(mat, xr1, y11, z11).color(r, g, b, a).endVertex();
            vc.vertex(mat, xr1, y01, z01).color(r, g, b, a).endVertex();
         }
      }
   }

   public ResourceLocation getTextureLocation(HolyBladeEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
