package net.mcreator.thedulling.client;

import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

public class BossBeaconClientData {
   private static final Map<BlockPos, BossBeaconClientData.Beam> BEAMS = new ConcurrentHashMap<>();

   public static void addBeam(BlockPos pos, float r, float g, float b, int durationTicks) {
      if (durationTicks > 0) {
         BEAMS.put(pos, new BossBeaconClientData.Beam(pos, r, g, b, durationTicks));
      }
   }

   public static Iterable<BossBeaconClientData.Beam> beams() {
      return BEAMS.values();
   }

   public static void clear() {
      BEAMS.clear();
   }

   public static void clientTick() {
      if (!BEAMS.isEmpty()) {
         for (Entry<BlockPos, BossBeaconClientData.Beam> entry : BEAMS.entrySet()) {
            BossBeaconClientData.Beam beam = entry.getValue();
            beam.ticksLeft--;
            if (beam.ticksLeft <= 0) {
               BEAMS.remove(entry.getKey());
            }
         }
      }
   }

   public static class Beam {
      public final BlockPos pos;
      public final float r;
      public final float g;
      public final float b;
      public int ticksLeft;

      Beam(BlockPos pos, float r, float g, float b, int ticksLeft) {
         this.pos = pos;
         this.r = r;
         this.g = g;
         this.b = b;
         this.ticksLeft = ticksLeft;
      }
   }
}
