package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.DaySpeedClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class DaySpeedSyncS2CPacket {
   private final boolean active;
   private final double multiplier;
   private final long dayTime;

   public DaySpeedSyncS2CPacket(boolean active, double multiplier, long dayTime) {
      this.active = active;
      this.multiplier = multiplier;
      this.dayTime = dayTime;
   }

   public DaySpeedSyncS2CPacket(FriendlyByteBuf buf) {
      this.active = buf.readBoolean();
      this.multiplier = buf.readDouble();
      this.dayTime = buf.readLong();
   }

   public static void buffer(DaySpeedSyncS2CPacket message, FriendlyByteBuf buf) {
      buf.writeBoolean(message.active);
      buf.writeDouble(message.multiplier);
      buf.writeLong(message.dayTime);
   }

   public static void handler(DaySpeedSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> DaySpeedClient.applySync(message.active, message.multiplier, message.dayTime));
      context.setPacketHandled(true);
   }
}
