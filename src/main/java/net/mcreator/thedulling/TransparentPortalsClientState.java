package net.mcreator.thedulling;

public final class TransparentPortalsClientState {
   private static volatile boolean enabled = true;

   private TransparentPortalsClientState() {
   }

   public static boolean enabled() {
      return enabled;
   }

   public static void setEnabled(boolean value) {
      enabled = value;
   }
}
