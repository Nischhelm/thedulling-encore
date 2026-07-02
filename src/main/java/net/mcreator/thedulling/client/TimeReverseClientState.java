package net.mcreator.thedulling.client;

public final class TimeReverseClientState {
   public static final int MODE_STOP = 0;
   public static final int MODE_RECORDING = 1;
   public static final int MODE_PLAYBACK = 2;
   private static int mode = 0;
   private static int remainingTicks = 0;
   private static int totalTicks = 0;

   private TimeReverseClientState() {
   }

   public static void sync(int newMode, int durationTicks) {
      mode = newMode;
      totalTicks = Math.max(0, durationTicks);
      remainingTicks = Math.max(0, durationTicks);
      if (mode == 0 || durationTicks <= 0) {
         mode = 0;
         totalTicks = 0;
         remainingTicks = 0;
      }
   }

   public static void clientTick() {
      if (mode != 0) {
         if (remainingTicks > 0) {
            remainingTicks--;
         }

         if (remainingTicks <= 0) {
            mode = 0;
            totalTicks = 0;
            remainingTicks = 0;
         }
      }
   }

   public static boolean isVisible() {
      return mode != 0 && remainingTicks > 0;
   }

   public static int getMode() {
      return mode;
   }

   public static int getRemainingTicks() {
      return remainingTicks;
   }

   public static int getTotalTicks() {
      return totalTicks;
   }

   public static float getRemainingSeconds() {
      return (float)remainingTicks / 20.0F;
   }

   public static String getHudText() {
      float seconds = getRemainingSeconds();
      return mode == 2 ? String.format("ERROR %.1f", seconds) : String.format("TIME DISTORTION DETECTED %.1f", seconds);
   }
}
