package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class EnragementSyncS2CPacket {
   private final int entityId;
   private final boolean enraged;
   private final long untilGameTime;

   public EnragementSyncS2CPacket(int entityId, boolean enraged, long untilGameTime) {
      this.entityId = entityId;
      this.enraged = enraged;
      this.untilGameTime = untilGameTime;
   }

   public EnragementSyncS2CPacket(FriendlyByteBuf buf) {
      this.entityId = buf.readInt();
      this.enraged = buf.readBoolean();
      this.untilGameTime = buf.readLong();
   }

   public static void buffer(EnragementSyncS2CPacket message, FriendlyByteBuf buf) {
      buf.writeInt(message.entityId);
      buf.writeBoolean(message.enraged);
      buf.writeLong(message.untilGameTime);
   }

   public static void handler(EnragementSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> EnragementClient.set(message.entityId, message.enraged, message.untilGameTime));
      context.setPacketHandled(true);
   }
}
