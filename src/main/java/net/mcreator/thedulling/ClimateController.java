package net.mcreator.thedulling;

import net.mcreator.thedulling.network.ClimateSyncPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.PacketDistributor;

public class ClimateController {
   public static void setSnowstorm(ServerLevel level, boolean value) {
      DullingWorldState state = DullingWorldState.get(level);
      state.snowstorm = value;
      state.setDirty();
      ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new ClimateSyncPacket(state.snowstorm, state.deadFoliage));
   }

   public static void setDeadFoliage(ServerLevel level, boolean value) {
      DullingWorldState state = DullingWorldState.get(level);
      state.deadFoliage = value;
      state.setDirty();
      ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new ClimateSyncPacket(state.snowstorm, state.deadFoliage));
   }
}
