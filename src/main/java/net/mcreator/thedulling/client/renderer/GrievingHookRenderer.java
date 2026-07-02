package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.GrievingHookEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class GrievingHookRenderer extends EntityRenderer<GrievingHookEntity> {
   private static final ResourceLocation ROPE_TEX = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/grieving_hook_line1.png");
   private static final ResourceLocation TIP_TEX = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/grieving_hook_line2.png");

   public GrievingHookRenderer(Context ctx) {
      super(ctx);
      this.shadowRadius = 0.0F;
   }

   public void render(GrievingHookEntity entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      Entity owner = entity.getOwnerEntity();
      if (owner != null) {
         double ex = Mth.lerp((double)partialTicks, entity.xOld, entity.getX());
         double ey = Mth.lerp((double)partialTicks, entity.yOld, entity.getY());
         double ez = Mth.lerp((double)partialTicks, entity.zOld, entity.getZ());
         Vec3 end = new Vec3(ex, ey, ez);
         double ox = Mth.lerp((double)partialTicks, owner.xOld, owner.getX());
         double oy = Mth.lerp((double)partialTicks, owner.yOld, owner.getY()) + (double)owner.getBbHeight() * 0.6;
         double oz = Mth.lerp((double)partialTicks, owner.zOld, owner.getZ());
         Vec3 forward = owner.getLookAngle().scale(0.15);
         Vec3 start = new Vec3(ox, oy, oz).add(forward);
         Vec3 ropeVec = start.subtract(end);
         this.renderTiledRope(entity, ropeVec, poseStack, buffer, packedLight);
      }

      this.renderHookTip(poseStack, buffer, packedLight);
      super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
   }

   private void renderTiledRope(GrievingHookEntity entity, Vec3 ropeVec, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      double length = ropeVec.length();
      if (!(length < 0.001)) {
         VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(ROPE_TEX));
         double segLen = 0.5;
         int segs = Math.max(1, (int)Math.ceil(length / segLen));
         Vec3 camWorld = this.entityRenderDispatcher.camera.getPosition();
         Vec3 camLocal = camWorld.subtract(entity.position());
         float halfWidth = 0.035F;
         poseStack.pushPose();
         Matrix4f pose = poseStack.last().pose();
         Matrix3f normal = poseStack.last().normal();

         for (int i = 0; i < segs; i++) {
            double t0 = (double)i / (double)segs;
            double t1 = (double)(i + 1) / (double)segs;
            Vec3 a = ropeVec.scale(t0);
            Vec3 b = ropeVec.scale(t1);
            Vec3 segDir = b.subtract(a).normalize();
            Vec3 mid = a.add(b).scale(0.5);
            Vec3 toCam = camLocal.subtract(mid);
            if (toCam.lengthSqr() < 1.0E-6) {
               toCam = new Vec3(0.0, 1.0, 0.0);
            }

            Vec3 perp = segDir.cross(toCam).normalize();
            if (perp.lengthSqr() < 1.0E-6) {
               perp = segDir.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            }

            perp = perp.scale((double)halfWidth);
            Vec3 a1 = a.add(perp);
            Vec3 a2 = a.subtract(perp);
            Vec3 b2 = b.subtract(perp);
            Vec3 b1 = b.add(perp);
            addVertex(vc, pose, normal, (float)a1.x, (float)a1.y, (float)a1.z, 1.0F, 0.0F, packedLight);
            addVertex(vc, pose, normal, (float)a2.x, (float)a2.y, (float)a2.z, 0.0F, 0.0F, packedLight);
            addVertex(vc, pose, normal, (float)b2.x, (float)b2.y, (float)b2.z, 0.0F, 1.0F, packedLight);
            addVertex(vc, pose, normal, (float)b1.x, (float)b1.y, (float)b1.z, 1.0F, 1.0F, packedLight);
         }

         poseStack.popPose();
      }
   }

   private void renderHookTip(PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(TIP_TEX));
      poseStack.pushPose();
      poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
      poseStack.scale(0.35F, 0.35F, 0.35F);
      Matrix4f pose = poseStack.last().pose();
      Matrix3f normal = poseStack.last().normal();
      addVertex(vc, pose, normal, -0.5F, -0.5F, 0.0F, 0.0F, 1.0F, packedLight);
      addVertex(vc, pose, normal, 0.5F, -0.5F, 0.0F, 1.0F, 1.0F, packedLight);
      addVertex(vc, pose, normal, 0.5F, 0.5F, 0.0F, 1.0F, 0.0F, packedLight);
      addVertex(vc, pose, normal, -0.5F, 0.5F, 0.0F, 0.0F, 0.0F, packedLight);
      poseStack.popPose();
   }

   private static void addVertex(VertexConsumer vc, Matrix4f pose, Matrix3f normal, float x, float y, float z, float u, float v, int light) {
      vc.vertex(pose, x, y, z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }

   public ResourceLocation getTextureLocation(GrievingHookEntity entity) {
      return TIP_TEX;
   }
}
