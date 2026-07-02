package net.mcreator.thedulling;

import net.minecraft.world.level.Level;

public class DullingEclipseState {
   private static boolean active = false;

   public static boolean isActive() {
      return active;
   }

   public static boolean setActive(boolean value) {
      active = value;
      return active;
   }

   public static boolean toggle() {
      active = !active;
      return active;
   }

   public static boolean shouldClamp(Level level) {
      return active && level != null && level.dimension().equals(Level.OVERWORLD);
   }
}
