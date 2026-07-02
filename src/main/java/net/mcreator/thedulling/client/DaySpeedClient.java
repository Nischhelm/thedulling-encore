package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;

public class DaySpeedClient {
   private static boolean active = false;
   private static double multiplier = 1.0;
   private static long syncedDayTime = 0L;
   private static long syncedClientGameTime = 0L;

   private DaySpeedClient() {
   }

   public static void applySync(boolean newActive, double newMultiplier, long newDayTime) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      active = newActive;
      multiplier = newMultiplier;
      syncedDayTime = newDayTime;
      syncedClientGameTime = level != null ? level.getGameTime() : 0L;
   }

   public static boolean isActive(ClientLevel level) {
      return active && level != null && level.dimension() == Level.OVERWORLD;
   }

   public static float getSmoothTimeOfDay(ClientLevel level, float partialTick) {
      double elapsedClientTicks = (double)(level.getGameTime() - syncedClientGameTime) + (double)partialTick;
      double visualDayTime = (double)syncedDayTime + elapsedClientTicks * multiplier;
      return computeVanillaTimeOfDay(visualDayTime);
   }

   private static float computeVanillaTimeOfDay(double dayTime) {
      double f = dayTime / 24000.0 - 0.25;
      f -= Math.floor(f);
      double g = 1.0 - (Math.cos(f * Math.PI) + 1.0) / 2.0;
      f += (g - f) / 3.0;
      return (float)f;
   }
}
