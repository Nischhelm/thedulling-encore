package net.mcreator.thedulling;

import java.util.function.Supplier;
import net.mcreator.thedulling.client.BloodRainClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent.Context;

public class BloodRainSyncS2CPacket {
   public final boolean active;

   public BloodRainSyncS2CPacket(boolean active) {
      this.active = active;
   }

   public static void encode(BloodRainSyncS2CPacket message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.active);
   }

   public static BloodRainSyncS2CPacket decode(FriendlyByteBuf buffer) {
      return new BloodRainSyncS2CPacket(buffer.readBoolean());
   }

   public static void handle(BloodRainSyncS2CPacket message, Supplier<Context> contextSupplier) {
      Context context = contextSupplier.get();
      context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BloodRainClientPacketHandler.handle(message)));
      context.setPacketHandled(true);
   }
}
