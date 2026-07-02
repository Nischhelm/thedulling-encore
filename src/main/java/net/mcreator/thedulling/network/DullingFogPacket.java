package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.DullingFogClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class DullingFogPacket {
   private final boolean inDullingChunk;

   public DullingFogPacket(boolean inDullingChunk) {
      this.inDullingChunk = inDullingChunk;
   }

   public static void encode(DullingFogPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.inDullingChunk);
   }

   public static DullingFogPacket decode(FriendlyByteBuf buf) {
      return new DullingFogPacket(buf.readBoolean());
   }

   public static void handle(DullingFogPacket msg, Supplier<Context> ctxSupplier) {
      Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> {
         if (ctx.getDirection().getReceptionSide().isClient()) {
            DullingFogClientState.push(msg.inDullingChunk);
         }
      });
      ctx.setPacketHandled(true);
   }
}
