package net.mcreator.thedulling.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.renderer.ChaosBeamRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ChaosBeamStartS2CPacket {
   private final UUID ownerId;
   private final boolean mainHand;

   public ChaosBeamStartS2CPacket(UUID ownerId, boolean mainHand) {
      this.ownerId = ownerId;
      this.mainHand = mainHand;
   }

   public ChaosBeamStartS2CPacket(FriendlyByteBuf buffer) {
      this.ownerId = buffer.readUUID();
      this.mainHand = buffer.readBoolean();
   }

   public static void encode(ChaosBeamStartS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeUUID(message.ownerId);
      buffer.writeBoolean(message.mainHand);
   }

   public static ChaosBeamStartS2CPacket decode(FriendlyByteBuf buffer) {
      return new ChaosBeamStartS2CPacket(buffer);
   }

   public static void handle(ChaosBeamStartS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> ChaosBeamRenderer.startBeam(message.ownerId, message.mainHand));
      context.setPacketHandled(true);
   }
}
