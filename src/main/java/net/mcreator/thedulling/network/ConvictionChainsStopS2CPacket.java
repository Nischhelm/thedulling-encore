package net.mcreator.thedulling.network;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.renderer.ConvictionChainRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ConvictionChainsStopS2CPacket {
   private final int targetEntityId;

   public ConvictionChainsStopS2CPacket(int targetEntityId) {
      this.targetEntityId = targetEntityId;
   }

   public ConvictionChainsStopS2CPacket(FriendlyByteBuf buffer) {
      this.targetEntityId = buffer.readInt();
   }

   public static void encode(ConvictionChainsStopS2CPacket msg, FriendlyByteBuf buffer) {
      buffer.writeInt(msg.targetEntityId);
   }

   public static ConvictionChainsStopS2CPacket decode(FriendlyByteBuf buffer) {
      return new ConvictionChainsStopS2CPacket(buffer);
   }

   public static void handle(ConvictionChainsStopS2CPacket msg, Supplier<Context> contextSupplier) {
      Context ctx = contextSupplier.get();
      ctx.enqueueWork(() -> ConvictionChainRenderer.stopBind(msg.targetEntityId));
      ctx.setPacketHandled(true);
   }
}
