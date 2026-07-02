package net.mcreator.thedulling.world;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;

public final class EvolutionPointsManager {
   public static final int UNLOCK_THRESHOLD = 15;

   private EvolutionPointsManager() {
   }

   public static boolean hasRemainingEvolutions(MinecraftServer server) {
      return !DullingEvolutionManager.getLockedEvolutions(server).isEmpty();
   }

   public static void addPoints(MinecraftServer server, int amount) {
      if (amount > 0) {
         List<String> locked = DullingEvolutionManager.getLockedEvolutions(server);
         if (!locked.isEmpty()) {
            DullingEvolutionsSavedData data = DullingEvolutionsSavedData.get(server);
            data.evolutionPoints += amount;
            if (data.evolutionPoints >= 15) {
               RandomSource rand = server.overworld().getRandom();
               String pick = locked.get(rand.nextInt(locked.size()));
               DullingEvolutionManager.unlockEvolution(server, pick);
               data.evolutionPoints = 0;
            }

            data.setDirty();
         }
      }
   }

   public static void addPoint(MinecraftServer server) {
      addPoints(server, 1);
   }
}
