package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.ColdBarClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ColdSyncS2CPacket {
   private final int cold;

   public ColdSyncS2CPacket(int cold) {
      this.cold = cold;
   }

   public static void encode(ColdSyncS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.cold);
   }

   public static ColdSyncS2CPacket decode(FriendlyByteBuf buf) {
      return new ColdSyncS2CPacket(buf.readVarInt());
   }

   public static void handle(ColdSyncS2CPacket msg, Supplier<Context> ctx) {
      ctx.get().enqueueWork(() -> ColdBarClientState.set(msg.cold, 20));
      ctx.get().setPacketHandled(true);
   }
}
