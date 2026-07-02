package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.mcreator.thedulling.entity.StainChainEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class StainChainRenderer extends EntityRenderer<StainChainEntity> {
   private static final ResourceLocation TEX_CHAIN = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/stainchain3.png");
   private static final ResourceLocation TEX_TIP = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/stainchain3.png");
   private static final float HALF_WIDTH = 0.15F;

   public StainChainRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(StainChainEntity entity) {
      return TEX_CHAIN;
   }

   public void render(StainChainEntity chain, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      if (chain.level().getEntity(chain.getOwnerIdSynced()) instanceof LivingEntity livingOwner) {
         Vec3 end = lerpPos(chain, partialTicks);
         Vec3 start = lerpChest(livingOwner, partialTicks);
         Vec3 relStart = start.subtract(end);
         Vec3 relEnd = Vec3.ZERO;
         Vec3 axis = relEnd.subtract(relStart);
         double length = axis.length();
         if (!(length < 0.01)) {
            Vec3 dir = axis.normalize();
            Vec3 upGuess = new Vec3(0.0, 1.0, 0.0);
            if (Math.abs(dir.dot(upGuess)) > 0.98) {
               upGuess = new Vec3(1.0, 0.0, 0.0);
            }

            Vec3 p1 = dir.cross(upGuess).normalize();
            Vec3 p2 = dir.cross(p1).normalize();
            double roll = Math.toRadians(45.0);
            double c = Math.cos(roll);
            double s = Math.sin(roll);
            Vec3 rp1 = p1.scale(c).add(p2.scale(-s));
            Vec3 rp2 = p1.scale(s).add(p2.scale(c));
            p1 = rp1;
            p2 = rp2;
            VertexConsumer vcChain = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX_CHAIN));
            VertexConsumer vcTip = buffer.getBuffer(RenderType.entityCutoutNoCull(TEX_TIP));
            Pose pose = poseStack.last();
            Matrix4f mat = pose.pose();
            Matrix3f nmat = pose.normal();
            double segLen = 1.0;
            double tipLen = 0.7;
            double chainLen = Math.max(0.0, length - tipLen);
            int segCount = Mth.ceil((float)(chainLen / segLen));

            for (int i = 0; i < segCount; i++) {
               double a = (double)i * segLen;
               double b = Math.min(chainLen, (double)(i + 1) * segLen);
               Vec3 s0 = relStart.add(dir.scale(a));
               Vec3 s1 = relStart.add(dir.scale(b));
               renderSegment(vcChain, mat, nmat, s0, s1, p1, 0.15F, packedLight);
               renderSegment(vcChain, mat, nmat, s0, s1, p2, 0.15F, packedLight);
            }

            Vec3 t0 = relStart.add(dir.scale(chainLen));
            Vec3 t1 = relStart.add(dir.scale(length));
            renderSegment(vcTip, mat, nmat, t0, t1, p1, 0.1725F, packedLight);
            renderSegment(vcTip, mat, nmat, t0, t1, p2, 0.1725F, packedLight);
            if (buffer instanceof BufferSource bs) {
               bs.endBatch(RenderType.entityCutoutNoCull(TEX_CHAIN));
            }

            super.render(chain, entityYaw, partialTicks, poseStack, buffer, packedLight);
         }
      }
   }

   private static Vec3 lerpPos(Entity e, float pt) {
      double x = Mth.lerp((double)pt, e.xOld, e.getX());
      double y = Mth.lerp((double)pt, e.yOld, e.getY());
      double z = Mth.lerp((double)pt, e.zOld, e.getZ());
      return new Vec3(x, y, z);
   }

   private static Vec3 lerpEye(LivingEntity e, float pt) {
      double x = Mth.lerp((double)pt, e.xOld, e.getX());
      double y = Mth.lerp((double)pt, e.yOld, e.getY()) + (double)e.getEyeHeight();
      double z = Mth.lerp((double)pt, e.zOld, e.getZ());
      return new Vec3(x, y, z);
   }

   private static Vec3 lerpChest(LivingEntity e, float pt) {
      double x = Mth.lerp((double)pt, e.xOld, e.getX());
      double y = Mth.lerp((double)pt, e.yOld, e.getY()) + (double)e.getBbHeight() * 0.75;
      double z = Mth.lerp((double)pt, e.zOld, e.getZ());
      return new Vec3(x, y, z);
   }

   private static void renderSegment(VertexConsumer vc, Matrix4f mat, Matrix3f nmat, Vec3 a, Vec3 b, Vec3 offsetVec, float halfWidth, int light) {
      Vec3 off = offsetVec.scale((double)halfWidth);
      Vec3 v0 = a.add(off);
      Vec3 v1 = a.subtract(off);
      Vec3 v2 = b.subtract(off);
      Vec3 v3 = b.add(off);
      Vec3 edge1 = v3.subtract(v0);
      Vec3 edge2 = v1.subtract(v0);
      Vec3 n = edge1.cross(edge2).normalize();
      float u0 = 0.0F;
      float u1 = 1.0F;
      float v0uv = 0.0F;
      float v1uv = 1.0F;
      putVertex(vc, mat, nmat, v0, u0, v0uv, n, light);
      putVertex(vc, mat, nmat, v1, u0, v1uv, n, light);
      putVertex(vc, mat, nmat, v2, u1, v1uv, n, light);
      putVertex(vc, mat, nmat, v3, u1, v0uv, n, light);
   }

   private static void putVertex(VertexConsumer vc, Matrix4f mat, Matrix3f nmat, Vec3 pos, float u, float v, Vec3 normal, int light) {
      vc.vertex(mat, (float)pos.x, (float)pos.y, (float)pos.z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(nmat, (float)normal.x, (float)normal.y, (float)normal.z)
         .endVertex();
   }
}
