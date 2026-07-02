package net.mcreator.thedulling;

public class DullingFogClientState {
   private static boolean pendingInDullingChunk = false;
   private static boolean hasPendingUpdate = false;

   public static void push(boolean value) {
      pendingInDullingChunk = value;
      hasPendingUpdate = true;
   }

   public static boolean hasPendingUpdate() {
      return hasPendingUpdate;
   }

   public static boolean consumePendingValue() {
      hasPendingUpdate = false;
      return pendingInDullingChunk;
   }

   public static void reset() {
      pendingInDullingChunk = false;
      hasPendingUpdate = false;
   }
}
