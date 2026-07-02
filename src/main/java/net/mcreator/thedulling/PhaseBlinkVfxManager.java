package net.mcreator.thedulling;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;

public class PhaseBlinkVfxManager {
   private static final float DEFAULT_MAX_RADIUS = 1.85F;
   private static final int DEFAULT_DURATION_TICKS = 5;
   private static final double SEND_RADIUS = 64.0;

   public static void spawn(ServerLevel level, Vec3 pos) {
      spawn(level, pos, 1.85F, 5);
   }

   public static void spawn(ServerLevel level, Vec3 pos, float maxRadius, int durationTicks) {
      TargetPoint point = new TargetPoint(pos.x, pos.y, pos.z, 64.0, level.dimension());
      DullingNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> point), new SpawnPhaseBlinkVfxS2CPacket(pos.x, pos.y, pos.z, maxRadius, durationTicks));
   }
}
