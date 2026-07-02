package net.mcreator.thedulling.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class EclipseHooks {
   private EclipseHooks() {
   }

   public static boolean isEclipseActive(ServerLevel level) {
      return !level.dimension().equals(Level.OVERWORLD) ? false : DullingWorldData.get(level).isEclipseModeActive();
   }
}
