package net.mcreator.thedulling;

import net.mcreator.thedulling.network.SpawnWaveVfxS2CPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public final class VfxWaveManager {
   private static final int AIR_WAVE = 0;
   private static final int PING_WAVE = 1;

   private VfxWaveManager() {
   }

   public static void startAirWave(ServerLevel level, Vec3 origin, double maxRadius, int durationTicks) {
      send(level, origin, maxRadius, durationTicks, 0);
   }

   public static void startPingWave(ServerLevel level, Vec3 origin, double maxRadius, int durationTicks) {
      send(level, origin, maxRadius, durationTicks, 1);
   }

   private static void send(ServerLevel level, Vec3 origin, double maxRadius, int durationTicks, int kind) {
      if (level != null && origin != null && !(maxRadius <= 0.0) && durationTicks > 0) {
         double range = Math.max(64.0, maxRadius + 32.0);
         DullingNetwork.CHANNEL
            .send(
               PacketDistributor.NEAR.with(() -> new TargetPoint(origin.x, origin.y, origin.z, range, level.dimension())),
               new SpawnWaveVfxS2CPacket(kind, origin.x, origin.y, origin.z, (float)maxRadius, durationTicks)
            );
      }
   }
}
