package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.TimeReverseClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class TimeReverseSyncS2CPacket {
   public static final int MODE_STOP = 0;
   public static final int MODE_RECORDING = 1;
   public static final int MODE_PLAYBACK = 2;
   public final int mode;
   public final int durationTicks;

   public TimeReverseSyncS2CPacket(int mode, int durationTicks) {
      this.mode = mode;
      this.durationTicks = durationTicks;
   }

   public static void encode(TimeReverseSyncS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeVarInt(message.mode);
      buffer.writeVarInt(message.durationTicks);
   }

   public static TimeReverseSyncS2CPacket decode(FriendlyByteBuf buffer) {
      return new TimeReverseSyncS2CPacket(buffer.readVarInt(), buffer.readVarInt());
   }

   public static void handle(TimeReverseSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TimeReverseClientState.sync(message.mode, message.durationTicks)));
      context.setPacketHandled(true);
   }
}
