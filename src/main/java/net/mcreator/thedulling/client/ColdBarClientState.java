package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class ColdBarClientState {
   private static int cold = 20;
   private static int maxCold = 20;
   private static int lastCold = cold;
   private static long lastChangeGameTime = 0L;

   private ColdBarClientState() {
   }

   public static int getCold() {
      return cold;
   }

   public static int getMaxCold() {
      return maxCold;
   }

   public static int getLastCold() {
      return lastCold;
   }

   public static long getLastChangeGameTime() {
      return lastChangeGameTime;
   }

   public static void set(int newCold, int newMax) {
      newMax = Math.max(1, newMax);
      newCold = Mth.clamp(newCold, 0, newMax);
      if (newCold != cold || newMax != maxCold) {
         lastCold = cold;
         cold = newCold;
         maxCold = newMax;
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            lastChangeGameTime = mc.level.getGameTime();
         } else {
            lastChangeGameTime = System.currentTimeMillis() / 50L;
         }
      }
   }
}
