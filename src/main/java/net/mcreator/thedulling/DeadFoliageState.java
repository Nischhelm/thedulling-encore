package net.mcreator.thedulling;

public class DeadFoliageState {
   private static volatile boolean active = false;

   public static boolean isActive() {
      return active;
   }

   public static boolean toggle() {
      active = !active;
      return active;
   }

   public static boolean set(boolean value) {
      active = value;
      return active;
   }
}
