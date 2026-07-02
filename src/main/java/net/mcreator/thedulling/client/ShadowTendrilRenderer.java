package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class ShadowTendrilRenderer {
   private static final ResourceLocation WHITE_PIXEL = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/white.png");
   private static final TagKey<EntityType<?>> SHADOW_TENDRIL_HOSTS = TagKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "shadow_tendril_hosts")
   );
   private static final int TENDRIL_COUNT = 4;
   private static final int SEGMENTS = 14;

   private ShadowTendrilRenderer() {
   }

   public static boolean shouldRender(LivingEntity entity, boolean debugAlwaysRender) {
      return debugAlwaysRender ? true : entity.getType().is(SHADOW_TENDRIL_HOSTS) || entity.getTags().contains("ShadowTendrils");
   }

   public static void renderTendrils(
      PoseStack poseStack, MultiBufferSource buffer, int packedLight, LivingEntity entity, float partialTicks, float ageInTicks, boolean debugAlwaysRender
   ) {
      if (shouldRender(entity, debugAlwaysRender)) {
         if (!entity.isInvisible()) {
            Entity camera = Minecraft.getInstance().getCameraEntity();
            if (camera == null || !(entity.distanceToSqr(camera) > 6400.0)) {
               VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(WHITE_PIXEL));
               poseStack.pushPose();
               float sizeScale = Mth.clamp(Math.max(entity.getBbWidth() * 1.25F, entity.getBbHeight() * 0.58F), 0.95F, 3.0F);
               float anchorY = entity.getBbHeight() * 0.5F;
               float anchorZ = 0.0F;
               poseStack.translate(0.0, (double)anchorY, (double)anchorZ);
               float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
               Vec3 worldVel = entity.getDeltaMovement();
               Vec3 localVel = worldToLocalXZ(worldVel, bodyYaw);
               LivingEntity target = entity instanceof Mob mob ? mob.getTarget() : null;
               Vec3 localTargetBias = getLocalTargetBias(entity, target, partialTicks, bodyYaw);
               float motion = (float)worldVel.horizontalDistance();
               float activity = Mth.clamp(motion * 1.8F, 0.0F, 1.0F);

               for (int i = 0; i < 4; i++) {
                  float seed = (float)entity.getId() * 0.341F + (float)i * 1.713F;
                  Vec3 root = Vec3.ZERO;
                  Vec3 forward = rotatingTentacleDirection(ageInTicks, seed, i, localTargetBias, localVel, activity);
                  Vec3[] basis = makeBasis(forward);
                  Vec3 right = basis[0];
                  Vec3 up = basis[1];
                  float length = (1.9F + 0.25F * (float)(i % 3) + 0.55F * activity) * sizeScale;
                  Vec3 lag = localVel.scale((double)((-1.35F - 0.2F * (float)i) * sizeScale));
                  Vec3 reach = localTargetBias.scale((double)((0.95F + 0.12F * (float)i) * sizeScale));
                  float sideCurl = Mth.sin(ageInTicks * 0.026F + seed * 0.9F) * 0.18F * sizeScale;
                  float verticalCurl = Mth.cos(ageInTicks * 0.022F + seed * 1.4F) * 0.15F * sizeScale;
                  float tipWander = Mth.sin(ageInTicks * 0.016F + seed * 2.1F) * 0.26F * sizeScale;
                  float tipLift = Mth.cos(ageInTicks * 0.014F + seed * 1.8F) * 0.14F * sizeScale;
                  Vec3 p1 = root.add(forward.scale((double)(length * 0.26F)))
                     .add(right.scale((double)(sideCurl * 0.25F)))
                     .add(up.scale((double)(0.06F * sizeScale + verticalCurl * 0.25F)));
                  Vec3 p2 = root.add(forward.scale((double)(length * 0.6F)))
                     .add(right.scale((double)(sideCurl + tipWander * 0.25F)))
                     .add(up.scale((double)(verticalCurl * 0.55F)))
                     .add(lag.scale(0.55F))
                     .add(reach.scale(0.45F));
                  Vec3 p3 = root.add(forward.scale((double)length))
                     .add(right.scale((double)(sideCurl * 0.45F + tipWander)))
                     .add(up.scale((double)(verticalCurl + tipLift)))
                     .add(lag)
                     .add(reach);
                  renderTendril(poseStack, vc, root, p1, p2, p3, ageInTicks, seed, sizeScale);
               }

               poseStack.popPose();
            }
         }
      }
   }

   private static void renderTendril(PoseStack poseStack, VertexConsumer vc, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float ageInTicks, float seed, float sizeScale) {
      Matrix4f pose = poseStack.last().pose();
      Matrix3f normal = poseStack.last().normal();
      Vec3 prev = ripplePoint(p0, p1, p2, p3, 0.0F, ageInTicks, seed);
      Vec3 prevTan = ripplePoint(p0, p1, p2, p3, 0.02F, ageInTicks, seed).subtract(prev);
      if (prevTan.lengthSqr() < 1.0E-6) {
         prevTan = new Vec3(0.0, 0.0, 1.0);
      }

      for (int s = 1; s <= 14; s++) {
         float t0 = (float)(s - 1) / 14.0F;
         float t1 = (float)s / 14.0F;
         Vec3 cur = ripplePoint(p0, p1, p2, p3, t1, ageInTicks, seed);
         Vec3 tan = cur.subtract(prev);
         if (tan.lengthSqr() < 1.0E-6) {
            tan = prevTan;
         }

         tan = tan.normalize();
         Vec3 up = Math.abs(tan.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 n1 = tan.cross(up);
         if (n1.lengthSqr() < 1.0E-6) {
            n1 = new Vec3(1.0, 0.0, 0.0);
         }

         n1 = n1.normalize();
         Vec3 n2 = tan.cross(n1).normalize();
         float w0 = widthAt(t0, sizeScale);
         float w1 = widthAt(t1, sizeScale);
         emitRibbonQuad(vc, pose, normal, prev, cur, n1.scale((double)w0), n1.scale((double)w1));
         emitRibbonQuad(vc, pose, normal, prev, cur, n2.scale((double)w0), n2.scale((double)w1));
         prev = cur;
         prevTan = tan;
      }
   }

   private static float widthAt(float t, float sizeScale) {
      float widthScale = 0.85F + 0.2F * sizeScale;
      return Mth.lerp(t, 0.06F * widthScale, 0.0045F * widthScale);
   }

   private static Vec3 ripplePoint(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float t, float ageInTicks, float seed) {
      Vec3 base = cubic(p0, p1, p2, p3, t);
      Vec3 ahead = cubic(p0, p1, p2, p3, Math.min(1.0F, t + 0.03F));
      Vec3 tangent = ahead.subtract(base);
      if (tangent.lengthSqr() < 1.0E-6) {
         tangent = new Vec3(0.0, 0.0, 1.0);
      }

      tangent = tangent.normalize();
      Vec3 up = Math.abs(tangent.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 sideways = tangent.cross(up);
      if (sideways.lengthSqr() < 1.0E-6) {
         sideways = new Vec3(1.0, 0.0, 0.0);
      }

      sideways = sideways.normalize();
      Vec3 vertical = tangent.cross(sideways).normalize();
      float phase = ageInTicks * 0.2F - t * 10.5F + seed;
      float amp = (0.03F + 0.02F * t) * (0.55F + 0.45F * t);
      double sx = (double)(Mth.sin(phase) * amp);
      double sy = (double)(Mth.cos(phase * 0.85F + 1.7F) * amp * 0.55F);
      return base.add(sideways.scale(sx)).add(vertical.scale(sy));
   }

   private static Vec3 rotatingTentacleDirection(float ageInTicks, float seed, int index, Vec3 localTargetBias, Vec3 localVel, float activity) {
      float baseAzimuth = (float)((double)index * (Math.PI / 2) + (double)(seed * 0.37F));
      float azimuth = baseAzimuth
         + ageInTicks * (0.02F + 0.003F * (float)index)
         + Mth.sin(ageInTicks * 0.03F + seed) * 0.85F
         + Mth.cos(ageInTicks * 0.017F + seed * 1.7F) * 0.4F;
      float elevation = Mth.sin(ageInTicks * 0.021F + seed * 0.8F) * 0.34F + Mth.cos(ageInTicks * 0.014F + seed * 1.3F) * 0.16F;
      Vec3 idleDir = sphericalDirection(azimuth, elevation);
      Vec3 movementInfluence = new Vec3(localVel.x * -5.5, Math.max(0.0, localVel.y) * 1.1F, localVel.z * -5.5);
      Vec3 targetInfluence = new Vec3(localTargetBias.x * 2.0, localTargetBias.y * 1.2F, localTargetBias.z * 2.0);
      Vec3 desired = idleDir.add(movementInfluence.scale((double)(0.45F + 1.1F * activity)))
         .add(targetInfluence.scale((double)(0.35F + 0.65F * (float)localTargetBias.length())))
         .add(new Vec3(0.0, 0.1, 0.0));
      return desired.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : desired.normalize();
   }

   private static Vec3[] makeBasis(Vec3 forward) {
      Vec3 f = forward.normalize();
      Vec3 worldUp = Math.abs(f.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 right = f.cross(worldUp);
      if (right.lengthSqr() < 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      }

      right = right.normalize();
      Vec3 up = right.cross(f).normalize();
      return new Vec3[]{right, up, f};
   }

   private static Vec3 sphericalDirection(float azimuth, float elevation) {
      double cosEl = Math.cos((double)elevation);
      return new Vec3(Math.sin((double)azimuth) * cosEl, Math.sin((double)elevation), Math.cos((double)azimuth) * cosEl);
   }

   private static void emitRibbonQuad(VertexConsumer vc, Matrix4f pose, Matrix3f normal, Vec3 a, Vec3 b, Vec3 offA, Vec3 offB) {
      Vec3 a1 = a.add(offA);
      Vec3 a2 = a.subtract(offA);
      Vec3 b1 = b.add(offB);
      Vec3 b2 = b.subtract(offB);
      put(vc, pose, normal, a1, 0.0F, 0.0F);
      put(vc, pose, normal, b1, 1.0F, 0.0F);
      put(vc, pose, normal, b2, 1.0F, 1.0F);
      put(vc, pose, normal, a2, 0.0F, 1.0F);
      put(vc, pose, normal, a2, 0.0F, 1.0F);
      put(vc, pose, normal, b2, 1.0F, 1.0F);
      put(vc, pose, normal, b1, 1.0F, 0.0F);
      put(vc, pose, normal, a1, 0.0F, 0.0F);
   }

   private static void put(VertexConsumer vc, Matrix4f pose, Matrix3f normal, Vec3 pos, float u, float v) {
      vc.vertex(pose, (float)pos.x, (float)pos.y, (float)pos.z)
         .color(0, 0, 0, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(normal, 0.0F, 1.0F, 0.0F)
         .endVertex();
   }

   private static Vec3 cubic(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float t) {
      double it = 1.0 - (double)t;
      return p0.scale(it * it * it).add(p1.scale(3.0 * it * it * (double)t)).add(p2.scale(3.0 * it * (double)t * (double)t)).add(p3.scale((double)(t * t * t)));
   }

   private static Vec3 worldToLocalXZ(Vec3 world, float bodyYawDeg) {
      double yaw = Math.toRadians((double)bodyYawDeg);
      double sin = Math.sin(yaw);
      double cos = Math.cos(yaw);
      double lx = world.x * cos + world.z * sin;
      double lz = -world.x * sin + world.z * cos;
      return new Vec3(lx, world.y, lz);
   }

   private static Vec3 getLocalTargetBias(LivingEntity entity, LivingEntity target, float partialTicks, float bodyYawDeg) {
      if (target != null && target.isAlive()) {
         double ex = Mth.lerp((double)partialTicks, entity.xOld, entity.getX());
         double ey = Mth.lerp((double)partialTicks, entity.yOld, entity.getY()) + (double)entity.getBbHeight() * 0.72;
         double ez = Mth.lerp((double)partialTicks, entity.zOld, entity.getZ());
         double tx = Mth.lerp((double)partialTicks, target.xOld, target.getX());
         double ty = Mth.lerp((double)partialTicks, target.yOld, target.getY()) + (double)target.getBbHeight() * 0.5;
         double tz = Mth.lerp((double)partialTicks, target.zOld, target.getZ());
         Vec3 toTarget = new Vec3(tx - ex, ty - ey, tz - ez);
         if (toTarget.lengthSqr() < 1.0E-6) {
            return new Vec3(0.0, 0.0, 0.08F);
         } else {
            Vec3 local = worldToLocalXZ(toTarget.normalize(), bodyYawDeg);
            return new Vec3(Mth.clamp(local.x, -0.75, 0.75), Mth.clamp(local.y * 0.5, -0.35, 0.35), Mth.clamp(local.z, -0.2, 0.9));
         }
      } else {
         return new Vec3(0.0, 0.0, 0.08F);
      }
   }
}
