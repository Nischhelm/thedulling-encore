package net.mcreator.thedulling;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ShockwaveMath {
   private ShockwaveMath() {
   }

   public static int sphereStageTicks(ShockwaveManager.Settings s) {
      return Math.max(1, s.sphereExpandTicks) + Math.max(1, s.sphereImplodeTicks);
   }

   public static int totalLifetime(ShockwaveManager.Settings s) {
      return sphereStageTicks(s) + Math.max(1, s.torusExpandTicks);
   }

   public static float smoothstep(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   public static float easeOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   public static float currentSphereRadius(ShockwaveManager.Settings s, float age) {
      if (age < 0.0F) {
         return 0.0F;
      } else {
         int expand = Math.max(1, s.sphereExpandTicks);
         int implode = Math.max(1, s.sphereImplodeTicks);
         if (age < (float)expand) {
            return Math.max(0.0F, s.sphereMaxRadius) * smoothstep(age / (float)expand);
         } else {
            float shrinkAge = age - (float)expand;
            return shrinkAge < (float)implode ? Math.max(0.0F, s.sphereMaxRadius) * (1.0F - smoothstep(shrinkAge / (float)implode)) : 0.0F;
         }
      }
   }

   public static float currentTorusOuterRadius(ShockwaveManager.Settings s, float torusAge) {
      if (torusAge < 0.0F) {
         return 0.0F;
      } else {
         int expand = Math.max(1, s.torusExpandTicks);
         return Math.max(0.0F, s.torusMaxRadius) * easeOutCubic(torusAge / (float)expand);
      }
   }

   public static float currentTorusAlpha(ShockwaveManager.Settings s, float torusAge) {
      if (torusAge < 0.0F) {
         return 0.0F;
      } else {
         int expand = Math.max(1, s.torusExpandTicks);
         int fade = Mth.clamp(s.torusFadeTicks, 0, expand);
         if (fade <= 0) {
            return 1.0F;
         } else {
            float fadeStart = (float)(expand - fade);
            return torusAge <= fadeStart ? 1.0F : 1.0F - smoothstep((torusAge - fadeStart) / (float)fade);
         }
      }
   }

   public static float effectiveTiltDeg(float requestedAngleDeg) {
      return Mth.clamp(requestedAngleDeg, -90.0F, 90.0F);
   }

   public static float normalizeRotationDeg(float requestedRotationDeg) {
      float wrapped = requestedRotationDeg % 360.0F;
      if (wrapped < 0.0F) {
         wrapped += 360.0F;
      }

      return wrapped;
   }

   public static Vec3 inverseYawY(Vec3 input, float requestedRotationDeg) {
      float radians = normalizeRotationDeg(requestedRotationDeg) * (float) (Math.PI / 180.0);
      float cos = Mth.cos(radians);
      float sin = Mth.sin(radians);
      double x = input.x * (double)cos - input.z * (double)sin;
      double z = input.x * (double)sin + input.z * (double)cos;
      return new Vec3(x, input.y, z);
   }

   public static Vec3 inverseTiltX(Vec3 input, float requestedAngleDeg) {
      float radians = effectiveTiltDeg(requestedAngleDeg) * (float) (Math.PI / 180.0);
      float cos = Mth.cos(radians);
      float sin = Mth.sin(radians);
      double y = input.y * (double)cos + input.z * (double)sin;
      double z = input.z * (double)cos - input.y * (double)sin;
      return new Vec3(input.x, y, z);
   }

   public static boolean isInsideTorus(Vec3 worldRelative, float outerRadius, float ringThickness, float angleDeg, float rotationDeg) {
      float tubeRadius = Math.max(0.05F, ringThickness * 0.5F);
      float majorRadius = Math.max(0.0F, outerRadius - tubeRadius);
      Vec3 local = inverseYawY(worldRelative, rotationDeg);
      local = inverseTiltX(local, angleDeg);
      double ringDistance = Math.sqrt(local.x * local.x + local.z * local.z);
      double q = ringDistance - (double)majorRadius;
      return q * q + local.y * local.y <= (double)(tubeRadius * tubeRadius);
   }

   public static float rotationDegFromDirection(double dx, double dz) {
      float deg = (float)Math.toDegrees(Math.atan2(dx, -dz));
      return normalizeRotationDeg(deg);
   }
}
