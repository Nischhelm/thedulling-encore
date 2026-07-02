package net.mcreator.thedulling.network;

import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.client.renderer.ChaosBeamRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class ChaosBeamStopS2CPacket {
   private final UUID ownerId;

   public ChaosBeamStopS2CPacket(UUID ownerId) {
      this.ownerId = ownerId;
   }

   public ChaosBeamStopS2CPacket(FriendlyByteBuf buffer) {
      this.ownerId = buffer.readUUID();
   }

   public static void encode(ChaosBeamStopS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeUUID(message.ownerId);
   }

   public static ChaosBeamStopS2CPacket decode(FriendlyByteBuf buffer) {
      return new ChaosBeamStopS2CPacket(buffer);
   }

   public static void handle(ChaosBeamStopS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> ChaosBeamRenderer.stopBeam(message.ownerId));
      context.setPacketHandled(true);
   }
}
