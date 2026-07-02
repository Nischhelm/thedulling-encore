package net.mcreator.thedulling.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.client.ThedullingRenderTypes;
import net.mcreator.thedulling.entity.DullHealerEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class HealingBeamRenderUtil {
   private static final int SIDES = 12;

   private HealingBeamRenderUtil() {
   }

   public static void render(DullHealerEntity healer, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource) {
      if (healer.isVisuallyHealing()) {
         LivingEntity target = healer.getHealBeamTarget();
         if (target != null && target.isAlive()) {
            Vec3 healerPos = lerpPos(healer, partialTick).add(0.0, (double)healer.getBbHeight() * 0.6, 0.0);
            Vec3 targetPos = lerpPos(target, partialTick).add(0.0, (double)target.getBbHeight() * 0.6, 0.0);
            Vec3 delta = targetPos.subtract(healerPos);
            if (!(delta.lengthSqr() < 1.0E-6)) {
               float pulse = 0.9F + 0.1F * (float)Math.sin((double)(((float)healer.tickCount + partialTick) * 0.45F));
               poseStack.pushPose();
               poseStack.translate(0.0, (double)healer.getBbHeight() * 0.6, 0.0);
               VertexConsumer vc = bufferSource.getBuffer(ThedullingRenderTypes.HEAL_BEAM);
               drawCylinder(vc, poseStack, delta, 0.11F, 255, 70, 185, clampAlpha(120.0F * pulse));
               drawCylinder(vc, poseStack, delta, 0.072F, 255, 155, 220, clampAlpha(165.0F * pulse));
               drawCylinder(vc, poseStack, delta, 0.036F, 255, 255, 255, 220);
               poseStack.popPose();
            }
         }
      }
   }

   private static Vec3 lerpPos(Entity entity, float partialTick) {
      return new Vec3(
         Mth.lerp((double)partialTick, entity.xo, entity.getX()),
         Mth.lerp((double)partialTick, entity.yo, entity.getY()),
         Mth.lerp((double)partialTick, entity.zo, entity.getZ())
      );
   }

   private static int clampAlpha(float value) {
      return Mth.clamp((int)value, 0, 255);
   }

   private static void drawCylinder(VertexConsumer vc, PoseStack poseStack, Vec3 delta, float radius, int r, int g, int b, int a) {
      double length = delta.length();
      if (!(length < 1.0E-6)) {
         Vec3 dir = delta.scale(1.0 / length);
         Vec3 ref = Math.abs(dir.y) < 0.98 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
         Vec3 right = dir.cross(ref).normalize();
         Vec3 up = right.cross(dir).normalize();
         Matrix4f pose = poseStack.last().pose();

         for (int i = 0; i < 12; i++) {
            double a0 = (Math.PI * 2) * (double)i / 12.0;
            double a1 = (Math.PI * 2) * (double)(i + 1) / 12.0;
            Vec3 ring0 = right.scale(Math.cos(a0) * (double)radius).add(up.scale(Math.sin(a0) * (double)radius));
            Vec3 ring1 = right.scale(Math.cos(a1) * (double)radius).add(up.scale(Math.sin(a1) * (double)radius));
            Vec3 v11 = delta.add(ring1);
            Vec3 v10 = delta.add(ring0);
            vertex(vc, pose, ring0, r, g, b, a);
            vertex(vc, pose, ring1, r, g, b, a);
            vertex(vc, pose, v11, r, g, b, a);
            vertex(vc, pose, v10, r, g, b, a);
         }
      }
   }

   private static void vertex(VertexConsumer vc, Matrix4f pose, Vec3 pos, int r, int g, int b, int a) {
      vc.vertex(pose, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, a).endVertex();
   }
}
