package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class DullingFogS2CPacket {
   private final boolean inDullingChunk;

   public DullingFogS2CPacket(boolean inDullingChunk) {
      this.inDullingChunk = inDullingChunk;
   }

   public static void encode(DullingFogS2CPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.inDullingChunk);
   }

   public static DullingFogS2CPacket decode(FriendlyByteBuf buf) {
      return new DullingFogS2CPacket(buf.readBoolean());
   }

   public static void handle(DullingFogS2CPacket msg, Supplier<Context> ctxSupplier) {
      Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> {
         if (ctx.getDirection().getReceptionSide().isClient()) {
            DullingFogClientState.push(msg.inDullingChunk);
         }
      });
      ctx.setPacketHandled(true);
   }
}
