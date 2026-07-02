package net.mcreator.thedulling;

import org.joml.Matrix4f;

public final class SeamlessPortalProjectionOverride {
   private static boolean active = false;
   private static Matrix4f projection = new Matrix4f();

   private SeamlessPortalProjectionOverride() {
   }

   public static void push(Matrix4f matrix) {
      active = true;
      projection = new Matrix4f(matrix);
   }

   public static void pop() {
      active = false;
      projection.identity();
   }

   public static boolean isActive() {
      return active;
   }

   public static Matrix4f getProjection() {
      return new Matrix4f(projection);
   }
}
