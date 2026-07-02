package net.mcreator.thedulling;

import net.minecraft.world.phys.Vec3;

public final class SeamlessPortalCameraOverride {
   private static boolean active = false;
   private static Vec3 position = Vec3.ZERO;
   private static float yaw = 0.0F;
   private static float pitch = 0.0F;

   private SeamlessPortalCameraOverride() {
   }

   public static void push(Vec3 pos, float yRot, float xRot) {
      active = true;
      position = pos;
      yaw = yRot;
      pitch = xRot;
   }

   public static void pop() {
      active = false;
      position = Vec3.ZERO;
      yaw = 0.0F;
      pitch = 0.0F;
   }

   public static boolean isActive() {
      return active;
   }

   public static Vec3 getPosition() {
      return position;
   }

   public static float getYaw() {
      return yaw;
   }

   public static float getPitch() {
      return pitch;
   }
}
