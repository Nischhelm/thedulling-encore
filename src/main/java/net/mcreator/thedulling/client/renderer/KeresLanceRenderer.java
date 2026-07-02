package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.KerAttackRenderTypes;
import net.mcreator.thedulling.entity.KeresLanceEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class KeresLanceRenderer extends EntityRenderer<KeresLanceEntity> {
   private static final int RADIAL = 18;
   private static final int LENGTH_SEGMENTS = 34;

   public KeresLanceRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public void render(KeresLanceEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      Vec3 dir = Vec3.directionFromRotation(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot()));
      if (dir.lengthSqr() < 1.0E-6) {
         dir = new Vec3(0.0, 1.0, 0.0);
      }

      dir = dir.normalize();
      float age = (float)entity.tickCount + partialTick;
      float intro = smooth(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
      float outro = 1.0F;
      if (entity.isImpactOutro()) {
         outro = 1.0F - smooth(Mth.clamp(((float)entity.getOutroTicks() + partialTick) / 5.0F, 0.0F, 1.0F));
      }

      float fade = intro * outro;
      if (!(fade <= 0.001F)) {
         float scale = entity.getRenderScale() * fade;
         float length = 4.75F * scale;
         poseStack.pushPose();
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)dir.x, (float)dir.y, (float)dir.z);
         poseStack.mulPose(rotation);
         VertexConsumer vc = bufferSource.getBuffer(KerAttackRenderTypes.kerEnergy());
         float time = (float)entity.tickCount + partialTick;
         renderLanceLayer(poseStack, vc, length, 0.22F * scale, 1.0F, 0.58F, 0.1F, 0.3F * fade, time, (long)entity.getId());
         renderLanceLayer(poseStack, vc, length, 0.155F * scale, 1.0F, 0.78F, 0.28F, 0.48F * fade, time + 4.0F, (long)(entity.getId() + 7));
         renderLanceLayer(poseStack, vc, length, 0.09F * scale, 1.0F, 0.96F, 0.76F, 0.7F * fade, time + 9.0F, (long)(entity.getId() + 13));
         renderLanceLayer(poseStack, vc, length, 0.045F * scale, 1.0F, 1.0F, 1.0F, 1.0F * fade, time + 15.0F, (long)(entity.getId() + 19));
         poseStack.popPose();
         super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      }
   }

   private static void renderLanceLayer(
      PoseStack poseStack, VertexConsumer vc, float length, float baseRadius, float r, float g, float b, float a, float time, long seed
   ) {
      Matrix4f matrix = poseStack.last().pose();
      float half = length * 0.5F;

      for (int z = 0; z < 34; z++) {
         float t0 = (float)z / 34.0F;
         float t1 = (float)(z + 1) / 34.0F;
         float z0 = Mth.lerp(t0, -half, half);
         float z1 = Mth.lerp(t1, -half, half);

         for (int i = 0; i < 18; i++) {
            float a0 = (float)((Math.PI * 2) * (double)i / 18.0);
            float a1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
            float r00 = profileRadius(t0, baseRadius, time, seed, a0);
            float r01 = profileRadius(t0, baseRadius, time, seed, a1);
            float r10 = profileRadius(t1, baseRadius, time, seed, a0);
            float r11 = profileRadius(t1, baseRadius, time, seed, a1);
            vertex(matrix, vc, Mth.cos(a0) * r00, Mth.sin(a0) * r00, z0, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a1) * r01, Mth.sin(a1) * r01, z0, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a1) * r11, Mth.sin(a1) * r11, z1, r, g, b, a);
            vertex(matrix, vc, Mth.cos(a0) * r10, Mth.sin(a0) * r10, z1, r, g, b, a);
         }
      }
   }

   private static float profileRadius(float t, float base, float time, long seed, float angle) {
      float taper = Mth.sin((float) Math.PI * t);
      taper = Math.max(0.0F, taper);
      float bulge = 0.0F;
      bulge += gauss(t, 0.2F, 0.035F) * 0.65F;
      bulge += gauss(t, 0.5F, 0.08F) * 0.95F;
      bulge += gauss(t, 0.8F, 0.035F) * 0.65F;
      float ripple = 1.0F
         + Mth.sin(time * 0.42F + t * 24.0F + angle * 3.0F + (float)(seed % 37L)) * 0.14F
         + Mth.sin(time * 0.25F - t * 15.0F + angle * 6.0F + (float)(seed % 23L)) * 0.09F;
      return base * taper * (1.0F + bulge) * ripple;
   }

   private static float gauss(float x, float center, float width) {
      float d = (x - center) / width;
      return (float)Math.exp((double)(-d * d));
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void vertex(Matrix4f matrix, VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a) {
      vc.vertex(matrix, x, y, z).color(r, g, b, a).endVertex();
   }

   public ResourceLocation getTextureLocation(KeresLanceEntity entity) {
      return TextureAtlas.LOCATION_BLOCKS;
   }
}
