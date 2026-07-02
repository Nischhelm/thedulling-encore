package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.DeadFoliageState;
import net.mcreator.thedulling.SnowstormState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ClimateSyncPacket {
   private final boolean snowstorm;
   private final boolean deadFoliage;

   public ClimateSyncPacket(boolean snowstorm, boolean deadFoliage) {
      this.snowstorm = snowstorm;
      this.deadFoliage = deadFoliage;
   }

   public static void encode(ClimateSyncPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.snowstorm);
      buf.writeBoolean(msg.deadFoliage);
   }

   public static ClimateSyncPacket decode(FriendlyByteBuf buf) {
      return new ClimateSyncPacket(buf.readBoolean(), buf.readBoolean());
   }

   public static void handle(ClimateSyncPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> {
         SnowstormState.set(msg.snowstorm);
         DeadFoliageState.set(msg.deadFoliage);
      });
      ctx.get().setPacketHandled(true);
   }
}
